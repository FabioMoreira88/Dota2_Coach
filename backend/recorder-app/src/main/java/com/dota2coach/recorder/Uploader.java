package com.dota2coach.recorder;

import java.io.IOException;
import java.nio.file.Path;

/** Envia a gravação de uma partida ao servidor. */
public interface Uploader {

    /** O que aconteceu com o envio. */
    enum UploadResult {
        /** Guardada no servidor. */
        SENT,
        /** O servidor recusou a gravação (não é desta partida ou conta, ou está corrompida): não adianta repetir. */
        REJECTED,
        /** O token não vale mais: o app precisa conectar a conta de novo. */
        UNAUTHORIZED,
        /** Falha passageira (sem internet, servidor fora): tenta de novo depois. */
        RETRY
    }

    UploadResult upload(String token, long matchId, Path file) throws IOException, InterruptedException;
}
