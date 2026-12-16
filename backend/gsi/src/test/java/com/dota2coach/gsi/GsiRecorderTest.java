package com.dota2coach.gsi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.dota2coach.gsi.GsiRecorder.Result;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GsiRecorderTest {

    private static final String TOKEN = "segredo-de-teste";
    private static final long ACCOUNT = 34839344L;

    @TempDir
    Path dir;

    private final ObjectMapper mapper = new ObjectMapper();
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-08T22:00:00Z"));

    private GsiRecorder recorder() {
        return new GsiRecorder(mapper, dir, TOKEN, ACCOUNT, clock, Duration.ofMinutes(10));
    }

    private static String message(String token, String matchId, long account, String state, int clockTime) {
        return """
                {"auth":{"token":"%s"},"provider":{"name":"Dota 2"},
                 "map":{"matchid":"%s","game_state":"%s","clock_time":%d},
                 "player":{"accountid":"%d","gold":600},
                 "previously":{"player":{"gold":500}},"added":{}}
                """.formatted(token, matchId, state, clockTime, account);
    }

    private List<JsonNode> read(Path file) throws IOException {
        List<JsonNode> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new GZIPInputStream(Files.newInputStream(file)), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(mapper.readTree(line));
            }
        }
        return lines;
    }

    @Test
    void gravaAsMensagensDaPartidaSemOTokenNemAsDiferencas() throws IOException {
        try (GsiRecorder recorder = recorder()) {
            assertThat(recorder.receive(message(TOKEN, "9126443550", ACCOUNT, "DOTA_GAMERULES_STATE_GAME_IN_PROGRESS",
                    10))).isEqualTo(Result.RECORDED);
            clock.advance(Duration.ofSeconds(1));
            assertThat(recorder.receive(message(TOKEN, "9126443550", ACCOUNT, "DOTA_GAMERULES_STATE_GAME_IN_PROGRESS",
                    11))).isEqualTo(Result.RECORDED);
        }

        List<JsonNode> lines = read(dir.resolve("9126443550.jsonl.gz"));
        assertThat(lines).hasSize(2);
        assertThat(lines.get(1).path("map").path("clock_time").asInt()).isEqualTo(11);
        assertThat(lines.get(0).has("auth")).isFalse();
        assertThat(lines.get(0).has("previously")).isFalse();
        assertThat(lines.get(0).has("added")).isFalse();
        assertThat(lines.get(1).path("received_at").asText()).isEqualTo("2026-12-08T22:00:01Z");
    }

    @Test
    void tokenErradoMenuOutraContaEPartidaAssistidaNaoSaoGravados() throws IOException {
        try (GsiRecorder recorder = recorder()) {
            assertThat(recorder.receive(message("outro", "1", ACCOUNT, "x", 0))).isEqualTo(Result.UNAUTHORIZED);
            assertThat(recorder.receive("{\"map\":{}}")).isEqualTo(Result.UNAUTHORIZED);
            assertThat(recorder.receive("não é json")).isEqualTo(Result.IGNORED);
            assertThat(recorder.receive(message(TOKEN, "0", ACCOUNT, "x", 0))).as("menu").isEqualTo(Result.IGNORED);
            assertThat(recorder.receive(message(TOKEN, "../../etc", ACCOUNT, "x", 0))).isEqualTo(Result.IGNORED);
            assertThat(recorder.receive(message(TOKEN, "123", 999L, "x", 0))).as("outra conta")
                    .isEqualTo(Result.IGNORED);
        }
        try (var files = Files.list(dir)) {
            assertThat(files).isEmpty();
        }
    }

    @Test
    void fechaNoFimDaPartidaEIgnoraORestoDoPosJogo() throws IOException {
        try (GsiRecorder recorder = recorder()) {
            recorder.receive(message(TOKEN, "123", ACCOUNT, "DOTA_GAMERULES_STATE_GAME_IN_PROGRESS", 100));
            recorder.receive(message(TOKEN, "123", ACCOUNT, GsiRecorder.POST_GAME, 101));
            // Depois de fechado, a gravação já pode ser lida inteira.
            assertThat(read(dir.resolve("123.jsonl.gz"))).hasSize(2);
            assertThat(recorder.receive(message(TOKEN, "123", ACCOUNT, GsiRecorder.POST_GAME, 102)))
                    .isEqualTo(Result.IGNORED);
        }
        assertThat(read(dir.resolve("123.jsonl.gz"))).extracting(n -> n.path("map").path("clock_time").asInt())
                .containsExactly(100, 101);
    }

    @Test
    void reabrirAMesmaPartidaAcrescentaNoMesmoArquivo() throws IOException {
        try (GsiRecorder recorder = recorder()) {
            recorder.receive(message(TOKEN, "123", ACCOUNT, "DOTA_GAMERULES_STATE_GAME_IN_PROGRESS", 100));
        }
        try (GsiRecorder recorder = recorder()) {
            recorder.receive(message(TOKEN, "123", ACCOUNT, "DOTA_GAMERULES_STATE_GAME_IN_PROGRESS", 101));
        }
        assertThat(read(dir.resolve("123.jsonl.gz"))).extracting(n -> n.path("map").path("clock_time").asInt())
                .containsExactly(100, 101);
    }

    @Test
    void naoGravaOChat() throws IOException {
        String body = """
                {"auth":{"token":"%s"},"map":{"matchid":"5","game_state":"x","clock_time":1},
                 "player":{"accountid":"%d"},
                 "events":[{"event_type":"chat_message","message":"oi"},{"event_type":"roshan_killed"}]}
                """.formatted(TOKEN, ACCOUNT);
        try (GsiRecorder recorder = recorder()) {
            recorder.receive(body);
        }
        assertThat(read(dir.resolve("5.jsonl.gz")).get(0).path("events")).hasSize(1);
        assertThat(read(dir.resolve("5.jsonl.gz")).get(0).path("events").get(0).path("event_type").asText())
                .isEqualTo("roshan_killed");
    }

    @Test
    void outraPartidaOuInatividadeFechamAAnterior() throws IOException {
        try (GsiRecorder recorder = recorder()) {
            recorder.receive(message(TOKEN, "1", ACCOUNT, "DOTA_GAMERULES_STATE_GAME_IN_PROGRESS", 1));
            recorder.receive(message(TOKEN, "2", ACCOUNT, "DOTA_GAMERULES_STATE_GAME_IN_PROGRESS", 1));
            assertThat(read(dir.resolve("1.jsonl.gz"))).hasSize(1);
            clock.advance(Duration.ofMinutes(11));
            recorder.receive(message(TOKEN, "0", ACCOUNT, "x", 0));
            assertThat(read(dir.resolve("2.jsonl.gz"))).as("fechada por inatividade").hasSize(1);
        }
    }

    @Test
    void avisaQuandoAPartidaFechaEMostraOQueEstaGravando() throws IOException {
        List<String> closed = new ArrayList<>();
        try (GsiRecorder recorder = recorder()) {
            recorder.onClosed((matchId, file) -> closed.add(matchId + ":" + file.getFileName()));
            assertThat(recorder.lastMessageAt()).isNull();
            recorder.receive(message(TOKEN, "0", ACCOUNT, "x", 0));
            assertThat(recorder.lastMessageAt()).as("o menu também mostra o Dota conectado").isEqualTo(clock.instant());
            assertThat(recorder.recordingMatchId()).isNull();

            recorder.receive(message(TOKEN, "7", ACCOUNT, "DOTA_GAMERULES_STATE_GAME_IN_PROGRESS", 1));
            assertThat(recorder.recordingMatchId()).isEqualTo("7");
            recorder.receive(message(TOKEN, "7", ACCOUNT, GsiRecorder.POST_GAME, 2));
            assertThat(recorder.recordingMatchId()).isNull();

            recorder.receive(message(TOKEN, "8", ACCOUNT, "DOTA_GAMERULES_STATE_GAME_IN_PROGRESS", 1));
            clock.advance(Duration.ofMinutes(11));
            recorder.closeIfIdle();

            recorder.receive(message(TOKEN, "9", ACCOUNT, "DOTA_GAMERULES_STATE_GAME_IN_PROGRESS", 1));
        }
        assertThat(closed).as("fechar o app no meio da partida 9 não conta como fim")
                .containsExactly("7:7.jsonl.gz", "8:8.jsonl.gz");
    }

    @Test
    void semTokenConfiguradoNaoSobe() {
        assertThatThrownBy(() -> new GsiRecorder(mapper, dir, " ", ACCOUNT, clock, Duration.ofMinutes(1)))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("GSI_TOKEN");
    }

    private static final class MutableClock extends Clock {

        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
