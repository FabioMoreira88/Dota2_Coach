"use client";

import { useMemo, useState } from "react";
import { HeroiRetrato } from "@/components/jogo/Imagens";
import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { type MyHero, useMyHeroes } from "@/lib/api/herois";

const ORDERS = {
  games: { label: "Mais jogados", value: (h: MyHero) => h.games ?? 0 },
  winRate: { label: "% de vitória", value: (h: MyHero) => h.winRate ?? 0 },
  rank: { label: "Ranking no herói", value: (h: MyHero) => h.percentRank ?? -1 },
  recent: { label: "Jogados por último", value: (h: MyHero) => (h.lastPlayed ? Date.parse(h.lastPlayed) : 0) },
} as const;

type Order = keyof typeof ORDERS;

/** Abaixo disso a % de vitória diz pouco; o filtro começa ligado. */
const MIN_GAMES = 10;

const date = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short" });

export function HeroisLista() {
  return <RequireMe>{() => <Lista />}</RequireMe>;
}

function Lista() {
  const heroes = useMyHeroes();
  const [order, setOrder] = useState<Order>("games");
  const [onlyMain, setOnlyMain] = useState(true);
  const [query, setQuery] = useState("");

  const list = useMemo(() => {
    const q = query.trim().toLowerCase();
    return (heroes.data ?? [])
      .filter((h) => !onlyMain || (h.games ?? 0) >= MIN_GAMES)
      .filter((h) => !q || (h.heroName ?? "").toLowerCase().includes(q))
      .sort((a, b) => ORDERS[order].value(b) - ORDERS[order].value(a));
  }, [heroes.data, order, onlyMain, query]);

  return (
    <section className="space-y-4">
      <div>
        <h1 className="text-2xl font-semibold">Seus heróis</h1>
        <p className="text-sm text-muted">
          Todas as suas partidas públicas na OpenDota. O ranking diz quantos jogadores do mesmo herói você supera.
        </p>
      </div>
      <div className="flex flex-wrap items-end gap-3 text-sm">
        <label className="flex flex-col gap-1">
          Ordenar por
          <select
            value={order}
            onChange={(e) => setOrder(e.target.value as Order)}
            className="rounded border border-border bg-background px-2 py-1.5"
          >
            {Object.entries(ORDERS).map(([k, o]) => (
              <option key={k} value={k}>
                {o.label}
              </option>
            ))}
          </select>
        </label>
        <label className="flex flex-col gap-1">
          Buscar herói
          <input
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Sniper"
            className="w-40 rounded border border-border bg-background px-2 py-1.5"
          />
        </label>
        <label className="flex items-center gap-2 pb-1.5">
          <input
            type="checkbox"
            checked={onlyMain}
            onChange={(e) => setOnlyMain(e.target.checked)}
            className="accent-(--accent)"
          />
          Só com {MIN_GAMES} partidas ou mais
        </label>
      </div>
      {heroes.isPending ? (
        <p className="text-muted">Carregando…</p>
      ) : heroes.isError ? (
        <p role="alert">{SERVER_ERROR}</p>
      ) : list.length === 0 ? (
        <p className="text-sm text-muted">Nenhum herói com esse filtro.</p>
      ) : (
        <div className="card-edge overflow-x-auto rounded-lg border border-border bg-card">
          <table className="w-full text-sm">
            <thead className="text-left text-xs text-muted">
              <tr className="border-b border-border">
                <th className="px-3 py-2 font-medium">Herói</th>
                <th className="px-3 py-2 text-right font-medium">Partidas</th>
                <th className="px-3 py-2 font-medium">Vitórias</th>
                <th className="px-3 py-2 font-medium">Ranking no herói</th>
                <th className="px-3 py-2 font-medium">Última</th>
                <th className="px-3 py-2 text-right font-medium">Analisadas</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-border">
              {list.map((h) => (
                <Linha key={h.heroId} hero={h} />
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}

function Barra({ value, tone }: { value: number; tone: "accent" | "gold" }) {
  return (
    <span className="inline-block h-1.5 w-24 overflow-hidden rounded-full bg-border align-middle">
      <span
        className={`block h-full rounded-full ${tone === "gold" ? "bg-gold" : "bg-accent"}`}
        style={{ width: `${Math.max(0, Math.min(1, value)) * 100}%` }}
      />
    </span>
  );
}

function Linha({ hero: h }: { hero: MyHero }) {
  const winRate = h.winRate ?? 0;
  return (
    <tr>
      <td className="px-3 py-2">
        <span className="flex items-center gap-3">
          <HeroiRetrato hero={h.heroId} width={56} />
          <span className="font-medium">{h.heroName ?? `Herói ${h.heroId}`}</span>
        </span>
      </td>
      <td className="px-3 py-2 text-right tabular-nums">{h.games}</td>
      <td className="px-3 py-2">
        <span className="flex items-center gap-2">
          <Barra value={winRate} tone="accent" />
          <span className={`tabular-nums ${winRate >= 0.5 ? "text-good" : "text-bad"}`}>
            {(winRate * 100).toFixed(1)}%
          </span>
        </span>
      </td>
      <td className="px-3 py-2">
        {h.percentRank != null ? (
          <span className="flex items-center gap-2">
            <Barra value={h.percentRank} tone="gold" />
            <span className="tabular-nums">melhor que {(h.percentRank * 100).toFixed(0)}%</span>
          </span>
        ) : (
          <span className="text-muted">—</span>
        )}
      </td>
      <td className="px-3 py-2 text-muted">{h.lastPlayed ? date.format(new Date(h.lastPlayed)) : "—"}</td>
      <td className="px-3 py-2 text-right tabular-nums">{h.analyzed || "—"}</td>
    </tr>
  );
}
