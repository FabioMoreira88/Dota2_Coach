"use client";

import { Fragment, useMemo, useState } from "react";
import { HeroiIcone } from "@/components/jogo/Imagens";
import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { Imagem } from "@/components/ui/Imagem";
import { useGameConstants } from "@/lib/api/constantes";
import { type HeroStats, useMeta } from "@/lib/api/meta";
import { MEDALS, rank } from "@/lib/assets";
import { BuildPorPosicao } from "./BuildPorPosicao";
import { SubiuCaiu } from "./SubiuCaiu";

/** "all" soma as 8 faixas; 1 a 8 são as medalhas; "pro" são os jogos profissionais. */
export type Faixa = "all" | number | "pro";

/** Nos jogos profissionais a amostra é pequena: abaixo disso a % de vitória diz pouco. */
export const MIN_PRO_PICKS = 5;

export type Linha = { heroId: number; picks: number; wins: number; bans?: number; pickRate: number; winRate: number };

function sum(list: number[] = []) {
  return list.reduce((a, b) => a + b, 0);
}

/**
 * Taxa de escolha e de vitória de cada herói na faixa. A taxa de escolha é sobre as partidas: cada partida tem 10
 * heróis, então as partidas são a soma das escolhas dividida por 10.
 */
export function linhas(heroes: HeroStats[], faixa: Faixa): Linha[] {
  const base = heroes.map((h) => {
    if (faixa === "pro") {
      return { heroId: h.heroId ?? 0, picks: h.proPick ?? 0, wins: h.proWin ?? 0, bans: h.proBan ?? 0 };
    }
    if (faixa === "all") {
      return { heroId: h.heroId ?? 0, picks: sum(h.picks), wins: sum(h.wins) };
    }
    return { heroId: h.heroId ?? 0, picks: h.picks?.[faixa - 1] ?? 0, wins: h.wins?.[faixa - 1] ?? 0 };
  });
  const matches = sum(base.map((b) => b.picks)) / 10;
  return base.map((b) => ({
    ...b,
    pickRate: matches > 0 ? b.picks / matches : 0,
    winRate: b.picks > 0 ? b.wins / b.picks : 0,
  }));
}

const ORDERS = {
  pickRate: { label: "Mais escolhidos", value: (l: Linha) => l.pickRate },
  winRate: { label: "% de vitória", value: (l: Linha) => l.winRate },
  bans: { label: "Mais banidos (pro)", value: (l: Linha) => l.bans ?? 0 },
} as const;

type Order = keyof typeof ORDERS;

const date = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short" });

export function MetaHerois() {
  return <RequireMe>{() => <Meta />}</RequireMe>;
}

function Meta() {
  const meta = useMeta();
  const constants = useGameConstants();
  const [faixa, setFaixa] = useState<Faixa>("all");
  const [order, setOrder] = useState<Order>("pickRate");
  const [query, setQuery] = useState("");
  const [open, setOpen] = useState<number | null>(null);

  const sortBy: Order = order === "bans" && faixa !== "pro" ? "pickRate" : order;
  const list = useMemo(() => {
    const q = query.trim().toLowerCase();
    return linhas(meta.data?.heroes ?? [], faixa)
      .filter((l) => l.picks > 0 || (l.bans ?? 0) > 0)
      .filter((l) => faixa !== "pro" || sortBy === "bans" || l.picks >= MIN_PRO_PICKS)
      .filter((l) => !q || (constants.data?.hero(l.heroId)?.name ?? "").toLowerCase().includes(q))
      .sort((a, b) => ORDERS[sortBy].value(b) - ORDERS[sortBy].value(a));
  }, [meta.data, constants.data, faixa, sortBy, query]);
  const maxPick = Math.max(0.0001, ...list.map((l) => l.pickRate));

  return (
    <section className="space-y-4">
      <div>
        <h1 className="text-2xl font-semibold">Meta do patch{meta.data?.patch ? ` ${meta.data.patch}` : ""}</h1>
        <p className="text-sm text-muted">
          Heróis mais escolhidos e que mais vencem nas partidas ranqueadas recentes, por medalha, e nos jogos
          profissionais
          {meta.data?.patchDate ? ` (patch lançado em ${date.format(new Date(meta.data.patchDate))})` : ""}. Clique no
          herói para ver os itens mais feitos.
        </p>
      </div>

      <SubiuCaiu />

      <div role="group" aria-label="Faixa" className="flex flex-wrap gap-1.5">
        <BotaoFaixa ativo={faixa === "all"} onClick={() => setFaixa("all")} label="Todas" />
        {MEDALS.slice(1).map((name, i) => (
          <BotaoFaixa key={name} ativo={faixa === i + 1} onClick={() => setFaixa(i + 1)} label={name} medal={i + 1} />
        ))}
        <BotaoFaixa ativo={faixa === "pro"} onClick={() => setFaixa("pro")} label="Pro" />
      </div>

      <div className="flex flex-wrap items-end gap-3 text-sm">
        <label className="flex flex-col gap-1">
          Ordenar por
          <select
            value={sortBy}
            onChange={(e) => setOrder(e.target.value as Order)}
            className="rounded border border-border bg-background px-2 py-1.5"
          >
            {Object.entries(ORDERS)
              .filter(([k]) => k !== "bans" || faixa === "pro")
              .map(([k, o]) => (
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
        {faixa === "pro" && sortBy !== "bans" && (
          <span className="pb-1.5 text-xs text-muted">Só heróis com {MIN_PRO_PICKS} escolhas ou mais.</span>
        )}
      </div>

      {meta.isPending ? (
        <p className="text-muted">Carregando…</p>
      ) : meta.isError ? (
        <p role="alert">{SERVER_ERROR}</p>
      ) : list.length === 0 ? (
        <p className="text-sm text-muted">Nenhum herói com esse filtro.</p>
      ) : (
        <div className="card-edge overflow-x-auto rounded-lg border border-border bg-card">
          <table className="w-full text-sm">
            <thead className="text-left text-xs text-muted">
              <tr className="border-b border-border">
                <th className="px-3 py-2 font-medium">Herói</th>
                <th className="px-3 py-2 font-medium">Escolhido em</th>
                <th className="px-3 py-2 font-medium">Vitórias</th>
                {faixa === "pro" && <th className="px-3 py-2 text-right font-medium">Banido</th>}
                <th className="px-3 py-2 text-right font-medium">Partidas</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-border">
              {list.map((l) => {
                const name = constants.data?.hero(l.heroId)?.name ?? `Herói ${l.heroId}`;
                const expanded = open === l.heroId;
                return (
                  <Fragment key={l.heroId}>
                    <tr>
                      <td className="px-3 py-2">
                        <button
                          type="button"
                          aria-expanded={expanded}
                          onClick={() => setOpen(expanded ? null : l.heroId)}
                          className="flex items-center gap-3 text-left hover:text-gold"
                        >
                          <HeroiIcone hero={l.heroId} size={32} />
                          <span className="font-medium">{name}</span>
                        </button>
                      </td>
                      <td className="px-3 py-2">
                        <span className="flex items-center gap-2">
                          <Barra value={l.pickRate / maxPick} tone="gold" />
                          <span className="tabular-nums">{(l.pickRate * 100).toFixed(1)}%</span>
                        </span>
                      </td>
                      <td className="px-3 py-2">
                        <span className="flex items-center gap-2">
                          <Barra value={l.winRate} tone="accent" />
                          <span className={`tabular-nums ${l.winRate >= 0.5 ? "text-good" : "text-bad"}`}>
                            {l.picks > 0 ? `${(l.winRate * 100).toFixed(1)}%` : "—"}
                          </span>
                        </span>
                      </td>
                      {faixa === "pro" && <td className="px-3 py-2 text-right tabular-nums">{l.bans}</td>}
                      <td className="px-3 py-2 text-right text-muted tabular-nums">
                        {l.picks.toLocaleString("pt-BR")}
                      </td>
                    </tr>
                    {expanded && (
                      <tr>
                        <td colSpan={faixa === "pro" ? 5 : 4} className="bg-background/40 p-3">
                          <BuildPorPosicao heroName={name} />
                        </td>
                      </tr>
                    )}
                  </Fragment>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
      <p className="text-xs text-muted">
        Números da OpenDota, atualizados a cada poucas horas. A taxa de escolha é a fração das partidas em que o herói
        apareceu.
      </p>
    </section>
  );
}

function BotaoFaixa({
  ativo,
  onClick,
  label,
  medal,
}: {
  ativo: boolean;
  onClick: () => void;
  label: string;
  medal?: number;
}) {
  const icon = medal ? rank(medal * 10 + 1)?.icon : undefined;
  return (
    <button
      type="button"
      aria-pressed={ativo}
      title={label}
      onClick={onClick}
      className="flex items-center gap-1 rounded border border-border bg-card px-2 py-1 text-sm text-muted hover:text-foreground aria-pressed:border-gold aria-pressed:text-gold"
    >
      {icon && <Imagem sources={icon} alt="" width={24} height={24} />}
      {label}
    </button>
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
