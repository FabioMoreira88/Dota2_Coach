package com.dota2coach.core.model.game;

import java.util.List;

/**
 * Página de um herói da aba Jogo.
 *
 * @param hype descrição curta oficial do herói
 * @param tagline frase de uma linha sobre o estilo do herói
 * @param roleLevels nível (0 a 3) em cada papel, na ordem de {@link #ROLES}
 */
public record HeroDetail(HeroCard hero, String hype, String tagline, List<Integer> roleLevels, HeroBaseStats stats,
        List<HeroAbility> abilities, List<HeroTalent> talents) {

    /** Papéis na ordem de {@code roleLevels}, como a Valve manda. */
    public static final List<String> ROLES = List.of(
            "Carry", "Support", "Nuker", "Disabler", "Jungler", "Durable", "Escape", "Pusher", "Initiator");
}
