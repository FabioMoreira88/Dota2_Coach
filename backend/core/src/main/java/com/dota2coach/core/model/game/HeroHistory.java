package com.dota2coach.core.model.game;

import java.util.List;

/**
 * O que mudou no herói em cada patch, do mais antigo para o mais novo. Só conta as notas; o texto fica no site oficial.
 *
 * @param patches só os patches em que o herói mudou
 */
public record HeroHistory(int heroId, String heroKey, List<PatchChange> patches) {

    /**
     * Mudanças do herói num patch.
     *
     * @param patch nome como o jogo escreve, ex.: "7.42a"
     * @param date data do patch principal (ISO-8601), ou nulo quando não se sabe
     * @param total todas as notas do herói no patch
     * @param general notas gerais: atributos, velocidade, modelo
     * @param abilities notas por habilidade, da mais mexida para a menos
     */
    public record PatchChange(String patch, String date, int total, int general, int talents, int innate,
            int facets, List<AbilityChange> abilities) {}

    /** Quantas notas uma habilidade (chave interna, ex.: "huskar_life_break") teve no patch. */
    public record AbilityChange(String key, int changes) {}
}
