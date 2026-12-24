package com.dota2coach.api.service;

/** Manda um aviso curto para a administração (nova assinatura, cancelamento, mensagem no Fale conosco). */
public interface Avisos {

    /**
     * Manda o aviso depois que a transação atual der certo (ou na hora, fora de transação). Nunca lança: um aviso que
     * falha só vai para o log.
     */
    void enviar(String texto);
}
