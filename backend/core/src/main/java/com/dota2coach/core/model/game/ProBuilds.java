package com.dota2coach.core.model.game;

import java.util.List;

/**
 * Como os profissionais jogam o herói nas partidas recentes: a skill mais escolhida em cada nível e a build de cada
 * partida, com o minuto de cada item.
 *
 * @param skillOrder do nível 1 ao 18
 * @param games da partida mais recente para a mais antiga
 */
public record ProBuilds(int heroId, List<LevelPick> skillOrder, List<ProGame> games) {

    /**
     * A skill que mais profissionais pegaram num nível.
     *
     * @param ability chave interna, ex.: "pudge_meat_hook"; talentos começam com "special_bonus"
     * @param share fração das partidas em que ela foi a escolha do nível
     * @param winRate vitória das partidas com essa escolha
     */
    public record LevelPick(int level, String ability, boolean talent, double share, double winRate) {}

    /**
     * Uma partida profissional com o herói.
     *
     * @param player nome profissional, ou o apelido na Steam quando a OpenDota não tem o nome
     * @param skills chaves das skills na ordem em que foram pegas
     */
    public record ProGame(long matchId, Long startTime, String player, String league, boolean won, int kills,
            int deaths, int assists, int durationMinutes, List<ItemTiming> items, List<String> skills) {}

    /** Item comprado (chave sem "item_") e o minuto da compra. */
    public record ItemTiming(String item, int minute) {}
}
