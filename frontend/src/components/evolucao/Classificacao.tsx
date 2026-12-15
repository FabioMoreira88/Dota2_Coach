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
      <Trocas changes={history.data.changes ?? []} asOf={history.dataUpdatedAt} />
      <MmrAntigo mmr={history.data.mmr ?? []} />
    </>
  );
}

type Change = NonNullable<RankHistory["changes"]>[number];

/** {@code asOf}: quando o histórico foi carregado; o último degrau vai até ali. */
function Trocas({ changes, asOf }: { changes: Change[]; asOf: number }) {
  const [period, setPeriod] = useState<Period>("year");
  const known = changes.filter((c) => c.at && c.rankTier != null);
  if (known.length === 0) {
    return (
      <Card title="Classificação">
        <p className="text-sm text-muted">
          A Valve não mostra o histórico de medalhas, então o app monta o seu a partir de agora: cada Raio-X e cada vez
          que você abre o app guardam a medalha, e as trocas aparecem aqui.
        </p>
      </Card>
    );
  }
  const end = Math.max(asOf, Date.parse(known.at(-1)!.at!));
  const months = PERIODS[period].months;
  const start = months == null ? Date.parse(known[0].at!) : addMonths(end, -months);
  const points = known.map((c) => ({ t: Date.parse(c.at!), step: rankStep(c.rankTier!), tier: c.rankTier! }));
  const before = points.filter((p) => p.t < start).at(-1);
  const data = [
    // A medalha que valia no começo do período, se o app já conhecia.
    ...(before ? [{ ...before, t: start }] : []),
    ...points.filter((p) => p.t >= start),
    // O último degrau vai até hoje.
    { ...points.at(-1)!, t: end },
  ];
  const firstKnown = points[0].t;
  const steps = data.map((d) => d.step);
  const min = Math.max(1, Math.min(...steps) - 3);
  const max = Math.min(36, Math.max(...steps) + 3);
  const reversed = [...known].reverse();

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
          <LineChart data={data} margin={{ top: 8, right: 16, bottom: 0, left: 0 }}>
            <CartesianGrid stroke="var(--border)" strokeOpacity={0.6} />
            <XAxis
              dataKey="t"
              type="number"
              scale="time"
              domain={[start, end]}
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
              formatter={(_v, _n, item) => [rank(item.payload.tier)?.label ?? "—", "Medalha"]}
              contentStyle={{
                background: "var(--card)",
                border: "1px solid var(--border)",
                borderRadius: 6,
                color: "var(--foreground)",
              }}
              labelStyle={{ color: "var(--muted)" }}
              itemStyle={{ color: "var(--foreground)" }}
            />
            <Line
              type="stepAfter"
              dataKey="step"
              stroke="var(--gold)"
              strokeWidth={2}
              dot={{ r: 4, fill: "var(--gold)", stroke: "var(--card)", strokeWidth: 2 }}
              isAnimationActive={false}
            />
          </LineChart>
        </ResponsiveContainer>
      </div>
      <ul className="mt-4 divide-y divide-border">
        {reversed.map((c, i) => {
          const previous = reversed[i + 1];
          const up = previous && rankStep(c.rankTier!) > rankStep(previous.rankTier!);
          return (
            <li key={`${c.at}-${c.rankTier}`} className="flex flex-wrap items-center justify-between gap-2 py-2">
              <Medalha rankTier={c.rankTier} leaderboardRank={c.leaderboardRank} size={36} />
              <span className="flex items-center gap-2 text-sm text-muted">
                {previous ? (
                  <Badge tone={up ? "good" : "bad"}>{up ? "subiu" : "desceu"}</Badge>
                ) : (
                  <Badge>primeira registrada</Badge>
                )}
                {date.format(new Date(c.at!))}
              </span>
            </li>
          );
        })}
      </ul>
      {firstKnown > start && (
        <p className="mt-2 text-xs text-muted">
          Antes de {date.format(new Date(firstKnown))} o app ainda não tinha registro da sua medalha.
        </p>
      )}
      <p className="mt-2 text-xs text-muted">
        A data é quando o app viu a medalha nova (num Raio-X ou ao abrir o app), não o minuto exato da troca.
      </p>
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
