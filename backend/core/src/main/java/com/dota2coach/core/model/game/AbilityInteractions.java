package com.dota2coach.core.model.game;

import java.util.List;

/**
 * Tabela de BKB e dissipação. A primeira montagem lê a página de todos os heróis na Valve e leva um tempo, então ela
 * roda em segundo plano e a tela acompanha o andamento.
 *
 * @param ready se a tabela já está montada; enquanto não está, {@code skills} vem vazia
 * @param loaded heróis já lidos
 * @param total heróis a ler, ou 0 enquanto a lista de heróis ainda não chegou
 */
public record AbilityInteractions(boolean ready, int loaded, int total, List<AbilityInteraction> skills) {

    public AbilityInteractions {
        skills = List.copyOf(skills);
    }
}
