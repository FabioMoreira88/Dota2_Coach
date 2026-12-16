package com.dota2coach.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.dota2coach.api.config.RecordingProperties;
import com.dota2coach.api.dto.response.RecordingStatusResponse;
import com.dota2coach.core.model.RecorderDevice;
import com.dota2coach.core.repository.RecorderDeviceRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GsiRecordingsServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-14T22:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final RecordingProperties WITH_TOKEN = new RecordingProperties("segredo-do-gsi", null, null);
    private static final RecordingProperties WITHOUT_TOKEN = new RecordingProperties(" ", null, null);

    private static final long ACCOUNT = 34839344L;

    @TempDir
    Path dir;

    private final RecorderDeviceRepository devices = mock(RecorderDeviceRepository.class);

    private static RecorderDevice device(Instant lastSeen, Instant dotaSeen, Long recording) {
        RecorderDevice d = new RecorderDevice(ACCOUNT, "PC da sala", "hash", NOW.minusSeconds(86400));
        if (lastSeen != null) {
            d.signal(lastSeen, false, recording);
        }
        if (dotaSeen != null) {
            d.signal(dotaSeen, true, recording);
        }
        return d;
    }

    private void recording(String name, Instant modified) throws IOException {
        Path file = Files.writeString(dir.resolve(name), "x");
        Files.setLastModifiedTime(file, FileTime.from(modified));
    }

    @Test
    void contaAsGravacoesEMostraAMaisRecente() throws IOException {
        recording("8100000001.jsonl.gz", NOW.minusSeconds(3600));
        recording("8100000002.jsonl.gz", NOW.minusSeconds(600));
        recording("anotacoes.txt", NOW);
        recording("8100000003.jsonl", NOW);

        RecordingStatusResponse status = new GsiRecordingsService(dir, WITH_TOKEN, devices, CLOCK, () -> true).status(ACCOUNT);

        assertThat(status.configured()).isTrue();
        assertThat(status.recorderOnline()).isTrue();
        assertThat(status.recordedMatches()).isEqualTo(2);
        assertThat(status.lastMatchId()).isEqualTo(8100000002L);
        assertThat(status.lastRecordedAt()).isEqualTo(NOW.minusSeconds(600));
        assertThat(status.recordingNow()).as("a última mensagem foi há 10 minutos").isFalse();
    }

    @Test
    void gravandoAgoraQuandoAUltimaMensagemFoiHaPouco() throws IOException {
        recording("8100000002.jsonl.gz", NOW.minusSeconds(20));

        assertThat(new GsiRecordingsService(dir, WITH_TOKEN, devices, CLOCK, () -> true).status(ACCOUNT).recordingNow()).isTrue();
    }

    @Test
    void semPastaNemGravadorNadaQuebra() {
        RecordingStatusResponse status = new GsiRecordingsService(dir.resolve("nao-existe"), WITHOUT_TOKEN, devices, CLOCK,
                () -> false).status(ACCOUNT);

        assertThat(status.configured()).isFalse();
        assertThat(status.recorderOnline()).isFalse();
        assertThat(status.recordedMatches()).isZero();
        assertThat(status.lastMatchId()).isNull();
        assertThat(status.recordingNow()).isFalse();
    }

    @Test
    void appConectadoComODotaMandandoDadosEGravando() throws IOException {
        when(devices.findByAccountIdAndRevokedAtIsNullOrderByCreatedAtDesc(ACCOUNT))
                .thenReturn(List.of(device(null, NOW.minusSeconds(10), 8100000009L)));

        RecordingStatusResponse status = new GsiRecordingsService(dir, WITHOUT_TOKEN, devices, CLOCK, () -> false)
                .status(ACCOUNT);

        assertThat(status.paired()).isTrue();
        assertThat(status.appOnline()).isTrue();
        assertThat(status.dotaConnected()).isTrue();
        assertThat(status.recordingNow()).isTrue();
    }

    @Test
    void appSemSinalHaMuitoTempoContaComoDesligado() {
        when(devices.findByAccountIdAndRevokedAtIsNullOrderByCreatedAtDesc(ACCOUNT))
                .thenReturn(List.of(device(NOW.minusSeconds(600), null, 8100000009L)));

        RecordingStatusResponse status = new GsiRecordingsService(dir, WITHOUT_TOKEN, devices, CLOCK, () -> false)
                .status(ACCOUNT);

        assertThat(status.paired()).isTrue();
        assertThat(status.appOnline()).isFalse();
        assertThat(status.dotaConnected()).isFalse();
        assertThat(status.recordingNow()).as("o último sinal é velho").isFalse();
        assertThat(status.dotaEverConnected()).isFalse();
    }

    @Test
    void appQueAvisouQueFechouApareceFechadoNaHora() {
        RecorderDevice device = device(null, NOW.minusSeconds(30), 8100000009L);
        device.close(NOW.minusSeconds(5));
        when(devices.findByAccountIdAndRevokedAtIsNullOrderByCreatedAtDesc(ACCOUNT)).thenReturn(List.of(device));

        RecordingStatusResponse status = new GsiRecordingsService(dir, WITHOUT_TOKEN, devices, CLOCK, () -> false)
                .status(ACCOUNT);

        assertThat(status.paired()).isTrue();
        assertThat(status.appOnline()).isFalse();
        assertThat(status.dotaConnected()).isFalse();
        assertThat(status.recordingNow()).isFalse();
        assertThat(status.dotaEverConnected()).as("a integração já funcionou").isTrue();
    }

    @Test
    void juntaAsGravacoesDoAppEDoGravadorLocal() throws IOException {
        recording("8100000001.jsonl.gz", NOW.minusSeconds(3600));
        Files.createDirectories(dir.resolve(String.valueOf(ACCOUNT)));
        recording(ACCOUNT + "/8100000001.jsonl.gz", NOW.minusSeconds(3000));
        recording(ACCOUNT + "/8100000005.jsonl.gz", NOW.minusSeconds(3000));
        Files.createDirectories(dir.resolve("1"));
        recording("1/8100000099.jsonl.gz", NOW);

        GsiRecordingsService service = new GsiRecordingsService(dir, WITH_TOKEN, devices, CLOCK, () -> true);

        assertThat(service.recordedMatchIds(ACCOUNT)).containsExactlyInAnyOrder(8100000001L, 8100000005L);
        assertThat(GsiRecordingsService.recordingFile(dir, ACCOUNT, 8100000001L))
                .isEqualTo(dir.resolve(ACCOUNT + "/8100000001.jsonl.gz"));
        assertThat(GsiRecordingsService.recordingFile(dir, ACCOUNT, 8100000002L))
                .isEqualTo(dir.resolve("8100000002.jsonl.gz"));
    }

    @Test
    void idsDasPartidasGravadas() throws IOException {
        recording("8100000001.jsonl.gz", NOW);
        recording("8100000002.jsonl.gz", NOW);

        assertThat(new GsiRecordingsService(dir, WITH_TOKEN, devices, CLOCK, () -> true).recordedMatchIds(ACCOUNT))
                .containsExactlyInAnyOrder(8100000001L, 8100000002L);
    }

    @Test
    void arquivoDeConfiguracaoLevaOTokenEOEnderecoDoGravador() {
        String cfg = new GsiRecordingsService(dir, WITH_TOKEN, devices, CLOCK, () -> true).configFile();

        assertThat(cfg).contains("\"uri\"           \"http://127.0.0.1:4000/gsi\"")
                .contains("\"token\"         \"segredo-do-gsi\"")
                .contains("\"wearables\"     \"0\"");
    }

    @Test
    void semTokenNaoGeraOArquivo() {
        GsiRecordingsService service = new GsiRecordingsService(dir, WITHOUT_TOKEN, devices, CLOCK, () -> true);

        assertThatThrownBy(service::configFile).isInstanceOf(RecordingNotConfiguredException.class);
    }
}
