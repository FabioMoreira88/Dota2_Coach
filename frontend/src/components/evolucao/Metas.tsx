import { HeroiIcone } from "@/components/jogo/Imagens";
import { BarraMeta } from "@/components/raio-x/BarraMeta";
import { IconeMetrica, Medalhao } from "@/components/raio-x/Icones";
import { Card } from "@/components/ui/Card";
import type { Evolution } from "@/lib/api/evolucao";
import { GOAL_STATUS, METRICS } from "@/lib/labels";
import { iconeDaMetrica } from "@/lib/raio-x/visual";

type Goal = NonNullable<Evolution["goals"]>[number];

const dataCurta = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short" });

const COR_STATUS: Record<string, string> = {
  REACHED: "var(--good)",
  ADVANCED: "var(--gold)",
  SAME: "var(--muted)",
  WORSE: "var(--bad)",
  MISSED: "var(--bad)",
};

/**
 * Aba Metas: uma linha do tempo por diagnóstico, cada um com os seus focos em cartões (a régua antes, agora e meta, a
 * situação e um troféu com a data quando a meta foi atingida), e no topo quantas metas você já bateu.
 */
export function Metas({ goals }: { goals: Goal[] }) {
  if (goals.length === 0) {
    return (
      <Card title="Histórico das metas">
        <div className="flex items-center gap-3">
          <Medalhao tipo="alvo" size={52} />
          <p className="text-sm text-muted">As metas aparecem depois do primeiro Raio-X com diagnóstico.</p>
        </div>
      </Card>
    );
  }
  const grupos = new Map<string, Goal[]>();
  for (const g of goals) {
    const k = g.diagnosedAt ?? "";
    grupos.set(k, [...(grupos.get(k) ?? []), g]);
  }
  const atingidas = goals.filter((g) => g.reachedAt || g.status === "REACHED").length;
  return (
    <div className="space-y-6">
      <Card title="Metas batidas">
        <div className="flex flex-wrap items-center gap-4">
          <Medalhao tipo="vitoria" size={64} />
          <div>
            <p className="font-display text-4xl font-bold">
              <span className="text-good">{atingidas}</span>
              <span className="text-muted"> / {goals.length}</span>
            </p>
            <p className="text-sm text-muted">metas atingidas em {grupos.size} diagnósticos</p>
          </div>
          <div className="flex flex-1 flex-wrap gap-1" aria-hidden>
            {goals.map((g, i) => (
              <span
                key={i}
                className="surge h-4 w-4 rounded-full"
                style={{
                  background: COR_STATUS[g.status ?? ""] ?? "var(--border)",
                  animationDelay: `${i * 40}ms`,
                }}
              />
            ))}
          </div>
        </div>
      </Card>
      <ol className="relative space-y-6 before:absolute before:top-2 before:bottom-2 before:left-[11px] before:w-0.5 before:bg-border">
        {[...grupos.entries()].reverse().map(([quando, lista], i) => (
          <li key={quando} className="relative pl-9">
            <span
              aria-hidden
              className={`absolute top-1 left-0 h-6 w-6 rounded-full border-2 ${i === 0 ? "border-gold bg-gold" : "border-border bg-card"}`}
            />
            <p className="mb-2 text-sm font-semibold">
              Diagnóstico de {quando ? dataCurta.format(new Date(quando)) : "—"}
              {i === 0 && <span className="ml-2 text-xs font-normal text-gold">mais recente</span>}
            </p>
            <ul className="grid gap-3 md:grid-cols-2 xl:grid-cols-3">
              {lista.map((g, j) => (
                <CartaoMeta key={`${g.ordinal}-${g.metric}`} g={g} atraso={j * 80} />
              ))}
            </ul>
          </li>
        ))}
      </ol>
    </div>
  );
}

function CartaoMeta({ g, atraso }: { g: Goal; atraso: number }) {
  const metric = g.metric ? METRICS[g.metric] : undefined;
  const status = g.status ? GOAL_STATUS[g.status] : undefined;
  const cor = COR_STATUS[g.status ?? ""] ?? "var(--border)";
  return (
    <li
      className="surge card-edge relative flex flex-col gap-2 overflow-hidden rounded-lg border border-border bg-card p-3"
      style={{ animationDelay: `${atraso}ms` }}
    >
      <span aria-hidden className="absolute inset-x-0 top-0 h-1" style={{ background: cor }} />
      <div className="flex items-start gap-2">
        <span
          className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full font-display font-bold text-white"
          style={{ background: cor }}
          aria-hidden
        >
          {g.ordinal}
        </span>
        <p className="flex-1 leading-tight font-semibold">{g.title}</p>
        {g.reachedAt && (
          <span className="flex shrink-0 flex-col items-center text-good" title="meta atingida">
            <IconeMetrica tipo="vitoria" size={26} />
          </span>
        )}
      </div>
      <div className="flex flex-wrap gap-2 text-xs">
        {g.reachedAt && (
          <span className="rounded-full bg-[color-mix(in_srgb,var(--good)_14%,transparent)] px-2 py-0.5 font-semibold text-good">
            atingida em {dataCurta.format(new Date(g.reachedAt))}
          </span>
        )}
        {status ? (
          <span
            className="rounded-full px-2 py-0.5 font-semibold"
            style={{ color: cor, background: `color-mix(in srgb, ${cor} 14%, transparent)` }}
          >
            {status.label}
          </span>
        ) : (
          <span className="rounded-full bg-border/50 px-2 py-0.5 text-muted">sem Raio-X depois</span>
        )}
      </div>
      {metric && g.metric && (
        <div className="space-y-1">
          <p className="flex items-center gap-1.5 text-xs text-muted">
            <IconeMetrica tipo={iconeDaMetrica(metric.label)} size={16} />
            {metric.label}
            {g.heroName && (
              <span className="inline-flex items-center gap-1">
                · <HeroiIcone hero={g.heroName} size={16} /> {g.heroName}
              </span>
            )}
          </p>
          <BarraMeta metric={g.metric} baseline={g.baseline} current={g.current} target={g.target ?? 0} />
        </div>
      )}
    </li>
  );
}
