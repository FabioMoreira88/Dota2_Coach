package com.dota2coach.api.dto.response;

import com.dota2coach.core.enums.Position;
import java.time.Instant;
import java.util.List;

/**
 * Partida recente da OpenDota, com o que o app já analisou dela.
 *
 * @param replayParsed se a OpenDota já analisou o replay (rotas, mortes e itens)
 * @param analyzed se o jogador já tem uma análise desta partida no app
 * @param commented se a análise mais recente tem o comentário do coach
 * @param items ids dos itens finais nos seis espaços do inventário (vazio se a OpenDota não tem o dado)
 * @param neutralItem id do item neutro final, ou 0
 * @param estimatedPosition posição do jogador estimada pela rota e pelo farm, para ele confirmar; null sem estimativa
 * @param estimatedBasis de onde a estimativa veio, ex.: "rota segura, farm de suporte"; null sem estimativa
 * @param recorded se a partida tem gravação do GSI (a análise fica mais completa)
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
        List<Integer> items,
        int neutralItem,
        Position estimatedPosition,
        String estimatedBasis,
        boolean recorded) {}
