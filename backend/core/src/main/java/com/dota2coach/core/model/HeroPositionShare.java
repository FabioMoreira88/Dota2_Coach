package com.dota2coach.core.model;

/**
 * Em quantas partidas recentes o herói foi jogado numa posição.
 *
 * @param position 1 (carry) a 5 (suporte principal)
 */
public record HeroPositionShare(int position, int matches) {}
