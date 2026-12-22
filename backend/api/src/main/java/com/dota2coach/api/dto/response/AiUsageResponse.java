package com.dota2coach.api.dto.response;

import com.dota2coach.api.service.JobService;
import java.time.Instant;

/**
 * Plano da conta e quanto dele já foi usado: o coach (IA paga) no dia e no mês, separado em diagnósticos do Raio-X e
 * comentários de partida, e os Raio-X do mês.
 *
 * @param plan plano que vale agora (GRATIS, PRO ou FUNDADOR)
 * @param planName nome do plano para mostrar
 * @param diagnosisRemaining diagnósticos que restam agora, o menor entre o que sobra do dia e do mês
 * @param commentRemaining comentários de partida que restam agora
 * @param firstWeekUntil fim da primeira semana da assinatura paga, quando o coach libera menos; vazio fora dela
 */
public record AiUsageResponse(
        String plan,
        String planName,
        int dailyLimit,
        long usedToday,
        int diagnosisMonthlyLimit,
        long diagnosesThisMonth,
        long diagnosisRemaining,
        int commentMonthlyLimit,
        long commentsThisMonth,
        long commentRemaining,
        int xrayMonthlyLimit,
        long xraysThisMonth,
        Instant firstWeekUntil) {

    public static AiUsageResponse of(JobService.AiUsage u) {
        return new AiUsageResponse(u.plano().name(), u.plano().nome(), u.dailyLimit(), u.usedToday(),
                u.diagnosisLimit(), u.diagnosesThisMonth(), u.diagnosisRemaining(), u.commentLimit(),
                u.commentsThisMonth(), u.commentRemaining(), u.xrayMonthlyLimit(), u.xraysThisMonth(),
                u.firstWeekUntil());
    }
}
