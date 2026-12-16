"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "./client";
import type { components } from "./schema";

export type RecordingStatus = components["schemas"]["RecordingStatusResponse"];
export type RecorderDevice = components["schemas"]["RecorderDeviceResponse"];

/** Modo desenvolvedor: o navegador baixa direto; o token do GSI vai só no arquivo, nunca na tela. */
export const CONFIG_DOWNLOAD_URL = "/api/v1/gravacao/configuracao";

/** Onde o instalador do app de gravação está publicado; vazio enquanto não houver um. */
export const RECORDER_DOWNLOAD_URL = process.env.NEXT_PUBLIC_RECORDER_DOWNLOAD_URL ?? "";

/** Situação da gravação da conta, atualizada sozinha (mais rápido durante o teste da integração). */
export function useRecordingStatus(fast = false) {
  return useQuery({
    queryKey: ["gravacao", "status"],
    refetchInterval: fast ? 3_000 : 15_000,
    queryFn: async (): Promise<RecordingStatus> => {
      const { data, response } = await api.GET("/api/v1/gravacao");
      if (!data) {
        throw new Error(`Falha ao carregar a gravação (${response.status}).`);
      }
      return data;
    },
  });
}

export function useRecorderDevices() {
  return useQuery({
    queryKey: ["gravacao", "aparelhos"],
    queryFn: async (): Promise<RecorderDevice[]> => {
      const { data, response } = await api.GET("/api/v1/gravacao/aparelhos");
      if (!data) {
        throw new Error(`Falha ao carregar os aparelhos (${response.status}).`);
      }
      return data;
    },
  });
}

/** Mensagem do servidor para o código errado ou expirado. */
export const CODE_NOT_FOUND = "Código não encontrado ou expirado. Confira no app e tente de novo.";

/** Confirma o código que o app de gravação mostra. */
export function usePairRecorder() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: async (code: string) => {
      const { response } = await api.POST("/api/v1/gravacao/parear", { body: { code } });
      if (response.status === 404) {
        throw new Error(CODE_NOT_FOUND);
      }
      if (!response.ok) {
        throw new Error(`Não foi possível conectar (${response.status}).`);
      }
    },
    onSuccess: () => client.invalidateQueries({ queryKey: ["gravacao"] }),
  });
}

/** Desconecta um aparelho: o app dele para de enviar. */
export function useRevokeRecorder() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: async (id: number) => {
      const { response } = await api.DELETE("/api/v1/gravacao/aparelhos/{id}", { params: { path: { id } } });
      if (!response.ok) {
        throw new Error(`Não foi possível desconectar (${response.status}).`);
      }
    },
    onSuccess: () => client.invalidateQueries({ queryKey: ["gravacao"] }),
  });
}

/** Deixa o código como o app mostra: 6 letras e números, com traço no meio. */
export function formatCode(typed: string) {
  const clean = typed
    .toUpperCase()
    .replace(/[^A-Z0-9]/g, "")
    .slice(0, 6);
  return clean.length > 3 ? `${clean.slice(0, 3)}-${clean.slice(3)}` : clean;
}
