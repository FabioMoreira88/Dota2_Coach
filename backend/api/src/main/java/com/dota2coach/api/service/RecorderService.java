package com.dota2coach.api.service;

import com.dota2coach.api.config.JobProperties;
import com.dota2coach.api.service.RecorderException.Reason;
import com.dota2coach.core.model.RecorderDevice;
import com.dota2coach.core.model.RecorderPairing;
import com.dota2coach.core.repository.RecorderDeviceRepository;
import com.dota2coach.core.repository.RecorderPairingRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * App de gravação no computador do jogador: pareamento por código, sinal de vida e recebimento das gravações. As
 * gravações ficam em {@code <pasta das gravações>/<conta>/<partida>.jsonl.gz}.
 */
@Service
public class RecorderService {

    private static final Logger log = LoggerFactory.getLogger(RecorderService.class);

    /** Quanto tempo o código vale depois que o app pede. */
    static final Duration PAIRING_TTL = Duration.ofMinutes(10);
    /** Gravação comprimida de uma partida longa fica em poucos MB; acima disso é recusada. */
    static final long MAX_RECORDING_BYTES = 30L * 1024 * 1024;
    /** Sem letras e números que se confundem (O e 0, I e 1). */
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 6;
    private static final int MAX_NAME = 100;

    private final RecorderPairingRepository pairings;
    private final RecorderDeviceRepository devices;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final Path directory;
    private final SecureRandom random = new SecureRandom();

    @Autowired
    public RecorderService(RecorderPairingRepository pairings, RecorderDeviceRepository devices,
            ObjectMapper objectMapper, Clock clock, JobProperties jobs) {
        this(pairings, devices, objectMapper, clock, Path.of(jobs.gsiDir()));
    }

    RecorderService(RecorderPairingRepository pairings, RecorderDeviceRepository devices, ObjectMapper objectMapper,
            Clock clock, Path directory) {
        this.pairings = pairings;
        this.devices = devices;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.directory = directory;
    }

    /** Pedido de pareamento que o app mostra ao jogador. */
    public record PairingStarted(String pairingId, String code, Instant expiresAt) {}

    /** Resposta do app ao perguntar pelo pareamento. */
    public record PairingResult(PairingStatus status, String token, Long accountId) {}

    public enum PairingStatus { PENDING, PAIRED, EXPIRED }

    /** O app pede um código para o jogador digitar no site. */
    @Transactional
    public PairingStarted startPairing(String deviceName) {
        Instant now = clock.instant();
        pairings.deleteByExpiresAtBefore(now.minus(Duration.ofDays(1)));
        String code;
        do {
            code = randomCode();
        } while (pairings.existsByCodeAndExpiresAtAfter(code, now));
        RecorderPairing pairing = pairings.save(new RecorderPairing(UUID.randomUUID().toString(), code,
                cleanName(deviceName), now, now.plus(PAIRING_TTL)));
        return new PairingStarted(pairing.getId(), pairing.getCode(), pairing.getExpiresAt());
    }

    /** O jogador logado digitou o código no site. */
    @Transactional
    public void confirm(long accountId, String typedCode) {
        String code = normalizeCode(typedCode);
        RecorderPairing pairing = pairings.findByCodeAndAccountIdIsNullAndExpiresAtAfter(code, clock.instant())
                .stream().findFirst()
                .orElseThrow(() -> new RecorderException(Reason.CODE_NOT_FOUND,
                        "Código não encontrado ou expirado. Confira no app e tente de novo."));
        pairing.confirm(accountId);
        log.info("Gravador: código confirmado pela conta {}.", accountId);
    }

    /** O app pergunta se o código já foi confirmado; o token sai uma vez só. */
    @Transactional
    public PairingResult poll(String pairingId) {
        Instant now = clock.instant();
        RecorderPairing pairing = pairings.findById(pairingId).orElse(null);
        if (pairing == null || pairing.isClaimed()) {
            return new PairingResult(PairingStatus.EXPIRED, null, null);
        }
        if (pairing.getAccountId() == null) {
            return pairing.isExpired(now) ? new PairingResult(PairingStatus.EXPIRED, null, null)
                    : new PairingResult(PairingStatus.PENDING, null, null);
        }
        String token = randomToken();
        devices.save(new RecorderDevice(pairing.getAccountId(), pairing.getDeviceName(), hash(token), now));
        pairing.claim();
        log.info("Gravador: aparelho \"{}\" conectado à conta {}.", pairing.getDeviceName(), pairing.getAccountId());
        return new PairingResult(PairingStatus.PAIRED, token, pairing.getAccountId());
    }

    /** Aparelho dono do token, ou erro 401. */
    @Transactional
    public RecorderDevice authenticate(String token) {
        if (token == null || token.isBlank()) {
            throw unauthorized();
        }
        RecorderDevice device = devices.findByTokenHashAndRevokedAtIsNull(hash(token.strip())).orElseThrow(
                RecorderService::unauthorized);
        device.touch(clock.instant());
        return device;
    }

    /** Sinal de vida do app, a cada 30 segundos; {@code closing} é o último sinal, quando o app é fechado. */
    @Transactional
    public void signal(String token, boolean dotaConnected, Long recordingMatchId, boolean closing) {
        RecorderDevice device = authenticate(token);
        if (closing) {
            device.close(clock.instant());
            log.info("Gravador: aparelho \"{}\" da conta {} foi fechado.", device.getName(), device.getAccountId());
        } else {
            device.signal(clock.instant(), dotaConnected, recordingMatchId);
        }
    }

    /** O próprio app desconecta a conta (o jogador escolheu desconectar no app). */
    @Transactional
    public void revokeSelf(String token) {
        RecorderDevice device = authenticate(token);
        device.revoke(clock.instant());
        log.info("Gravador: aparelho \"{}\" desconectado pelo app (conta {}).", device.getName(),
                device.getAccountId());
    }

    /** Recebe a gravação de uma partida, confere que é desta partida e desta conta e guarda. */
    @Transactional
    public void upload(String token, long matchId, InputStream body) {
        RecorderDevice device = authenticate(token);
        long accountId = device.getAccountId();
        Path accountDir = directory.resolve(String.valueOf(accountId));
        Path temp = null;
        try {
            Files.createDirectories(accountDir);
            temp = Files.createTempFile(accountDir, matchId + "-", ".part");
            copyLimited(body, temp);
            validate(temp, matchId, accountId);
            Files.move(temp, accountDir.resolve(matchId + ".jsonl.gz"), StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
            temp = null;
            log.info("Gravador: gravação da partida {} recebida da conta {}.", matchId, accountId);
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível guardar a gravação da partida " + matchId, e);
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException e) {
                    log.warn("Gravador: não foi possível apagar {}: {}", temp, e.getMessage());
                }
            }
        }
    }

    /** Aparelhos conectados à conta. */
    @Transactional(readOnly = true)
    public List<RecorderDevice> devices(long accountId) {
        return devices.findByAccountIdAndRevokedAtIsNullOrderByCreatedAtDesc(accountId);
    }

    /** Desconecta um aparelho: o token dele para de valer. */
    @Transactional
    public void revoke(long accountId, long deviceId) {
        RecorderDevice device = devices.findByIdAndAccountId(deviceId, accountId)
                .filter(d -> !d.isRevoked())
                .orElseThrow(() -> new RecorderException(Reason.DEVICE_NOT_FOUND, "Aparelho não encontrado."));
        device.revoke(clock.instant());
    }

    static String normalizeCode(String typed) {
        return typed == null ? "" : typed.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
    }

    static String hash(String token) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static RecorderException unauthorized() {
        return new RecorderException(Reason.UNAUTHORIZED, "App de gravação não conectado. Conecte de novo pelo app.");
    }

    private static String cleanName(String name) {
        String clean = name == null ? "" : name.replaceAll("\\p{Cntrl}", "").strip();
        if (clean.isEmpty()) {
            return "Computador";
        }
        return clean.length() > MAX_NAME ? clean.substring(0, MAX_NAME) : clean;
    }

    private String randomCode() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(CODE_ALPHABET.charAt(random.nextInt(CODE_ALPHABET.length())));
        }
        return code.toString();
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static void copyLimited(InputStream body, Path target) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        long total = 0;
        try (OutputStream out = Files.newOutputStream(target)) {
            int read;
            while ((read = body.read(buffer)) != -1) {
                total += read;
                if (total > MAX_RECORDING_BYTES) {
                    throw invalid("A gravação passa do limite de 30 MB.");
                }
                out.write(buffer, 0, read);
            }
        }
        if (total == 0) {
            throw invalid("A gravação veio vazia.");
        }
    }

    /** Pelo menos uma mensagem tem de ser desta partida e desta conta. */
    private void validate(Path file, long matchId, long accountId) throws IOException {
        String match = String.valueOf(matchId);
        String account = String.valueOf(accountId);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new GZIPInputStream(Files.newInputStream(file)), StandardCharsets.UTF_8))) {
            String line;
            while ((line = readLine(reader)) != null) {
                Optional<JsonNode> node = parse(line);
                if (node.isPresent() && match.equals(node.get().path("map").path("matchid").asText(""))
                        && account.equals(node.get().path("player").path("accountid").asText(""))) {
                    return;
                }
            }
        } catch (ZipException e) {
            throw invalid("A gravação não está no formato esperado (gzip).");
        }
        throw invalid("A gravação não é da partida " + matchId + " desta conta.");
    }

    private Optional<JsonNode> parse(String line) {
        try {
            return Optional.ofNullable(objectMapper.readTree(line));
        } catch (JsonProcessingException e) {
            return Optional.empty();
        }
    }

    /** Uma gravação cortada termina sem o rodapé do gzip: o que já foi lido vale. */
    private static String readLine(BufferedReader reader) throws IOException {
        try {
            return reader.readLine();
        } catch (EOFException e) {
            return null;
        }
    }

    private static RecorderException invalid(String message) {
        return new RecorderException(Reason.INVALID_RECORDING, message);
    }
}
