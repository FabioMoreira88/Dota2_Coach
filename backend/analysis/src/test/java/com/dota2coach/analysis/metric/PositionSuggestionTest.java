package com.dota2coach.analysis.metric;

import static org.assertj.core.api.Assertions.assertThat;

import com.dota2coach.core.enums.GameMode;
import com.dota2coach.core.enums.Lane;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.enums.Side;
import com.dota2coach.core.model.MatchRecord;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PositionSuggestionTest {

    /** Partida de 40 minutos. */
    private static MatchRecord match(Lane lane, int lastHits, int gpm) {
        return new MatchRecord(1, Instant.EPOCH, Duration.ofMinutes(40), 84, Side.RADIANT, true, GameMode.ALL_PICK,
                true, 1, false, 5, 5, 5, gpm, 500, lastHits, 0, 10000, 0, 0, lane, List.of(), 0, true);
    }

    private static Optional<Position> position(MatchRecord m) {
        return PositionSuggestion.of(m).map(PositionSuggestion::position);
    }

    @Test
    void rotaEFarmDizemAPosicao() {
        assertThat(position(match(Lane.MID_LANE, 50, 300))).contains(Position.MID);
        assertThat(position(match(Lane.SAFE_LANE, 300, 600))).contains(Position.CARRY);
        assertThat(position(match(Lane.SAFE_LANE, 40, 280))).contains(Position.HARD_SUPPORT);
        assertThat(position(match(Lane.OFF_LANE, 200, 480))).contains(Position.OFFLANE);
        assertThat(position(match(Lane.OFF_LANE, 60, 320))).contains(Position.SOFT_SUPPORT);
        assertThat(position(match(Lane.ROAMING, 20, 250))).contains(Position.SOFT_SUPPORT);
    }

    @Test
    void ouroAltoContaComoFarmDeCore() {
        assertThat(position(match(Lane.OFF_LANE, 60, 500))).contains(Position.OFFLANE);
    }

    @Test
    void semRotaConhecidaNaoSugere() {
        assertThat(PositionSuggestion.of(match(Lane.UNKNOWN, 300, 600))).isEmpty();
        assertThat(PositionSuggestion.of(match(Lane.JUNGLE, 300, 600))).isEmpty();
    }

    @Test
    void dizDeOndeVeio() {
        assertThat(PositionSuggestion.of(match(Lane.SAFE_LANE, 40, 280)).orElseThrow().basis())
                .isEqualTo("rota segura, farm de suporte");
    }
}
