package com.dota2coach.analysis.metric;

import com.dota2coach.core.enums.Lane;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.model.MatchRecord;
import java.util.Optional;

/**
 * Sugestão da posição do próprio jogador numa partida, para pré-preencher o formulário de análise. É só uma
 * sugestão: o jogador confirma ou troca antes de analisar, e a análise usa sempre a posição que ele confirmou.
 *
 * <p>Usa a rota e o farm do próprio jogador: no meio é o 2; na rota segura, farm de core é o 1 e farm de suporte o
 * 5; na difícil, farm de core é o 3 e de suporte o 4; roaming é o 4. Sem replay analisado (rota desconhecida) ou na
 * selva não sugere nada. Separar 4 de 5 só pelo farm é impreciso, por isso a sugestão diz de onde veio.
 *
 * @param position posição sugerida
 * @param basis de onde a sugestão veio, ex.: "rota segura, farm de suporte"
 */
public record PositionSuggestion(Position position, String basis) {

    /** Last hits por minuto a partir dos quais o farm é de core. */
    static final double CORE_LAST_HITS_PER_MINUTE = 2.5;

    /** Ouro por minuto a partir do qual o farm é de core, para quem farmou mais em heróis do que em creeps. */
    static final int CORE_GOLD_PER_MINUTE = 450;

    /** Sugestão para a partida; vazio quando a rota é desconhecida ou não diz a posição. */
    public static Optional<PositionSuggestion> of(MatchRecord match) {
        Lane lane = match.lane();
        boolean core = coreFarm(match);
        String farm = core ? "farm de core" : "farm de suporte";
        return switch (lane) {
            case MID_LANE -> Optional.of(new PositionSuggestion(Position.MID, "meio"));
            case SAFE_LANE -> Optional.of(new PositionSuggestion(core ? Position.CARRY : Position.HARD_SUPPORT,
                    "rota segura, " + farm));
            case OFF_LANE -> Optional.of(new PositionSuggestion(core ? Position.OFFLANE : Position.SOFT_SUPPORT,
                    "rota difícil, " + farm));
            case ROAMING -> Optional.of(new PositionSuggestion(Position.SOFT_SUPPORT, "roaming"));
            case JUNGLE, UNKNOWN -> Optional.empty();
        };
    }

    private static boolean coreFarm(MatchRecord match) {
        double minutes = Math.max(1, match.durationMinutes());
        return match.lastHits() / minutes >= CORE_LAST_HITS_PER_MINUTE
                || match.goldPerMin() >= CORE_GOLD_PER_MINUTE;
    }
}
