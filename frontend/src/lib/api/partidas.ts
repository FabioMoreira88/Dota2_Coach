"use client";

import { useQuery } from "@tanstack/react-query";
import { api } from "./client";
import type { components } from "./schema";

export type RecentMatch = components["schemas"]["RecentMatchResponse"];
export type MatchReviewDetail = components["schemas"]["MatchReviewDetailResponse"];

/** Partidas recentes da OpenDota, marcando as que já têm análise. */
export function useRecentMatches(enabled = true) {
  return useQuery({
    queryKey: ["partidas", "recentes"],
    enabled,
    queryFn: async (): Promise<RecentMatch[]> => {
      const { data, response } = await api.GET("/api/v1/me/partidas");
      if (!data) {
        throw new Error(`Falha ao carregar as partidas (${response.status}).`);
      }
      return data;
    },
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
