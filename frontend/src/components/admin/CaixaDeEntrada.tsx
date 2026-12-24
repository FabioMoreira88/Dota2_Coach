"use client";

import { useState } from "react";
import { dataCurta } from "@/components/assinatura/MinhaAssinatura";
import { Card } from "@/components/ui/Card";
import {
  type Mensagem,
  STATUS,
  type StatusMensagem,
  TIPOS,
  prazo,
  rotuloTipo,
  useAtenderMensagem,
  useCaixaDeEntrada,
  useResumoCaixa,
} from "@/lib/api/atendimento";

/** Mensagens do Fale conosco: a lei pede resposta em até 5 dias (Decreto 7.962/2013). */
export function CaixaDeEntrada() {
  const [status, setStatus] = useState<StatusMensagem | "">("NOVA");
  const [tipo, setTipo] = useState("");
  const resumo = useResumoCaixa();
  const caixa = useCaixaDeEntrada(status);
  const lista = (caixa.data ?? []).filter((m) => !tipo || m.tipo === tipo);

  return (
    <Card title="Fale conosco">
      <p className="mb-3 text-sm">
        <strong>{resumo.data?.novas ?? 0}</strong> sem resposta
        {resumo.data?.atrasadas ? (
          <span className="text-bad">
            {" "}
            · <strong>{resumo.data.atrasadas}</strong> passaram do prazo de 5 dias
          </span>
        ) : null}
      </p>
      <div className="mb-3 flex flex-wrap gap-2 text-sm">
        <label className="flex flex-col gap-1">
          Situação
          <select
            value={status}
            onChange={(e) => setStatus(e.target.value as StatusMensagem | "")}
            className="rounded border border-border bg-background px-2 py-1.5"
          >
            <option value="NOVA">Novas</option>
            <option value="RESPONDIDA">Respondidas</option>
            <option value="RESOLVIDA">Resolvidas</option>
            <option value="">Todas (últimas 100)</option>
          </select>
        </label>
        <label className="flex flex-col gap-1">
          Tipo
          <select
            value={tipo}
            onChange={(e) => setTipo(e.target.value)}
            className="rounded border border-border bg-background px-2 py-1.5"
          >
            <option value="">Todos</option>
            {TIPOS.map((t) => (
              <option key={t.valor} value={t.valor}>
                {t.rotulo}
              </option>
            ))}
          </select>
        </label>
      </div>
      {caixa.isPending && <p className="text-sm text-muted">Carregando…</p>}
      {caixa.error && <p role="alert">{caixa.error.message}</p>}
      {caixa.data && lista.length === 0 && <p className="text-sm text-muted">Nenhuma mensagem aqui.</p>}
      <ul className="space-y-3">
        {lista.map((m) => (
          <Item key={m.id} m={m} />
        ))}
      </ul>
    </Card>
  );
}

function Item({ m }: { m: Mensagem }) {
  const [resposta, setResposta] = useState("");
  const { responder, mudarStatus } = useAtenderMensagem();
  const id = m.id ?? 0;
  const ocupado = responder.isPending || mudarStatus.isPending;
  const erro = responder.error ?? mudarStatus.error;
  const atrasada = m.status === "NOVA" && prazo(m.criadaEm).startsWith("Prazo vencido");

  return (
    <li className="rounded border border-border p-3 text-sm">
      <p className="mb-1 text-xs text-muted">
        {rotuloTipo(m.tipo)} · conta {m.accountId} · {m.criadaEm ? dataCurta(m.criadaEm) : ""} ·{" "}
        {STATUS[m.status as StatusMensagem] ?? m.status}
        {m.status === "NOVA" && <span className={atrasada ? "text-bad" : undefined}> · {prazo(m.criadaEm)}</span>}
      </p>
      <p className="whitespace-pre-wrap">{m.texto}</p>
      {m.contexto && <p className="mt-1 text-xs text-muted">{m.contexto}</p>}
      {m.resposta && (
        <p className="mt-2 border-l-2 border-gold pl-3 whitespace-pre-wrap">
          <span className="text-xs text-muted">Resposta: </span>
          {m.resposta}
        </p>
      )}
      <div className="mt-2 flex flex-wrap items-end gap-2">
        <label className="flex flex-1 flex-col gap-1">
          <span className="sr-only">Resposta para a mensagem {id}</span>
          <textarea
            value={resposta}
            onChange={(e) => setResposta(e.target.value)}
            placeholder={m.resposta ? "Nova resposta (substitui a anterior)" : "Escreva a resposta"}
            maxLength={2000}
            rows={2}
            className="rounded border border-border bg-background px-2 py-1.5"
          />
        </label>
        <button
          type="button"
          disabled={!resposta.trim() || ocupado}
          onClick={() => responder.mutate({ id, texto: resposta.trim() }, { onSuccess: () => setResposta("") })}
          className="rounded bg-accent px-3 py-1.5 font-medium text-white disabled:opacity-60"
        >
          Responder
        </button>
        {m.status !== "RESOLVIDA" && (
          <button
            type="button"
            disabled={ocupado}
            onClick={() => mudarStatus.mutate({ id, status: "RESOLVIDA" })}
            className="rounded border border-border px-3 py-1.5 disabled:opacity-60"
          >
            Marcar resolvida
          </button>
        )}
      </div>
      {erro && (
        <p role="alert" className="mt-1 text-bad">
          {erro.message}
        </p>
      )}
    </li>
  );
}
