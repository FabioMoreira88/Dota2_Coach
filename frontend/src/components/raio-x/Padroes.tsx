"use client";

import { Card } from "@/components/ui/Card";
import { formatar } from "@/lib/raio-x/formato";
import { type PatternBucket, taxa, type XRayMetrics } from "@/lib/raio-x/metricas";
import type { TipoIcone } from "@/lib/raio-x/visual";
import { Anel } from "./Anel";
import { IconeMetrica, Medalhao } from "./Icones";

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
  const queda = depoisVitoria != null && depoisDerrota != null ? depoisVitoria - depoisDerrota : 0;
  return (
    <div className="space-y-6">
      <p className="text-xs text-muted">
        Últimas {p.matches ?? 0} partidas · colunas apagadas têm poucas partidas (só um indício).
      </p>
      <Card title="Depois de vencer ou perder">
        <div className="grid items-center gap-4 sm:grid-cols-[1fr_auto_1fr]">
          <Bloco icone="vitoria" titulo="Depois de uma vitória" valor={depoisVitoria} jogos={p.afterWin?.games ?? 0} />
          <span aria-hidden className="text-center font-display text-2xl text-muted">
            vs
          </span>
          <Bloco icone="alerta" titulo="Depois de uma derrota" valor={depoisDerrota} jogos={p.afterLoss?.games ?? 0} />
        </div>
        {queda >= 0.1 && (
          <p className="surge mt-4 flex items-center gap-3 rounded-md border border-bad/60 bg-[color-mix(in_srgb,var(--bad)_8%,transparent)] p-3 text-sm">
            <Medalhao tipo="tempo" size={32} />
            <span>
              <strong className="text-bad">−{Math.round(queda * 100)} p.p.</strong> depois de perder. Pausa curta antes
              da próxima.
            </span>
          </p>
        )}
      </Card>
      <div className="grid gap-6 lg:grid-cols-3">
        <Card title="Ordem na sessão">
          <Colunas grupos={p.bySessionGame ?? []} />
        </Card>
        <Card title="Horário">
          <Colunas grupos={p.byPeriod ?? []} />
        </Card>
        <Card title="Duração">
          <Colunas grupos={p.byDuration ?? []} />
        </Card>
      </div>
    </div>
  );
}

function Bloco({
  icone,
  titulo,
  valor,
  jogos,
}: {
  icone: TipoIcone;
  titulo: string;
  valor: number | null;
  jogos: number;
}) {
  return (
    <div className="flex flex-col items-center gap-2 text-center">
      <div className="relative">
        <Anel valor={valor} size={110} rotulo={titulo} />
        <span className="absolute -top-1 -right-1">
          <Medalhao tipo={icone} size={34} />
        </span>
      </div>
      <p className="text-sm font-medium">{titulo}</p>
      <p className="text-xs text-muted">{jogos} partidas</p>
    </div>
  );
}

/** Rótulo curto e o desenho de cada grupo (lua para madrugada, sol para a tarde...). */
export function rotuloCurto(label: string | undefined): { curto: string; dica: string; simbolo: Simbolo } {
  const l = label ?? "";
  const ordem = /^(\d)ª/.exec(l);
  if (ordem) return { curto: `${ordem[1]}ª${/ou mais/.test(l) ? "+" : ""}`, dica: l, simbolo: "jogo" };
  const periodo = /^(madrugada|manhã|tarde|noite)\s*\((.*)\)/i.exec(l);
  if (periodo) {
    const nome = periodo[1].toLowerCase();
    const simbolo: Simbolo =
      nome === "madrugada" ? "lua" : nome === "manhã" ? "nascer" : nome === "tarde" ? "sol" : "por";
    return { curto: nome.charAt(0).toUpperCase() + nome.slice(1), dica: periodo[2], simbolo };
  }
  const menos = /menos de (\d+)/.exec(l);
  if (menos) return { curto: `<${menos[1]}`, dica: l, simbolo: "ampulheta" };
  const faixa = /(\d+) a (\d+)/.exec(l);
  if (faixa) return { curto: `${faixa[1]}–${faixa[2]}`, dica: l, simbolo: "ampulheta" };
  const mais = /(\d+) min ou mais/.exec(l);
  if (mais) return { curto: `${mais[1]}+`, dica: l, simbolo: "ampulheta" };
  return { curto: l, dica: l, simbolo: "jogo" };
}

export type Simbolo = "jogo" | "lua" | "nascer" | "sol" | "por" | "ampulheta";

/** Desenho de um grupo de partidas (lua para madrugada, sol para a tarde, ampulheta para a duração...). */
export function Desenho({ simbolo, size = 22 }: { simbolo: Simbolo; size?: number }) {
  const comum = {
    width: size,
    height: size,
    viewBox: "0 0 24 24",
    fill: "none",
    stroke: "currentColor",
    strokeWidth: 1.6,
    strokeLinecap: "round" as const,
    "aria-hidden": true,
  };
  switch (simbolo) {
    case "lua":
      return (
        <svg {...comum} style={{ color: "#8f7cf0" }}>
          <path d="M19 14.5A7.5 7.5 0 119.5 5a6 6 0 009.5 9.5z" fill="currentColor" fillOpacity="0.25" />
        </svg>
      );
    case "nascer":
      return (
        <svg {...comum} style={{ color: "#e0913a" }}>
          <path d="M6 16a6 6 0 0112 0z" fill="currentColor" fillOpacity="0.25" />
          <path d="M3 19h18M12 5v3M5.5 9.5l2 2M18.5 9.5l-2 2" />
        </svg>
      );
    case "sol":
      return (
        <svg {...comum} style={{ color: "var(--gold)" }}>
          <circle cx="12" cy="12" r="4.5" fill="currentColor" fillOpacity="0.25" />
          <path d="M12 2.5v2.5M12 19v2.5M2.5 12H5M19 12h2.5M5.3 5.3l1.8 1.8M16.9 16.9l1.8 1.8M5.3 18.7l1.8-1.8M16.9 7.1l1.8-1.8" />
        </svg>
      );
    case "por":
      return (
        <svg {...comum} style={{ color: "#e0603a" }}>
          <path d="M6 16a6 6 0 0112 0z" fill="currentColor" fillOpacity="0.25" />
          <path d="M3 19h18M12 8v-3M10 6.5l2-1.5 2 1.5" />
        </svg>
      );
    case "ampulheta":
      return <IconeMetrica tipo="tempo" size={size} />;
    default:
      return <IconeMetrica tipo="partidas" size={size} />;
  }
}

/** Colunas de % de vitória por grupo, com a linha dos 50%, o desenho do grupo e as mortes por partida. */
function Colunas({ grupos }: { grupos: PatternBucket[] }) {
  const comJogos = grupos.filter((g) => (g.result?.games ?? 0) > 0);
  if (comJogos.length === 0) {
    return <p className="text-sm text-muted">Sem partidas.</p>;
  }
  const confiaveis = comJogos.filter((g) => (g.result?.games ?? 0) >= 10);
  const melhor = [...confiaveis].sort((a, b) => (taxa(b.result) ?? 0) - (taxa(a.result) ?? 0))[0];
  return (
    <ul className="flex h-60 items-end gap-2">
      {comJogos.map((g, i) => {
        const t = taxa(g.result) ?? 0;
        const poucas = (g.result?.games ?? 0) < 10;
        const r = rotuloCurto(g.label);
        const destaque = g === melhor;
        return (
          <li
            key={g.label}
            className="flex h-full flex-1 flex-col items-center justify-end gap-1 text-center"
            title={`${g.label}: ${g.result?.wins}/${g.result?.games} vitórias · ${formatar(g.deathsPerMatch, "DECIMAL")} mortes por partida`}
          >
            <span className={`text-xs font-bold tabular-nums ${t >= 0.5 ? "text-good" : "text-bad"}`}>
              {destaque && (
                <span aria-label="melhor" className="text-gold">
                  ★{" "}
                </span>
              )}
              {formatar(t, "PERCENT")}
            </span>
            <div className="relative flex w-full flex-1 items-end rounded bg-border/40">
              <span className="absolute inset-x-0 top-1/2 border-t border-dashed border-foreground/30" />
              <div
                className={`coluna-cresce w-full rounded ${t >= 0.5 ? "bg-good" : "bg-bad"} ${poucas ? "opacity-40" : ""}`}
                style={{
                  height: `${Math.max(4, t * 100)}%`,
                  animationDelay: `${i * 90}ms`,
                  boxShadow: destaque ? "0 0 0 2px var(--gold)" : undefined,
                }}
              />
            </div>
            <Desenho simbolo={r.simbolo} />
            <span className="text-xs leading-tight font-semibold">{r.curto}</span>
            <span className="flex items-center gap-0.5 text-[10px] text-muted" aria-label="mortes por partida">
              <IconeMetrica tipo="morte" size={12} />
              {formatar(g.deathsPerMatch, "DECIMAL")}
            </span>
            <span className={`text-[10px] text-muted ${poucas ? "italic" : ""}`}>{g.result?.games}p</span>
          </li>
        );
      })}
    </ul>
  );
}
