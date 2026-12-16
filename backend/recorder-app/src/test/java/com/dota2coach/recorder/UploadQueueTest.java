package com.dota2coach.recorder;

import static org.assertj.core.api.Assertions.assertThat;

import com.dota2coach.recorder.Uploader.UploadResult;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UploadQueueTest {

    private static final Instant NOW = Instant.parse("2026-12-15T23:00:00Z");

    @TempDir
    Path dir;

    private AppPaths paths;
    private final Map<Long, UploadResult> answers = new HashMap<>();
    private final List<Long> calls = new ArrayList<>();

    @BeforeEach
    void setUp() throws IOException {
        paths = AppPaths.of(dir);
        Files.createDirectories(paths.recordings());
    }

    private UploadQueue queue() {
        Uploader uploader = (token, matchId, file) -> {
            calls.add(matchId);
            UploadResult answer = answers.getOrDefault(matchId, UploadResult.SENT);
            if (answer == UploadResult.RETRY) {
                throw new IOException("sem internet");
            }
            return answer;
        };
        return new UploadQueue(paths, uploader, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private void recording(long matchId) throws IOException {
        Files.writeString(paths.recordings().resolve(matchId + ".jsonl.gz"), "x");
    }

    @Test
    void enviaOQueTerminouEPulaAPartidaEmAndamento() throws Exception {
        recording(1);
        recording(2);
        recording(3);
        Files.writeString(paths.recordings().resolve("anotacao.txt"), "x");
        answers.put(2L, UploadResult.REJECTED);

        UploadQueue.Round round = queue().uploadPending("tok", () -> "3");

        assertThat(calls).containsExactly(1L, 2L);
        assertThat(round.sent()).isEqualTo(1);
        assertThat(round.rejected()).isEqualTo(1);
        assertThat(paths.sent().resolve("1.jsonl.gz")).exists();
        assertThat(paths.rejected().resolve("2.jsonl.gz")).exists();
        assertThat(paths.recordings().resolve("3.jsonl.gz")).as("ainda gravando").exists();
    }

    @Test
    void semInternetFicaParaDepois() throws Exception {
        recording(1);
        answers.put(1L, UploadResult.RETRY);

        UploadQueue.Round round = queue().uploadPending("tok", () -> null);

        assertThat(round.pending()).isEqualTo(1);
        assertThat(paths.recordings().resolve("1.jsonl.gz")).exists();
        answers.clear();
        assertThat(queue().uploadPending("tok", () -> null).sent()).isEqualTo(1);
        assertThat(queue().pendingCount()).isZero();
    }

    @Test
    void tokenRecusadoParaTudo() throws Exception {
        recording(1);
        recording(2);
        answers.put(1L, UploadResult.UNAUTHORIZED);

        UploadQueue.Round round = queue().uploadPending("tok", () -> null);

        assertThat(round.unauthorized()).isTrue();
        assertThat(calls).containsExactly(1L);
        assertThat(round.pending()).isEqualTo(2);
    }

    @Test
    void apagaEnviadasDepoisDe30Dias() throws Exception {
        Files.createDirectories(paths.sent());
        Path old = Files.writeString(paths.sent().resolve("9.jsonl.gz"), "x");
        Files.setLastModifiedTime(old, FileTime.from(NOW.minus(UploadQueue.KEEP_SENT).minusSeconds(60)));
        Path recent = Files.writeString(paths.sent().resolve("10.jsonl.gz"), "x");
        Files.setLastModifiedTime(recent, FileTime.from(NOW.minusSeconds(3600)));

        queue().uploadPending("tok", () -> null);

        assertThat(old).doesNotExist();
        assertThat(recent).exists();
    }
}
