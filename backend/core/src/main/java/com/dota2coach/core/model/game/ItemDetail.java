package com.dota2coach.core.model.game;

import java.util.List;

/**
 * Página de um item da aba Jogo.
 *
 * @param bonuses o que o item dá, como "+10 Força" e "+24 Dano"
 * @param sections trechos do texto, como "Ativa: Avatar" e "Passiva: ..."
 * @param buildsInto chaves dos itens que usam este na receita
 * @param cooldown recarga em segundos, ou nulo quando não tem ativa
 */
public record ItemDetail(ItemCard item, List<Bonus> bonuses, List<Section> sections, String lore, List<String> notes,
        Double cooldown, Double manaCost, List<AbilityValue> values, List<String> buildsInto) {

    /** Um bônus do item: a chave do atributo ("str", "damage"...), o nome traduzido e o valor. */
    public record Bonus(String key, String label, String value) {}

    /** Trecho do texto do item; {@code title} é nulo no trecho antes do primeiro título. */
    public record Section(String title, String text) {}
}
