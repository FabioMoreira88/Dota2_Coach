package com.dota2coach.core.exception;

/** O jogador não existe na fonte consultada. */
public class PlayerNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PlayerNotFoundException(long accountId) {
        super("A OpenDota não conhece a conta " + accountId + ". Confira o account-id (é o Friend ID do Dota,"
                + " não o número de uma partida) e se o perfil é público.");
    }
}
