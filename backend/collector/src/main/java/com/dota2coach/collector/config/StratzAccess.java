package com.dota2coach.collector.config;

import com.dota2coach.collector.client.stratz.StratzClient;

/**
 * O cliente da STRATZ, um só para o app inteiro (o limite de chamadas por minuto é da conta). {@code client} é nulo
 * quando não há {@code STRATZ_TOKEN} no .env.
 */
public record StratzAccess(StratzClient client) {}
