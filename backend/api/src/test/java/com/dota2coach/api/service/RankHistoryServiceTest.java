package com.dota2coach.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.dota2coach.api.dto.response.RankHistoryResponse;
import com.dota2coach.api.dto.response.RankHistoryResponse.MonthEstimate;
import com.dota2coach.api.dto.response.RankHistoryResponse.RankPoint;
import com.dota2coach.collector.service.LobbyRankService;
import com.dota2coach.collector.service.PlayerDataService;
import com.dota2coach.core.enums.Position;
import com.dota2coach.core.exception.ExternalServiceUnavailableException;
import com.dota2coach.core.model.MatchLobbyRank;
import com.dota2coach.core.model.MmrRating;
import com.dota2coach.core.model.RankObservation;
import com.dota2coach.core.model.XRayReport;
import com.dota2coach.core.repository.RankObservationRepository;
import com.dota2coach.core.service.XRayHistoryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RankHistoryServiceTest {

    private static final long ACCOUNT = 34839344L;
    private static final Instant NOW = Instant.parse("2026-12-14T20:00:00Z");

    private RankObservationRepository observations;
    private XRayHistoryService xRays;
    private PlayerDataService players;
    private LobbyRankService lobbyRanks;
    private RankHistoryService service;

    @BeforeEach
    void setUp() {
        observations = mock(RankObservationRepository.class);
        xRays = mock(XRayHistoryService.class);
        players = mock(PlayerDataService.class);
        lobbyRanks = mock(LobbyRankService.class);
        service = new RankHistoryService(observations, xRays, players, lobbyRanks, new ObjectMapper(),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static XRayReport xRay(String at, int rankTier) {
        return new XRayReport(ACCOUNT, Position.MID, Instant.parse(at), 20, "{\"rankTier\":" + rankTier + "}", "");
    }

    @Test
    void gravaSoQuandoAMedalhaMuda() {
        when(observations.findTopByAccountIdOrderByObservedAtDesc(ACCOUNT))
                .thenReturn(Optional.of(new RankObservation(ACCOUNT, 53, null, NOW.minusSeconds(60))));

        service.record(ACCOUNT, 53, null);
        verify(observations, never()).save(any());

        service.record(ACCOUNT, 54, null);
        verify(observations).save(any(RankObservation.class));
    }

    @Test
    void semMedalhaNaoGrava() {
        service.record(ACCOUNT, null, null);
        service.record(ACCOUNT, 0, null);
        verify(observations, never()).save(any());
    }

    @Test
    void juntaRaioXEMedalhasGravadasMantendoSoAsTrocas() {
        when(observations.findByAccountIdOrderByObservedAt(ACCOUNT)).thenReturn(List.of(
                new RankObservation(ACCOUNT, 54, null, Instant.parse("2026-12-10T20:00:00Z")),
                new RankObservation(ACCOUNT, 55, null, Instant.parse("2026-12-13T20:00:00Z"))));
        when(xRays.history(ACCOUNT)).thenReturn(List.of(
                xRay("2026-12-05T20:00:00Z", 54), xRay("2026-11-20T20:00:00Z", 53),
                xRay("2026-11-01T20:00:00Z", 53)));
        when(players.ratings(ACCOUNT)).thenReturn(List.of(
                new MmrRating(Instant.parse("2017-10-01T20:00:00Z"), 3200, 3000)));

        RankHistoryResponse history = service.history(ACCOUNT);

        assertThat(history.changes()).extracting(RankPoint::rankTier).containsExactly(53, 54, 55);
        assertThat(history.changes().get(0).at()).isEqualTo(Instant.parse("2026-11-01T20:00:00Z"));
        assertThat(history.changes().get(1).at()).as("primeira vez que apareceu 54").isEqualTo(
                Instant.parse("2026-12-05T20:00:00Z"));
        assertThat(history.mmr()).hasSize(1);
    }

    @Test
    void mmrForaDoArNaoDerrubaOHistorico() {
        when(players.ratings(ACCOUNT)).thenThrow(new ExternalServiceUnavailableException("fora", null));

        assertThat(service.history(ACCOUNT).mmr()).isEmpty();
    }

    private static MatchLobbyRank match(String at, int averageRank) {
        return new MatchLobbyRank(Instant.parse(at), averageRank);
    }

    @Test
    void estimaAMedalhaDeCadaMesPelaMedianaDasPartidas() {
        when(lobbyRanks.rankedMatches(ACCOUNT)).thenReturn(List.of(
                match("2025-03-02T20:00:00Z", 44), match("2025-03-10T20:00:00Z", 45),
                match("2025-03-20T20:00:00Z", 52), match("2025-03-31T23:00:00Z", 45),
                match("2025-04-02T20:00:00Z", 53), match("2025-04-03T20:00:00Z", 54),
                match("2025-06-01T20:00:00Z", 55), match("2025-06-02T20:00:00Z", 54),
                match("2025-06-03T20:00:00Z", 53)));

        List<MonthEstimate> estimated = service.history(ACCOUNT).estimated();

        assertThat(estimated).extracting(MonthEstimate::month).containsExactly(
                Instant.parse("2025-03-01T00:00:00Z"), Instant.parse("2025-06-01T00:00:00Z"));
        assertThat(estimated.get(0).rankTier()).as("mediana de 44, 45, 45, 52").isEqualTo(45);
        assertThat(estimated.get(0).matches()).isEqualTo(4);
        assertThat(estimated.get(1).rankTier()).isEqualTo(54);
    }

    @Test
    void openDotaForaDoArDeixaSemEstimativa() {
        when(lobbyRanks.rankedMatches(ACCOUNT)).thenThrow(new ExternalServiceUnavailableException("fora", null));

        assertThat(service.history(ACCOUNT).estimated()).isEmpty();
    }
}
