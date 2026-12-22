"use client";

import { Anel } from "@/components/raio-x/Anel";
import { Card } from "@/components/ui/Card";
import { type HeroComparison, useHeroComparison } from "@/lib/api/jogo";

type Metrica = NonNullable<HeroComparison["metrics"]>[number];

/** Percentil "bom": para mortes, morrer menos que os outros é o que conta. */
export function percentilBom(m: Metrica) {
  const p = m.percentile ?? 0;
  return m.higherIsBetter === false ? 1 - p : p;
}

/** Valor público num percentil, interpolando a curva da OpenDota. */
export function valorNoPercentil(m: Metrica, alvo: number) {
  const curva = m.curve ?? [];
  if (curva.length === 0) {
    return null;
  }
  for (let i = 1; i < curva.length; i++) {
    const a = curva[i - 1];
    const b = curva[i];
    if (alvo <= (b.percentile ?? 0)) {
      const vao = (b.percentile ?? 0) - (a.percentile ?? 0);
      const t = vao <= 0 ? 0 : (alvo - (a.percentile ?? 0)) / vao;
      return (a.value ?? 0) + t * ((b.value ?? 0) - (a.value ?? 0));
    }
  }
  return curva[curva.length - 1].value ?? null;
}

const casas = (key?: string) => (key === "deaths_per_min" ? 2 : key === "last_hits_per_min" ? 1 : 0);

const fmt = (v: number | null | undefined, n: number) =>
  v == null ? "–" : v.toLocaleString("pt-BR", { maximumFractionDigits: n, minimumFractionDigits: n });

/** Verde acima de 60%, vermelho abaixo de 40% e dourado no meio. */
export const tomDoPercentil = (bom: number) => (bom >= 0.6 ? "var(--good)" : bom <= 0.4 ? "var(--bad)" : "var(--gold)");

/** Suas partidas com o herói contra a distribuição de quem joga ele: uma régua de percentil por métrica. */
export function VoceVsMedia({ heroId, heroName }: { heroId: number; heroName: string }) {
  const c = useHeroComparison(heroId);
  const metricas = c.data?.metrics ?? [];
  if (!c.data || (c.data.games ?? 0) === 0 || metricas.length === 0) {
    return null;
  }
  const geral = metricas.reduce((s, m) => s + percentilBom(m), 0) / metricas.length;
  return (
    <Card title={`Você vs quem joga ${heroName}`}>
      <div className="grid gap-5 md:grid-cols-[auto_1fr] md:items-center">
        <div className="flex flex-col items-center gap-2 text-center">
          <Anel
            valor={geral}
            size={96}
            cor={tomDoPercentil(geral)}
            rotulo="Sua posição média entre os jogadores do herói"
          />
          <p className="max-w-40 text-xs text-muted">
            Média das suas últimas {c.data.games} partidas de {heroName}
          </p>
        </div>
        <ul className="space-y-4">
          {metricas.map((m, i) => (
            <Regua key={m.key} m={m} atraso={i * 120} />
          ))}
        </ul>
      </div>
      <p className="mt-4 text-xs text-muted">
        Percentis de partidas públicas recentes do herói (OpenDota). O traço é a mediana; o seu marcador mostra onde
        você está.
      </p>
    </Card>
  );
}

function Regua({ m, atraso }: { m: Metrica; atraso: number }) {
  const bom = percentilBom(m);
  const pos = Math.round((m.percentile ?? 0) * 100);
  const n = casas(m.key);
  const mediana = valorNoPercentil(m, 0.5);
  const tom = tomDoPercentil(bom);
  const frase =
    m.higherIsBetter === false
      ? `Morre menos que ${Math.round(bom * 100)}% dos jogadores`
      : `Melhor que ${Math.round(bom * 100)}% dos jogadores`;
  // Para mortes, a régua vai do pior (direita = mais mortes) e o verde fica à esquerda.
  const gradiente =
    m.higherIsBetter === false
      ? "linear-gradient(90deg, color-mix(in srgb, var(--good) 45%, transparent), color-mix(in srgb, var(--bad) 45%, transparent))"
      : "linear-gradient(90deg, color-mix(in srgb, var(--bad) 45%, transparent), color-mix(in srgb, var(--good) 45%, transparent))";
  return (
    <li className="surge space-y-1.5" style={{ animationDelay: `${atraso}ms` }}>
      <div className="flex flex-wrap items-baseline justify-between gap-2 text-sm">
        <span className="font-semibold">{m.label}</span>
        <span className="tabular-nums">
          <strong style={{ color: tom }}>{fmt(m.yours, n)}</strong>
          <span className="text-muted"> · mediana {fmt(mediana, n)}</span>
        </span>
      </div>
      <div
        className="relative h-3 rounded-full"
        style={{ background: gradiente }}
        role="meter"
        aria-label={`${m.label}: percentil ${pos}`}
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={pos}
      >
        <span aria-hidden className="absolute inset-y-[-3px] left-1/2 w-px bg-foreground/60" />
        <span
          aria-hidden
          className="regua-marcador absolute top-1/2 h-5 w-5 -translate-x-1/2 -translate-y-1/2 rounded-full border-2 border-background shadow"
          style={{ left: `${pos}%`, background: tom, animationDelay: `${atraso}ms` }}
        />
      </div>
      <p className="text-xs" style={{ color: tom }}>
        {frase}
      </p>
    </li>
  );
}
