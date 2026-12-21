package com.dota2coach.collector.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DatafeedTextTest {

    @Test
    void valoresPorNivel() {
        assertThat(DatafeedText.levels(List.of(9.0, 8.0, 7.0))).isEqualTo("9 / 8 / 7");
        assertThat(DatafeedText.levels(List.of(60.0, 60.0))).isEqualTo("60");
        assertThat(DatafeedText.levels(List.of())).isEmpty();
        assertThat(DatafeedText.number(0.30000001)).isEqualTo("0.3");
        assertThat(DatafeedText.number(1200)).isEqualTo("1200");
    }

    @Test
    void trocaAsVariaveisETiraAMarcacao() {
        String raw = "Dá <b>%bonus%%%</b> e {s:extra} de dano.<br>Dura %duration%s. %desconhecido%";

        assertThat(DatafeedText.clean(raw, Map.of("bonus", "20", "extra", "5", "duration", "3 / 4")))
                .isEqualTo("Dá 20% e 5 de dano.\nDura 3 / 4s. %desconhecido%");
        assertThat(DatafeedText.clean(null, Map.of())).isEmpty();
    }

    @Test
    void separaOsTrechosPelosTitulos() {
        List<DatafeedText.Section> sections = DatafeedText.sections(
                "Introdução<h1>Ativa: Pulo</h1>Pula %d%.<h1>Passiva: Pele</h1>Resiste.", Map.of("d", "300"));

        assertThat(sections).containsExactly(
                new DatafeedText.Section(null, "Introdução"),
                new DatafeedText.Section("Ativa: Pulo", "Pula 300."),
                new DatafeedText.Section("Passiva: Pele", "Resiste."));
    }
}
