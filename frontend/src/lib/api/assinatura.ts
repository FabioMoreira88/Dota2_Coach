"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { lerOrigem } from "@/lib/origem";
import { api } from "./client";
import { ApiError } from "./jobs";
import type { components } from "./schema";

export type Assinatura = components["schemas"]["AssinaturaResponse"];
export type Oferta = components["schemas"]["CheckoutRequest"]["oferta"];
export type SituacaoTermos = components["schemas"]["TermosResponse"];

/** Se a conta já aceitou a versão atual dos termos (com os 18 anos), exigida para assinar. */
export function useTermos(enabled = true) {
  return useQuery({
    queryKey: ["termos"],
    enabled,
    queryFn: async (): Promise<SituacaoTermos> => {
      const { data, response } = await api.GET("/api/v1/me/termos");
      if (!data) {
        throw new Error(`Falha ao carregar os termos (${response.status}).`);
      }
      return data;
    },
  });
}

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

/**
 * Abre o pagamento da Stripe para a oferta escolhida. Com {@code aceitarTermos}, grava antes o aceite dos termos na
 * versão lida, com a confirmação dos 18 anos.
 */
export function useAssinar() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: async ({ oferta, aceitarTermos }: { oferta: Oferta; aceitarTermos?: string }) => {
      if (aceitarTermos) {
        const aceite = await api.POST("/api/v1/me/termos", {
          body: { versao: aceitarTermos, maiorIdade: true },
        });
        if (!aceite.data) {
          throw mensagem(aceite.error, aceite.response.status, "Não foi possível registrar o aceite dos termos.");
        }
        client.setQueryData(["termos"], aceite.data);
      }
      const { data, error, response } = await api.POST("/api/v1/me/assinatura/checkout", {
        body: { oferta, origem: lerOrigem() },
      });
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

/** Direito de arrependimento: cancela na hora e devolve o pagamento (só nos 7 primeiros dias). */
export function useReembolso() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: async (): Promise<Assinatura> => {
      const { data, error, response } = await api.POST("/api/v1/me/assinatura/reembolso");
      if (!data) {
        throw mensagem(error, response.status, "Não foi possível pedir o reembolso.");
      }
      return data;
    },
    onSuccess: (data) => {
      client.setQueryData(["assinatura"], data);
      return client.invalidateQueries({ queryKey: ["uso-ia"] });
    },
  });
}
