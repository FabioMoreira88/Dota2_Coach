"use client";

import { useQuery } from "@tanstack/react-query";
import { api } from "./client";
import type { components } from "./schema";

type GameConstant = components["schemas"]["GameConstant"];

/** Busca de heróis e itens pelo id ou pelo nome em inglês (as análises salvas guardam o nome). */
export type GameLookup = {
  hero: (idOrName: number | string | null | undefined) => GameConstant | undefined;
  item: (idOrName: number | string | null | undefined) => GameConstant | undefined;
  heroes: GameConstant[];
  items: GameConstant[];
};

function index(list: GameConstant[] = []) {
  const byId = new Map<number, GameConstant>();
  const byName = new Map<string, GameConstant>();
  for (const c of list) {
    if (c.id != null) byId.set(c.id, c);
    if (c.name && !byName.has(c.name.toLowerCase())) byName.set(c.name.toLowerCase(), c);
  }
  return (idOrName: number | string | null | undefined) =>
    idOrName == null
      ? undefined
      : typeof idOrName === "number"
        ? byId.get(idOrName)
        : byName.get(idOrName.toLowerCase());
}

/** Heróis e itens do jogo, que só mudam com patch: carrega uma vez por sessão. */
export function useGameConstants() {
  return useQuery({
    queryKey: ["constantes"],
    staleTime: Infinity,
    gcTime: Infinity,
    queryFn: async (): Promise<GameLookup> => {
      const { data, response } = await api.GET("/api/v1/constantes");
      if (!data) {
        throw new Error(`Falha ao carregar heróis e itens (${response.status}).`);
      }
      return { hero: index(data.heroes), item: index(data.items), heroes: data.heroes ?? [], items: data.items ?? [] };
    },
  });
}

export type HeroItemBuild = components["schemas"]["HeroItemBuild"];

/** Itens mais comprados no herói nas partidas públicas, por fase. */
export function useHeroItems(heroId: number | undefined) {
  return useQuery({
    queryKey: ["constantes", "herois", heroId, "itens"],
    enabled: heroId != null,
    staleTime: 60 * 60 * 1000,
    queryFn: async (): Promise<HeroItemBuild> => {
      const { data, response } = await api.GET("/api/v1/constantes/herois/{heroId}/itens", {
        params: { path: { heroId: heroId! } },
      });
      if (!data) {
        throw new Error(`Falha ao carregar os itens do herói (${response.status}).`);
      }
      return data;
    },
  });
}
