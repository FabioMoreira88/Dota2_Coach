"use client";

import { useQuery } from "@tanstack/react-query";
import { api } from "./client";
import type { components } from "./schema";

export type XRaySummary = components["schemas"]["XRaySummaryResponse"];
export type XRayDetail = components["schemas"]["XRayDetailResponse"];

/** Raio-X da conta, do mais recente para o mais antigo. */
export function useXRays(enabled: boolean) {
  return useQuery({
    queryKey: ["raio-x"],
    enabled,
    queryFn: async (): Promise<XRaySummary[]> => {
      const { data, response } = await api.GET("/api/v1/me/raio-x");
      if (!data) {
        throw new Error(`Falha ao carregar os Raio-X (${response.status}).`);
      }
      return data;
    },
  });
}

/** Um Raio-X com o relatório e o diagnóstico; null se não existe nesta conta. */
export function useXRay(id: number, enabled: boolean) {
  return useQuery({
    queryKey: ["raio-x", id],
    enabled,
    queryFn: async (): Promise<XRayDetail | null> => {
      const { data, response } = await api.GET("/api/v1/me/raio-x/{id}", { params: { path: { id } } });
      if (response.status === 404) {
        return null;
      }
      if (!data) {
        throw new Error(`Falha ao carregar o Raio-X (${response.status}).`);
      }
      return data;
    },
  });
}
