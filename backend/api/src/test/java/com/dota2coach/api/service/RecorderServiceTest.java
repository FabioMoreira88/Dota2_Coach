package com.dota2coach.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.dota2coach.api.service.RecorderException.Reason;
import com.dota2coach.api.service.RecorderService.PairingResult;
import com.dota2coach.api.service.RecorderService.PairingStarted;
import com.dota2coach.api.service.RecorderService.PairingStatus;
import com.dota2coach.core.model.RecorderDevice;
import com.dota2coach.core.repository.RecorderDeviceRepository;
import com.dota2coach.core.repository.RecorderPairingRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicReference;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

/** Pareamento e envio do app de gravação, com o banco de teste (H2 com as migrações). */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
class RecorderServiceTest {

    private static final long ACCOUNT = 34839344L;
    private static final long MATCH = 8100000002L;
    private static final Instant START = Instant.parse("2026-12-15T22:00:00Z");

    @Autowired
    private RecorderPairingRepository pairings;

    @Autowired
    private RecorderDeviceRepository devices;

    @TempDir
    Path dir;

    private final AtomicReference<Instant> now = new AtomicReference<>(START);
    private final ObjectMapper objectMapper = JsonMapper.builder().build();
    private RecorderService service;

    @BeforeEach
    void setUp() {
        Clock clock = new Clock() {
            @Override
            public ZoneId getZone() {
                return ZoneId.of("UTC");
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return now.get();
            }
        };
        service = new RecorderService(pairings, devices, objectMapper, clock, dir);
    }

    private String pair() {
        PairingStarted started = service.startPairing("PC da sala");
        service.confirm(ACCOUNT, started.code().substring(0, 3).toLowerCase() + "-" + started.code().substring(3));
        return service.poll(started.pairingId()).token();
    }

    private static byte[] gzip(String... lines) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream gz = new GZIPOutputStream(bytes)) {
            gz.write(String.join("\n", lines).getBytes(StandardCharsets.UTF_8));
        }
        return bytes.toByteArray();
    }

    private static String line(long match, long account) {
        return "{\"map\":{\"matchid\":\"" + match + "\"},\"player\":{\"accountid\":\"" + account + "\"}}";
    }

    @Test
    void codigoConfirmadoNoSiteEntregaOTokenUmaVezSo() {
        PairingStarted started = service.startPairing("PC da sala");

        assertThat(started.code()).hasSize(6).matches("[A-Z2-9]{6}").doesNotContain("O", "I", "0", "1");
        assertThat(started.expiresAt()).isEqualTo(START.plus(RecorderService.PAIRING_TTL));
        assertThat(service.poll(started.pairingId()).status()).isEqualTo(PairingStatus.PENDING);

        service.confirm(ACCOUNT, " " + started.code().toLowerCase() + " ");
        PairingResult paired = service.poll(started.pairingId());

        assertThat(paired.status()).isEqualTo(PairingStatus.PAIRED);
        assertThat(paired.accountId()).isEqualTo(ACCOUNT);
        assertThat(paired.token()).hasSizeGreaterThan(40);
        assertThat(service.poll(started.pairingId()).status()).as("o token sai uma vez só")
                .isEqualTo(PairingStatus.EXPIRED);
        RecorderDevice device = service.authenticate(paired.token());
        assertThat(device.getAccountId()).isEqualTo(ACCOUNT);
        assertThat(device.getName()).isEqualTo("PC da sala");
        assertThat(device.getTokenHash()).as("o banco guarda só o hash").isNotEqualTo(paired.token());
    }

    @Test
    void codigoExpiradoOuErradoNaoPareia() {
        PairingStarted started = service.startPairing("PC");
        now.set(START.plus(RecorderService.PAIRING_TTL).plusSeconds(1));

        assertThatThrownBy(() -> service.confirm(ACCOUNT, started.code()))
                .isInstanceOfSatisfying(RecorderException.class,
                        e -> assertThat(e.reason()).isEqualTo(Reason.CODE_NOT_FOUND));
        assertThat(service.poll(started.pairingId()).status()).isEqualTo(PairingStatus.EXPIRED);
        assertThatThrownBy(() -> service.confirm(ACCOUNT, "ZZZZZZ")).isInstanceOf(RecorderException.class);
        assertThat(service.poll("nao-existe").status()).isEqualTo(PairingStatus.EXPIRED);
    }

    @Test
    void tokenErradoOuRevogadoNaoEntra() {
        String token = pair();
        long deviceId = service.devices(ACCOUNT).getFirst().getId();

        assertThatThrownBy(() -> service.authenticate("outro")).isInstanceOf(RecorderException.class);
        assertThatThrownBy(() -> service.authenticate(null)).isInstanceOf(RecorderException.class);
        assertThatThrownBy(() -> service.revoke(1L, deviceId)).as("outra conta não desconecta")
                .isInstanceOf(RecorderException.class);

        service.revoke(ACCOUNT, deviceId);

        assertThatThrownBy(() -> service.authenticate(token))
                .isInstanceOfSatisfying(RecorderException.class,
                        e -> assertThat(e.reason()).isEqualTo(Reason.UNAUTHORIZED));
        assertThat(service.devices(ACCOUNT)).isEmpty();
    }

    @Test
    void sinalMarcaDotaConectadoEPartidaGravando() {
        String token = pair();
        now.set(START.plus(Duration.ofMinutes(1)));

        service.signal(token, true, MATCH, false);

        RecorderDevice device = service.devices(ACCOUNT).getFirst();
        assertThat(device.getLastSeenAt()).isEqualTo(now.get());
        assertThat(device.getDotaSeenAt()).isEqualTo(now.get());
        assertThat(device.getRecordingMatchId()).isEqualTo(MATCH);
        assertThat(device.isOpen()).isTrue();
    }

    @Test
    void appFechadoAvisaEAbreDeNovoNoProximoSinal() {
        String token = pair();
        service.signal(token, true, MATCH, false);
        now.set(START.plus(Duration.ofMinutes(2)));

        service.signal(token, false, null, true);

        RecorderDevice device = service.devices(ACCOUNT).getFirst();
        assertThat(device.isOpen()).isFalse();
        assertThat(device.getRecordingMatchId()).isNull();
        now.set(START.plus(Duration.ofMinutes(3)));
        service.signal(token, false, null, false);
        assertThat(service.devices(ACCOUNT).getFirst().isOpen()).isTrue();
    }

    @Test
    void appDesconectaAPropriaConta() {
        String token = pair();

        service.revokeSelf(token);

        assertThat(service.devices(ACCOUNT)).isEmpty();
        assertThatThrownBy(() -> service.authenticate(token)).isInstanceOf(RecorderException.class);
    }

    @Test
    void guardaAGravacaoNaPastaDaConta() throws IOException {
        String token = pair();
        byte[] body = gzip("{\"map\":{\"matchid\":\"0\"}}", line(MATCH, ACCOUNT), line(MATCH, ACCOUNT));

        service.upload(token, MATCH, new ByteArrayInputStream(body));

        Path file = dir.resolve(ACCOUNT + "/" + MATCH + ".jsonl.gz");
        assertThat(file).exists();
        assertThat(Files.readAllBytes(file)).isEqualTo(body);
        try (var files = Files.list(dir.resolve(String.valueOf(ACCOUNT)))) {
            assertThat(files.count()).as("nenhum arquivo temporário sobra").isEqualTo(1);
        }
    }

    @Test
    void recusaGravacaoDeOutraPartidaOuContaOuQueNaoEGzip() throws IOException {
        String token = pair();

        assertThatThrownBy(() -> service.upload(token, MATCH,
                new ByteArrayInputStream(gzip(line(MATCH + 1, ACCOUNT)))))
                .isInstanceOfSatisfying(RecorderException.class,
                        e -> assertThat(e.reason()).isEqualTo(Reason.INVALID_RECORDING));
        assertThatThrownBy(() -> service.upload(token, MATCH,
                new ByteArrayInputStream(gzip(line(MATCH, 1L))))).isInstanceOf(RecorderException.class);
        assertThatThrownBy(() -> service.upload(token, MATCH,
                new ByteArrayInputStream("não é gzip".getBytes(StandardCharsets.UTF_8))))
                .isInstanceOf(RecorderException.class);
        assertThatThrownBy(() -> service.upload(token, MATCH, new ByteArrayInputStream(new byte[0])))
                .isInstanceOf(RecorderException.class);
        try (var files = Files.list(dir.resolve(String.valueOf(ACCOUNT)))) {
            assertThat(files.count()).as("nada fica na pasta").isZero();
        }
    }
}
