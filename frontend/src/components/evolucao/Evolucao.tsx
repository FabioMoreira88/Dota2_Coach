"use client";

import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { Badge } from "@/components/ui/Badge";
import { Card } from "@/components/ui/Card";
import { type Evolution, useEvolution } from "@/lib/api/evolucao";
import { formatMetric, GOAL_STATUS, METRICS } from "@/lib/labels";
import { Classificacao } from "./Classificacao";
import { NotasCoach } from "./NotasCoach";
import { RaioXTabela } from "./RaioXTabela";
import { type Ponto, SerieChart } from "./SerieChart";

export function Evolucao() {
  return <RequireMe>{() => <Conteudo />}</RequireMe>;
}

const day = new Intl.DateTimeFormat("pt-BR", { day: "2-digit", month: "2-digit" });
const shortDate = (iso?: string) => (iso ? day.format(new Date(iso)) : "—");
const dateOnly = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short" });

const decimal = (v: number) => v.toLocaleString("pt-BR", { maximumFractionDigits: 1 });
const seconds = (v: number) => formatMetric(v, "SECONDS_DEAD");

function Conteudo() {
  const evolution = useEvolution();
  if (evolution.isPending) {
    return <p className="text-muted">Carregando…</p>;
  }
  if (evolution.isError) {
    return <p role="alert">{SERVER_ERROR}</p>;
  }
  const e = evolution.data;
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold">Sua evolução</h1>
        <p className="text-sm text-muted">
          Sua medalha, os números de cada Raio-X, as notas do coach por partida e as metas dos seus focos ao longo do
          tempo.
        </p>
      </div>
      <Classificacao />
      <RaioXSeries xRays={e.xRays ?? []} />
      <NotasCoach scores={e.matchScores ?? []} />
      <Metas goals={e.goals ?? []} />
    </div>
  );
}

function RaioXSeries({ xRays }: { xRays: NonNullable<Evolution["xRays"]> }) {
  if (xRays.length === 0) {
    return (
      <Card title="Raio-X">
        <p className="text-sm text-muted">Gere um Raio-X no painel para começar a acompanhar seus números.</p>
      </Card>
    );
  }
  const data: Ponto[] = xRays.map((x) => ({ ...x, label: shortDate(x.collectedAt) }));
  return (
    <RaioXTabela xRays={xRays}>
      {xRays.length > 1 && (
        <details className="mt-4 text-sm">
          <summary className="cursor-pointer text-muted hover:text-foreground">Ver em gráficos</summary>
          <div className="mt-3 grid gap-6 lg:grid-cols-2">
            <div>
              <h3 className="mb-1 text-sm text-muted">Ouro por minuto</h3>
              <SerieChart
                data={data}
                series={[{ key: "goldPerMin", name: "Ouro/min", color: "var(--series-1)" }]}
                format={decimal}
              />
            </div>
            <div>
              <h3 className="mb-1 text-sm text-muted">Last hits aos 10 min</h3>
              <SerieChart
                data={data}
                series={[{ key: "lastHitsAt10", name: "Last hits aos 10", color: "var(--series-1)" }]}
                format={decimal}
              />
            </div>
            <div>
              <h3 className="mb-1 text-sm text-muted">Mortes por fase da partida</h3>
              <SerieChart
                data={data}
                format={decimal}
                domain={[0, "auto"]}
                series={[
                  { key: "deaths0to10", name: "0 a 10 min", color: "var(--series-1)" },
                  { key: "deaths10to20", name: "10 a 20 min", color: "var(--series-2)" },
                  { key: "deaths20to30", name: "20 a 30 min", color: "var(--series-3)" },
                  { key: "deaths30Plus", name: "30 min ou mais", color: "var(--series-4)" },
                ]}
              />
            </div>
            <div>
              <h3 className="mb-1 text-sm text-muted">Tempo morto por partida</h3>
              <SerieChart
                data={data}
                series={[{ key: "secondsDead", name: "Tempo morto", color: "var(--series-1)" }]}
                format={seconds}
                domain={[0, "auto"]}
              />
            </div>
          </div>
        </details>
      )}
    </RaioXTabela>
  );
}

function Metas({ goals }: { goals: NonNullable<Evolution["goals"]> }) {
  return (
    <Card title="Histórico das metas">
      {goals.length === 0 ? (
        <p className="text-sm text-muted">As metas aparecem depois do primeiro Raio-X com diagnóstico.</p>
      ) : (
        <ul className="divide-y divide-border">
          {goals.map((g) => {
            const metric = g.metric ? METRICS[g.metric] : undefined;
            const status = g.status ? GOAL_STATUS[g.status] : undefined;
            return (
              <li
                key={`${g.diagnosedAt}-${g.ordinal}`}
                className="flex flex-wrap items-start justify-between gap-2 py-2"
              >
                <div className="text-sm">
                  <div className="font-medium">{g.title}</div>
                  {metric && g.metric && (
                    <div className="text-muted">
                      {metric.label}
                      {g.heroName ? ` (${g.heroName})` : ""}: era {formatMetric(g.baseline, g.metric)}, meta{" "}
                      {metric.higherIsBetter ? "≥" : "≤"} {formatMetric(g.target, g.metric)}
                      {g.current != null && `, agora ${formatMetric(g.current, g.metric)}`}
                    </div>
                  )}
                  <div className="text-xs text-muted">
                    Diagnóstico de {dateOnly.format(new Date(g.diagnosedAt ?? 0))}
                  </div>
                </div>
                <div className="flex flex-wrap gap-2">
                  {g.reachedAt && <Badge tone="good">atingida em {dateOnly.format(new Date(g.reachedAt))}</Badge>}
                  {status ? <Badge tone={status.tone}>{status.label}</Badge> : <Badge>sem Raio-X depois</Badge>}
                </div>
              </li>
            );
          })}
        </ul>
      )}
    </Card>
  );
}
