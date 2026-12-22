"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import type { Position } from "@/lib/labels";
import { api } from "./client";
import type { components } from "./schema";

export type Job = components["schemas"]["JobResponse"];
export type AiUsage = components["schemas"]["AiUsageResponse"];

/** Erro com a mensagem que a API escreveu para o jogador (limite, tarefa em andamento...). */
export class ApiError extends Error {
  constructor(
    message: string,
    readonly status: number,
  ) {
    super(message);
  }
}

function apiError(error: unknown, response: Response, fallback: string) {
  const message =
    error && typeof error === "object" && "message" in error && typeof error.message === "string"
      ? error.message
      : fallback;
  return new ApiError(message, response.status);
}

export function isActive(job: Job | undefined | null) {
  return job?.status === "QUEUED" || job?.status === "RUNNING";
}

/** Usos do coach que restam agora para o diagnóstico do Raio-X ou para o comentário de partida. */
export function aiRemaining(usage: AiUsage | undefined, kind: "diagnosis" | "comment"): number | undefined {
  return kind === "diagnosis" ? usage?.diagnosisRemaining : usage?.commentRemaining;
}

/**
 * Texto ao lado da opção do coach: quantos usos restam, ou qual limite acabou (o do plano no mês ou o do dia).
 * Vazio enquanto o uso não carregou.
 */
export function aiUsageNote(usage: AiUsage | undefined, kind: "diagnosis" | "comment"): string {
  const remaining = aiRemaining(usage, kind);
  if (usage == null || remaining == null) {
    return "";
  }
  if (remaining > 0) {
    return `(usa 1 dos ${remaining} que restam)`;
  }
  const limit = kind === "diagnosis" ? usage.diagnosisMonthlyLimit : usage.commentMonthlyLimit;
  const used = kind === "diagnosis" ? usage.diagnosesThisMonth : usage.commentsThisMonth;
  if (limit === 0) {
    return "(faz parte do Pro)";
  }
  if (usage.firstWeekUntil && (used ?? 0) >= (limit ?? Infinity)) {
    return "(limite da primeira semana)";
  }
  const monthly = (used ?? 0) >= (limit ?? Infinity);
  return monthly ? `(limite do plano ${usage.planName} neste mês)` : "(limite de hoje atingido)";
}

/** Se os Raio-X do mês do plano já acabaram. */
export function xrayLimitReached(usage: AiUsage | undefined): boolean {
  return usage?.xrayMonthlyLimit != null && (usage.xraysThisMonth ?? 0) >= usage.xrayMonthlyLimit;
}

/** Plano da conta e quanto dele já foi usado: o coach (IA paga) no dia e no mês, e os Raio-X do mês. */
export function useAiUsage(enabled = true) {
  return useQuery({
    queryKey: ["uso-ia"],
    enabled,
    queryFn: async (): Promise<AiUsage> => {
      const { data, response } = await api.GET("/api/v1/me/uso-ia");
      if (!data) {
        throw new Error(`Falha ao carregar o uso da IA (${response.status}).`);
      }
      return data;
    },
  });
}

/** Últimos jobs, para retomar o andamento depois de recarregar a página. */
export function useRecentJobs(enabled = true) {
  return useQuery({
    queryKey: ["jobs"],
    enabled,
    queryFn: async (): Promise<Job[]> => {
      const { data, response } = await api.GET("/api/v1/me/jobs");
      if (!data) {
        throw new Error(`Falha ao carregar as tarefas (${response.status}).`);
      }
      return data;
    },
  });
}

/** Acompanha um job a cada 2 segundos até ele terminar. */
export function useJob(id: number | undefined) {
  const client = useQueryClient();
  return useQuery({
    queryKey: ["job", id],
    enabled: id != null,
    queryFn: async (): Promise<Job> => {
      const { data, response } = await api.GET("/api/v1/jobs/{id}", { params: { path: { id: id! } } });
      if (!data) {
        throw new Error(`Falha ao acompanhar a tarefa (${response.status}).`);
      }
      if (!isActive(data)) {
        // Terminou: o que a tarefa gerou aparece no painel, nas listas e no uso da IA.
        await Promise.all(
          ["painel", "raio-x", "partidas", "uso-ia", "jobs", "evolucao"].map((key) =>
            client.invalidateQueries({ queryKey: [key] }),
          ),
        );
      }
      return data;
    },
    refetchInterval: (query) => (isActive(query.state.data) || !query.state.data ? 2000 : false),
  });
}

function useStart<T>(start: (input: T) => Promise<Job>) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: start,
    onSuccess: (job) => {
      client.setQueryData(["job", job.id], job);
      return Promise.all([
        client.invalidateQueries({ queryKey: ["jobs"] }),
        client.invalidateQueries({ queryKey: ["uso-ia"] }),
      ]);
    },
  });
}

export function useStartXRay() {
  return useStart(async ({ diagnose }: { diagnose: boolean }) => {
    const { data, error, response } = await api.POST("/api/v1/me/raio-x", { body: { diagnose } });
    if (!data) {
      throw apiError(error, response, "Não foi possível começar o Raio-X.");
    }
    return data;
  });
}

export function useStartMatch() {
  return useStart(
    async ({ matchId, position, comment }: { matchId: number; position?: Position; comment: boolean }) => {
      const { data, error, response } = await api.POST("/api/v1/me/partidas/{matchId}/analise", {
        params: { path: { matchId } },
        body: { position, comment },
      });
      if (!data) {
        throw apiError(error, response, "Não foi possível começar a análise.");
      }
      return data;
    },
  );
}
