package com.dota2coach.core.model;

/**
 * Herói ou item do jogo para a tela: o id, a chave interna (que dá o nome da imagem) e o nome em inglês.
 *
 * @param key chave interna sem prefixo, ex.: "lina" para a heroína ou "blink" para o item
 */
public record GameConstant(int id, String key, String name) {}
