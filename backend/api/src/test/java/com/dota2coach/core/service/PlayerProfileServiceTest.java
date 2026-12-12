package com.dota2coach.core.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.dota2coach.core.enums.Position;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@Import({PlayerProfileService.class, PlayerProfileServiceTest.FixedClock.class})
class PlayerProfileServiceTest {

    @TestConfiguration
    static class FixedClock {
        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-12-12T20:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired
    private PlayerProfileService profiles;

    @Test
    void posicaoSoExisteDepoisQueOJogadorEscolhe() {
        assertThat(profiles.position(34839344L)).isEmpty();

        profiles.changePosition(34839344L, Position.MID);
        assertThat(profiles.position(34839344L)).contains(Position.MID);

        profiles.changePosition(34839344L, Position.OFFLANE);
        assertThat(profiles.position(34839344L)).contains(Position.OFFLANE);
        assertThat(profiles.position(1L)).isEmpty();
    }
}
