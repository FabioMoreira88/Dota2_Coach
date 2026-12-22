package com.dota2coach.api.config;

import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Jobs que o navegador começa ({@code dota2coach.jobs.*}).
 *
 * @param aiDailyLimit quantos jobs com IA (diagnóstico ou comentário) cada conta pode começar por dia
 * @param aiGlobalDailyLimit quantos jobs com IA o app inteiro pode começar por dia, somando todas as contas; segura o
 *     gasto mesmo se alguém criar várias contas Steam
 * @param aiUserMonthlyBudgetUsd quanto, em dólares, a IA pode gastar com cada conta por mês
 * @param aiMonthlyBudgetUsd quanto, em dólares, a IA pode gastar com o app inteiro por mês
 * @param zone fuso que define o "dia" do limite
 * @param threads quantos jobs rodam ao mesmo tempo no servidor
 * @param parseLimit quantas partidas recentes sem replay analisado o Raio-X pede à OpenDota
 * @param coachProvider qual provedor de {@code dota2coach.coach.providers} escreve diagnóstico e comentário
 * @param gsiDir pasta das gravações do GSI, relativa à pasta backend/api
 */
@ConfigurationProperties(prefix = "dota2coach.jobs")
public record JobProperties(
        Integer aiDailyLimit, Integer aiGlobalDailyLimit, Double aiUserMonthlyBudgetUsd, Double aiMonthlyBudgetUsd,
        ZoneId zone, Integer threads, Integer parseLimit, String coachProvider, String gsiDir) {

    public JobProperties {
        if (aiDailyLimit == null || aiDailyLimit < 0) {
            aiDailyLimit = 5;
        }
        if (aiGlobalDailyLimit == null || aiGlobalDailyLimit < 0) {
            aiGlobalDailyLimit = 200;
        }
        if (aiUserMonthlyBudgetUsd == null || aiUserMonthlyBudgetUsd < 0) {
            aiUserMonthlyBudgetUsd = 1.5;
        }
        if (aiMonthlyBudgetUsd == null || aiMonthlyBudgetUsd < 0) {
            aiMonthlyBudgetUsd = 50.0;
        }
        if (zone == null) {
            zone = ZoneId.of("America/Sao_Paulo");
        }
        if (threads == null || threads < 1) {
            threads = 2;
        }
        if (parseLimit == null || parseLimit < 0) {
            parseLimit = 20;
        }
        if (coachProvider == null || coachProvider.isBlank()) {
            coachProvider = "claude";
        }
        if (gsiDir == null || gsiDir.isBlank()) {
            gsiDir = PartidaProperties.DEFAULT_GSI_DIR;
        }
    }
}
