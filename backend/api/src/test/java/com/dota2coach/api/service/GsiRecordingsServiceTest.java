package com.dota2coach.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.dota2coach.api.config.RecordingProperties;
import com.dota2coach.api.dto.response.RecordingStatusResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GsiRecordingsServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-14T22:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final RecordingProperties WITH_TOKEN = new RecordingProperties("segredo-do-gsi", null, null);
    private static final RecordingProperties WITHOUT_TOKEN = new RecordingProperties(" ", null, null);

    @TempDir
    Path dir;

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

        RecordingStatusResponse status = new GsiRecordingsService(dir, WITH_TOKEN, CLOCK, () -> true).status();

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

        assertThat(new GsiRecordingsService(dir, WITH_TOKEN, CLOCK, () -> true).status().recordingNow()).isTrue();
    }

    @Test
    void semPastaNemGravadorNadaQuebra() {
        RecordingStatusResponse status = new GsiRecordingsService(dir.resolve("nao-existe"), WITHOUT_TOKEN, CLOCK,
                () -> false).status();

        assertThat(status.configured()).isFalse();
        assertThat(status.recorderOnline()).isFalse();
        assertThat(status.recordedMatches()).isZero();
        assertThat(status.lastMatchId()).isNull();
        assertThat(status.recordingNow()).isFalse();
    }

    @Test
    void idsDasPartidasGravadas() throws IOException {
        recording("8100000001.jsonl.gz", NOW);
        recording("8100000002.jsonl.gz", NOW);

        assertThat(new GsiRecordingsService(dir, WITH_TOKEN, CLOCK, () -> true).recordedMatchIds())
                .containsExactlyInAnyOrder(8100000001L, 8100000002L);
    }

    @Test
    void arquivoDeConfiguracaoLevaOTokenEOEnderecoDoGravador() {
        String cfg = new GsiRecordingsService(dir, WITH_TOKEN, CLOCK, () -> true).configFile();

        assertThat(cfg).contains("\"uri\"           \"http://127.0.0.1:4000/gsi\"")
                .contains("\"token\"         \"segredo-do-gsi\"")
                .contains("\"wearables\"     \"0\"");
    }

    @Test
    void semTokenNaoGeraOArquivo() {
        GsiRecordingsService service = new GsiRecordingsService(dir, WITHOUT_TOKEN, CLOCK, () -> true);

        assertThatThrownBy(service::configFile).isInstanceOf(RecordingNotConfiguredException.class);
    }
}
