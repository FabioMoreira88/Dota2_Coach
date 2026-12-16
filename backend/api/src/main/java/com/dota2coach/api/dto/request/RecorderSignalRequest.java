package com.dota2coach.api.dto.request;

/**
 * Sinal de vida do app de gravação.
 *
 * @param dotaConnected se o Dota mandou dados para o app há pouco (vale até no menu do jogo)
 * @param recordingMatchId partida sendo gravada agora, ou null
 * @param closing último sinal, mandado quando o app é fechado
 */
public record RecorderSignalRequest(boolean dotaConnected, Long recordingMatchId, boolean closing) {}
