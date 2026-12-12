package com.dota2coach.core.exception;

/** O que foi pedido não existe para a conta logada. A mensagem vai para o jogador. */
public class ResourceNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
