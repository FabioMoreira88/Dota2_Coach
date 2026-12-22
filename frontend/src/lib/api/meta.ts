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

export type HeroMovers = components["schemas"]["HeroMovers"];
export type Mover = components["schemas"]["Mover"];

/** Heróis cuja vitória mais mudou desde o patch anterior e nos últimos dias. */
export function useHeroMovers() {
  return useQuery({
    queryKey: ["constantes", "meta", "tendencias"],
    staleTime: 60 * 60 * 1000,
    queryFn: async (): Promise<HeroMovers> => {
      const { data, response } = await api.GET("/api/v1/constantes/meta/tendencias");
      if (!data) {
        throw new Error(`Falha ao carregar quem subiu e quem caiu (${response.status}).`);
      }
      return data;
    },
  });
}
