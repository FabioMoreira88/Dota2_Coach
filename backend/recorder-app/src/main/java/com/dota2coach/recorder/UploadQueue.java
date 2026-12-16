package com.dota2coach.recorder;

import com.dota2coach.recorder.Uploader.UploadResult;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Gravações esperando envio. Tudo que está na pasta de gravações e não está sendo gravado agora é enviado; se a
 * internet cair, fica para a próxima rodada. Enviadas vão para {@code enviadas/} e são apagadas depois de 30 dias.
 */
public final class UploadQueue {

    private static final Logger log = LoggerFactory.getLogger(UploadQueue.class);
    private static final Pattern FILE = Pattern.compile("(\\d{1,19})\\.jsonl\\.gz");
    static final Duration KEEP_SENT = Duration.ofDays(30);

    /** Resultado de uma rodada de envios. */
    public record Round(int sent, int rejected, int pending, boolean unauthorized) {}

    private final AppPaths paths;
    private final Uploader uploader;
    private final Clock clock;

    public UploadQueue(AppPaths paths, Uploader uploader, Clock clock) {
        this.paths = paths;
        this.uploader = uploader;
        this.clock = clock;
    }

    /**
     * Envia o que estiver pendente.
     *
     * @param token token do app
     * @param recordingNow partida sendo gravada agora (não é enviada), ou null
     */
    public synchronized Round uploadPending(String token, Supplier<String> recordingNow) throws InterruptedException {
        int sent = 0;
        int rejected = 0;
        int pending = 0;
        for (Path file : pendingFiles()) {
            Matcher m = FILE.matcher(file.getFileName().toString());
            if (!m.matches() || m.group(1).equals(recordingNow.get())) {
                continue;
            }
            long matchId = Long.parseLong(m.group(1));
            UploadResult result;
            try {
                result = uploader.upload(token, matchId, file);
            } catch (IOException e) {
                log.info("Envio da partida {} fica para depois: {}", matchId, e.getMessage());
                result = UploadResult.RETRY;
            }
            switch (result) {
                case SENT -> {
                    moveTo(file, paths.sent());
                    sent++;
                    log.info("Partida {} enviada.", matchId);
                }
                case REJECTED -> {
                    moveTo(file, paths.rejected());
                    rejected++;
                    log.warn("O servidor recusou a gravação da partida {}.", matchId);
                }
                case UNAUTHORIZED -> {
                    return new Round(sent, rejected, pendingFiles().size(), true);
                }
                case RETRY -> pending++;
            }
        }
        cleanSent();
        return new Round(sent, rejected, pending, false);
    }

    /** Quantas gravações esperam envio. */
    public synchronized int pendingCount() {
        return pendingFiles().size();
    }

    private List<Path> pendingFiles() {
        if (!Files.isDirectory(paths.recordings())) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(paths.recordings())) {
            return files.filter(Files::isRegularFile)
                    .filter(f -> FILE.matcher(f.getFileName().toString()).matches())
                    .sorted().toList();
        } catch (IOException e) {
            log.warn("Não foi possível ler a pasta de gravações: {}", e.getMessage());
            return List.of();
        }
    }

    private static void moveTo(Path file, Path dir) {
        try {
            Files.createDirectories(dir);
            Files.move(file, dir.resolve(file.getFileName()), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.warn("Não foi possível mover {}: {}", file, e.getMessage());
        }
    }

    private void cleanSent() {
        if (!Files.isDirectory(paths.sent())) {
            return;
        }
        Instant cutoff = clock.instant().minus(KEEP_SENT);
        try (Stream<Path> files = Files.list(paths.sent())) {
            for (Path f : files.toList()) {
                if (Files.getLastModifiedTime(f).toInstant().isBefore(cutoff)) {
                    Files.deleteIfExists(f);
                }
            }
        } catch (IOException e) {
            log.warn("Não foi possível limpar as gravações enviadas: {}", e.getMessage());
        }
    }
}
