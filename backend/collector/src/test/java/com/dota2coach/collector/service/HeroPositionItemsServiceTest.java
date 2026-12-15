package com.dota2coach.collector.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dota2coach.collector.client.stratz.StratzClient;
import com.dota2coach.collector.client.stratz.StratzClient.PositionItems;
import com.dota2coach.collector.client.stratz.StratzClient.Purchase;
import com.dota2coach.core.model.GameConstant;
import com.dota2coach.core.model.HeroItemBuild;
import com.dota2coach.core.model.HeroItemBuild.ItemCount;
import com.dota2coach.core.model.HeroItemBuild.Phase;
import com.dota2coach.core.model.HeroPositionShare;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HeroPositionItemsServiceTest {

    private final StratzClient stratz = mock(StratzClient.class);
    private final GameConstantsService constants = mock(GameConstantsService.class);

    private HeroPositionItemsService service(StratzClient client) {
        return new HeroPositionItemsService(client, constants,
                Caffeine.newBuilder().<Integer, List<HeroPositionShare>>build(),
                Caffeine.newBuilder().<String, HeroItemBuild>build());
    }

    @Test
    void semTokenFicaDesligado() {
        HeroPositionItemsService off = service(null);

        assertThat(off.enabled()).isFalse();
        assertThat(off.positions(35)).isEmpty();
    }

    @Test
    void posicoesDaMaisJogadaParaAMenos() {
        when(stratz.positionMatches(35)).thenReturn(Map.of(1, 300, 2, 900, 3, 0, 4, 10, 5, 0));

        assertThat(service(stratz).positions(35)).extracting(HeroPositionShare::position)
                .containsExactly(2, 1, 4, 3, 5);
    }

    @Test
    void separaPorFaseTiraConsumiveisDepoisDoInicioEGuardaEmCache() {
        when(constants.items()).thenReturn(List.of(
                new GameConstant(46, "tpscroll", "Town Portal Scroll"), new GameConstant(44, "tango", "Tango")));
        when(stratz.positionItems(35, 2)).thenReturn(new PositionItems(500,
                List.of(new Purchase(44, null, 300), new Purchase(16, null, 200)),
                List.of(new Purchase(46, 5, 999), new Purchase(36, 4, 100), new Purchase(36, 9, 150),
                        new Purchase(1, 18, 80), new Purchase(116, 26, 120), new Purchase(116, 31, 30))));
        HeroPositionItemsService service = service(stratz);

        HeroItemBuild build = service.popular(35, 2);
        service.popular(35, 2);

        verify(stratz, times(1)).positionItems(35, 2);
        assertThat(build.phases()).extracting(Phase::phase).containsExactly("START", "EARLY", "MID", "LATE");
        assertThat(build.phases().get(0).items()).as("tango fica no início")
                .containsExactly(new ItemCount(44, 300), new ItemCount(16, 200));
        assertThat(build.phases().get(1).items()).as("TP some; as compras do mesmo item somam")
                .containsExactly(new ItemCount(36, 250));
        assertThat(build.phases().get(2).items()).containsExactly(new ItemCount(1, 80));
        assertThat(build.phases().get(3).items()).containsExactly(new ItemCount(116, 150));
    }
}
