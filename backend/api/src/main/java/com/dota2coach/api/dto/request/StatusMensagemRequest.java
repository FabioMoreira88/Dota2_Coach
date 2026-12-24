package com.dota2coach.api.dto.request;

import com.dota2coach.core.enums.StatusMensagem;
import jakarta.validation.constraints.NotNull;

/** Novo andamento de uma mensagem do Fale conosco. */
public record StatusMensagemRequest(@NotNull StatusMensagem status) {}
