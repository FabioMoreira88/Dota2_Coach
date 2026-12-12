"use client";

import { useInfiniteQuery, useQuery } from "@tanstack/react-query";
import { api } from "./client";
import type { components } from "./schema";

export type RecentMatch = components["schemas"]["RecentMatchResponse"];
export type MatchReviewDetail = components["schemas"]["MatchReviewDetailResponse"];

/** Quantas partidas o servidor manda por página. */
export const PAGE_SIZE = 20;
/** Última página que o servidor aceita (contando da 0). */
const MAX_PAGE = 24;

/** Partidas da OpenDota em páginas de 20, da mais recente para a mais antiga, marcando as que já têm análise. */
export function useRecentMatches(enabled = true) {
  return useInfiniteQuery({
    queryKey: ["partidas", "recentes"],
    enabled,
    initialPageParam: 0,
    queryFn: async ({ pageParam }): Promise<RecentMatch[]> => {
      const { data, response } = await api.GET("/api/v1/me/partidas", {
        params: { query: { pagina: pageParam } },
      });
      if (!data) {
        throw new Error(`Falha ao carregar as partidas (${response.status}).`);
      }
      return data;
    },
    getNextPageParam: (last, pages) =>
      last.length === PAGE_SIZE && pages.length <= MAX_PAGE ? pages.length : undefined,
  });
}

/** Análise mais recente de uma partida; null se ainda não foi analisada. */
export function useMatchReview(matchId: number, enabled = true) {
  return useQuery({
    queryKey: ["partidas", "analise", matchId],
    enabled,
    queryFn: async (): Promise<MatchReviewDetail | null> => {
      const { data, response } = await api.GET("/api/v1/me/partidas/{matchId}/analise", {
        params: { path: { matchId } },
      });
      if (response.status === 404) {
        return null;
      }
      if (!data) {
        throw new Error(`Falha ao carregar a análise (${response.status}).`);
      }
      return data;
    },
  });
}
