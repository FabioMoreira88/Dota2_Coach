package com.dota2coach.collector.dto.valve;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** {@code data} de GET /datafeed/itemlist: os itens que existem hoje, com o nome traduzido. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ValveItemList(@JsonProperty("itemabilities") List<Item> items) {

    /** Um item da lista; {@code name} vem com o prefixo "item_". */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(
            @JsonProperty("id") int id,
            @JsonProperty("name") String name,
            @JsonProperty("name_loc") String nameLoc,
            @JsonProperty("name_english_loc") String nameEnglishLoc,
            @JsonProperty("neutral_item_tier") Long neutralItemTier) {

        /** Nível do item neutro (1 a 5), ou nulo quando não é neutro (a Valve manda -1 ou 4294967295). */
        public Integer neutralTier() {
            return neutralItemTier == null || neutralItemTier < 0 || neutralItemTier > 10
                    ? null : (int) (neutralItemTier + 1);
        }
    }
}
