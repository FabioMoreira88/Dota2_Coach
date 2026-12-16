package com.dota2coach.recorder;

import java.nio.file.Path;

/**
 * Pastas do app: no Windows, {@code %APPDATA%\Dota2Coach}; fora dele, {@code ~/.dota2coach}.
 *
 * @param base pasta do app (configuração e log)
 * @param recordings gravações ainda não enviadas
 * @param sent gravações já enviadas (ficam alguns dias, para o jogador conferir)
 * @param rejected gravações que o servidor recusou
 */
public record AppPaths(Path base, Path recordings, Path sent, Path rejected) {

    public static AppPaths of(Path base) {
        Path recordings = base.resolve("gravacoes");
        return new AppPaths(base, recordings, recordings.resolve("enviadas"), recordings.resolve("recusadas"));
    }

    /** Pasta padrão do sistema. */
    public static AppPaths standard() {
        String appData = System.getenv("APPDATA");
        Path base = appData != null && !appData.isBlank() ? Path.of(appData, "Dota2Coach")
                : Path.of(System.getProperty("user.home"), ".dota2coach");
        return of(base);
    }

    public Path settingsFile() {
        return base.resolve("gravador.json");
    }
}
