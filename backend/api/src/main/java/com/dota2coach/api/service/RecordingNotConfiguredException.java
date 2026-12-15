package com.dota2coach.api.service;

/** Falta o {@code GSI_TOKEN} no .env: não dá para gerar o arquivo de configuração do GSI. */
public class RecordingNotConfiguredException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public RecordingNotConfiguredException() {
        super("Defina GSI_TOKEN no .env e reinicie o back-end para gerar o arquivo de configuração.");
    }
}
