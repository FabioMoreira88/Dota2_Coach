"use client";

import { Card } from "@/components/ui/Card";
import { formatar } from "@/lib/raio-x/formato";
import { type PatternBucket, taxa, type XRayMetrics } from "@/lib/raio-x/metricas";
import { Anel } from "./Anel";

/**
 * Aba Padrões: como você joga depois de vencer ou perder, pela ordem da partida na sessão, pelo horário e pela
 * duração. Grupos com menos de 10 partidas ficam marcados como indício.
 */
export function Padroes({ metrics }: { metrics: XRayMetrics }) {
  const p = metrics.patterns;
  if (!p) {
    return (
      <Card title="Seus padrões">
        <p className="text-sm text-muted">Este Raio-X foi gerado antes de o app calcular os padrões.</p>
      </Card>
    );
  }
  const depoisVitoria = taxa(p.afterWin);
  const depoisDerrota = taxa(p.afterLoss);
  return (
    <div className="space-y-6">
      <p className="text-sm text-muted">
        Das últimas {p.matches ?? 0} partidas. Barras com <span className="italic">poucas partidas</span> são só um
        indício.
      </p>
      <Card title="Depois de vencer ou perder">
        <div className="flex flex-wrap items-center justify-around gap-6">
          <Bloco titulo="Logo depois de uma vitória" valor={depoisVitoria} jogos={p.afterWin?.games ?? 0} />
          <Bloco titulo="Logo depois de uma derrota" valor={depoisDerrota} jogos={p.afterLoss?.games ?? 0} />
        </div>
        {depoisVitoria != null && depoisDerrota != null && depoisVitoria - depoisDerrota >= 0.1 && (
          <p className="mt-4 rounded-md border border-bad/60 bg-[color-mix(in_srgb,var(--bad)_8%,transparent)] p-3 text-sm">
            Você rende bem menos depois de uma derrota. Uma pausa curta antes da próxima partida pode ajudar.
          </p>
        )}
      </Card>
      <div className="grid gap-6 lg:grid-cols-3">
        <Card title="Pela ordem na sessão">
          <Colunas grupos={p.bySessionGame ?? []} />
        </Card>
        <Card title="Pelo horário">
          <Colunas grupos={p.byPeriod ?? []} />
        </Card>
        <Card title="Pela duração">
          <Colunas grupos={p.byDuration ?? []} />
        </Card>
      </div>
    </div>
  );
}

function Bloco({ titulo, valor, jogos }: { titulo: string; valor: number | null; jogos: number }) {
  return (
    <div className="flex items-center gap-3">
      <Anel valor={valor} size={76} rotulo={titulo} />
      <div>
        <p className="font-medium">{titulo}</p>
        <p className="text-xs text-muted">{jogos} partidas</p>
      </div>
    </div>
  );
}

/** Colunas de % de vitória por grupo, com a linha dos 50%. */
function Colunas({ grupos }: { grupos: PatternBucket[] }) {
  const comJogos = grupos.filter((g) => (g.result?.games ?? 0) > 0);
  if (comJogos.length === 0) {
    return <p className="text-sm text-muted">Sem partidas.</p>;
  }
  return (
    <ul className="flex h-48 items-end gap-2">
      {comJogos.map((g) => {
        const t = taxa(g.result) ?? 0;
        const poucas = (g.result?.games ?? 0) < 10;
        return (
          <li key={g.label} className="flex h-full flex-1 flex-col items-center justify-end gap-1 text-center">
            <span className={`text-xs font-semibold tabular-nums ${t >= 0.5 ? "text-good" : "text-bad"}`}>
              {formatar(t, "PERCENT")}
            </span>
            <div className="relative flex w-full flex-1 items-end rounded bg-border/40">
              <span className="absolute inset-x-0 top-1/2 border-t border-dashed border-foreground/30" />
              <div
                className={`w-full rounded ${t >= 0.5 ? "bg-good" : "bg-bad"} ${poucas ? "opacity-50" : ""}`}
                style={{ height: `${Math.max(4, t * 100)}%` }}
                title={`${g.result?.wins}/${g.result?.games} vitórias · ${formatar(g.deathsPerMatch, "DECIMAL")} mortes por partida`}
              />
            </div>
            <span className="text-[11px] leading-tight">{g.label}</span>
            <span className={`text-[10px] text-muted ${poucas ? "italic" : ""}`}>
              {g.result?.games} {poucas ? "· poucas partidas" : "partidas"}
            </span>
          </li>
        );
      })}
    </ul>
  );
}
