package com.dota2coach.api.dto.response;

import java.time.Instant;

/**
 * Situação do gravador do GSI neste computador.
 *
 * @param configured se o {@code GSI_TOKEN} está no .env (sem ele não dá para gerar o arquivo de configuração)
 * @param recorderOnline se o gravador está aberto e escutando
 * @param recordingNow se chegou mensagem do Dota há pouco (partida em andamento)
 * @param recordedMatches quantas partidas têm gravação
 * @param lastMatchId partida da gravação mais recente, ou null
 * @param lastRecordedAt quando a gravação mais recente recebeu a última mensagem, ou null
 */
public record RecordingStatusResponse(
        boolean configured,
        boolean recorderOnline,
        boolean recordingNow,
        int recordedMatches,
        Long lastMatchId,
        Instant lastRecordedAt) {}
