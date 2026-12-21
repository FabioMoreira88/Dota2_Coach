"use client";

import { HeroiIcone, ItemIcone } from "@/components/jogo/Imagens";
import { Card } from "@/components/ui/Card";
import { formatar } from "@/lib/raio-x/formato";
import type { HeroItems, ItemTiming, XRayMetrics } from "@/lib/raio-x/metricas";
import { Anel } from "./Anel";

/**
 * Aba Itens: por herói, os itens com que você termina as partidas (dourados quando estão entre os populares do
 * herói), os populares que você quase nunca faz e o minuto em que fecha os itens principais.
 */
export function Itens({ metrics }: { metrics: XRayMetrics }) {
  const herois = [...(metrics.items ?? [])].sort((a, b) => (b.matchesWithItems ?? 0) - (a.matchesWithItems ?? 0));
  const timings = metrics.details?.itemTimings ?? [];
  if (herois.length === 0 && timings.length === 0) {
    return (
      <Card title="Itens">
        <p className="text-sm text-muted">Sem itens para comparar neste Raio-X.</p>
      </Card>
    );
  }
  const nomes = new Set(herois.map((h) => h.heroName));
  const outrosTimings = timings.filter((t) => !nomes.has(t.heroName));
  return (
    <div className="space-y-6">
      <p className="text-sm text-muted">
        <span className="mr-1 inline-block h-3 w-3 rounded-sm border-2 border-gold align-middle" /> item popular no
        herói ·{" "}
        <span className="mr-1 ml-2 inline-block h-3 w-3 rounded-sm border-2 border-dashed border-bad align-middle" />{" "}
        popular que você quase não faz
      </p>
      {herois.map((h) => (
        <HeroiItens key={h.heroId ?? h.heroName} heroi={h} timings={timings.filter((t) => t.heroName === h.heroName)} />
      ))}
      {outrosTimings.length > 0 && (
        <Card title="Minuto dos itens principais (outros heróis)">
          <Tempos timings={outrosTimings} mostrarHeroi />
        </Card>
      )}
    </div>
  );
}

function HeroiItens({ heroi: h, timings }: { heroi: HeroItems; timings: ItemTiming[] }) {
  return (
    <section className="card-edge overflow-hidden rounded-lg border border-border bg-card">
      <header className="flex items-center gap-3 border-b border-border px-4 py-3">
        <HeroiIcone hero={h.heroId ?? h.heroName} size={40} />
        <div className="flex-1">
          <h3 className="font-display text-lg font-bold">{h.heroName}</h3>
          <p className="text-xs text-muted">{h.matchesWithItems} partidas com itens</p>
        </div>
        <div className="flex items-center gap-2 text-right text-xs text-muted">
          <span>
            Itens seus entre
            <br />
            os populares
          </span>
          <Anel valor={h.adherence ?? null} rotulo={`Aderência ao meta com ${h.heroName}`} />
        </div>
      </header>
      <div className="grid gap-4 p-4 md:grid-cols-2">
        <div>
          <h4 className="mb-2 text-xs font-semibold tracking-wider text-gold uppercase">Com o que você termina</h4>
          <ul className="flex flex-wrap gap-2">
            {(h.playerTop ?? []).map((i) => (
              <li
                key={i.itemId ?? i.name}
                className={`rounded border-2 p-0.5 ${i.meta ? "border-gold" : "border-transparent"}`}
              >
                <ItemIcone item={i.itemId ?? i.name} nome={i.name} size={44} caption={`${i.matches}×`} />
              </li>
            ))}
          </ul>
        </div>
        <div>
          <h4 className="mb-2 text-xs font-semibold tracking-wider text-bad uppercase">
            Populares que você quase não faz
          </h4>
          {(h.missingMeta ?? []).length === 0 ? (
            <p className="text-sm text-good">Você já faz os itens populares do herói.</p>
          ) : (
            <ul className="flex flex-wrap gap-2">
              {(h.missingMeta ?? []).map((nome) => (
                <li key={nome} className="rounded border-2 border-dashed border-bad p-0.5 opacity-80">
                  <ItemIcone item={nome} size={44} />
                </li>
              ))}
            </ul>
          )}
        </div>
        {timings.length > 0 && (
          <div className="md:col-span-2">
            <h4 className="mb-2 text-xs font-semibold tracking-wider text-gold uppercase">
              Minuto em que você fecha os itens principais
            </h4>
            <Tempos timings={timings} />
          </div>
        )}
      </div>
    </section>
  );
}

/** Barras do minuto de cada item, numa escala de 0 a 45 minutos (ou mais, se algum passar). */
function Tempos({ timings, mostrarHeroi = false }: { timings: ItemTiming[]; mostrarHeroi?: boolean }) {
  const escala = Math.max(45, ...timings.map((t) => t.medianMinute ?? 0));
  return (
    <ul className="space-y-2">
      {[...timings]
        .sort((a, b) => (a.medianMinute ?? 0) - (b.medianMinute ?? 0))
        .map((t) => (
          <li key={`${t.heroName}-${t.itemName}`} className="flex items-center gap-3">
            <ItemIcone item={t.itemName} size={32} />
            <div className="min-w-0 flex-1">
              <div className="flex justify-between text-sm">
                <span className="truncate">
                  {t.itemName}
                  {mostrarHeroi ? <span className="text-muted"> · {t.heroName}</span> : null}
                </span>
                <span className="tabular-nums">
                  <strong>{formatar(t.medianMinute, "DECIMAL")} min</strong>{" "}
                  <span className="text-xs text-muted">em {t.matches} partidas</span>
                </span>
              </div>
              <div className="relative mt-1 h-2 rounded-full bg-border/60">
                {[10, 20, 30, 40].map((m) =>
                  m < escala ? (
                    <span
                      key={m}
                      className="absolute inset-y-0 w-px bg-card"
                      style={{ left: `${(m / escala) * 100}%` }}
                    />
                  ) : null,
                )}
                <div
                  className="h-full rounded-full bg-gradient-to-r from-gold to-accent"
                  style={{ width: `${((t.medianMinute ?? 0) / escala) * 100}%` }}
                />
              </div>
            </div>
          </li>
        ))}
    </ul>
  );
}
