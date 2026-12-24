"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "./client";
import { ApiError } from "./jobs";
import type { components } from "./schema";

export type Mensagem = components["schemas"]["MensagemResponse"];
export type CaixaAtendimento = components["schemas"]["CaixaResponse"];
export type TipoMensagem = "ELOGIO" | "RECLAMACAO" | "SUGESTAO" | "BUG";
export type StatusMensagem = "NOVA" | "RESPONDIDA" | "RESOLVIDA";

export const TIPOS: { valor: TipoMensagem; rotulo: string }[] = [
  { valor: "ELOGIO", rotulo: "Elogio" },
  { valor: "RECLAMACAO", rotulo: "Reclamação" },
  { valor: "SUGESTAO", rotulo: "Sugestão de melhoria" },
  { valor: "BUG", rotulo: "Algo não funcionou (bug)" },
];

export const STATUS: Record<StatusMensagem, string> = {
  NOVA: "Aguardando resposta",
  RESPONDIDA: "Respondida",
  RESOLVIDA: "Resolvida",
};

export function rotuloTipo(tipo: string | undefined) {
  return TIPOS.find((t) => t.valor === tipo)?.rotulo ?? tipo ?? "";
}

function erro(error: unknown, status: number, fallback: string) {
  const message =
    error && typeof error === "object" && "message" in error && typeof error.message === "string"
      ? error.message
      : fallback;
  return new ApiError(message, status);
}

/** Mensagens que o jogador mandou, com as respostas. */
export function useMinhasMensagens() {
  return useQuery({
    queryKey: ["mensagens", "minhas"],
    queryFn: async (): Promise<Mensagem[]> => {
      const { data, error, response } = await api.GET("/api/v1/me/mensagens");
      if (!data) {
        throw erro(error, response.status, "Não foi possível carregar suas mensagens.");
      }
      return data;
    },
  });
}

export function useEnviarMensagem() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: async (body: { tipo: TipoMensagem; texto: string; pagina?: string }): Promise<Mensagem> => {
      const { data, error, response } = await api.POST("/api/v1/me/mensagens", { body });
      if (!data) {
        throw erro(error, response.status, "Não foi possível enviar a mensagem.");
      }
      return data;
    },
    onSuccess: () => client.invalidateQueries({ queryKey: ["mensagens", "minhas"] }),
  });
}

/** Caixa de entrada da administração; sem status, as últimas 100. */
export function useCaixaDeEntrada(status: StatusMensagem | "") {
  return useQuery({
    queryKey: ["admin", "mensagens", status],
    retry: false,
    queryFn: async (): Promise<Mensagem[]> => {
      const { data, error, response } = await api.GET("/api/v1/admin/mensagens", {
        params: { query: status ? { status } : {} },
      });
      if (!data) {
        throw erro(error, response.status, "Não foi possível carregar as mensagens.");
      }
      return data;
    },
  });
}

export function useResumoCaixa() {
  return useQuery({
    queryKey: ["admin", "mensagens", "resumo"],
    retry: false,
    queryFn: async (): Promise<CaixaAtendimento> => {
      const { data, error, response } = await api.GET("/api/v1/admin/mensagens/resumo");
      if (!data) {
        throw erro(error, response.status, "Não foi possível carregar o resumo das mensagens.");
      }
      return data;
    },
  });
}

/** Responder e mudar o andamento de uma mensagem. */
export function useAtenderMensagem() {
  const client = useQueryClient();
  const pronto = () => client.invalidateQueries({ queryKey: ["admin", "mensagens"] });
  const responder = useMutation({
    mutationFn: async ({ id, texto }: { id: number; texto: string }): Promise<Mensagem> => {
      const { data, error, response } = await api.POST("/api/v1/admin/mensagens/{id}/resposta", {
        params: { path: { id } },
        body: { texto },
      });
      if (!data) {
        throw erro(error, response.status, "Não foi possível responder.");
      }
      return data;
    },
    onSuccess: pronto,
  });
  const mudarStatus = useMutation({
    mutationFn: async ({ id, status }: { id: number; status: StatusMensagem }): Promise<Mensagem> => {
      const { data, error, response } = await api.PUT("/api/v1/admin/mensagens/{id}/status", {
        params: { path: { id } },
        body: { status },
      });
      if (!data) {
        throw erro(error, response.status, "Não foi possível mudar a situação.");
      }
      return data;
    },
    onSuccess: pronto,
  });
  return { responder, mudarStatus };
}

/** Quanto tempo falta (ou passou) do prazo de 5 dias para responder. */
export function prazo(criadaEm: string | undefined, agora = Date.now()) {
  if (!criadaEm) {
    return "";
  }
  const restante = new Date(criadaEm).getTime() + 5 * 24 * 3600_000 - agora;
  const dias = Math.ceil(Math.abs(restante) / (24 * 3600_000));
  if (restante < 0) {
    return `Prazo vencido há ${dias} ${dias === 1 ? "dia" : "dias"}`;
  }
  return `Faltam ${dias} ${dias === 1 ? "dia" : "dias"} do prazo`;
}
