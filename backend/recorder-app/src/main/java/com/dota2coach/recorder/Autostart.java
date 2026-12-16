package com.dota2coach.recorder;

import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Abre o app junto com o Windows (chave Run do usuário, sem pedir administrador). Só vale quando o app roda pelo
 * instalador: o jpackage informa o caminho do .exe em {@code jpackage.app-path}.
 */
public final class Autostart {

    private static final Logger log = LoggerFactory.getLogger(Autostart.class);
    private static final String RUN_KEY = "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run";
    private static final String VALUE = "Dota2CoachGravador";

    private Autostart() {}

    /** Caminho do .exe instalado, ou vazio se o app roda pelo jar (desenvolvimento). */
    public static Optional<String> exePath() {
        return Optional.ofNullable(System.getProperty("jpackage.app-path")).filter(p -> !p.isBlank());
    }

    public static boolean supported() {
        return exePath().isPresent();
    }

    public static void apply(boolean enabled) {
        Optional<String> exe = exePath();
        if (exe.isEmpty()) {
            return;
        }
        ProcessBuilder command = enabled
                ? new ProcessBuilder("reg", "add", RUN_KEY, "/v", VALUE, "/t", "REG_SZ", "/d",
                        "\"" + exe.get() + "\" --minimizado", "/f")
                : new ProcessBuilder("reg", "delete", RUN_KEY, "/v", VALUE, "/f");
        try {
            Process p = command.redirectErrorStream(true).start();
            p.getInputStream().readAllBytes();
            if (!p.waitFor(5, TimeUnit.SECONDS)) {
                p.destroy();
            }
        } catch (IOException e) {
            log.warn("Não foi possível {} a abertura com o Windows: {}", enabled ? "ligar" : "desligar",
                    e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
