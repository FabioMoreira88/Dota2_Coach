"use client";

import { useState } from "react";
import { CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { Medalha } from "@/components/perfil/Medalha";
import { Badge } from "@/components/ui/Badge";
import { Card } from "@/components/ui/Card";
import { type RankHistory, useRankHistory } from "@/lib/api/evolucao";
import { MEDALS, rank, rankStep } from "@/lib/assets";
import { SerieChart } from "./SerieChart";

const date = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short" });
const monthLabel = new Intl.DateTimeFormat("pt-BR", { month: "short", year: "2-digit" });

const PERIODS = {
  half: { label: "6 meses", months: 6 },
  year: { label: "1 ano", months: 12 },
  all: { label: "Tudo", months: null },
} as const;

type Period = keyof typeof PERIODS;

function addMonths(t: number, months: number) {
  const d = new Date(t);
  d.setMonth(d.getMonth() + months);
  return d.getTime();
}

/** Primeiro dia de cada mês entre {@code start} e {@code end}, para as marcas do eixo. */
export function monthTicks(start: number, end: number) {
  const ticks: number[] = [];
  const d = new Date(start);
  d.setDate(1);
  d.setHours(0, 0, 0, 0);
  if (d.getTime() < start) {
    d.setMonth(d.getMonth() + 1);
  }
  while (d.getTime() <= end) {
    ticks.push(d.getTime());
    d.setMonth(d.getMonth() + 1);
  }
  return ticks;
}

/** Marcas do eixo: o começo de cada medalha (Arauto 1, Guardião 1, …, Imortal). */
const MEDAL_TICKS = [1, 6, 11, 16, 21, 26, 31, 36];
const tickLabel = (step: number) => (step >= 36 ? MEDALS[8] : MEDALS[Math.floor((step - 1) / 5) + 1]);

/** Histórico de classificação: as trocas de medalha em degraus, a lista das trocas e o MMR antigo. */
export function Classificacao() {
  const history = useRankHistory();
  if (history.isPending) {
    return (
      <Card title="Classificação">
        <p className="text-sm text-muted">Carregando…</p>
      </Card>
    );
  }
  if (history.isError) {
    return null;
  }
  return (
    <>
      <Trocas
        changes={history.data.changes ?? []}
        estimated={history.data.estimated ?? []}
        asOf={history.dataUpdatedAt}
      />
      <MmrAntigo mmr={history.data.mmr ?? []} />
    </>
  );
}

type Change = NonNullable<RankHistory["changes"]>[number];

type Estimate = NonNullable<RankHistory["estimated"]>[number];
type Ponto = { t: number; step: number; tier: number; matches?: number };

/**
 * Pontos da estimativa dentro do período: cada mês vira um degrau no dia 1, e o último vai até o fim daquele mês
 * (ou até {@code end}, se for antes).
 */
export function serieEstimada(estimated: Estimate[], start: number, end: number): Ponto[] {
  const months = estimated
    .filter((e) => e.month && e.rankTier != null)
    .map((e) => ({ t: Date.parse(e.month!), step: rankStep(e.rankTier!), tier: e.rankTier!, matches: e.matches }));
  const before = months.filter((m) => m.t < start).at(-1);
  const inside = months.filter((m) => m.t >= start && m.t <= end);
  const last = inside.at(-1) ?? before;
  if (!last) {
    return [];
  }
  return [
    ...(before ? [{ ...before, t: start }] : []),
    ...inside,
    { ...last, t: Math.max(start, Math.min(end, addMonths(last.t, 1))) },
  ];
}

/** {@code asOf}: quando o histórico foi carregado; o último degrau vai até ali. */
function Trocas({ changes, estimated, asOf }: { changes: Change[]; estimated: Estimate[]; asOf: number }) {
  const [period, setPeriod] = useState<Period>("year");
  const known = changes.filter((c) => c.at && c.rankTier != null);
  const hasEstimate = estimated.some((e) => e.month && e.rankTier != null);
  if (known.length === 0 && !hasEstimate) {
    return (
      <Card title="Classificação">
        <p className="text-sm text-muted">
          A Valve não mostra o histórico de medalhas, então o app monta o seu a partir de agora: cada Raio-X e cada vez
          que você abre o app guardam a medalha, e as trocas aparecem aqui.
        </p>
      </Card>
    );
  }
  const firstEstimate = hasEstimate ? Date.parse(estimated.find((e) => e.month)!.month!) : Infinity;
  const end = Math.max(asOf, known.length ? Date.parse(known.at(-1)!.at!) : 0);
  const months = PERIODS[period].months;
  const firstKnown = known.length ? Date.parse(known[0].at!) : Infinity;
  const start = months == null ? Math.min(firstKnown, firstEstimate) : addMonths(end, -months);
  const points: Ponto[] = known.map((c) => ({ t: Date.parse(c.at!), step: rankStep(c.rankTier!), tier: c.rankTier! }));
  const before = points.filter((p) => p.t < start).at(-1);
  const confirmed: Ponto[] = points.length
    ? [
        // A medalha que valia no começo do período, se o app já conhecia.
        ...(before ? [{ ...before, t: start }] : []),
        ...points.filter((p) => p.t >= start),
        // O último degrau vai até hoje.
        { ...points.at(-1)!, t: end },
      ]
    : [];
  const estimate = serieEstimada(estimated, start, end);
  const steps = [...confirmed, ...estimate].map((d) => d.step);
  const min = Math.max(1, Math.min(...steps) - 3);
  const max = Math.min(36, Math.max(...steps) + 3);
  const reversed = [...known].reverse();
  const coveredByEstimate = estimate.length > 0 && estimate[0].t <= start + 31 * 24 * 3600 * 1000;

  return (
    <Card
      title="Classificação"
      action={
        <div role="group" aria-label="Período" className="flex gap-1 text-xs">
          {(Object.keys(PERIODS) as Period[]).map((p) => (
            <button
              key={p}
              type="button"
              aria-pressed={period === p}
              onClick={() => setPeriod(p)}
              className="rounded border border-border px-2 py-1 text-muted aria-pressed:border-gold aria-pressed:text-gold"
            >
              {PERIODS[p].label}
            </button>
          ))}
        </div>
      }
    >
      <div className="h-56 w-full text-xs">
        <ResponsiveContainer width="100%" height="100%">
          <LineChart margin={{ top: 8, right: 16, bottom: 0, left: 0 }}>
            <CartesianGrid stroke="var(--border)" strokeOpacity={0.6} />
            <XAxis
              dataKey="t"
              type="number"
              scale="time"
              domain={[start, end]}
              allowDataOverflow
              ticks={monthTicks(start, end)}
              tickFormatter={(t: number) => monthLabel.format(new Date(t))}
              stroke="var(--muted)"
              tick={{ fill: "var(--muted)" }}
              tickLine={false}
              axisLine={{ stroke: "var(--border)" }}
            />
            <YAxis
              domain={[min, max]}
              ticks={MEDAL_TICKS.filter((t) => t >= min && t <= max)}
              tickFormatter={tickLabel}
              stroke="var(--muted)"
              tick={{ fill: "var(--muted)" }}
              tickLine={false}
              axisLine={false}
              width={72}
            />
            <Tooltip
              labelFormatter={(t) => date.format(new Date(Number(t)))}
              formatter={(_v, name, item) => [
                rank(item.payload.tier)?.label ?? "—",
                name === "estimada" ? `Estimada (${item.payload.matches ?? 0} partidas no mês)` : "Medalha vista",
              ]}
              contentStyle={{
                background: "var(--card)",
                border: "1px solid var(--border)",
                borderRadius: 6,
                color: "var(--foreground)",
              }}
              labelStyle={{ color: "var(--muted)" }}
              itemStyle={{ color: "var(--foreground)" }}
            />
            {estimate.length > 0 && (
              <Line
                data={estimate}
                name="estimada"
                type="stepAfter"
                dataKey="step"
                stroke="var(--muted)"
                strokeWidth={2}
                strokeDasharray="5 4"
                dot={false}
                activeDot={{ r: 4, fill: "var(--muted)" }}
                isAnimationActive={false}
              />
            )}
            {confirmed.length > 0 && (
              <Line
                data={confirmed}
                name="vista"
                type="stepAfter"
                dataKey="step"
                stroke="var(--gold)"
                strokeWidth={2}
                dot={{ r: 4, fill: "var(--gold)", stroke: "var(--card)", strokeWidth: 2 }}
                isAnimationActive={false}
              />
            )}
          </LineChart>
        </ResponsiveContainer>
      </div>
      <div className="mt-2 flex flex-wrap gap-4 text-xs text-muted">
        {confirmed.length > 0 && (
          <span className="flex items-center gap-1.5">
            <span className="inline-block h-0.5 w-5 bg-gold" /> medalha que o app viu
          </span>
        )}
        {estimate.length > 0 && (
          <span className="flex items-center gap-1.5">
            <span className="inline-block w-5 border-t-2 border-dashed border-muted" /> estimada pela medalha média das
            suas partidas ranqueadas no mês
          </span>
        )}
      </div>
      {reversed.length > 0 && (
        <ol className="mt-5 flex gap-2 overflow-x-auto pb-2" aria-label="Trocas de medalha">
          {reversed.map((c, i) => {
            const previous = reversed[i + 1];
            const up = previous && rankStep(c.rankTier!) > rankStep(previous.rankTier!);
            const cor = !previous ? "var(--muted)" : up ? "var(--good)" : "var(--bad)";
            return (
              <li
                key={`${c.at}-${c.rankTier}`}
                className="surge flex shrink-0 items-center gap-2"
                style={{ animationDelay: `${i * 90}ms` }}
              >
                <div
                  className={`flex w-32 flex-col items-center gap-1 rounded-lg border p-3 text-center ${i === 0 ? "border-gold/60 bg-[color-mix(in_srgb,var(--gold)_8%,transparent)]" : "border-border"}`}
                >
                  <Medalha rankTier={c.rankTier} leaderboardRank={c.leaderboardRank} size={56} />
                  {previous ? (
                    <Badge tone={up ? "good" : "bad"}>{up ? "subiu" : "desceu"}</Badge>
                  ) : (
                    <Badge>primeira registrada</Badge>
                  )}
                  <span className="text-xs text-muted">{date.format(new Date(c.at!))}</span>
                </div>
                {previous && (
                  <span aria-hidden className="text-2xl font-bold" style={{ color: cor }}>
                    ⟵
                  </span>
                )}
              </li>
            );
          })}
        </ol>
      )}
      {firstKnown > start && !coveredByEstimate && known.length > 0 && (
        <p className="mt-2 text-xs text-muted">
          Antes de {date.format(new Date(firstKnown))} o app ainda não tinha registro da sua medalha.
        </p>
      )}
      {estimate.length > 0 && (
        <p className="mt-2 text-xs text-muted">
          A Valve não guarda o histórico de medalhas. A linha tracejada é uma estimativa: o matchmaking junta jogadores
          de medalha parecida, então a medalha média das suas partidas ranqueadas de cada mês (pela OpenDota) fica perto
          da sua. Meses com menos de 3 partidas ficam de fora.
        </p>
      )}
      {known.length > 0 && (
        <p className="mt-2 text-xs text-muted">
          A data da medalha vista é quando o app a viu (num Raio-X ou ao abrir o app), não o minuto exato da troca.
        </p>
      )}
    </Card>
  );
}

function MmrAntigo({ mmr }: { mmr: NonNullable<RankHistory["mmr"]> }) {
  if (mmr.length === 0) {
    return null;
  }
  const data = mmr.map((m) => ({
    label: m.at ? date.format(new Date(m.at)) : "—",
    solo: m.solo ?? null,
    party: m.party ?? null,
  }));
  return (
    <Card title="MMR antigo">
      <SerieChart
        data={data}
        series={[
          { key: "solo", name: "Solo", color: "var(--series-1)" },
          { key: "party", name: "Em grupo", color: "var(--series-2)" },
        ]}
        format={(v) => v.toLocaleString("pt-BR", { maximumFractionDigits: 0 })}
      />
      <p className="mt-2 text-xs text-muted">
        Registrado pela OpenDota enquanto a Valve mostrava o MMR. Depois disso só existe a medalha.
      </p>
    </Card>
  );
}
