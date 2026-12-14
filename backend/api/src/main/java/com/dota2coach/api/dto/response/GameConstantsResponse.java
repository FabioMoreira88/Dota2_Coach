package com.dota2coach.api.dto.response;

import com.dota2coach.core.model.GameConstant;
import java.util.List;

/** Heróis e itens do jogo com a chave das imagens, para a tela montar retratos e ícones. */
public record GameConstantsResponse(List<GameConstant> heroes, List<GameConstant> items) {}
