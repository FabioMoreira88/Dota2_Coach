package com.dota2coach.core.model;

import com.dota2coach.core.enums.Side;
import java.util.List;

/**
 * O que o gravador do GSI registrou de uma partida do jogador, um ponto por segundo do relógio do jogo.
 *
 * @param heroId herói do jogador
 * @param side time do jogador
 * @param won se o time do jogador venceu, ou nulo se a gravação acabou antes do fim
 * @param samples estado do jogador do início da partida (relógio 0 ou antes, no pré-jogo) ao fim, em ordem
 */
public record GsiTimeline(long matchId, int heroId, Side side, Boolean won, List<Sample> samples) {

    public GsiTimeline {
        samples = List.copyOf(samples);
    }

    /**
     * Estado do jogador num segundo do relógio do jogo.
     *
     * @param clock relógio do jogo em segundos (negativo antes da buzina)
     * @param x posição no mapa, de -8000 a 8000 (Radiant embaixo à esquerda)
     * @param items itens do inventário (6 espaços principais e 3 da mochila), sem o prefixo "item_"
     * @param stash itens no estoque da base
     * @param neutral item neutro equipado, ou nulo
     */
    public record Sample(
            int clock,
            int gold,
            int goldReliable,
            int lastHits,
            int denies,
            int kills,
            int deaths,
            int assists,
            int level,
            boolean alive,
            int health,
            int maxHealth,
            int mana,
            int maxMana,
            int x,
            int y,
            int buybackCost,
            int buybackCooldown,
            int respawnSeconds,
            boolean smoked,
            List<String> items,
            List<String> stash,
            String neutral) {

        public Sample {
            items = List.copyOf(items);
            stash = List.copyOf(stash);
        }
    }
}
