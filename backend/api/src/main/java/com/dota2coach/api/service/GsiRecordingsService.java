package com.dota2coach.api.service;

import com.dota2coach.api.config.JobProperties;
import com.dota2coach.api.config.RecordingProperties;
import com.dota2coach.api.dto.response.RecordingStatusResponse;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Gravações do GSI na pasta das gravações e situação do gravador, para a página "Gravação da partida". Só lê a
 * pasta: quem grava é o {@link com.dota2coach.collector.gsi.GsiRecorder}.
 */
@Service
public class GsiRecordingsService {

    /** Sem mensagem nova há mais que isso, a partida não está mais sendo gravada. */
    static final Duration RECORDING_WINDOW = Duration.ofSeconds(90);
    private static final Duration PROBE_TIMEOUT = Duration.ofMillis(300);
    private static final Pattern FILE = Pattern.compile("(\\d{1,19})\\.jsonl\\.gz");

    private final Path directory;
    private final RecordingProperties properties;
    private final Clock clock;
    private final BooleanSupplier recorderProbe;

    @Autowired
    public GsiRecordingsService(JobProperties jobs, RecordingProperties properties, Clock clock) {
        this(Path.of(jobs.gsiDir()), properties, clock, () -> listening(properties));
    }

    GsiRecordingsService(Path directory, RecordingProperties properties, Clock clock, BooleanSupplier recorderProbe) {
        this.directory = directory;
        this.properties = properties;
        this.clock = clock;
        this.recorderProbe = recorderProbe;
    }

    public RecordingStatusResponse status() {
        List<Recording> recordings = recordings();
        Optional<Recording> last = recordings.stream().max(Comparator.comparing(Recording::modifiedAt));
        boolean recordingNow = last.map(r -> r.modifiedAt().plus(RECORDING_WINDOW).isAfter(Instant.now(clock)))
                .orElse(false);
        return new RecordingStatusResponse(properties.configured(), recorderProbe.getAsBoolean(), recordingNow,
                recordings.size(), last.map(Recording::matchId).orElse(null),
                last.map(Recording::modifiedAt).orElse(null));
    }

    /** Partidas que têm gravação na pasta. */
    public Set<Long> recordedMatchIds() {
        return recordings().stream().map(Recording::matchId).collect(Collectors.toSet());
    }

    /** Arquivo de configuração do GSI pronto para a pasta do Dota, com o token do .env. */
    public String configFile() {
        if (!properties.configured()) {
            throw new RecordingNotConfiguredException();
        }
        return """
                "Dota 2 Coach"
                {
                    "uri"           "http://%s:%d/gsi"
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
                """.formatted(properties.recorderHost(), properties.recorderPort(), properties.token().strip());
    }

    private List<Recording> recordings() {
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(directory)) {
            return files.map(GsiRecordingsService::recording).flatMap(Optional::stream).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível ler a pasta das gravações " + directory, e);
        }
    }

    private static Optional<Recording> recording(Path file) {
        Matcher m = FILE.matcher(file.getFileName().toString());
        if (!m.matches() || !Files.isRegularFile(file)) {
            return Optional.empty();
        }
        try {
            return Optional.of(new Recording(Long.parseLong(m.group(1)),
                    Files.getLastModifiedTime(file).toInstant()));
        } catch (IOException | NumberFormatException e) {
            return Optional.empty();
        }
    }

    private static boolean listening(RecordingProperties properties) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(properties.recorderHost(), properties.recorderPort()),
                    (int) PROBE_TIMEOUT.toMillis());
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private record Recording(long matchId, Instant modifiedAt) {}
}
