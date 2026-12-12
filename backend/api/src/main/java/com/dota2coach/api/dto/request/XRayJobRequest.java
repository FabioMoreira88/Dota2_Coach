package com.dota2coach.api.dto.request;

/** Pedido de um Raio-X pelo navegador; {@code diagnose} chama a IA paga. */
public record XRayJobRequest(boolean diagnose) {}
