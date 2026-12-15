"use client";

import { useQuery } from "@tanstack/react-query";
import { api } from "./client";
import type { components } from "./schema";

export type MyHero = components["schemas"]["MyHeroResponse"];

/** Heróis que o jogador já jogou, com o ranking da OpenDota e as análises feitas no app. */
export function useMyHeroes(enabled = true) {
  return useQuery({
    queryKey: ["herois"],
    enabled,
    queryFn: async (): Promise<MyHero[]> => {
      const { data, response } = await api.GET("/api/v1/me/herois");
      if (!data) {
        throw new Error(`Falha ao carregar os heróis (${response.status}).`);
      }
      return data;
    },
  });
}
