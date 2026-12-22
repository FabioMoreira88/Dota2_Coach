"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type { Assinatura } from "./assinatura";
import { api } from "./client";
import { ApiError } from "./jobs";
import type { components } from "./schema";

export type ResumoAdmin = components["schemas"]["AdminResumoResponse"];
export type PlanoPago = "PRO" | "FUNDADOR";

function erro(error: unknown, status: number, fallback: string) {
  const message =
    error && typeof error === "object" && "message" in error && typeof error.message === "string"
      ? error.message
      : fallback;
  return new ApiError(message, status);
}

/** Números do lançamento. Quem não está na lista de administração recebe 403. */
export function useResumoAdmin() {
  return useQuery({
    queryKey: ["admin", "resumo"],
    retry: false,
    queryFn: async (): Promise<ResumoAdmin> => {
      const { data, error, response } = await api.GET("/api/v1/admin/resumo");
      if (!data) {
        throw erro(error, response.status, `Falha ao carregar o resumo (${response.status}).`);
      }
      return data;
    },
  });
}

/** Busca, dá ou tira o plano de uma conta. */
export function useContaAdmin() {
  const client = useQueryClient();
  const pronto = () => client.invalidateQueries({ queryKey: ["admin", "resumo"] });
  const buscar = useMutation({
    mutationFn: async (accountId: number): Promise<Assinatura> => {
      const { data, error, response } = await api.GET("/api/v1/admin/contas/{accountId}/assinatura", {
        params: { path: { accountId } },
      });
      if (!data) {
        throw erro(error, response.status, "Não foi possível buscar a conta.");
      }
      return data;
    },
  });
  const conceder = useMutation({
    mutationFn: async ({ accountId, plano, dias }: { accountId: number; plano: PlanoPago; dias: number }) => {
      const { data, error, response } = await api.PUT("/api/v1/admin/contas/{accountId}/assinatura", {
        params: { path: { accountId } },
        body: { plano, dias },
      });
      if (!data) {
        throw erro(error, response.status, "Não foi possível dar o plano.");
      }
      return data;
    },
    onSuccess: pronto,
  });
  const revogar = useMutation({
    mutationFn: async (accountId: number): Promise<Assinatura> => {
      const { data, error, response } = await api.DELETE("/api/v1/admin/contas/{accountId}/assinatura", {
        params: { path: { accountId } },
      });
      if (!data) {
        throw erro(error, response.status, "Não foi possível tirar o plano.");
      }
      return data;
    },
    onSuccess: pronto,
  });
  return { buscar, conceder, revogar };
}
