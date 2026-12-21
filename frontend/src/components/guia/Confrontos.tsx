"use client";

import Link from "next/link";
import { HeroiRetrato, ItemIcone } from "@/components/jogo/Imagens";
import { Card } from "@/components/ui/Card";
import { useGameConstants, useHeroItems } from "@/lib/api/constantes";
import { type HeroMatchups, useHeroMatchups } from "@/lib/api/jogo";

type Par = NonNullable<HeroMatchups["strongAgainst"]>[number];

/** Diferença máxima desenhada na barra (15 pontos percentuais para cada lado). */
const ESCALA = 0.15;

function pp(diferenca: number) {
  const v = (diferenca * 100).toLocaleString("pt-BR", { maximumFractionDigits: 1, minimumFractionDigits: 1 });
  return `${diferenca >= 0 ? "+" : ""}${v} p.p.`;
}

/** Barra que sai do meio: para a direita (verde) quando vence mais que a média, para a esquerda (vermelha) quando menos. */
export function BarraDiferenca({ diferenca }: { diferenca: number }) {
  const largura = Math.min(1, Math.abs(diferenca) / ESCALA) * 50;
  const positiva = diferenca >= 0;
  return (
    <span aria-hidden className="relative block h-2 w-full rounded-full bg-border">
      <span className="absolute inset-y-[-3px] left-1/2 w-px bg-muted/60" />
      <span
        className="barra-cresce absolute inset-y-0 rounded-full"
        style={{
          left: positiva ? "50%" : `${50 - largura}%`,
          width: `${largura}%`,
          background: positiva ? "var(--good)" : "var(--bad)",
          transformOrigin: positiva ? "left center" : "right center",
        }}
      />
    </span>
  );
}

function ListaHerois({ titulo, pares, base, cor }: { titulo: string; pares: Par[]; base: number; cor: string }) {
  const constants = useGameConstants();
  if (pares.length === 0) {
    return null;
  }
  return (
    <div className="space-y-2">
      <h3 className="text-sm font-semibold" style={{ color: cor }}>
        {titulo}
      </h3>
      <ul className="space-y-1.5">
        {pares.map((p, i) => {
          const dif = (p.winRate ?? 0) - base;
          return (
            <li key={p.id} className="surge" style={{ animationDelay: `${i * 60}ms` }}>
              <Link
                href={`/jogo/herois/${p.id}`}
                className="grid grid-cols-[auto_1fr_auto] items-center gap-2.5 rounded-lg p-1 hover:bg-background/60"
                aria-label={`${constants.data?.hero(p.id)?.name ?? "Herói"}: ${Math.round((p.winRate ?? 0) * 100)}% de vitória, ${pp(dif)}`}
              >
                <HeroiRetrato hero={p.id} width={64} />
                <span className="min-w-0 space-y-1">
                  <span className="block truncate text-xs">{constants.data?.hero(p.id)?.name ?? ""}</span>
                  <BarraDiferenca diferenca={dif} />
                </span>
                <span className="w-20 text-right text-xs tabular-nums">
                  <strong className="block text-sm">{Math.round((p.winRate ?? 0) * 100)}%</strong>
                  <span className={dif >= 0 ? "text-good" : "text-bad"}>{pp(dif)}</span>
                </span>
              </Link>
            </li>
          );
        })}
      </ul>
    </div>
  );
}

function ListaItens({ titulo, pares, base, cor }: { titulo: string; pares: Par[]; base: number; cor: string }) {
  const constants = useGameConstants();
  if (pares.length === 0) {
    return null;
  }
  return (
    <div className="space-y-2">
      <h3 className="text-sm font-semibold" style={{ color: cor }}>
        {titulo}
      </h3>
      <ul className="space-y-1.5">
        {pares.map((p, i) => {
          const dif = (p.winRate ?? 0) - base;
          return (
            <li
              key={p.id}
              className="surge grid grid-cols-[auto_1fr_auto] items-center gap-2.5"
              style={{ animationDelay: `${i * 60}ms` }}
            >
              <ItemIcone item={p.id} size={44} />
              <span className="min-w-0 space-y-1">
                <span className="block truncate text-xs">{constants.data?.item(p.id)?.name ?? ""}</span>
                <BarraDiferenca diferenca={dif} />
              </span>
              <span className="w-20 text-right text-xs tabular-nums">
                <strong className="block text-sm">{Math.round((p.winRate ?? 0) * 100)}%</strong>
                <span className={dif >= 0 ? "text-good" : "text-bad"}>{pp(dif)}</span>
              </span>
            </li>
          );
        })}
      </ul>
    </div>
  );
}

const FASES: { key: string; nome: string }[] = [
  { key: "START", nome: "Início" },
  { key: "EARLY", nome: "Até 10 min" },
  { key: "MID", nome: "10 a 25 min" },
  { key: "LATE", nome: "Depois dos 25" },
];

/** Os itens mais comprados por fase, como uma linha do tempo da partida. */
function BuildPorFase({ heroId }: { heroId: number }) {
  const build = useHeroItems(heroId);
  const fases = FASES.map((f) => ({
    ...f,
    itens: (build.data?.phases ?? []).find((p) => p.phase === f.key)?.items?.slice(0, 6) ?? [],
  })).filter((f) => f.itens.length > 0);
  if (fases.length === 0) {
    return null;
  }
  return (
    <ol className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
      {fases.map((f, i) => (
        <li
          key={f.key}
          className="surge relative rounded-lg border border-border bg-background/40 p-3"
          style={{ animationDelay: `${i * 100}ms` }}
        >
          <p className="mb-2 flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-gold">
            <span className="flex h-5 w-5 items-center justify-center rounded-full bg-gold/20 text-[10px]">
              {i + 1}
            </span>
            {f.nome}
          </p>
          <ul className="flex flex-wrap gap-1.5">
            {f.itens.map((it) => (
              <li key={it.itemId}>
                <ItemIcone item={it.itemId} size={40} />
              </li>
            ))}
          </ul>
          {i < fases.length - 1 && (
            <span aria-hidden className="absolute -right-3 top-1/2 hidden text-gold lg:block">
              ›
            </span>
          )}
        </li>
      ))}
    </ol>
  );
}

/** Confrontos (adversários e aliados) e itens do herói nas partidas públicas. */
export function Confrontos({ heroId, heroName }: { heroId: number; heroName: string }) {
  const m = useHeroMatchups(heroId);
  const base = m.data?.heroWinRate ?? 0.5;
  const temItens = (m.data?.bestItems?.length ?? 0) > 0;
  return (
    <>
      <Card title="Confrontos">
        {m.isPending ? (
          <div className="h-40 animate-pulse rounded bg-border" />
        ) : m.isError || !m.data ? (
          <p className="text-sm text-muted">Os confrontos não carregaram agora. Tente de novo mais tarde.</p>
        ) : (
          <div className="space-y-5">
            <p className="text-sm text-muted">
              {heroName} vence <strong className="text-foreground">{Math.round(base * 100)}%</strong> das partidas
              públicas recentes. As barras mostram quanto isso sobe ou desce com cada herói.
            </p>
            <div className="grid gap-6 lg:grid-cols-2">
              <ListaHerois
                titulo="Contra quem ele brilha"
                pares={m.data.strongAgainst ?? []}
                base={base}
                cor="var(--good)"
              />
              <ListaHerois
                titulo="Contra quem ele sofre"
                pares={m.data.weakAgainst ?? []}
                base={base}
                cor="var(--bad)"
              />
            </div>
            <div className="lg:w-1/2 lg:pr-3">
              <ListaHerois
                titulo="Com quem ele combina"
                pares={m.data.bestAllies ?? []}
                base={base}
                cor="var(--gold)"
              />
            </div>
          </div>
        )}
      </Card>

      <Card title="Itens">
        <div className="space-y-5">
          <BuildPorFase heroId={heroId} />
          {temItens && m.data && (
            <div className="grid gap-6 lg:grid-cols-2">
              <ListaItens titulo="Itens que mais ganham" pares={m.data.bestItems ?? []} base={base} cor="var(--good)" />
              <ListaItens
                titulo="Itens que menos ganham"
                pares={m.data.worstItems ?? []}
                base={base}
                cor="var(--bad)"
              />
            </div>
          )}
          <p className="text-xs text-muted">
            Partidas públicas recentes (OpenDota{temItens ? " e STRATZ" : ""}). Itens comprados tarde vencem mais por
            natureza, porque só quem chega longe os compra: use como referência, não como regra.
          </p>
        </div>
      </Card>
    </>
  );
}
