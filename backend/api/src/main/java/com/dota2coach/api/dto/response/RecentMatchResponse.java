package com.dota2coach.api.dto.response;

import java.time.Instant;

/**
 * Partida recente da OpenDota, com o que o app já analisou dela.
 *
 * @param replayParsed se a OpenDota já analisou o replay (rotas, mortes e itens)
 * @param analyzed se o jogador já tem uma análise desta partida no app
 * @param commented se a análise mais recente tem o comentário do coach
 */
public record RecentMatchResponse(
        long matchId,
        Instant startTime,
        long durationSeconds,
        int heroId,
        String heroName,
        boolean won,
        int kills,
        int deaths,
        int assists,
        boolean ranked,
        boolean replayParsed,
        boolean analyzed,
        boolean commented) {}
