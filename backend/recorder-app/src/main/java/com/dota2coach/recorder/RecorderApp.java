package com.dota2coach.recorder;

import com.dota2coach.gsi.GsiRecorder;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.GraphicsEnvironment;
import java.awt.SystemTray;
import java.net.BindException;
import java.nio.file.Files;
import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.JOptionPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * App de gravação do Dota 2 Coach. Fica na bandeja do Windows, grava as partidas pelo GSI e envia cada uma ao
 * servidor quando termina. Nada é mostrado durante a partida.
 */
public final class RecorderApp {

    private static final Duration TICK = Duration.ofSeconds(30);

    private RecorderApp() {}

    public static void main(String[] args) throws Exception {
        AppPaths paths = AppPaths.standard();
        Files.createDirectories(paths.recordings());
        // O log vai para a pasta do app: precisa estar definido antes do primeiro logger.
        System.setProperty("dota2coach.dir", paths.base().toString());
        Logger log = LoggerFactory.getLogger(RecorderApp.class);
        boolean minimized = Arrays.asList(args).contains("--minimizado");

        SettingsStore store = new SettingsStore(paths.settingsFile());
        AppSettings settings = store.load();
        Clock clock = Clock.systemUTC();
        ServerClient server = new ServerClient(settings.serverUrl());
        AppController[] holder = new AppController[1];
        // Só grava as partidas da conta conectada; antes de conectar, nada é gravado.
        GsiRecorder recorder = new GsiRecorder(new ObjectMapper(), paths.recordings(), settings.gsiToken(), () -> {
            Long account = holder[0] == null ? null : holder[0].settings().accountId();
            return account == null ? -1 : account;
        }, clock, Duration.ofMinutes(10));
        AppController app = new AppController(paths, store, settings, recorder, server, clock, DotaLocator::find);
        holder[0] = app;

        LocalGsiServer gsi;
        try {
            gsi = LocalGsiServer.start(settings.port(), recorder);
        } catch (BindException e) {
            log.warn("A porta {} já está em uso: o gravador já está aberto?", settings.port());
            if (!GraphicsEnvironment.isHeadless()) {
                JOptionPane.showMessageDialog(null, "O gravador do Dota 2 Coach já está aberto (veja perto do relógio).",
                        "Dota 2 Coach", JOptionPane.INFORMATION_MESSAGE);
            }
            return;
        }

        ScheduledExecutorService background = Executors.newScheduledThreadPool(2, r -> {
            Thread t = new Thread(r, "gravador");
            t.setDaemon(true);
            return t;
        });
        // Partida terminou: envia logo, sem esperar a próxima rodada.
        recorder.onClosed((matchId, file) -> background.schedule(app::tick, 5, TimeUnit.SECONDS));
        CountDownLatch done = new CountDownLatch(1);
        AtomicBoolean closed = new AtomicBoolean();
        // Ao sair pelo menu ou ao desligar o Windows: fecha a gravação e avisa o servidor uma vez só.
        Runnable close = () -> {
            if (closed.compareAndSet(false, true)) {
                recorder.close();
                gsi.close();
                app.notifyClosing();
            }
        };
        Runnable shutdown = () -> {
            close.run();
            background.shutdownNow();
            done.countDown();
        };
        Runtime.getRuntime().addShutdownHook(new Thread(close, "fim"));

        boolean installed = app.installDotaConfig();
        if (settings.startWithWindows()) {
            Autostart.apply(true);
        }
        TrayUi ui = null;
        if (!GraphicsEnvironment.isHeadless() && SystemTray.isSupported()) {
            TrayUi tray = TrayUi.show(app, background, shutdown);
            ui = tray;
            if (!installed) {
                tray.notify("Dota 2 não encontrado", "Instale o Dota 2 pela Steam e use \"Procurar o Dota de novo\".");
            }
            if (!settings.paired()) {
                tray.showPairing();
            } else if (!minimized) {
                tray.notify("Dota 2 Coach", "Gravador aberto. Suas partidas serão gravadas.");
            }
        } else {
            log.info("Sem bandeja do sistema: rodando só com o log ({}).", paths.base());
        }
        background.scheduleWithFixedDelay(app::tick, 2, TICK.toSeconds(), TimeUnit.SECONDS);
        log.info("Gravador aberto. Conta {}.", settings.paired() ? settings.accountId() : "não conectada");
        done.await();
        if (ui != null) {
            ui.remove();
        }
        System.exit(0);
    }
}
