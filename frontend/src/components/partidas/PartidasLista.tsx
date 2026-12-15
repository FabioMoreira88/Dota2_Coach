"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { AnalisarPartida } from "@/components/jobs/AnalisarPartida";
import { HeroiRetrato, ItemIcone } from "@/components/jogo/Imagens";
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
  const list = matches.data?.pages.flat() ?? [];

  return (
    <section className="space-y-4">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold">Suas partidas</h1>
          <p className="text-sm text-muted">
            Escolha uma partida para ver ou fazer a análise. As mais recentes vêm da OpenDota.
          </p>
        </div>
        <AbrirPorId />
      </div>
      {matches.isPending ? (
        <p className="text-muted">Carregando…</p>
      ) : matches.isError && list.length === 0 ? (
        <p role="alert">{SERVER_ERROR}</p>
      ) : list.length === 0 ? (
        <p className="text-sm text-muted">
          Nenhuma partida encontrada. Confira se &quot;Expor dados públicos de partidas&quot; está ligado no Dota 2.
        </p>
      ) : (
        <>
          <ul className="divide-y divide-border rounded-lg border border-border bg-card">
            {list.map((m) => (
              <Linha
                key={m.matchId}
                match={m}
                position={position}
                open={open === m.matchId}
                onToggle={() => setOpen(open === m.matchId ? null : (m.matchId ?? null))}
              />
            ))}
          </ul>
          {matches.isFetchNextPageError && (
            <p role="alert" className="text-sm text-bad">
              {SERVER_ERROR}
            </p>
          )}
          {matches.hasNextPage && (
            <button
              type="button"
              onClick={() => matches.fetchNextPage()}
              disabled={matches.isFetchingNextPage}
              className="rounded border border-border px-4 py-2 text-sm hover:border-accent disabled:opacity-50"
            >
              {matches.isFetchingNextPage ? "Carregando…" : "Carregar mais"}
            </button>
          )}
        </>
      )}
    </section>
  );
}

/** Abre uma partida pelo id, para as que não aparecem na lista. */
function AbrirPorId() {
  const router = useRouter();
  const [value, setValue] = useState("");
  const valid = /^\d{6,12}$/.test(value) && Number.isSafeInteger(Number(value));
  return (
    <form
      className="flex items-end gap-2"
      onSubmit={(e) => {
        e.preventDefault();
        if (valid) {
          router.push(`/partidas/${value}`);
        }
      }}
    >
      <label className="flex flex-col gap-1 text-sm">
        Id da partida
        <input
          inputMode="numeric"
          value={value}
          onChange={(e) => setValue(e.target.value.trim())}
          placeholder="9129262678"
          className="w-44 rounded border border-border bg-background px-2 py-1.5"
        />
      </label>
      <button
        type="submit"
        disabled={!valid}
        className="rounded border border-border px-3 py-1.5 text-sm hover:border-accent disabled:opacity-50"
      >
        Abrir
      </button>
    </form>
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
        <div className="flex items-center gap-3">
          <Link href={`/partidas/${m.matchId}`} tabIndex={-1} aria-hidden>
            <HeroiRetrato hero={m.heroId} width={64} />
          </Link>
          <div className="space-y-1 text-sm">
            <div>
              <Link href={`/partidas/${m.matchId}`} className="font-medium underline-offset-2 hover:underline">
                {m.heroName ?? `Herói ${m.heroId}`}
              </Link>{" "}
              <span className="text-muted">
                {m.kills}/{m.deaths}/{m.assists} · {duration(m.durationSeconds)} · {formatDateTime(m.startTime)}
              </span>
            </div>
            {(m.items?.length ?? 0) > 0 && (
              <div className="flex flex-wrap items-center gap-1" aria-label="Itens finais">
                {m.items?.map((id, i) => (
                  <ItemIcone key={`${id}-${i}`} item={id} size={30} />
                ))}
                {m.neutralItem ? (
                  <span className="ml-1 rounded-full border border-gold p-0.5">
                    <ItemIcone item={m.neutralItem} size={22} />
                  </span>
                ) : null}
              </div>
            )}
          </div>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <Badge tone={m.won ? "good" : "bad"}>{m.won ? "vitória" : "derrota"}</Badge>
          {m.analyzed && <Badge>{m.commented ? "analisada com coach" : "analisada"}</Badge>}
          {m.recorded && <Badge tone="gold">● gravada</Badge>}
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
          <AnalisarPartida
            matchId={m.matchId}
            position={position}
            estimated={m.estimatedPosition ? { position: m.estimatedPosition, basis: m.estimatedBasis } : undefined}
          />
        </div>
      )}
    </li>
  );
}
