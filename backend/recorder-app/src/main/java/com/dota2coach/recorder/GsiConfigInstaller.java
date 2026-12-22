package com.dota2coach.recorder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Grava o arquivo de configuração do GSI na pasta do Dota, apontando para o app neste computador. */
public final class GsiConfigInstaller {

    static final String FILE_NAME = "gamestate_integration_dota2coach.cfg";

    private GsiConfigInstaller() {}

    /** Conteúdo do arquivo: só o que a análise usa, no máximo duas mensagens por segundo. */
    static String content(int port, String token) {
        return """
                "Raio-X Coach"
                {
                    "uri"           "http://127.0.0.1:%d/gsi"
                    "timeout"       "5.0"
                    "buffer"        "0.5"
                    "throttle"      "0.5"
                    "heartbeat"     "30.0"
                    "data"
                    {
                        "provider"      "1"
                        "map"           "1"
                        "player"        "1"
                        "hero"          "1"
                        "abilities"     "1"
                        "items"         "1"
                        "draft"         "1"
                        "buildings"     "1"
                        "events"        "1"
                        "wearables"     "0"
                    }
                    "auth"
                    {
                        "token"         "%s"
                    }
                }
                """.formatted(port, token);
    }

    /**
     * Grava (ou atualiza) o arquivo em {@code <dota>/cfg/gamestate_integration}.
     *
     * @return o arquivo gravado
     */
    public static Path install(Path dotaDir, int port, String token) throws IOException {
        Path dir = dotaDir.resolve("cfg").resolve("gamestate_integration");
        Files.createDirectories(dir);
        Path file = dir.resolve(FILE_NAME);
        String content = content(port, token);
        if (!Files.isRegularFile(file) || !Files.readString(file, StandardCharsets.UTF_8).equals(content)) {
            Files.writeString(file, content, StandardCharsets.UTF_8);
        }
        return file;
    }
}
