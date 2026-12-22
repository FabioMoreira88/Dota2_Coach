"use client";

import { useQuery } from "@tanstack/react-query";
import { api } from "./client";
import type { components } from "./schema";

export type HeroCard = components["schemas"]["HeroCard"];
export type HeroDetail = components["schemas"]["HeroDetail"];
export type HeroAbility = components["schemas"]["HeroAbility"];
export type ItemCard = components["schemas"]["ItemCard"];
export type ItemDetail = components["schemas"]["ItemDetail"];
export type AbilityInteraction = components["schemas"]["AbilityInteraction"];
export type AbilityInteractions = components["schemas"]["AbilityInteractions"];

/** Heróis e itens só mudam com patch: carregam uma vez por sessão. */
const PATCH = { staleTime: Infinity, gcTime: Infinity } as const;

/** Todos os heróis do jogo, para a grade da aba Jogo. */
export function useGameHeroes() {
  return useQuery({
    queryKey: ["jogo", "herois"],
    ...PATCH,
    queryFn: async (): Promise<HeroCard[]> => {
      const { data, response } = await api.GET("/api/v1/jogo/herois");
      if (!data) {
        throw new Error(`Falha ao carregar os heróis (${response.status}).`);
      }
      return data;
    },
  });
}

/** Página de um herói: atributos, skills e talentos. */
export function useGameHero(heroId: number) {
  return useQuery({
    queryKey: ["jogo", "heroi", heroId],
    enabled: Number.isFinite(heroId) && heroId > 0,
    ...PATCH,
    queryFn: async (): Promise<HeroDetail> => {
      const { data, response } = await api.GET("/api/v1/jogo/herois/{heroId}", {
        params: { path: { heroId } },
      });
      if (!data) {
        throw new Error(response.status === 404 ? "Herói não encontrado." : `Falha ao carregar (${response.status}).`);
      }
      return data;
    },
  });
}

/** Todos os itens do jogo, para a grade da aba Jogo. */
export function useGameItems() {
  return useQuery({
    queryKey: ["jogo", "itens"],
    ...PATCH,
    queryFn: async (): Promise<ItemCard[]> => {
      const { data, response } = await api.GET("/api/v1/jogo/itens");
      if (!data) {
        throw new Error(`Falha ao carregar os itens (${response.status}).`);
      }
      return data;
    },
  });
}

/** Página de um item: bônus, texto e receita. */
export function useGameItem(itemId: number) {
  return useQuery({
    queryKey: ["jogo", "item", itemId],
    enabled: Number.isFinite(itemId) && itemId > 0,
    ...PATCH,
    queryFn: async (): Promise<ItemDetail> => {
      const { data, response } = await api.GET("/api/v1/jogo/itens/{itemId}", {
        params: { path: { itemId } },
      });
      if (!data) {
        throw new Error(response.status === 404 ? "Item não encontrado." : `Falha ao carregar (${response.status}).`);
      }
      return data;
    },
  });
}

export type HeroMatchups = components["schemas"]["HeroMatchupsView"];

/** Adversários, aliados e vitória por item do herói, nas partidas públicas recentes. */
export function useHeroMatchups(heroId: number) {
  return useQuery({
    queryKey: ["jogo", "heroi", heroId, "confrontos"],
    enabled: Number.isFinite(heroId) && heroId > 0,
    staleTime: 60 * 60 * 1000,
    queryFn: async (): Promise<HeroMatchups> => {
      const { data, response } = await api.GET("/api/v1/jogo/herois/{heroId}/confrontos", {
        params: { path: { heroId } },
      });
      if (!data) {
        throw new Error(`Falha ao carregar os confrontos (${response.status}).`);
      }
      return data;
    },
  });
}

export type HeroHistory = components["schemas"]["HeroHistory"];
export type PatchChange = components["schemas"]["PatchChange"];

/** Quantas mudanças o herói teve em cada patch desde o 7.06d. Só muda com patch. */
export function useHeroHistory(heroId: number) {
  return useQuery({
    queryKey: ["jogo", "heroi", heroId, "historia"],
    enabled: Number.isFinite(heroId) && heroId > 0,
    ...PATCH,
    queryFn: async (): Promise<HeroHistory> => {
      const { data, response } = await api.GET("/api/v1/jogo/herois/{heroId}/historia", {
        params: { path: { heroId } },
      });
      if (!data) {
        throw new Error(`Falha ao carregar a história do herói (${response.status}).`);
      }
      return data;
    },
  });
}

export type HeroComparison = components["schemas"]["HeroComparison"];

/** Suas últimas partidas com o herói comparadas com os percentis públicos dele. */
export function useHeroComparison(heroId: number) {
  return useQuery({
    queryKey: ["me", "heroi", heroId, "comparacao"],
    enabled: Number.isFinite(heroId) && heroId > 0,
    staleTime: 10 * 60 * 1000,
    queryFn: async (): Promise<HeroComparison> => {
      const { data, response } = await api.GET("/api/v1/me/herois/{heroId}/comparacao", {
        params: { path: { heroId } },
      });
      if (!data) {
        throw new Error(`Falha ao carregar a comparação (${response.status}).`);
      }
      return data;
    },
  });
}

/**
 * Todas as skills de herói com o que atravessa BKB e o que se dissipa. Na primeira vez o backend monta a tabela em
 * segundo plano: enquanto não fica pronta, a tela pergunta de novo a cada 2 segundos.
 */
export function useAbilityInteractions() {
  return useQuery({
    queryKey: ["jogo", "skills"],
    ...PATCH,
    refetchInterval: (q) => (q.state.data && !q.state.data.ready ? 2000 : false),
    queryFn: async (): Promise<AbilityInteractions> => {
      const { data, response } = await api.GET("/api/v1/jogo/skills");
      if (!data) {
        throw new Error(`Falha ao carregar as skills (${response.status}).`);
      }
      return data;
    },
  });
}

export type ProBuilds = components["schemas"]["ProBuilds"];

/** Ordem de skills e builds dos profissionais nas partidas recentes com o herói. */
export function useProBuilds(heroId: number) {
  return useQuery({
    queryKey: ["jogo", "heroi", heroId, "profissionais"],
    enabled: Number.isFinite(heroId) && heroId > 0,
    staleTime: 60 * 60 * 1000,
    queryFn: async (): Promise<ProBuilds> => {
      const { data, response } = await api.GET("/api/v1/jogo/herois/{heroId}/profissionais", {
        params: { path: { heroId } },
      });
      if (!data) {
        throw new Error(`Falha ao carregar as builds dos profissionais (${response.status}).`);
      }
      return data;
    },
  });
}
