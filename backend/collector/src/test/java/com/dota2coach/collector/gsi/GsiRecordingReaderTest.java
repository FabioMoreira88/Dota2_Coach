package com.dota2coach.collector.gsi;

import static org.assertj.core.api.Assertions.assertThat;

import com.dota2coach.core.enums.Side;
import com.dota2coach.core.model.GsiTimeline;
import com.dota2coach.core.model.GsiTimeline.Sample;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.zip.GZIPOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GsiRecordingReaderTest {

    @TempDir
    Path dir;

    private final GsiRecordingReader reader = new GsiRecordingReader(new ObjectMapper());

    /** Trechos de uma gravação real (Ogre Magi, Dire, vitória), sem chat, nomes nem prédios. */
    private byte[] fixture() throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/gsi/partida-ogre.jsonl")) {
            return in.readAllBytes();
        }
    }

    private Path gzip(byte[] content) throws IOException {
        Path file = dir.resolve("9129262678.jsonl.gz");
        try (OutputStream out = new GZIPOutputStream(Files.newOutputStream(file))) {
            out.write(content);
        }
        return file;
    }

    @Test
    void montaALinhaDoTempoDaGravacaoReal() throws IOException {
        GsiTimeline t = reader.read(gzip(fixture())).orElseThrow();

        assertThat(t.matchId()).isEqualTo(9129262678L);
        assertThat(t.heroId()).isEqualTo(84);
        assertThat(t.side()).isEqualTo(Side.DIRE);
        assertThat(t.won()).isTrue();
        assertThat(t.samples()).extracting(Sample::clock).as("sem a escolha de heróis; o pós-jogo repete o 2249")
                .containsExactly(-65, 0, 1, 600, 601, 1200, 1768, 1769, 1770, 2249);
        Sample start = t.samples().get(1);
        assertThat(start.items()).containsExactly("tango", "gauntlets", "circlet", "gauntlets", "enchanted_mango");
        Sample death = t.samples().get(7);
        assertThat(death.alive()).isFalse();
        assertThat(death.deaths()).isEqualTo(1);
        assertThat(death.x()).isEqualTo(-747);
        assertThat(death.y()).isEqualTo(-4153);
        assertThat(death.gold()).isEqualTo(693);
        assertThat(death.buybackCost()).isEqualTo(1327);
        assertThat(death.items()).contains("blink", "heart");
    }

    @Test
    void gravacaoCortadaUsaOQueFoiGravado() throws IOException {
        byte[] whole = Files.readAllBytes(gzip(fixture()));
        Path cut = dir.resolve("cortada.jsonl.gz");
        Files.write(cut, Arrays.copyOf(whole, whole.length - 20));

        assertThat(reader.read(cut)).hasValueSatisfying(t -> assertThat(t.samples()).isNotEmpty());
    }

    @Test
    void semArquivoOuSemPartidaEmAndamentoNaoHaLinhaDoTempo() throws IOException {
        assertThat(reader.read(dir.resolve("nao-existe.jsonl.gz"))).isEmpty();
        assertThat(reader.read(gzip("{\"map\":{\"game_state\":\"DOTA_GAMERULES_STATE_HERO_SELECTION\"}}\n"
                .getBytes()))).isEmpty();
    }
}
