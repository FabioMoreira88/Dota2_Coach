"use client";

import { useMutation, useQuery } from "@tanstack/react-query";
import { api } from "./client";
import { ApiError } from "./jobs";
import type { components } from "./schema";

export type Assinatura = components["schemas"]["AssinaturaResponse"];
export type Oferta = components["schemas"]["CheckoutRequest"]["oferta"];

/** Plano da conta, situação da cobrança e se ela pode ser gerenciada no portal da Stripe. */
export function useAssinatura(enabled = true) {
  return useQuery({
    queryKey: ["assinatura"],
    enabled,
    queryFn: async (): Promise<Assinatura> => {
      const { data, response } = await api.GET("/api/v1/me/assinatura");
      if (!data) {
        throw new Error(`Falha ao carregar a assinatura (${response.status}).`);
      }
      return data;
    },
  });
}

function mensagem(error: unknown, status: number, fallback: string) {
  const message =
    error && typeof error === "object" && "message" in error && typeof error.message === "string"
      ? error.message
      : fallback;
  return new ApiError(message, status);
}

/** Leva o navegador para a página da Stripe (pagamento ou portal). Separado para os testes. */
export const navegar = {
  para(url: string) {
    window.location.assign(url);
  },
};

/** Abre o pagamento da Stripe para a oferta escolhida. */
export function useAssinar() {
  return useMutation({
    mutationFn: async (oferta: Oferta) => {
      const { data, error, response } = await api.POST("/api/v1/me/assinatura/checkout", { body: { oferta } });
      if (!data?.url) {
        throw mensagem(error, response.status, "Não foi possível abrir o pagamento.");
      }
      navegar.para(data.url);
    },
  });
}

/** Abre o portal da Stripe, onde o jogador troca o cartão, vê as faturas e cancela a renovação. */
export function useGerenciarAssinatura() {
  return useMutation({
    mutationFn: async () => {
      const { data, error, response } = await api.POST("/api/v1/me/assinatura/portal");
      if (!data?.url) {
        throw mensagem(error, response.status, "Não foi possível abrir a sua assinatura.");
      }
      navegar.para(data.url);
    },
  });
}
