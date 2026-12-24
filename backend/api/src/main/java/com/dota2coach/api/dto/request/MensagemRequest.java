package com.dota2coach.api.dto.request;

import com.dota2coach.core.enums.TipoMensagem;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Mensagem do Fale conosco.
 *
 * @param pagina página do site onde o jogador estava (anexada pelo site)
 */
public record MensagemRequest(@NotNull TipoMensagem tipo, @NotBlank @Size(min = 5, max = 2000) String texto,
        @Size(max = 200) String pagina) {}
