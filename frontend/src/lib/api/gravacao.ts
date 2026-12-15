"use client";

import { useQuery } from "@tanstack/react-query";
import { api } from "./client";
import type { components } from "./schema";

export type RecordingStatus = components["schemas"]["RecordingStatusResponse"];

/** O navegador baixa direto: o token do GSI vai só no arquivo, nunca na tela. */
export const CONFIG_DOWNLOAD_URL = "/api/v1/gravacao/configuracao";

/** Situação do gravador, atualizada sozinha enquanto a página está aberta. */
export function useRecordingStatus(enabled = true) {
  return useQuery({
    queryKey: ["gravacao", "status"],
    enabled,
    refetchInterval: 15_000,
    queryFn: async (): Promise<RecordingStatus> => {
      const { data, response } = await api.GET("/api/v1/gravacao");
      if (!data) {
        throw new Error(`Falha ao carregar a gravação (${response.status}).`);
      }
      return data;
    },
  });
}
