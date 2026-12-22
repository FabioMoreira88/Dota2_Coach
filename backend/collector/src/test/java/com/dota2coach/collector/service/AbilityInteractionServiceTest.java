package com.dota2coach.collector.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dota2coach.core.exception.ExternalServiceUnavailableException;
import com.dota2coach.core.model.game.AbilityInteraction;
import com.dota2coach.core.model.game.AbilityInteractions;
import com.dota2coach.core.model.game.HeroAbility;
import com.dota2coach.core.model.game.HeroCard;
import com.dota2coach.core.model.game.HeroDetail;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AbilityInteractionServiceTest {

    private static HeroAbility ability(String key, Boolean pierces, String dispel) {
        return new HeroAbility(1, key, key.toUpperCase(), "", null, List.of(), null, null, false, false, false,
                "magical", pierces, dispel, 4, List.of(), List.of(), List.of(), List.of(), false, false, false,
                false, false, List.of());
    }

    private static HeroCard card(int id, String key) {
        return new HeroCard(id, key, key, "str", "Melee", List.of(), 1);
    }

    @Test
    void juntaAsSkillsDeTodosOsHeroisQueTemInformacao() {
        GameGuideService guide = mock(GameGuideService.class);
        when(guide.heroes()).thenReturn(List.of(card(14, "pudge"), card(2, "axe"), card(3, "bane")));
        when(guide.hero(14)).thenReturn(Optional.of(new HeroDetail(card(14, "pudge"), null, null, List.of(), null,
                List.of(ability("pudge_dismember", true, "strong"), ability("pudge_flesh_heap", null, null)),
                List.of())));
        when(guide.hero(2)).thenThrow(new ExternalServiceUnavailableException("Valve", new RuntimeException()));
        when(guide.hero(3)).thenReturn(Optional.empty());
        List<Runnable> queued = new ArrayList<>();
        AbilityInteractionService service = new AbilityInteractionService(guide,
                Caffeine.newBuilder().<String, List<AbilityInteraction>>build(), queued::add);

        AbilityInteractions pending = service.all();
        assertThat(pending.ready()).isFalse();
        assertThat(pending.skills()).isEmpty();
        service.all();
        assertThat(queued).hasSize(1);

        queued.getFirst().run();
        AbilityInteractions all = service.all();

        assertThat(all.ready()).isTrue();
        assertThat(all.loaded()).isEqualTo(1);
        assertThat(all.skills()).containsExactly(new AbilityInteraction(14, "pudge", "pudge", "pudge_dismember",
                "PUDGE_DISMEMBER", false, "magical", true, "strong"));
        assertThat(queued).hasSize(1);
        verify(guide, times(1)).heroes();
    }
}
