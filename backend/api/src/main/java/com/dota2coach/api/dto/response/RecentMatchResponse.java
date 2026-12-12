package com.dota2coach.api.dto.response;

import com.dota2coach.core.enums.Position;
import java.time.Instant;

/**
 * Partida recente da OpenDota, com o que o app já analisou dela.
 *
 * @param replayParsed se a OpenDota já analisou o replay (rotas, mortes e itens)
 * @param analyzed se o jogador já tem uma análise desta partida no app
 * @param commented se a análise mais recente tem o comentário do coach
 * @param estimatedPosition posição do jogador estimada pela rota e pelo farm, para ele confirmar; null sem estimativa
 * @param estimatedBasis de onde a estimativa veio, ex.: "rota segura, farm de suporte"; null sem estimativa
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
        boolean commented,
        Position estimatedPosition,
        String estimatedBasis) {}
