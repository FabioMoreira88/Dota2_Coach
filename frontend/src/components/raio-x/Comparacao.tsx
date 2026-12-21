"use client";

import { HeroiIcone } from "@/components/jogo/Imagens";
import { Card } from "@/components/ui/Card";
import { formatar } from "@/lib/raio-x/formato";
import {
  type BenchmarkMetric,
  BENCHMARKS,
  faixaPercentil,
  type StatBlock,
  type XRayMetrics,
} from "@/lib/raio-x/metricas";

/**
 * Aba Comparação: em que percentil a sua média está entre todas as partidas públicas do herói (faixas abaixo, bronze,
 * prata e ouro) e as suas últimas partidas contra as anteriores do recorte.
 */
export function Comparacao({ metrics }: { metrics: XRayMetrics }) {
  const herois = [...(metrics.benchmarks ?? [])].sort((a, b) => (b.games ?? 0) - (a.games ?? 0)).slice(0, 6);
  return (
    <div className="space-y-6">
      <Card title="Você contra outros jogadores do herói">
        <p className="mb-2 text-sm text-muted">
          Onde a sua média fica entre todas as partidas públicas do herói, de todas as faixas e posições. O traço no
          meio é a mediana (metade dos jogadores fica abaixo).
        </p>
        <Legenda />
        {herois.length === 0 ? (
          <p className="text-sm text-muted">Sem comparação disponível neste Raio-X.</p>
        ) : (
          <div className="mt-4 grid gap-4 md:grid-cols-2">
            {herois.map((h) => (
              <section key={h.heroId ?? h.name} className="rounded-lg border border-border p-3">
                <header className="mb-3 flex items-center gap-2">
                  <HeroiIcone hero={h.heroId ?? h.name} size={32} />
                  <h3 className="flex-1 font-semibold">{h.name}</h3>
                  <span className="text-xs text-muted">{h.games} partidas</span>
                </header>
                <ul className="space-y-2.5">
                  {(Object.keys(BENCHMARKS) as BenchmarkMetric[]).map((k) => {
                    const m = h.metrics?.[k];
                    if (!m || m.percentile == null) return null;
                    const info = BENCHMARKS[k];
                    const f = faixaPercentil(m.percentile, info.higherIsBetter);
                    return (
                      <li key={k}>
                        <div className="flex justify-between text-sm">
                          <span>{info.label}</span>
                          <span className="tabular-nums">
                            <strong>{formatar(m.playerValue, "DECIMAL")}</strong>{" "}
                            <span className="text-xs font-semibold" style={{ color: f.cor }}>
                              {f.nome} · p{Math.round(m.percentile * 100)}
                            </span>
                          </span>
                        </div>
                        <Regua p={f.p} cor={f.cor} />
                      </li>
                    );
                  })}
                </ul>
              </section>
            ))}
          </div>
        )}
      </Card>
      <AgoraEAntes latest={metrics.fundamentals?.latest} previous={metrics.fundamentals?.previous} />
    </div>
  );
}

/** Régua de 0 a 100 com as quatro faixas ao fundo e um marcador na posição do jogador. */
function Regua({ p, cor }: { p: number; cor: string }) {
  return (
    <div className="relative mt-1 h-2.5 overflow-hidden rounded-full">
      <div className="absolute inset-0 flex opacity-30">
        <span className="flex-1 bg-bad" />
        <span className="flex-1 bg-[#b0703a]" />
        <span className="flex-1 bg-[#9aa3ad]" />
        <span className="flex-1 bg-gold" />
      </div>
      <span className="absolute inset-y-0 left-1/2 w-px bg-foreground/50" />
      <div className="absolute inset-y-0 left-0 rounded-full" style={{ width: `${p * 100}%`, background: cor }} />
    </div>
  );
}

function Legenda() {
  const itens = [
    ["Abaixo", "var(--bad)", "pior que 75% dos jogadores"],
    ["Bronze", "#b0703a", "até a mediana"],
    ["Prata", "#9aa3ad", "acima da mediana"],
    ["Ouro", "var(--gold)", "entre os 25% melhores"],
  ];
  return (
    <ul className="flex flex-wrap gap-x-4 gap-y-1 text-xs text-muted">
      {itens.map(([nome, cor, texto]) => (
        <li key={nome} className="flex items-center gap-1.5">
          <span className="inline-block h-2.5 w-2.5 rounded-full" style={{ background: cor }} />
          <strong style={{ color: cor }}>{nome}</strong> {texto}
        </li>
      ))}
    </ul>
  );
}

const LINHAS: { label: string; chave: keyof StatBlock; formato: "PERCENT" | "DECIMAL"; maiorMelhor: boolean }[] = [
  { label: "Taxa de vitória", chave: "winRate", formato: "PERCENT", maiorMelhor: true },
  { label: "Ouro por minuto", chave: "goldPerMin", formato: "DECIMAL", maiorMelhor: true },
  { label: "XP por minuto", chave: "xpPerMin", formato: "DECIMAL", maiorMelhor: true },
  { label: "Last hits por minuto", chave: "lastHitsPerMin", formato: "DECIMAL", maiorMelhor: true },
  { label: "Mortes por partida", chave: "deaths", formato: "DECIMAL", maiorMelhor: false },
  { label: "KDA", chave: "kda", formato: "DECIMAL", maiorMelhor: true },
  { label: "Dano em heróis por minuto", chave: "heroDamagePerMin", formato: "DECIMAL", maiorMelhor: true },
];

function AgoraEAntes({ latest, previous }: { latest?: StatBlock; previous?: StatBlock }) {
  if (!latest?.matches || !previous?.matches) {
    return null;
  }
  return (
    <Card title={`Últimas ${latest.matches} partidas contra as ${previous.matches} anteriores`}>
      <table className="w-full text-sm">
        <thead>
          <tr className="text-left text-xs text-muted">
            <th className="py-1 font-normal">Métrica</th>
            <th className="py-1 text-right font-normal">Anteriores</th>
            <th className="py-1 text-right font-normal">Últimas</th>
            <th className="py-1 text-right font-normal">Variação</th>
          </tr>
        </thead>
        <tbody className="divide-y divide-border">
          {LINHAS.map((l) => {
            const antes = previous[l.chave] ?? 0;
            const agora = latest[l.chave] ?? 0;
            const d = agora - antes;
            const relevante = Math.abs(d) > Math.max(l.formato === "PERCENT" ? 0.02 : 0.05, Math.abs(antes) * 0.05);
            const bom = l.maiorMelhor ? d > 0 : d < 0;
            const classe = !relevante ? "text-muted" : bom ? "text-good" : "text-bad";
            return (
              <tr key={l.chave}>
                <td className="py-1.5">{l.label}</td>
                <td className="py-1.5 text-right text-muted tabular-nums">{formatar(antes, l.formato)}</td>
                <td className="py-1.5 text-right font-semibold tabular-nums">{formatar(agora, l.formato)}</td>
                <td className={`py-1.5 text-right text-xs font-semibold tabular-nums ${classe}`}>
                  {!relevante
                    ? "● igual"
                    : `${d > 0 ? "▲" : "▼"} ${l.formato === "PERCENT" ? `${formatar(Math.abs(d) * 100, "DECIMAL")} p.p.` : formatar(Math.abs(d), l.formato)}`}
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </Card>
  );
}
