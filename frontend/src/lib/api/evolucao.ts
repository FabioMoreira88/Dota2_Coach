"use client";

import { useQuery } from "@tanstack/react-query";
import { api } from "./client";
import type { components } from "./schema";

export type Evolution = components["schemas"]["EvolutionResponse"];

export function useEvolution(enabled = true) {
  return useQuery({
    queryKey: ["evolucao"],
    enabled,
    queryFn: async (): Promise<Evolution> => {
      const { data, response } = await api.GET("/api/v1/me/evolucao");
      if (!data) {
        throw new Error(`Falha ao carregar a evolução (${response.status}).`);
      }
      return data;
    },
  });
}
