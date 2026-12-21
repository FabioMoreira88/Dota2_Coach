package com.dota2coach.collector.client.valve;

import com.dota2coach.collector.dto.valve.ValveAbility;
import com.dota2coach.collector.dto.valve.ValveHeroData;
import com.dota2coach.collector.dto.valve.ValveHeroList;
import com.dota2coach.collector.dto.valve.ValveItemData;
import com.dota2coach.collector.dto.valve.ValveItemList;
import com.dota2coach.collector.dto.valve.ValveResponse;
import com.dota2coach.core.exception.ExternalServiceUnavailableException;
import java.util.List;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Cliente do datafeed público da Valve (o que alimenta a página oficial de heróis). Sem cache: isso fica no
 * service, que guarda tudo por um dia.
 */
public class ValveDatafeedClient {

    private static final String SERVICE = "Valve";

    private final RestClient restClient;
    private final String language;

    public ValveDatafeedClient(RestClient restClient, String language) {
        this.restClient = restClient;
        this.language = language;
    }

    /** Todos os heróis, com o nome traduzido e a complexidade. */
    public List<ValveHeroList.Hero> heroList() {
        ValveHeroList data = get("/herolist", null, null,
                new ParameterizedTypeReference<ValveResponse<ValveHeroList>>() {});
        return data == null || data.heroes() == null ? List.of() : data.heroes();
    }

    /** Um herói com skills e talentos, ou nulo quando a Valve não conhece o id. */
    public ValveHeroData.Hero heroData(int heroId) {
        ValveHeroData data = get("/herodata", "hero_id", heroId,
                new ParameterizedTypeReference<ValveResponse<ValveHeroData>>() {});
        return data == null || data.heroes() == null || data.heroes().isEmpty() ? null : data.heroes().get(0);
    }

    /** Os itens que existem hoje no jogo, com o nome traduzido. */
    public List<ValveItemList.Item> itemList() {
        ValveItemList data = get("/itemlist", null, null,
                new ParameterizedTypeReference<ValveResponse<ValveItemList>>() {});
        return data == null || data.items() == null ? List.of() : data.items();
    }

    /** Um item com o texto e os valores, ou nulo quando a Valve não conhece o id. */
    public ValveAbility itemData(int itemId) {
        ValveItemData data = get("/itemdata", "item_id", itemId,
                new ParameterizedTypeReference<ValveResponse<ValveItemData>>() {});
        return data == null || data.items() == null || data.items().isEmpty() ? null : data.items().get(0);
    }

    private <T> T get(String path, String idParam, Integer id, ParameterizedTypeReference<ValveResponse<T>> type) {
        try {
            ValveResponse<T> response = restClient.get()
                    .uri(b -> {
                        b.path(path).queryParam("language", language);
                        if (idParam != null) {
                            b.queryParam(idParam, id);
                        }
                        return b.build();
                    })
                    .retrieve()
                    .body(type);
            return response == null ? null : response.data();
        } catch (RestClientException e) {
            throw new ExternalServiceUnavailableException(SERVICE, e);
        }
    }
}
