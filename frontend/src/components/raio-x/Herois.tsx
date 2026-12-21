"use client";

import { HeroiIcone, HeroiRetrato } from "@/components/jogo/Imagens";
import { Card } from "@/components/ui/Card";
import { formatar } from "@/lib/raio-x/formato";
import { contraQuem, type HeroLine, LANE_LABELS, taxa, type VersusLine, type XRayMetrics } from "@/lib/raio-x/metricas";
import { Anel } from "./Anel";

/** Aba Heróis: o pool em cartões com o rosto do herói e contra quais heróis você mais perde ou ganha. */
export function Herois({ metrics }: { metrics: XRayMetrics }) {
  const herois = [...(metrics.heroes ?? [])]
    .filter((h) => (h.recent?.games ?? 0) > 0)
    .sort((a, b) => (b.recent?.games ?? 0) - (a.recent?.games ?? 0));
  const versus = contraQuem(metrics);
  return (
    <div className="space-y-6">
      <Card title={`Seus heróis nas últimas ${metrics.recentWindow ?? ""} partidas`}>
        <p className="mb-4 text-sm text-muted">
          Pool: <strong className="text-foreground">{metrics.heroPoolSize ?? 0} heróis</strong> com 3 ou mais partidas.
          A borda é verde quando você vence 50% ou mais com o herói.
        </p>
        {herois.length === 0 ? (
          <p className="text-sm text-muted">Sem partidas no recorte.</p>
        ) : (
          <ul className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
            {herois.slice(0, 12).map((h) => (
              <CartaoHeroi key={h.heroId ?? h.name} heroi={h} />
            ))}
          </ul>
        )}
        {herois.length > 12 && (
          <p className="mt-3 text-xs text-muted">
            Mais {herois.length - 12} heróis com poucas partidas estão no relatório completo.
          </p>
        )}
      </Card>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card title="Contra quem você mais perde">
          <ListaVersus lista={versus.piores} vazio="Nenhum herói inimigo com 3 ou mais partidas e menos de 50%." />
        </Card>
        <Card title="Contra quem você mais ganha">
          <ListaVersus lista={versus.melhores} vazio="Nenhum herói inimigo com 3 ou mais partidas e mais de 50%." />
        </Card>
      </div>
    </div>
  );
}

function CartaoHeroi({ heroi: h }: { heroi: HeroLine }) {
  const t = taxa(h.recent);
  const boa = t != null && t >= 0.5;
  const faixa = h.bracketWinRate;
  return (
    <li className={`overflow-hidden rounded-lg border-2 bg-card ${boa ? "border-good/70" : "border-bad/70"}`}>
      <div className="relative">
        <HeroiRetrato hero={h.heroId ?? h.name} width={320} />
        <div className="absolute inset-x-0 bottom-0 flex items-end justify-between bg-gradient-to-t from-black/80 to-transparent px-3 pt-6 pb-2">
          <span className="font-display text-lg font-bold text-white drop-shadow">{h.name}</span>
          <span className="rounded-full bg-black/60 px-2 py-0.5 text-xs text-white">{h.recent?.games} partidas</span>
        </div>
      </div>
      <div className="flex items-center gap-3 p-3">
        <Anel valor={t} rotulo={`Vitória com ${h.name}`} />
        <dl className="grid flex-1 grid-cols-3 gap-1 text-center text-xs">
          <div>
            <dt className="text-muted">KDA</dt>
            <dd className="text-sm font-semibold tabular-nums">{formatar(h.kda, "DECIMAL")}</dd>
          </div>
          <div>
            <dt className="text-muted">Ouro/min</dt>
            <dd className="text-sm font-semibold tabular-nums">{formatar(h.goldPerMin, "DECIMAL")}</dd>
          </div>
          <div>
            <dt className="text-muted">Na faixa</dt>
            <dd
              className={`text-sm font-semibold tabular-nums ${faixa == null ? "" : faixa >= 0.5 ? "text-good" : "text-bad"}`}
              title="Vitória do herói nas partidas da sua faixa de medalha"
            >
              {formatar(faixa, "PERCENT")}
            </dd>
          </div>
        </dl>
      </div>
      {h.mainLane && h.mainLane !== "UNKNOWN" && (
        <p className="border-t border-border px-3 py-1.5 text-xs text-muted">
          Mais jogado em: {LANE_LABELS[h.mainLane as keyof typeof LANE_LABELS] ?? h.mainLane}
        </p>
      )}
    </li>
  );
}

function ListaVersus({ lista, vazio }: { lista: VersusLine[]; vazio: string }) {
  if (lista.length === 0) {
    return <p className="text-sm text-muted">{vazio}</p>;
  }
  return (
    <ul className="space-y-2">
      {lista.map((v) => {
        const rate = (v.wins ?? 0) / (v.games || 1);
        const boa = rate >= 0.5;
        return (
          <li key={v.heroId ?? v.heroName} className="flex items-center gap-3">
            <HeroiIcone hero={v.heroId ?? v.heroName} size={32} />
            <div className="min-w-0 flex-1">
              <div className="flex justify-between text-sm">
                <span className="truncate font-medium">{v.heroName}</span>
                <span className={`tabular-nums ${boa ? "text-good" : "text-bad"}`}>
                  {formatar(rate, "PERCENT")}{" "}
                  <span className="text-xs text-muted">
                    ({v.wins}/{v.games})
                  </span>
                </span>
              </div>
              <div className="mt-1 h-1.5 rounded-full bg-border/60">
                <div
                  className={`h-full rounded-full ${boa ? "bg-good" : "bg-bad"}`}
                  style={{ width: `${Math.max(4, rate * 100)}%` }}
                />
              </div>
            </div>
          </li>
        );
      })}
    </ul>
  );
}
