package com.dota2coach.recorder;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.util.Base64;

/** Lê e grava {@code gravador.json}; na primeira vez, cria com um token do GSI novo. */
public final class SettingsStore {

    private final Path file;
    private final ObjectMapper mapper;

    public SettingsStore(Path file) {
        this.file = file;
        this.mapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .enable(SerializationFeature.INDENT_OUTPUT);
    }

    public AppSettings load() throws IOException {
        if (!Files.isRegularFile(file)) {
            AppSettings fresh = new AppSettings(AppSettings.DEFAULT_SERVER, AppSettings.DEFAULT_SITE,
                    AppSettings.DEFAULT_PORT, randomToken(), null, null, true);
            save(fresh);
            return fresh;
        }
        AppSettings read = mapper.readValue(file.toFile(), AppSettings.class);
        // Arquivos antigos ou editados à mão: completa o que faltar.
        AppSettings fixed = new AppSettings(
                blank(read.serverUrl()) ? AppSettings.DEFAULT_SERVER : stripSlash(read.serverUrl()),
                blank(read.siteUrl()) ? AppSettings.DEFAULT_SITE : stripSlash(read.siteUrl()),
                read.port() > 0 ? read.port() : AppSettings.DEFAULT_PORT,
                blank(read.gsiToken()) ? randomToken() : read.gsiToken(),
                read.deviceToken(), read.accountId(), read.startWithWindows());
        if (!forStorage(fixed).equals(read)) {
            save(fixed);
        }
        return fixed;
    }

    /**
     * Grava a configuração. Os endereços de fábrica não são gravados: assim, um instalador novo com outro
     * endereço vale também para quem já tinha o app. Só um endereço trocado à mão fica no arquivo.
     */
    public void save(AppSettings settings) throws IOException {
        Files.createDirectories(file.getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        mapper.writeValue(temp.toFile(), forStorage(settings));
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private static AppSettings forStorage(AppSettings s) {
        return new AppSettings(
                AppSettings.DEFAULT_SERVER.equals(s.serverUrl()) ? null : s.serverUrl(),
                AppSettings.DEFAULT_SITE.equals(s.siteUrl()) ? null : s.siteUrl(),
                s.port(), s.gsiToken(), s.deviceToken(), s.accountId(), s.startWithWindows());
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static String stripSlash(String url) {
        String u = url.strip();
        return u.endsWith("/") ? u.substring(0, u.length() - 1) : u;
    }

    static String randomToken() {
        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
