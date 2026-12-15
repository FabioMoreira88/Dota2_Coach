package com.dota2coach.api.dto.response;

import java.time.Instant;
import java.util.List;

/**
 * Histórico de classificação do jogador.
 *
 * @param changes a primeira medalha conhecida e cada troca depois dela, do mais antigo para o mais recente
 * @param mmr MMR antigo registrado pela OpenDota (vazio para a maioria das contas atuais)
 * @param estimated medalha estimada mês a mês pela medalha média das partidas ranqueadas, do mais antigo para o
 *     mais recente; só meses com partidas suficientes
 */
public record RankHistoryResponse(List<RankPoint> changes, List<MmrPoint> mmr, List<MonthEstimate> estimated) {

    /**
     * @param rankTier dezena é a medalha (1 Arauto a 8 Imortal), unidade as estrelas
     * @param leaderboardRank posição no leaderboard, só para Imortal; null fora dele ou quando não se sabe
     */
    public record RankPoint(Instant at, int rankTier, Integer leaderboardRank) {}

    public record MmrPoint(Instant at, Integer solo, Integer party) {}

    /**
     * @param month primeiro dia do mês (UTC)
     * @param rankTier mediana da medalha média das partidas ranqueadas do mês
     * @param matches partidas do mês com medalha média conhecida
     */
    public record MonthEstimate(Instant month, int rankTier, int matches) {}
}
