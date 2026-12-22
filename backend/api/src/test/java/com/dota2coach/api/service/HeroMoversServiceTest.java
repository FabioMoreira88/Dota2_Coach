package com.dota2coach.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.dota2coach.collector.client.opendota.OpenDotaClient;
import com.dota2coach.collector.dto.opendota.OpenDotaHeroStatsResponse;
import com.dota2coach.collector.service.MetaService;
import com.dota2coach.core.model.CurrentMeta;
import com.dota2coach.core.model.HeroMovers;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;

/** Guarda os números por patch no banco de teste (H2 com as migrações) e compara com o patch anterior. */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
class HeroMoversServiceTest {

    @Autowired
    private JdbcTemplate jdbc;

    private static OpenDotaHeroStatsResponse hero(int id, int picks, int wins, List<Integer> pickTrend,
            List<Integer> winTrend) {
        return new OpenDotaHeroStatsResponse(id, Map.of(1, picks), Map.of(1, wins), 0, 0, 0, pickTrend, winTrend);
    }

    private static CurrentMeta meta(String patch) {
        return new CurrentMeta(patch, null, List.of());
    }

    @Test
    void comparaComOPatchAnteriorGuardado() {
        OpenDotaClient openDota = mock(OpenDotaClient.class);
        MetaService meta = mock(MetaService.class);
        AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-11-01T00:00:00Z"));
        Clock clock = new Clock() {
            @Override
            public ZoneOffset getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(java.time.ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return now.get();
            }
        };

        when(meta.current()).thenReturn(meta("7.41"));
        when(openDota.getHeroStats()).thenReturn(List.of(hero(14, 10_000, 5_000, List.of(), List.of()),
                hero(2, 10_000, 5_500, List.of(), List.of()), hero(3, 500, 300, List.of(), List.of())));
        HeroMovers first = new HeroMoversService(openDota, meta, jdbc, clock).load();
        assertThat(first.previousPatch()).isNull();
        assertThat(first.sincePatch()).isEmpty();

        now.set(Instant.parse("2026-12-01T00:00:00Z"));
        when(meta.current()).thenReturn(meta("7.42"));
        when(openDota.getHeroStats()).thenReturn(List.of(hero(14, 12_000, 6_600, List.of(), List.of()),
                hero(2, 10_000, 4_800, List.of(), List.of()), hero(3, 5_000, 3_000, List.of(), List.of())));
        HeroMoversService service = new HeroMoversService(openDota, meta, jdbc, clock);
        service.load();
        HeroMovers second = service.load();

        assertThat(second.patch()).isEqualTo("7.42");
        assertThat(second.previousPatch()).isEqualTo("7.41");
        assertThat(second.sincePatch()).extracting(HeroMovers.Mover::heroId).containsExactly(14, 2);
        assertThat(second.sincePatch().getFirst().delta()).isCloseTo(0.05, org.assertj.core.data.Offset.offset(1e-9));
        assertThat(jdbc.queryForObject("select count(*) from hero_patch_stats", Integer.class)).isEqualTo(6);
    }

    @Test
    void semanaComparaOComecoComOFimSemODiaEmAndamento() {
        List<HeroMovers.Mover> week = HeroMoversService.thisWeek(List.of(
                hero(14, 0, 0, List.of(1000, 1000, 1000, 1000, 1000, 1000, 10),
                        List.of(450, 450, 450, 550, 550, 550, 10)),
                hero(2, 0, 0, List.of(100, 100, 100, 100, 100, 100, 1), List.of(50, 50, 50, 50, 50, 50, 1))));

        assertThat(week).hasSize(1);
        assertThat(week.getFirst().winRate()).isEqualTo(0.55);
        assertThat(week.getFirst().previousWinRate()).isEqualTo(0.45);
        assertThat(week.getFirst().games()).isEqualTo(3000);
    }
}
