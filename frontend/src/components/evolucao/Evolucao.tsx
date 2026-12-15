"use client";

import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { Badge } from "@/components/ui/Badge";
import { Card } from "@/components/ui/Card";
import { type Evolution, useEvolution } from "@/lib/api/evolucao";
import { AREA_LABELS, formatMetric, GOAL_STATUS, METRICS, type ScoreArea } from "@/lib/labels";
import { Classificacao } from "./Classificacao";
import { type Ponto, SerieChart } from "./SerieChart";

export function Evolucao() {
  return <RequireMe>{() => <Conteudo />}</RequireMe>;
}

const day = new Intl.DateTimeFormat("pt-BR", { day: "2-digit", month: "2-digit" });
const shortDate = (iso?: string) => (iso ? day.format(new Date(iso)) : "—");
const dateOnly = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short" });

const decimal = (v: number) => v.toLocaleString("pt-BR", { maximumFractionDigits: 1 });
const seconds = (v: number) => formatMetric(v, "SECONDS_DEAD");

const AREAS: { key: "lane" | "fights" | "items" | "vision" | "survival"; area: ScoreArea }[] = [
  { key: "lane", area: "LANE" },
  { key: "fights", area: "FIGHTS" },
  { key: "items", area: "ITEMS" },
  { key: "vision", area: "VISION" },
  { key: "survival", area: "SURVIVAL" },
];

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
      <NotasPorPartida scores={e.matchScores ?? []} />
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
    <>
      {xRays.length < 2 && (
        <p className="text-sm text-muted">Com um só Raio-X ainda não há linha; gere outro daqui a alguns dias.</p>
      )}
      <div className="grid gap-6 lg:grid-cols-2">
        <Card title="Ouro por minuto">
          <SerieChart
            data={data}
            series={[{ key: "goldPerMin", name: "Ouro/min", color: "var(--series-1)" }]}
            format={decimal}
          />
        </Card>
        <Card title="Last hits aos 10 min">
          <SerieChart
            data={data}
            series={[{ key: "lastHitsAt10", name: "Last hits aos 10", color: "var(--series-1)" }]}
            format={decimal}
          />
        </Card>
        <Card title="Mortes por fase da partida">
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
        </Card>
        <Card title="Tempo morto por partida">
          <SerieChart
            data={data}
            series={[{ key: "secondsDead", name: "Tempo morto", color: "var(--series-1)" }]}
            format={seconds}
            domain={[0, "auto"]}
          />
        </Card>
      </div>
      <details className="rounded-lg border border-border bg-card p-4 text-sm">
        <summary className="cursor-pointer">Ver os números em tabela</summary>
        <div className="mt-3 overflow-x-auto">
          <table className="w-full border-collapse text-left">
            <thead className="text-muted">
              <tr>
                {[
                  "Raio-X",
                  "Vitórias",
                  "Ouro/min",
                  "LH aos 10",
                  "Mortes 0-10",
                  "10-20",
                  "20-30",
                  "30+",
                  "Tempo morto",
                  "KDA",
                ].map((h) => (
                  <th key={h} className="border-b border-border px-2 py-1 font-normal">
                    {h}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody>
              {xRays.map((x) => (
                <tr key={x.id}>
                  <td className="px-2 py-1">{dateOnly.format(new Date(x.collectedAt ?? 0))}</td>
                  <td className="px-2 py-1">{formatMetric(x.winRate, "WIN_RATE")}</td>
                  <td className="px-2 py-1">{formatMetric(x.goldPerMin, "GOLD_PER_MIN")}</td>
                  <td className="px-2 py-1">{formatMetric(x.lastHitsAt10, "LAST_HITS_AT_10")}</td>
                  <td className="px-2 py-1">{formatMetric(x.deaths0to10, "DEATHS_0_10")}</td>
                  <td className="px-2 py-1">{formatMetric(x.deaths10to20, "DEATHS_10_20")}</td>
                  <td className="px-2 py-1">{formatMetric(x.deaths20to30, "DEATHS_20_30")}</td>
                  <td className="px-2 py-1">{formatMetric(x.deaths30Plus, "DEATHS_30_PLUS")}</td>
                  <td className="px-2 py-1">{formatMetric(x.secondsDead, "SECONDS_DEAD")}</td>
                  <td className="px-2 py-1">{formatMetric(x.kda, "KDA")}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </details>
    </>
  );
}

/** Uma área por gráfico (pequenos múltiplos), na mesma escala de 0 a 10. */
function NotasPorPartida({ scores }: { scores: NonNullable<Evolution["matchScores"]> }) {
  if (scores.length === 0) {
    return (
      <Card title="Notas do coach por partida">
        <p className="text-sm text-muted">As notas aparecem depois da primeira partida analisada com o coach.</p>
      </Card>
    );
  }
  const data: Ponto[] = scores.map((s) => ({ ...s, label: shortDate(s.scoredAt) }));
  return (
    <Card title="Notas do coach por partida">
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {AREAS.map(({ key, area }) => (
          <div key={key}>
            <h3 className="mb-1 text-sm text-muted">{AREA_LABELS[area]}</h3>
            <SerieChart
              data={data}
              height={140}
              domain={[0, 10]}
              format={(v) => String(Math.round(v))}
              series={[{ key, name: AREA_LABELS[area], color: "var(--series-1)" }]}
            />
          </div>
        ))}
      </div>
    </Card>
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
