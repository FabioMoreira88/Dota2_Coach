"use client";

import { HeroiIcone } from "@/components/jogo/Imagens";
import { Card } from "@/components/ui/Card";
import { formatar } from "@/lib/raio-x/formato";
import { LANE_LABELS, type Lane, taxa, type XRayMetrics } from "@/lib/raio-x/metricas";

/**
 * Aba Fases do jogo: em que fase você morre (linha do tempo), a fase de rotas (last hits aos 10 por herói) e o
 * resultado por rota. Tudo vem das partidas com replay analisado.
 */
export function Fases({ metrics }: { metrics: XRayMetrics }) {
  const d = metrics.details;
  const analisadas = d?.analyzedMatches ?? 0;
  return (
    <div className="space-y-6">
      <p className="text-sm text-muted">
        Estes números vêm de <strong className="text-foreground">{analisadas} partidas com replay analisado</strong>
        {analisadas > 0 && analisadas < 10 ? ", ainda poucas: trate como sinal, não como conclusão" : ""}.
      </p>
      <LinhaDoTempo metrics={metrics} />
      <div className="grid gap-6 lg:grid-cols-2">
        <FaseDeRotas metrics={metrics} />
        <Rotas metrics={metrics} />
      </div>
    </div>
  );
}

function LinhaDoTempo({ metrics }: { metrics: XRayMetrics }) {
  const fases = metrics.details?.deathsByPhase ?? [];
  const maior = Math.max(0, ...fases.map((f) => f.deathsPerMatch ?? 0));
  return (
    <Card title="Quando você morre">
      {fases.length === 0 ? (
        <p className="text-sm text-muted">Sem partidas com replay analisado para separar as mortes por fase.</p>
      ) : (
        <>
          <ol className="grid grid-cols-2 gap-3 sm:grid-cols-4">
            {fases.map((f) => {
              const pior = (f.deathsPerMatch ?? 0) === maior && maior > 0;
              const altura = maior > 0 ? ((f.deathsPerMatch ?? 0) / maior) * 100 : 0;
              return (
                <li
                  key={f.label}
                  className={`flex flex-col rounded-lg border p-3 ${pior ? "border-bad bg-[color-mix(in_srgb,var(--bad)_8%,transparent)]" : "border-border"}`}
                >
                  <span className="text-xs font-semibold tracking-wider text-gold uppercase">{f.label}</span>
                  <div className="my-3 flex h-24 items-end">
                    <div
                      className={`w-full rounded-t ${pior ? "bg-bad" : "bg-[color-mix(in_srgb,var(--bad)_45%,var(--border))]"}`}
                      style={{ height: `${Math.max(6, altura)}%` }}
                    />
                  </div>
                  <span className="font-display text-2xl font-bold tabular-nums">
                    {formatar(f.deathsPerMatch, "DECIMAL")}
                  </span>
                  <span className="text-xs text-muted">
                    mortes por partida · {formatar(f.share, "PERCENT")} do total
                  </span>
                  {pior && <span className="mt-1 text-xs font-semibold text-bad">Fase em que você mais morre</span>}
                </li>
              );
            })}
          </ol>
          <p className="mt-3 text-sm text-muted">
            Tempo morto por partida:{" "}
            <strong className="text-foreground">{formatar(metrics.details?.secondsDeadPerMatch, "SECONDS")}</strong>
          </p>
        </>
      )}
    </Card>
  );
}

function FaseDeRotas({ metrics }: { metrics: XRayMetrics }) {
  const d = metrics.details;
  const herois = [...(d?.laningByHero ?? [])].sort((a, b) => (b.matches ?? 0) - (a.matches ?? 0)).slice(0, 6);
  const escala = Math.max(60, ...herois.map((h) => h.lastHitsAt10 ?? 0));
  return (
    <Card title="Fase de rotas">
      <div className="mb-4 grid grid-cols-2 gap-3">
        <div className="rounded-lg border border-border p-3">
          <p className="text-xs text-muted">Last hits aos 10 min</p>
          <p className="font-display text-2xl font-bold tabular-nums">{formatar(d?.lastHitsAt10, "DECIMAL")}</p>
        </div>
        <div className="rounded-lg border border-border p-3">
          <p className="text-xs text-muted">Denies aos 10 min</p>
          <p className="font-display text-2xl font-bold tabular-nums">{formatar(d?.deniesAt10, "DECIMAL")}</p>
        </div>
      </div>
      {herois.length === 0 ? (
        <p className="text-sm text-muted">Sem last hits por herói ainda.</p>
      ) : (
        <ul className="space-y-2">
          {herois.map((h) => (
            <li key={h.heroName} className="flex items-center gap-3">
              <HeroiIcone hero={h.heroName} size={28} />
              <div className="min-w-0 flex-1">
                <div className="flex justify-between text-sm">
                  <span className="truncate">{h.heroName}</span>
                  <span className="tabular-nums">
                    <strong>{formatar(h.lastHitsAt10, "DECIMAL")}</strong>{" "}
                    <span className="text-xs text-muted">em {h.matches} partidas</span>
                  </span>
                </div>
                <div className="mt-1 h-1.5 rounded-full bg-border/60">
                  <div
                    className="h-full rounded-full bg-gold"
                    style={{ width: `${((h.lastHitsAt10 ?? 0) / escala) * 100}%` }}
                  />
                </div>
              </div>
            </li>
          ))}
        </ul>
      )}
    </Card>
  );
}

function Rotas({ metrics }: { metrics: XRayMetrics }) {
  const rotas = [...(metrics.lanes ?? [])].sort((a, b) => (b.result?.games ?? 0) - (a.result?.games ?? 0));
  return (
    <Card title="Resultado por rota">
      <p className="mb-3 text-sm text-muted">
        Rota conhecida em {formatar(metrics.laneCoverage, "PERCENT")} das partidas recentes.
      </p>
      {rotas.length === 0 ? (
        <p className="text-sm text-muted">Nenhuma partida recente com rota conhecida.</p>
      ) : (
        <ul className="space-y-3">
          {rotas.map((r) => {
            const t = taxa(r.result);
            const boa = t != null && t >= 0.5;
            return (
              <li key={r.lane}>
                <div className="flex justify-between text-sm">
                  <span className="font-medium">{r.lane ? LANE_LABELS[r.lane as Lane] : "—"}</span>
                  <span className="tabular-nums">
                    <span className={boa ? "text-good" : "text-bad"}>{formatar(t, "PERCENT")}</span>{" "}
                    <span className="text-xs text-muted">em {r.result?.games} partidas</span>
                  </span>
                </div>
                <div className="mt-1 flex h-2 overflow-hidden rounded-full bg-bad/70">
                  <div className="h-full bg-good" style={{ width: `${(t ?? 0) * 100}%` }} />
                </div>
              </li>
            );
          })}
        </ul>
      )}
    </Card>
  );
}
