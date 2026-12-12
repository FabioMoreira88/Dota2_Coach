"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api, csrfToken } from "./client";
import type { components } from "./schema";

export type Me = components["schemas"]["MeResponse"];
export type Position = NonNullable<Me["position"]>;

export const POSITION_LABELS: Record<Position, string> = {
  CARRY: "Carry (posição 1)",
  MID: "Meio (posição 2)",
  OFFLANE: "Offlane (posição 3)",
  SOFT_SUPPORT: "Suporte (posição 4)",
  HARD_SUPPORT: "Suporte (posição 5)",
};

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
    onSuccess: () => client.setQueryData(["me"], null),
  });
}
