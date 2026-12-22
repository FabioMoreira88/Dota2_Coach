package com.dota2coach.api.service;

import com.dota2coach.api.config.JobProperties;
import com.dota2coach.api.config.RecordingProperties;
import com.dota2coach.api.dto.response.RecordingStatusResponse;
import com.dota2coach.core.model.RecorderDevice;
import com.dota2coach.core.repository.RecorderDeviceRepository;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gravações do GSI e situação da gravação da conta, para a página "Gravação da partida". Só lê: quem grava é o
 * app de gravação (que envia para {@link RecorderService}) ou, no modo desenvolvedor, o
 * {@link com.dota2coach.gsi.GsiRecorder} local.
 */
@Service
public class GsiRecordingsService {

    /** Sem mensagem nova há mais que isso, a partida não está mais sendo gravada. */
    static final Duration RECORDING_WINDOW = Duration.ofSeconds(90);
    private static final Duration PROBE_TIMEOUT = Duration.ofMillis(300);
    private static final Pattern FILE = Pattern.compile("(\\d{1,19})\\.jsonl\\.gz");

    private final Path directory;
    private final RecordingProperties properties;
    private final RecorderDeviceRepository devices;
    private final Clock clock;
    private final BooleanSupplier recorderProbe;

    @Autowired
    public GsiRecordingsService(JobProperties jobs, RecordingProperties properties, RecorderDeviceRepository devices,
            Clock clock) {
        this(Path.of(jobs.gsiDir()), properties, devices, clock, () -> listening(properties));
    }

    GsiRecordingsService(Path directory, RecordingProperties properties, RecorderDeviceRepository devices,
            Clock clock, BooleanSupplier recorderProbe) {
        this.directory = directory;
        this.properties = properties;
        this.devices = devices;
        this.clock = clock;
        this.recorderProbe = recorderProbe;
    }

    /**
     * Arquivo da gravação de uma partida: primeiro o que o app de gravação enviou para a conta, depois o do
     * gravador local (modo desenvolvedor), que fica direto na pasta.
     */
    public static Path recordingFile(Path directory, long accountId, long matchId) {
        Path fromApp = directory.resolve(String.valueOf(accountId)).resolve(matchId + ".jsonl.gz");
        return Files.isRegularFile(fromApp) ? fromApp : directory.resolve(matchId + ".jsonl.gz");
    }

    @Transactional(readOnly = true)
    public RecordingStatusResponse status(long accountId) {
        Instant now = Instant.now(clock);
        List<Recording> recordings = recordings(accountId);
        Optional<Recording> last = recordings.stream().max(Comparator.comparing(Recording::modifiedAt));
        boolean localRecording = last.map(r -> recent(r.modifiedAt(), now)).orElse(false);
        List<RecorderDevice> paired = devices.findByAccountIdAndRevokedAtIsNullOrderByCreatedAtDesc(accountId);
        List<RecorderDevice> open = paired.stream().filter(d -> d.isOpen() && recent(d.getLastSeenAt(), now)).toList();
        boolean appOnline = !open.isEmpty();
        boolean dotaConnected = open.stream().anyMatch(d -> recent(d.getDotaSeenAt(), now));
        boolean appRecording = open.stream().anyMatch(d -> d.getRecordingMatchId() != null);
        boolean dotaEverConnected = paired.stream().anyMatch(d -> d.getDotaSeenAt() != null);
        return new RecordingStatusResponse(properties.configured(), recorderProbe.getAsBoolean(),
                localRecording || appRecording, recordings.size(), last.map(Recording::matchId).orElse(null),
                last.map(Recording::modifiedAt).orElse(null), !paired.isEmpty(), appOnline, dotaConnected,
                dotaEverConnected);
    }

    /** Partidas da conta que têm gravação (do app ou do gravador local). */
    public Set<Long> recordedMatchIds(long accountId) {
        return recordings(accountId).stream().map(Recording::matchId).collect(Collectors.toSet());
    }

    private static boolean recent(Instant at, Instant now) {
        return at != null && at.plus(RECORDING_WINDOW).isAfter(now);
    }

    /** Arquivo de configuração do GSI pronto para a pasta do Dota, com o token do .env. */
    public String configFile() {
        if (!properties.configured()) {
            throw new RecordingNotConfiguredException();
        }
        return """
                "Raio-X Coach"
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

    /** Gravações enviadas pelo app para a conta e as do gravador local, sem repetir partida. */
    private List<Recording> recordings(long accountId) {
        Map<Long, Recording> byMatch = new HashMap<>();
        for (Recording r : list(directory)) {
            byMatch.put(r.matchId(), r);
        }
        for (Recording r : list(directory.resolve(String.valueOf(accountId)))) {
            byMatch.put(r.matchId(), r);
        }
        return List.copyOf(byMatch.values());
    }

    private static List<Recording> list(Path dir) {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(dir)) {
            return files.map(GsiRecordingsService::recording).flatMap(Optional::stream).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível ler a pasta das gravações " + dir, e);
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
