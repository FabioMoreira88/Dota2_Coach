"use client";

import { useState } from "react";
import { dataCurta } from "@/components/assinatura/MinhaAssinatura";
import { RequireMe } from "@/components/RequireMe";
import { Card } from "@/components/ui/Card";
import {
  STATUS,
  type StatusMensagem,
  TIPOS,
  type TipoMensagem,
  rotuloTipo,
  useEnviarMensagem,
  useMinhasMensagens,
} from "@/lib/api/atendimento";

/** Fale conosco: elogios, reclamações, sugestões e bugs, e as respostas em Minhas mensagens. */
export function FaleConosco() {
  return (
    <article className="mx-auto max-w-3xl space-y-4">
      <h1 className="text-2xl font-semibold">Fale conosco</h1>
      <p className="text-muted">
        Elogio, reclamação, ideia ou algo que não funcionou: escreva aqui. Respondemos em até 5 dias, e a resposta
        aparece logo abaixo, em Minhas mensagens.
      </p>
      <RequireMe>
        {() => (
          <>
            <Formulario />
            <MinhasMensagens />
          </>
        )}
      </RequireMe>
    </article>
  );
}

function Formulario() {
  const [tipo, setTipo] = useState<TipoMensagem>("SUGESTAO");
  const [texto, setTexto] = useState("");
  const [enviada, setEnviada] = useState(false);
  const enviar = useEnviarMensagem();
  const valido = texto.trim().length >= 5;

  return (
    <Card title="Nova mensagem">
      <form
        className="space-y-3 text-sm"
        onSubmit={(e) => {
          e.preventDefault();
          // A página de onde o jogador veio ajuda a achar um bug; o navegador o servidor lê sozinho.
          const pagina = document.referrer ? new URL(document.referrer).pathname : undefined;
          enviar.mutate(
            { tipo, texto: texto.trim(), pagina },
            {
              onSuccess: () => {
                setTexto("");
                setEnviada(true);
              },
            },
          );
        }}
      >
        <label className="flex flex-col gap-1">
          Assunto
          <select
            value={tipo}
            onChange={(e) => setTipo(e.target.value as TipoMensagem)}
            className="rounded border border-border bg-background px-2 py-1.5"
          >
            {TIPOS.map((t) => (
              <option key={t.valor} value={t.valor}>
                {t.rotulo}
              </option>
            ))}
          </select>
        </label>
        <label className="flex flex-col gap-1">
          Mensagem
          <textarea
            value={texto}
            onChange={(e) => {
              setTexto(e.target.value);
              setEnviada(false);
            }}
            maxLength={2000}
            rows={5}
            className="rounded border border-border bg-background px-2 py-1.5"
          />
        </label>
        {tipo === "BUG" && (
          <p className="text-muted">
            Conte o que você fez e o que aconteceu. Junto vão a página de onde você veio e o navegador, para ajudar a
            achar o problema.
          </p>
        )}
        <button
          type="submit"
          disabled={!valido || enviar.isPending}
          className="rounded bg-accent px-3 py-1.5 font-medium text-white disabled:opacity-60"
        >
          {enviar.isPending ? "Enviando…" : "Enviar"}
        </button>
        {enviada && <p role="status">Mensagem enviada. Obrigado!</p>}
        {enviar.error && (
          <p role="alert" className="text-bad">
            {enviar.error.message}
          </p>
        )}
      </form>
    </Card>
  );
}

function MinhasMensagens() {
  const mensagens = useMinhasMensagens();
  return (
    <Card title="Minhas mensagens">
      {mensagens.isPending && <p className="text-sm text-muted">Carregando…</p>}
      {mensagens.error && <p role="alert">{mensagens.error.message}</p>}
      {mensagens.data?.length === 0 && <p className="text-sm text-muted">Você ainda não mandou nenhuma mensagem.</p>}
      <ul className="space-y-3">
        {mensagens.data?.map((m) => (
          <li key={m.id} className="rounded border border-border p-3 text-sm">
            <p className="mb-1 text-xs text-muted">
              {rotuloTipo(m.tipo)} · {m.criadaEm ? dataCurta(m.criadaEm) : ""} ·{" "}
              {STATUS[m.status as StatusMensagem] ?? m.status}
            </p>
            <p className="whitespace-pre-wrap">{m.texto}</p>
            {m.resposta && (
              <div className="mt-2 border-l-2 border-gold pl-3">
                <p className="text-xs text-muted">Resposta{m.respondidaEm ? ` em ${dataCurta(m.respondidaEm)}` : ""}</p>
                <p className="whitespace-pre-wrap">{m.resposta}</p>
              </div>
            )}
          </li>
        ))}
      </ul>
    </Card>
  );
}
