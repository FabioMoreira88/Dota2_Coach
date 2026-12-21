package com.dota2coach.core.model.game;

import java.util.List;

/**
 * Item na grade da aba Jogo.
 *
 * @param key nome interno sem o prefixo (ex.: "black_king_bar"), usado na imagem
 * @param englishName nome em inglês, para a busca de quem conhece o item por ele
 * @param quality categoria da loja na OpenDota ("consumable", "component", "common", "rare", "epic", "artifact",
 *     "secret_shop") ou nulo
 * @param components chaves dos itens da receita; vazio para itens básicos
 * @param neutralTier nível (1 a 5) quando é item neutro, senão nulo
 */
public record ItemCard(int id, String key, String name, String englishName, int cost, String quality,
        List<String> components, Integer neutralTier) {}
