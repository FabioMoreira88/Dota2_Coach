"use client";

import Link from "next/link";
import { useState } from "react";
import { AnalisarPartida } from "@/components/jobs/AnalisarPartida";
import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { Badge } from "@/components/ui/Badge";
import { type RecentMatch, useRecentMatches } from "@/lib/api/partidas";
import { formatDateTime, type Position } from "@/lib/labels";

export function PartidasLista() {
  return <RequireMe>{(me) => <Lista position={me.position} />}</RequireMe>;
}

function duration(seconds: number | undefined) {
  if (seconds == null) {
    return "—";
  }
  return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, "0")}`;
}

function Lista({ position }: { position?: Position }) {
  const matches = useRecentMatches();
  const [open, setOpen] = useState<number | null>(null);

  return (
    <section className="space-y-4">
      <div>
        <h1 className="text-2xl font-semibold">Suas partidas</h1>
        <p className="text-sm text-muted">As 20 mais recentes na OpenDota. Escolha uma para analisar depois do jogo.</p>
      </div>
      {matches.isPending ? (
        <p className="text-muted">Carregando…</p>
      ) : matches.isError ? (
        <p role="alert">{SERVER_ERROR}</p>
      ) : matches.data.length === 0 ? (
        <p className="text-sm text-muted">
          Nenhuma partida encontrada. Confira se &quot;Expor dados públicos de partidas&quot; está ligado no Dota 2.
        </p>
      ) : (
        <ul className="divide-y divide-border rounded-lg border border-border bg-card">
          {matches.data.map((m) => (
            <Linha
              key={m.matchId}
              match={m}
              position={position}
              open={open === m.matchId}
              onToggle={() => setOpen(open === m.matchId ? null : (m.matchId ?? null))}
            />
          ))}
        </ul>
      )}
    </section>
  );
}

function Linha({
  match: m,
  position,
  open,
  onToggle,
}: {
  match: RecentMatch;
  position?: Position;
  open: boolean;
  onToggle: () => void;
}) {
  return (
    <li className="px-4 py-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="text-sm">
          <span className="font-medium">{m.heroName ?? `Herói ${m.heroId}`}</span>{" "}
          <span className="text-muted">
            {m.kills}/{m.deaths}/{m.assists} · {duration(m.durationSeconds)} · {formatDateTime(m.startTime)}
          </span>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <Badge tone={m.won ? "good" : "bad"}>{m.won ? "vitória" : "derrota"}</Badge>
          {m.analyzed && <Badge>{m.commented ? "analisada com coach" : "analisada"}</Badge>}
          {!m.replayParsed && <Badge>replay pendente</Badge>}
          {m.analyzed && (
            <Link href={`/partidas/${m.matchId}`} className="text-sm underline">
              Ver análise
            </Link>
          )}
          <button
            type="button"
            onClick={onToggle}
            aria-expanded={open}
            className="rounded border border-border px-2 py-1 text-sm hover:border-accent"
          >
            {m.analyzed ? "Analisar de novo" : "Analisar"}
          </button>
        </div>
      </div>
      {open && m.matchId != null && (
        <div className="mt-3 rounded border border-border p-3">
          <AnalisarPartida bare matchId={m.matchId} position={position} />
        </div>
      )}
    </li>
  );
}
