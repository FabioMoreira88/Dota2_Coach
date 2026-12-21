"use client";

import { Contagem } from "@/components/raio-x/Animados";
import { Medalhao } from "@/components/raio-x/Icones";
import { Card } from "@/components/ui/Card";
import type { Evolution } from "@/lib/api/evolucao";
import { type FocusMetric, formatMetric, METRICS } from "@/lib/labels";
import { iconeDaMetrica } from "@/lib/raio-x/visual";
import { COLUNAS, RaioXTabela, tendencia, type Tendencia } from "./RaioXTabela";

type XRay = NonNullable<Evolution["xRays"]>[number];

const COR: Record<Tendencia, string> = { melhorou: "var(--good)", piorou: "var(--bad)", igual: "var(--muted)" };
const dia = new Intl.DateTimeFormat("pt-BR", { day: "2-digit", month: "2-digit" });

/** As métricas que ganham cartão próprio; as mortes por fase vão juntas num gráfico de colunas empilhadas. */
const CARTOES = COLUNAS.filter((c) => !c.key.startsWith("deaths"));

const FASES = [
  { key: "deaths0to10", label: "0 a 10 min", cor: "var(--series-1)" },
  { key: "deaths10to20", label: "10 a 20 min", cor: "var(--series-2)" },
  { key: "deaths20to30", label: "20 a 30 min", cor: "var(--series-3)" },
  { key: "deaths30Plus", label: "30 min ou mais", cor: "var(--series-4)" },
] as const;

/**
 * Aba Números: do primeiro ao último Raio-X, um placar do que melhorou e piorou, um cartão por métrica com o valor
 * atual contando, a diferença desde o primeiro e uma linha que se desenha com um ponto por Raio-X, e as mortes por
 * fase em colunas empilhadas. A tabela completa fica no fim.
 */
export function Numeros({ xRays }: { xRays: XRay[] }) {
  if (xRays.length === 0) {
    return (
      <Card title="Seus números">
        <div className="flex items-center gap-3">
          <Medalhao tipo="raiox" size={52} />
          <p className="text-sm text-muted">Gere um Raio-X no painel para começar a acompanhar seus números.</p>
        </div>
      </Card>
    );
  }
  const primeiro = xRays[0];
  const ultimo = xRays.at(-1)!;
  const tendencias = COLUNAS.map((c) => tendencia(c.metric, ultimo[c.key], primeiro[c.key])).filter(
    (t): t is Tendencia => t != null,
  );
  return (
    <div className="space-y-6">
      {xRays.length > 1 && (
        <Card title={`Do primeiro Raio-X (${dia.format(new Date(primeiro.collectedAt ?? 0))}) até hoje`}>
          <Placar tendencias={tendencias} />
        </Card>
      )}
      <ul className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
        {CARTOES.map((c, i) => (
          <CartaoSerie key={c.key} metric={c.metric} label={c.label} xRays={xRays} chave={c.key} atraso={i * 80} />
        ))}
      </ul>
      <MortesPorFase xRays={xRays} />
      <details className="group">
        <summary className="cursor-pointer text-sm text-muted hover:text-foreground">Ver a tabela completa</summary>
        <div className="mt-3">
          <RaioXTabela xRays={xRays} />
        </div>
      </details>
    </div>
  );
}

function Placar({ tendencias }: { tendencias: Tendencia[] }) {
  const n = (t: Tendencia) => tendencias.filter((x) => x === t).length;
  const partes = (
    [
      ["melhorou", "melhoraram", "▲"],
      ["igual", "iguais", "●"],
      ["piorou", "pioraram", "▼"],
    ] as const
  )
    .map(([t, texto, simbolo]) => ({ t, texto, simbolo, n: n(t) }))
    .filter((x) => x.n > 0);
  return (
    <div className="space-y-1.5">
      <div
        className="barra-cresce flex h-8 gap-0.5 overflow-hidden rounded-full"
        role="img"
        aria-label={partes.map((p) => `${p.n} ${p.texto}`).join(", ")}
      >
        {partes.map((p) => (
          <span
            key={p.t}
            className="flex items-center justify-center text-sm font-bold text-white"
            style={{ flex: p.n, background: COR[p.t] }}
          >
            {p.simbolo} {p.n}
          </span>
        ))}
      </div>
      <div className="flex flex-wrap gap-x-4 text-xs text-muted">
        {partes.map((p) => (
          <span key={p.t} className="flex items-center gap-1.5">
            <span className="inline-block h-2.5 w-2.5 rounded-full" style={{ background: COR[p.t] }} />
            <strong className="tabular-nums">{p.n}</strong> {p.texto}
          </span>
        ))}
      </div>
    </div>
  );
}

function CartaoSerie({
  metric,
  label,
  xRays,
  chave,
  atraso,
}: {
  metric: FocusMetric;
  label: string;
  xRays: XRay[];
  chave: (typeof COLUNAS)[number]["key"];
  atraso: number;
}) {
  const valores = xRays.map((x) => x[chave] ?? null);
  const ultimo = valores.at(-1);
  const primeiro = valores.find((v) => v != null);
  const t = xRays.length > 1 ? tendencia(metric, ultimo ?? undefined, primeiro ?? undefined) : null;
  const cor = t ? COR[t] : "var(--accent)";
  const diff = ultimo != null && primeiro != null && t && t !== "igual" ? ultimo - primeiro : null;
  return (
    <li
      className="surge card-edge relative flex flex-col gap-2 overflow-hidden rounded-lg border border-border bg-card p-3"
      style={{ animationDelay: `${atraso}ms` }}
      aria-label={`${METRICS[metric].label}: ${formatMetric(ultimo, metric)}`}
    >
      <span aria-hidden className="absolute inset-x-0 top-0 h-0.5" style={{ background: cor }} />
      <div className="flex items-center gap-2.5">
        <Medalhao tipo={iconeDaMetrica(METRICS[metric].label)} size={36} />
        <div className="min-w-0 flex-1">
          <p className="truncate text-xs text-muted">{METRICS[metric].label}</p>
          <p className="font-display text-2xl leading-tight font-bold">
            <Contagem valor={ultimo} formatar={(v) => formatMetric(v, metric)} />
          </p>
        </div>
        {t && (
          <span
            className="shrink-0 rounded-full px-2 py-0.5 text-xs font-bold whitespace-nowrap tabular-nums"
            style={{ color: cor, background: `color-mix(in srgb, ${cor} 14%, transparent)` }}
            title={`desde o primeiro Raio-X (${label})`}
          >
            {diff == null ? "● igual" : `${diff > 0 ? "▲" : "▼"} ${diferenca(metric, diff)}`}
          </span>
        )}
      </div>
      <Linha valores={valores} metric={metric} cor={cor} datas={xRays.map((x) => x.collectedAt)} />
    </li>
  );
}

function diferenca(metric: FocusMetric, d: number) {
  const abs = Math.abs(d);
  if (METRICS[metric].unit === "PERCENT") {
    return `${(abs * 100).toLocaleString("pt-BR", { maximumFractionDigits: 1 })} p.p.`;
  }
  return formatMetric(abs, metric);
}

/** Linha pequena de um ponto por Raio-X, que se desenha ao abrir; cada ponto na cor da mudança para o anterior. */
function Linha({
  valores,
  metric,
  cor,
  datas,
}: {
  valores: (number | null)[];
  metric: FocusMetric;
  cor: string;
  datas: (string | undefined)[];
}) {
  const pontos = valores.map((v, i) => ({ v, i })).filter((p): p is { v: number; i: number } => p.v != null);
  if (pontos.length === 0) {
    return <p className="text-xs text-muted">Sem dados.</p>;
  }
  const w = 260;
  const h = 64;
  const pad = 8;
  const min = Math.min(...pontos.map((p) => p.v));
  const max = Math.max(...pontos.map((p) => p.v));
  const faixa = max - min || Math.abs(max) || 1;
  const x = (i: number) => (valores.length === 1 ? w / 2 : pad + (i * (w - 2 * pad)) / (valores.length - 1));
  const y = (v: number) => h - pad - ((v - min) / faixa) * (h - 2 * pad);
  const d = pontos.map((p, j) => `${j === 0 ? "M" : "L"}${x(p.i).toFixed(1)},${y(p.v).toFixed(1)}`).join(" ");
  const area = `${d} L${x(pontos.at(-1)!.i).toFixed(1)},${h} L${x(pontos[0].i).toFixed(1)},${h} Z`;
  return (
    <div>
      <svg viewBox={`0 0 ${w} ${h}`} className="h-16 w-full" preserveAspectRatio="none" aria-hidden>
        <path d={area} fill={cor} opacity={0.12} />
        <path
          d={d}
          pathLength={1}
          fill="none"
          stroke={cor}
          strokeWidth={2.5}
          strokeLinejoin="round"
          className="linha-desenha"
          vectorEffect="non-scaling-stroke"
        />
        {pontos.map((p, j) => {
          const anterior = pontos[j - 1];
          const t = anterior ? tendencia(metric, p.v, anterior.v) : null;
          return (
            <circle
              key={p.i}
              cx={x(p.i)}
              cy={y(p.v)}
              r={j === pontos.length - 1 ? 4.5 : 3}
              fill={t ? COR[t] : "var(--muted)"}
              stroke="var(--card)"
              strokeWidth={1.5}
            >
              <title>
                {datas[p.i] ? dia.format(new Date(datas[p.i]!)) : ""}: {formatMetric(p.v, metric)}
              </title>
            </circle>
          );
        })}
      </svg>
      <div className="flex justify-between text-[10px] text-muted tabular-nums">
        <span>{datas[0] ? dia.format(new Date(datas[0])) : ""}</span>
        <span>
          mín {formatMetric(min, metric)} · máx {formatMetric(max, metric)}
        </span>
        <span>{datas.at(-1) ? dia.format(new Date(datas.at(-1)!)) : ""}</span>
      </div>
    </div>
  );
}

/** Mortes por fase em colunas empilhadas, uma por Raio-X: a altura é o total de mortes e cada cor uma fase. */
function MortesPorFase({ xRays }: { xRays: XRay[] }) {
  const totais = xRays.map((x) => FASES.reduce((s, f) => s + (x[f.key] ?? 0), 0));
  const max = Math.max(...totais, 0.1);
  if (totais.every((t) => t === 0)) return null;
  return (
    <Card title="Mortes por fase da partida">
      <div className="flex items-end gap-3 overflow-x-auto pb-1">
        {xRays.map((x, i) => (
          <div key={x.id} className="flex min-w-12 flex-1 flex-col items-center gap-1">
            <span className="text-xs font-semibold tabular-nums">
              {totais[i].toLocaleString("pt-BR", { maximumFractionDigits: 1 })}
            </span>
            <div
              className="coluna-cresce flex h-40 w-full max-w-14 flex-col-reverse overflow-hidden rounded-t-md"
              style={{ animationDelay: `${i * 80}ms` }}
              role="img"
              aria-label={`${dia.format(new Date(x.collectedAt ?? 0))}: ${FASES.map((f) => `${f.label} ${(x[f.key] ?? 0).toLocaleString("pt-BR", { maximumFractionDigits: 1 })}`).join(", ")}`}
            >
              <span style={{ flex: max - totais[i] }} className="order-last" />
              {FASES.map((f) => (
                <span
                  key={f.key}
                  style={{ flex: x[f.key] ?? 0, background: f.cor }}
                  className="border-t border-card"
                  title={`${f.label}: ${(x[f.key] ?? 0).toLocaleString("pt-BR", { maximumFractionDigits: 1 })}`}
                />
              ))}
            </div>
            <span className="text-[11px] text-muted">{dia.format(new Date(x.collectedAt ?? 0))}</span>
          </div>
        ))}
      </div>
      <div className="mt-3 flex flex-wrap gap-x-4 gap-y-1 text-xs text-muted">
        {FASES.map((f) => (
          <span key={f.key} className="flex items-center gap-1.5">
            <span className="inline-block h-2.5 w-2.5 rounded-sm" style={{ background: f.cor }} />
            {f.label}
          </span>
        ))}
      </div>
    </Card>
  );
}
