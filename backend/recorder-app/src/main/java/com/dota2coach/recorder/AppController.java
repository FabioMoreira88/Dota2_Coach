package com.dota2coach.recorder;

import com.dota2coach.gsi.GsiRecorder;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * O que o app faz, sem a parte visual: instala o arquivo no Dota, manda o sinal de vida, envia as gravações e
 * conecta a conta. A bandeja ({@link TrayUi}) só mostra o {@link Status} e chama as ações.
 */
public final class AppController {

    private static final Logger log = LoggerFactory.getLogger(AppController.class);
    /** O Dota manda um sinal a cada 30 s mesmo no menu; sem mensagem por mais que isso, está fechado. */
    static final Duration DOTA_WINDOW = Duration.ofSeconds(70);

    /**
     * Situação mostrada na bandeja.
     *
     * @param paired se a conta está conectada
     * @param accountId conta conectada, ou null
     * @param dotaFolder pasta do Dota onde o arquivo foi instalado, ou null se não achou
     * @param dotaConnected se o Dota está mandando dados agora
     * @param recordingMatchId partida sendo gravada, ou null
     * @param pending gravações esperando envio
     * @param serverReachable se o último contato com o servidor deu certo
     */
    public record Status(boolean paired, Long accountId, Path dotaFolder, boolean dotaConnected,
            String recordingMatchId, int pending, boolean serverReachable) {}

    private final AppPaths paths;
    private final SettingsStore store;
    private final GsiRecorder recorder;
    private final ServerClient server;
    private final UploadQueue queue;
    private final Clock clock;
    private final Supplier<Optional<Path>> dotaLocator;

    private volatile AppSettings settings;
    private volatile Path dotaFolder;
    private volatile boolean serverReachable = true;
    private volatile Consumer<Status> listener = s -> {};

    public AppController(AppPaths paths, SettingsStore store, AppSettings settings, GsiRecorder recorder,
            ServerClient server, Clock clock, Supplier<Optional<Path>> dotaLocator) {
        this.paths = paths;
        this.store = store;
        this.settings = settings;
        this.recorder = recorder;
        this.server = server;
        this.queue = new UploadQueue(paths, server, clock);
        this.clock = clock;
        this.dotaLocator = dotaLocator;
    }

    public void onChange(Consumer<Status> newListener) {
        this.listener = newListener;
    }

    public AppSettings settings() {
        return settings;
    }

    public AppPaths paths() {
        return paths;
    }

    /** Acha o Dota e grava o arquivo de configuração do GSI. */
    public boolean installDotaConfig() {
        Optional<Path> dota = dotaLocator.get();
        if (dota.isEmpty()) {
            log.warn("Pasta do Dota 2 não encontrada.");
            dotaFolder = null;
            notifyChange();
            return false;
        }
        try {
            Path file = GsiConfigInstaller.install(dota.get(), settings.port(), settings.gsiToken());
            log.info("Arquivo do GSI instalado em {}", file);
            dotaFolder = dota.get();
        } catch (IOException e) {
            log.warn("Não foi possível gravar o arquivo do GSI: {}", e.getMessage());
            dotaFolder = null;
        }
        notifyChange();
        return dotaFolder != null;
    }

    /** Chamado a cada 30 segundos: fecha partida parada, manda o sinal e envia o que estiver pendente. */
    public void tick() {
        recorder.closeIfIdle();
        AppSettings current = settings;
        if (current.paired()) {
            try {
                Long recording = parse(recorder.recordingMatchId());
                if (!server.signal(current.deviceToken(), dotaConnected(), recording)) {
                    unpair("o servidor não reconhece mais este computador");
                    return;
                }
                serverReachable = true;
                UploadQueue.Round round = queue.uploadPending(current.deviceToken(), recorder::recordingMatchId);
                if (round.unauthorized()) {
                    unpair("o servidor não reconhece mais este computador");
                }
            } catch (IOException e) {
                serverReachable = false;
                log.info("Sem contato com o servidor: {}", e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        notifyChange();
    }

    /** Pede um código ao servidor para o jogador digitar no site. */
    public ServerClient.PairingStarted startPairing() throws IOException, InterruptedException {
        return server.startPairing(deviceName());
    }

    /** Pergunta se o código já foi confirmado; se foi, guarda o token. */
    public ServerClient.PairingResult pollPairing(String pairingId) throws IOException, InterruptedException {
        ServerClient.PairingResult result = server.poll(pairingId);
        if ("PAIRED".equals(result.status()) && result.token() != null) {
            settings = settings.withPairing(result.token(), result.accountId());
            store.save(settings);
            log.info("Conta {} conectada.", result.accountId());
            notifyChange();
        }
        return result;
    }

    public void setStartWithWindows(boolean enabled) throws IOException {
        settings = settings.withStartWithWindows(enabled);
        store.save(settings);
        Autostart.apply(enabled);
    }

    /** Desconecta este computador da conta, no servidor e aqui (o jogador pode conectar outra). */
    public void disconnect() throws IOException {
        String token = settings.deviceToken();
        if (token != null) {
            try {
                server.disconnect(token);
            } catch (IOException e) {
                log.warn("Não foi possível avisar o servidor da desconexão: {}", e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        forget();
    }

    /** Avisa o servidor que o app está fechando, para o site mostrar na hora. Chamado uma vez, ao sair. */
    public void notifyClosing() {
        AppSettings current = settings;
        if (!current.paired()) {
            return;
        }
        try {
            server.closing(current.deviceToken());
            log.info("Servidor avisado: gravador fechado.");
        } catch (IOException e) {
            log.info("Não foi possível avisar o servidor do fechamento: {}", e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Esquece a conta só aqui (o servidor já não reconhece o token). */
    private void forget() throws IOException {
        settings = settings.withPairing(null, null);
        store.save(settings);
        notifyChange();
    }

    public Status status() {
        AppSettings current = settings;
        return new Status(current.paired(), current.accountId(), dotaFolder, dotaConnected(),
                recorder.recordingMatchId(), queue.pendingCount(), serverReachable);
    }

    private boolean dotaConnected() {
        Instant last = recorder.lastMessageAt();
        return last != null && last.plus(DOTA_WINDOW).isAfter(clock.instant());
    }

    private void unpair(String reason) {
        log.warn("Conta desconectada: {}.", reason);
        try {
            forget();
        } catch (IOException e) {
            log.warn("Não foi possível salvar a configuração: {}", e.getMessage());
        }
    }

    private void notifyChange() {
        try {
            listener.accept(status());
        } catch (RuntimeException e) {
            log.warn("Erro ao atualizar a bandeja: {}", e.getMessage());
        }
    }

    private static Long parse(String matchId) {
        try {
            return matchId == null ? null : Long.valueOf(matchId);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String deviceName() {
        String name = System.getenv("COMPUTERNAME");
        if (name == null || name.isBlank()) {
            name = System.getenv("HOSTNAME");
        }
        return name == null || name.isBlank() ? "Computador" : name;
    }
}
