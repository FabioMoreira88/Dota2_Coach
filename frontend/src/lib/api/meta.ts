"use client";

import { useQuery } from "@tanstack/react-query";
import { api } from "./client";
import type { components } from "./schema";

export type CurrentMeta = components["schemas"]["CurrentMeta"];
export type HeroStats = components["schemas"]["HeroStats"];

/** Meta do patch atual pela OpenDota: o backend guarda por algumas horas, então a tela também. */
export function useMeta() {
  return useQuery({
    queryKey: ["constantes", "meta"],
    staleTime: 60 * 60 * 1000,
    queryFn: async (): Promise<CurrentMeta> => {
      const { data, response } = await api.GET("/api/v1/constantes/meta");
      if (!data) {
        throw new Error(`Falha ao carregar o meta (${response.status}).`);
      }
      return data;
    },
  });
}
