"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type { Position } from "@/lib/labels";
import { api, csrfToken } from "./client";
import type { components } from "./schema";

export type Me = components["schemas"]["MeResponse"];
export type Painel = components["schemas"]["PainelResponse"];
export { POSITION_LABELS } from "@/lib/labels";

/** Jogador logado, ou null sem sessão. */
export function useMe() {
  return useQuery({
    queryKey: ["me"],
    queryFn: async (): Promise<Me | null> => {
      const { data, response } = await api.GET("/api/v1/me");
      if (response.status === 401) {
        return null;
      }
      if (!data) {
        throw new Error(`Falha ao carregar a conta (${response.status}).`);
      }
      return data;
    },
    retry: false,
  });
}

/** Focos com metas conferidas, notas por área, último Raio-X e últimas partidas. */
export function usePainel(enabled: boolean) {
  return useQuery({
    queryKey: ["painel"],
    enabled,
    queryFn: async (): Promise<Painel> => {
      const { data, response } = await api.GET("/api/v1/me/painel");
      if (!data) {
        throw new Error(`Falha ao carregar o painel (${response.status}).`);
      }
      return data;
    },
  });
}

/** Salva a posição principal que o jogador informou (nunca deduzida). */
export function useChangePosition() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: async (position: Position) => {
      const { response } = await api.PUT("/api/v1/me/posicao", { body: { position } });
      if (!response.ok) {
        throw new Error(`Falha ao salvar a posição (${response.status}).`);
      }
      return position;
    },
    onSuccess: (position) => {
      client.setQueryData<Me | null>(["me"], (me) => (me ? { ...me, position } : me));
      return client.invalidateQueries({ queryKey: ["painel"] });
    },
  });
}

export function useLogout() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: async () => {
      // O logout não está no contrato OpenAPI (é do Spring Security), então vai por fetch.
      const token = csrfToken();
      await fetch("/api/v1/auth/logout", {
        method: "POST",
        credentials: "same-origin",
        headers: token ? { "X-XSRF-TOKEN": token } : {},
      });
    },
    onSuccess: () => {
      client.setQueryData(["me"], null);
      client.removeQueries({ queryKey: ["painel"] });
    },
  });
}

/** Apaga todos os dados da conta no app e encerra a sessão. */
export function useDeleteAccount() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: async () => {
      const { response } = await api.DELETE("/api/v1/me/conta");
      if (!response.ok) {
        throw new Error(`Não foi possível excluir a conta (${response.status}).`);
      }
    },
    onSuccess: () => {
      client.clear();
      client.setQueryData(["me"], null);
    },
  });
}
