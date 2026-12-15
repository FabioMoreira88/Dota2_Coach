"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { AnalisarPartida } from "@/components/jobs/AnalisarPartida";
import { BuildComum } from "@/components/jogo/BuildComum";
import { HeroiRetrato, ItemIcone } from "@/components/jogo/Imagens";
import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { Badge } from "@/components/ui/Badge";
import { Card } from "@/components/ui/Card";
import { Markdown } from "@/components/ui/Markdown";
import { useMatchReview } from "@/lib/api/partidas";
import { AREA_LABELS, formatDateTime, type Position, POSITION_LABELS } from "@/lib/labels";

export function AnalisePartida() {
  const params = useParams<{ matchId: string }>();
  const matchId = Number(params.matchId);
  return <RequireMe>{(me) => <Analise matchId={matchId} position={me.position} />}</RequireMe>;
}

function Analise({ matchId, position }: { matchId: number; position?: Position }) {
  const valid = Number.isSafeInteger(matchId) && matchId > 0;
  const review = useMatchReview(matchId, valid);
  const back = (
    <Link href="/partidas" className="text-sm text-muted hover:underline">
      ← Suas partidas
    </Link>
  );

  if (!valid) {
    return <p>Partida inválida. {back}</p>;
  }
  if (review.isPending) {
    return <p className="text-muted">Carregando…</p>;
  }
  if (review.isError) {
    return <p role="alert">{SERVER_ERROR}</p>;
  }
  if (review.data === null) {
    return (
      <div className="space-y-4">
        {back}
        <h1 className="text-2xl font-semibold">Partida {matchId}</h1>
        <Card title="Esta partida ainda não foi analisada">
          <AnalisarPartida matchId={matchId} position={position} />
        </Card>
      </div>
    );
  }

  const { summary, comment, markdown } = review.data;
  const scores = comment?.scores ?? [];
  return (
    <div className="space-y-6">
      <header className="space-y-1">
        {back}
        <div className="flex items-center gap-4">
          <HeroiRetrato hero={summary?.heroName} width={112} />
          <h1 className="text-2xl font-semibold">
            {summary?.heroName ?? "Partida"} · partida {matchId}
          </h1>
        </div>
        <div className="flex flex-wrap items-center gap-2 text-sm text-muted">
          {summary?.won != null && (
            <Badge tone={summary.won ? "good" : "bad"}>{summary.won ? "vitória" : "derrota"}</Badge>
          )}
          <span>{summary?.position ? POSITION_LABELS[summary.position] : "posição não informada"}</span>
          <span>· analisada em {formatDateTime(summary?.analyzedAt)}</span>
        </div>
      </header>

      {!summary?.replayParsed && (
        <Card title="Replay ainda não analisado">
          <p className="mb-3 text-sm text-muted">
            Sem o replay a análise mostra só o resumo da partida. A OpenDota costuma levar uns 15 minutos; depois disso,
            analise de novo para ver rotas, mortes e itens.
          </p>
          <AnalisarPartida matchId={matchId} position={summary?.position ?? position} />
        </Card>
      )}

      {scores.length > 0 && (
        <Card title="Notas do coach">
          <ul className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
            {scores.map((s) => (
              <li key={s.area} className="rounded border border-border p-3">
                <div className="text-sm text-muted">{s.area ? AREA_LABELS[s.area] : "—"}</div>
                <div className="text-2xl font-semibold">{s.score ?? "—"}</div>
                {s.reason && <p className="mt-1 text-xs text-muted">{s.reason}</p>}
              </li>
            ))}
          </ul>
        </Card>
      )}

      <SeusItens metrics={review.data.metrics} />
      <BuildComum heroName={summary?.heroName} yourItems={itemLines(review.data.metrics).map((i) => i.itemName!)} />

      <Card title="Comentário do coach">
        {comment?.text ? (
          <>
            <Markdown>{comment.text}</Markdown>
            <p className="mt-3 text-xs text-muted">Gerado em {formatDateTime(comment.generatedAt)}.</p>
          </>
        ) : (
          <div className="space-y-3">
            <p className="text-sm text-muted">Esta análise foi feita sem o comentário do coach.</p>
            {summary?.replayParsed && <AnalisarPartida matchId={matchId} position={summary.position ?? position} />}
          </div>
        )}
      </Card>

      <Card title="Análise completa">
        {markdown ? <Markdown>{markdown}</Markdown> : <p className="text-sm text-muted">Análise vazia.</p>}
      </Card>
    </div>
  );
}

type ItemLine = { itemName?: string; timeSeconds?: number; usualMinute?: number | null };

function minute(seconds: number) {
  const m = Math.floor(Math.abs(seconds) / 60);
  return `${seconds < 0 ? "-" : ""}${m}:${String(Math.abs(seconds) % 60).padStart(2, "0")}`;
}

/** Seus itens principais na ordem de compra, com o minuto e o seu costume (só com replay analisado). */
function itemLines(metrics: unknown): ItemLine[] {
  const raw = (metrics as { items?: unknown } | null | undefined)?.items;
  return Array.isArray(raw) ? (raw as ItemLine[]).filter((i) => i.itemName) : [];
}

function SeusItens({ metrics }: { metrics: unknown }) {
  const items = itemLines(metrics);
  if (items.length === 0) {
    return null;
  }
  return (
    <Card title="Seus itens">
      <ul className="flex flex-wrap gap-3">
        {items.map((i, n) => (
          <li key={`${i.itemName}-${n}`} className="flex flex-col items-center">
            <ItemIcone
              item={i.itemName}
              size={44}
              caption={i.timeSeconds != null ? minute(i.timeSeconds) : undefined}
            />
            {i.usualMinute != null && (
              <span className="text-[10px] text-muted">costume {Math.round(i.usualMinute)} min</span>
            )}
          </li>
        ))}
      </ul>
      <p className="mt-2 text-xs text-muted">Minuto em que cada item principal ficou pronto, na ordem de compra.</p>
    </Card>
  );
}
