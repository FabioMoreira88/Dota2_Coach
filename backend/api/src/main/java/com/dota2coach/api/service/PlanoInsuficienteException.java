package com.dota2coach.api.service;

/** O recurso não faz parte do plano da conta; a mensagem vai para o jogador. */
public class PlanoInsuficienteException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PlanoInsuficienteException(String message) {
        super(message);
    }
}
