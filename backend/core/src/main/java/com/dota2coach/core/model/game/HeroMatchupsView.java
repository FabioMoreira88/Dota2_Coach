package com.dota2coach.core.model.game;

import java.util.List;

/**
 * Com quem e contra quem um herói vai bem, e os itens que mais e menos ganham nele, nas partidas públicas recentes.
 *
 * @param heroWinRate vitória geral do herói na mesma amostra, para comparar
 * @param strongAgainst adversários contra quem o herói mais vence
 * @param weakAgainst adversários contra quem o herói mais perde
 * @param bestAllies aliados com quem o herói mais vence; vazio sem a STRATZ
 * @param bestItems itens que mais vencem no herói; vazio sem a STRATZ
 * @param worstItems itens que menos vencem no herói; vazio sem a STRATZ
 */
public record HeroMatchupsView(int heroId, double heroWinRate, List<Pair> strongAgainst, List<Pair> weakAgainst,
        List<Pair> bestAllies, List<Pair> bestItems, List<Pair> worstItems) {

    /** Um herói ou item com partidas e taxa de vitória. */
    public record Pair(int id, int games, double winRate) {}
}
