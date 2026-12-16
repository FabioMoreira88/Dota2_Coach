package com.dota2coach.recorder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Acha a pasta do Dota 2 no computador: pela pasta da Steam (registro do Windows ou caminhos comuns) e pelas
 * bibliotecas listadas em {@code steamapps/libraryfolders.vdf}.
 */
public final class DotaLocator {

    private static final Logger log = LoggerFactory.getLogger(DotaLocator.class);
    private static final Pattern LIBRARY_PATH = Pattern.compile("\"path\"\\s+\"([^\"]+)\"");
    private static final Pattern STEAM_PATH = Pattern.compile("SteamPath\\s+REG_SZ\\s+(.+)");
    /** Pasta do jogo dentro de uma biblioteca da Steam. */
    static final String DOTA_DIR = "steamapps/common/dota 2 beta/game/dota";

    private DotaLocator() {}

    /** Pasta {@code game/dota} do Dota 2, se achar. */
    public static Optional<Path> find() {
        return find(steamRoots());
    }

    static Optional<Path> find(List<Path> steamRoots) {
        Set<Path> libraries = new LinkedHashSet<>();
        for (Path root : steamRoots) {
            libraries.add(root);
            Path vdf = root.resolve("steamapps/libraryfolders.vdf");
            if (Files.isRegularFile(vdf)) {
                try {
                    libraries.addAll(libraries(Files.readString(vdf, StandardCharsets.UTF_8)));
                } catch (IOException e) {
                    log.warn("Não foi possível ler {}: {}", vdf, e.getMessage());
                }
            }
        }
        return libraries.stream().map(l -> l.resolve(DOTA_DIR)).filter(Files::isDirectory).findFirst();
    }

    /** Bibliotecas listadas no {@code libraryfolders.vdf} (as barras duplas do arquivo viram simples). */
    static List<Path> libraries(String vdf) {
        List<Path> paths = new ArrayList<>();
        Matcher m = LIBRARY_PATH.matcher(vdf);
        while (m.find()) {
            paths.add(Path.of(m.group(1).replace("\\\\", "\\")));
        }
        return paths;
    }

    /** Pasta da Steam pelo registro do Windows e pelos caminhos de instalação mais comuns. */
    private static List<Path> steamRoots() {
        List<Path> roots = new ArrayList<>();
        registrySteamPath().ifPresent(roots::add);
        for (String env : List.of("ProgramFiles(x86)", "ProgramFiles")) {
            String dir = System.getenv(env);
            if (dir != null) {
                roots.add(Path.of(dir, "Steam"));
            }
        }
        roots.add(Path.of(System.getProperty("user.home"), ".steam", "steam"));
        roots.add(Path.of(System.getProperty("user.home"), ".local", "share", "Steam"));
        return roots;
    }

    private static Optional<Path> registrySteamPath() {
        if (!System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win")) {
            return Optional.empty();
        }
        try {
            Process p = new ProcessBuilder("reg", "query", "HKCU\\Software\\Valve\\Steam", "/v", "SteamPath")
                    .redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (!p.waitFor(5, TimeUnit.SECONDS)) {
                p.destroy();
                return Optional.empty();
            }
            return parseRegistry(out);
        } catch (IOException e) {
            log.warn("Não foi possível ler a pasta da Steam no registro: {}", e.getMessage());
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    static Optional<Path> parseRegistry(String output) {
        Matcher m = STEAM_PATH.matcher(output);
        return m.find() ? Optional.of(Path.of(m.group(1).strip())) : Optional.empty();
    }
}
