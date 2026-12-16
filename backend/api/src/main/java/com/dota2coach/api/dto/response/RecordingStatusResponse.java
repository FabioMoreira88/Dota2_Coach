package com.dota2coach.api.dto.response;

import java.time.Instant;

/**
 * Situação da gravação da conta: o app de gravação conectado e, no modo desenvolvedor, o gravador local.
 *
 * @param configured se o {@code GSI_TOKEN} está no .env (sem ele não dá para gerar o arquivo de configuração)
 * @param recorderOnline se o gravador está aberto e escutando
 * @param recordingNow se chegou mensagem do Dota há pouco (partida em andamento)
 * @param recordedMatches quantas partidas têm gravação
 * @param lastMatchId partida da gravação mais recente, ou null
 * @param lastRecordedAt quando a gravação mais recente recebeu a última mensagem, ou null
 * @param paired se a conta tem o app de gravação conectado
 * @param appOnline se o app mandou sinal há pouco (o computador está ligado e o app aberto)
 * @param dotaConnected se o Dota está mandando dados para o app (vale até no menu do jogo)
 * @param dotaEverConnected se o Dota já mandou dados para o app conectado alguma vez (a integração funciona)
 */
public record RecordingStatusResponse(
        boolean configured,
        boolean recorderOnline,
        boolean recordingNow,
        int recordedMatches,
        Long lastMatchId,
        Instant lastRecordedAt,
        boolean paired,
        boolean appOnline,
        boolean dotaConnected,
        boolean dotaEverConnected) {}
