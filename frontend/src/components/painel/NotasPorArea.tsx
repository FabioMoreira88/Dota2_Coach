"use client";

import { Contagem } from "@/components/raio-x/Animados";
import { Anel } from "@/components/raio-x/Anel";
import { IconeMetrica, Medalhao } from "@/components/raio-x/Icones";
import { Card } from "@/components/ui/Card";
import type { Painel } from "@/lib/api/me";
import { AREA_LABELS, formatDecimal } from "@/lib/labels";
import type { TipoIcone } from "@/lib/raio-x/visual";

type Area = NonNullable<NonNullable<Painel["areaTrends"]>[number]["area"]>;

const ICONE_AREA: Record<Area, TipoIcone> = {
  LANE: "rota",
  FIGHTS: "kda",
  ITEMS: "item",
  VISION: "visao",
  SURVIVAL: "vida",
};

/** Cor de uma nota de 0 a 10: verde a partir de 7, dourado de 5 a 7, vermelho abaixo. */
export function corDaNota(nota: number | null | undefined): string {
  if (nota == null) return "var(--muted)";
  return nota >= 7 ? "var(--good)" : nota >= 5 ? "var(--gold)" : "var(--bad)";
}

/**
 * Média das notas do coach por área nas partidas analisadas: um radar com o agora e o antes, e um cartão por área com
 * o anel da nota, a variação e as últimas notas em colunas.
 */
export function NotasPorArea({ painel }: { painel: Painel }) {
  const trends = (painel.areaTrends ?? []).filter((t) => t.area);
  return (
    <Card title="Notas por área">
      {trends.length === 0 ? (
        <p className="text-sm text-muted">As notas aparecem depois da primeira partida analisada com comentário.</p>
      ) : (
        <div className="grid items-center gap-6 lg:grid-cols-[minmax(0,320px)_1fr]">
          <Radar trends={trends} />
          <ul className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
            {trends.map((t, i) => (
              <CartaoArea key={t.area} t={t} atraso={i * 90} />
            ))}
          </ul>
        </div>
      )}
    </Card>
  );
}

type Trend = NonNullable<Painel["areaTrends"]>[number];

function CartaoArea({ t, atraso }: { t: Trend; atraso: number }) {
  const area = t.area as Area;
  const nota = t.recentAverage;
  const diff = nota != null && t.previousAverage != null ? nota - t.previousAverage : null;
  const cor = corDaNota(nota);
  const ultimas = t.lastScores ?? [];
  return (
    <li
      className="surge card-edge relative flex flex-col gap-2 overflow-hidden rounded-lg border border-border bg-card p-3"
      style={{ animationDelay: `${atraso}ms` }}
      aria-label={`${AREA_LABELS[area]}: nota ${formatDecimal(nota)}`}
    >
      <span aria-hidden className="absolute inset-x-0 top-0 h-0.5" style={{ background: cor }} />
      <div className="flex items-center gap-2">
        <Medalhao tipo={ICONE_AREA[area]} size={34} />
        <span className="min-w-0 flex-1 truncate font-medium">{AREA_LABELS[area]}</span>
      </div>
      <div className="flex items-center gap-3">
        <div className="relative">
          <Anel
            valor={nota != null ? nota / 10 : null}
            size={64}
            rotulo={`Nota de ${AREA_LABELS[area]}`}
            cor={cor}
            texto=""
          />
          <span
            className="absolute inset-0 flex items-center justify-center font-display text-xl font-bold"
            style={{ color: cor }}
          >
            <Contagem valor={nota} formatar={(v) => formatDecimal(v)} />
          </span>
        </div>
        {ultimas.length > 0 && <UltimasNotas notas={ultimas} />}
      </div>
      <div className="flex items-center justify-between gap-2 text-xs text-muted">
        <span>
          {t.matches ?? 0} {t.matches === 1 ? "partida" : "partidas"}
        </span>
        {diff != null && Math.abs(diff) >= 0.05 && (
          <span
            className="shrink-0 rounded-full px-2 py-0.5 text-xs font-bold whitespace-nowrap tabular-nums"
            style={{
              color: diff > 0 ? "var(--good)" : "var(--bad)",
              background: `color-mix(in srgb, ${diff > 0 ? "var(--good)" : "var(--bad)"} 14%, transparent)`,
            }}
            title={`antes ${formatDecimal(t.previousAverage)}`}
          >
            {diff > 0 ? "▲" : "▼"} {formatDecimal(Math.abs(diff))}
          </span>
        )}
      </div>
    </li>
  );
}

/** Últimas notas em colunas (a mais antiga à esquerda), cada uma na cor da nota. */
function UltimasNotas({ notas }: { notas: number[] }) {
  return (
    <div className="flex-1" aria-label={`Últimas notas: ${notas.join(", ")}`} role="img">
      <div className="flex h-12 items-end gap-1">
        {notas.map((n, i) => (
          <span key={i} className="flex h-full flex-1 flex-col justify-end">
            <span
              className="coluna-cresce block rounded-t-sm"
              style={{ height: `${Math.max(8, n * 10)}%`, background: corDaNota(n), animationDelay: `${i * 70}ms` }}
              title={`nota ${n}`}
            />
          </span>
        ))}
      </div>
      <div className="mt-0.5 flex gap-1 text-center text-[10px] text-muted tabular-nums">
        {notas.map((n, i) => (
          <span key={i} className="flex-1">
            {n}
          </span>
        ))}
      </div>
    </div>
  );
}

/** Radar de 5 pontas: a média recente preenchida e a anterior tracejada, com o ícone de cada área nas pontas. */
function Radar({ trends }: { trends: Trend[] }) {
  const n = trends.length;
  if (n < 3) return null;
  const c = 150;
  const raio = 105;
  const ponto = (i: number, v: number) => {
    const a = -Math.PI / 2 + (i * 2 * Math.PI) / n;
    return [c + Math.cos(a) * raio * (v / 10), c + Math.sin(a) * raio * (v / 10)] as const;
  };
  const poligono = (vals: (number | null | undefined)[]) =>
    vals.map((v, i) => ponto(i, Math.max(0, Math.min(10, v ?? 0))).join(",")).join(" ");
  const temAntes = trends.some((t) => t.previousAverage != null);
  return (
    <figure className="mx-auto w-full max-w-[320px]">
      <svg viewBox="-30 0 360 300" role="img" aria-label="Radar das notas por área" className="w-full">
        {[2.5, 5, 7.5, 10].map((v) => (
          <polygon key={v} points={poligono(trends.map(() => v))} fill="none" stroke="var(--border)" strokeWidth={1} />
        ))}
        {trends.map((_, i) => {
          const [x, y] = ponto(i, 10);
          return <line key={i} x1={c} y1={c} x2={x} y2={y} stroke="var(--border)" strokeWidth={1} />;
        })}
        {temAntes && (
          <polygon
            points={poligono(trends.map((t) => t.previousAverage))}
            fill="none"
            stroke="var(--muted)"
            strokeWidth={1.5}
            strokeDasharray="4 4"
          />
        )}
        <g className="radar-cresce" style={{ transformOrigin: `${c}px ${c}px` }}>
          <polygon
            points={poligono(trends.map((t) => t.recentAverage))}
            fill="color-mix(in srgb, var(--gold) 28%, transparent)"
            stroke="var(--gold)"
            strokeWidth={2}
            strokeLinejoin="round"
          />
          {trends.map((t, i) => {
            const [x, y] = ponto(i, Math.max(0, Math.min(10, t.recentAverage ?? 0)));
            return (
              <circle
                key={i}
                cx={x}
                cy={y}
                r={4}
                fill={corDaNota(t.recentAverage)}
                stroke="var(--card)"
                strokeWidth={2}
              />
            );
          })}
        </g>
        {trends.map((t, i) => {
          const [x, y] = ponto(i, 12.6);
          return (
            <g key={t.area} transform={`translate(${x - 11} ${y - 18})`}>
              <IconeMetrica tipo={ICONE_AREA[t.area as Area]} size={22} />
              <text x={11} y={34} textAnchor="middle" fontSize={11} fill="var(--foreground)">
                {AREA_LABELS[t.area as Area]}
              </text>
            </g>
          );
        })}
      </svg>
      {temAntes && (
        <figcaption className="flex justify-center gap-4 text-xs text-muted">
          <span className="flex items-center gap-1.5">
            <span className="inline-block h-2.5 w-2.5 rounded-full bg-gold" /> agora
          </span>
          <span className="flex items-center gap-1.5">
            <span className="inline-block w-4 border-t-2 border-dashed border-muted" /> antes
          </span>
        </figcaption>
      )}
    </figure>
  );
}
