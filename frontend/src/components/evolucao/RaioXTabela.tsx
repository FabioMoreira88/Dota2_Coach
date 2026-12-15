import { Card } from "@/components/ui/Card";
import type { Evolution } from "@/lib/api/evolucao";
import { type FocusMetric, formatMetric, METRICS } from "@/lib/labels";

type XRay = NonNullable<Evolution["xRays"]>[number];
type Key =
  | "winRate"
  | "goldPerMin"
  | "lastHitsAt10"
  | "deaths0to10"
  | "deaths10to20"
  | "deaths20to30"
  | "deaths30Plus"
  | "secondsDead"
  | "kda";

export const COLUNAS: { key: Key; metric: FocusMetric; label: string }[] = [
  { key: "winRate", metric: "WIN_RATE", label: "Vitórias" },
  { key: "goldPerMin", metric: "GOLD_PER_MIN", label: "Ouro/min" },
  { key: "lastHitsAt10", metric: "LAST_HITS_AT_10", label: "Last hits aos 10" },
  { key: "kda", metric: "KDA", label: "KDA" },
  { key: "deaths0to10", metric: "DEATHS_0_10", label: "Mortes 0-10" },
  { key: "deaths10to20", metric: "DEATHS_10_20", label: "Mortes 10-20" },
  { key: "deaths20to30", metric: "DEATHS_20_30", label: "Mortes 20-30" },
  { key: "deaths30Plus", metric: "DEATHS_30_PLUS", label: "Mortes 30+" },
  { key: "secondsDead", metric: "SECONDS_DEAD", label: "Tempo morto" },
];

/** Abaixo disso a diferença é ruído e o número fica neutro (2% do valor anterior, ou 1 ponto na % de vitória). */
function limite(metric: FocusMetric, previous: number) {
  return METRICS[metric].unit === "PERCENT" ? 0.01 : Math.max(0.05, Math.abs(previous) * 0.02);
}

export type Tendencia = "melhorou" | "piorou" | "igual";

/** Compara com o Raio-X anterior, já levando em conta se, na métrica, maior é melhor ou pior. */
export function tendencia(metric: FocusMetric, value?: number, previous?: number): Tendencia | null {
  if (value == null || previous == null) {
    return null;
  }
  const diff = value - previous;
  if (Math.abs(diff) < limite(metric, previous)) {
    return "igual";
  }
  return diff > 0 === METRICS[metric].higherIsBetter ? "melhorou" : "piorou";
}

function formatDiff(metric: FocusMetric, diff: number) {
  const sign = diff > 0 ? "+" : "−";
  const abs = Math.abs(diff);
  switch (METRICS[metric].unit) {
    case "PERCENT":
      return `${sign}${(abs * 100).toLocaleString("pt-BR", { maximumFractionDigits: 1 })} p.p.`;
    case "SECONDS":
      return `${sign}${formatMetric(abs, metric)}`;
    default:
      return `${sign}${abs.toLocaleString("pt-BR", { maximumFractionDigits: 1 })}`;
  }
}

const CORES: Record<Tendencia, string> = {
  melhorou: "bg-good/15 text-good",
  piorou: "bg-bad/15 text-bad",
  igual: "text-foreground",
};

function Celula({ metric, value, previous }: { metric: FocusMetric; value?: number; previous?: number }) {
  const t = tendencia(metric, value, previous);
  return (
    <td className="px-2 py-2 text-center">
      <span
        className={`inline-block min-w-16 rounded px-1.5 py-0.5 tabular-nums ${t ? CORES[t] : ""}`}
        title={t && previous != null && value != null ? `${t} (antes ${formatMetric(previous, metric)})` : undefined}
      >
        <span className="font-semibold">{formatMetric(value, metric)}</span>
        {t && t !== "igual" && value != null && previous != null && (
          <span className="block text-[11px] leading-tight">
            <span aria-hidden="true">{value > previous ? "▲" : "▼"}</span> {formatDiff(metric, value - previous)}
          </span>
        )}
      </span>
    </td>
  );
}

const date = new Intl.DateTimeFormat("pt-BR", { day: "2-digit", month: "2-digit", year: "2-digit" });

/**
 * Números de cada Raio-X numa tabela, o mais recente em cima. Cada número fica verde se melhorou e vermelho se
 * piorou em relação ao Raio-X anterior (para mortes e tempo morto, menos é melhor).
 */
export function RaioXTabela({ xRays, children }: { xRays: XRay[]; children?: React.ReactNode }) {
  const recentes = [...xRays].reverse();
  const primeiro = xRays[0];
  const ultimo = xRays.at(-1);
  return (
    <Card title="Raio-X">
      <p className="mb-3 text-sm text-muted">
        Seus números em cada Raio-X, comparados com o anterior: <span className="text-good">verde melhorou</span> e{" "}
        <span className="text-bad">vermelho piorou</span>. A seta diz se o número subiu ou desceu; nas mortes e no tempo
        morto, descer é bom.
      </p>
      <div className="overflow-x-auto">
        <table className="w-full text-sm">
          <thead className="text-xs text-muted">
            <tr className="border-b border-border">
              <th className="px-2 py-2 text-left font-medium">Raio-X</th>
              {COLUNAS.map((c) => (
                <th key={c.key} className="px-2 py-2 text-center font-medium">
                  {c.label}
                </th>
              ))}
            </tr>
          </thead>
          <tbody className="divide-y divide-border">
            {xRays.length > 1 && primeiro && ultimo && (
              <tr className="bg-background/40">
                <td className="px-2 py-2 font-medium">
                  Desde o primeiro
                  <span className="block text-xs font-normal text-muted">
                    {primeiro.collectedAt ? date.format(new Date(primeiro.collectedAt)) : ""}
                  </span>
                </td>
                {COLUNAS.map((c) => (
                  <Celula key={c.key} metric={c.metric} value={ultimo[c.key]} previous={primeiro[c.key]} />
                ))}
              </tr>
            )}
            {recentes.map((x, i) => {
              const anterior = recentes[i + 1];
              return (
                <tr key={x.id}>
                  <td className="px-2 py-2">
                    {x.collectedAt ? date.format(new Date(x.collectedAt)) : "—"}
                    {i === 0 && <span className="block text-xs text-muted">mais recente</span>}
                  </td>
                  {COLUNAS.map((c) => (
                    <Celula key={c.key} metric={c.metric} value={x[c.key]} previous={anterior?.[c.key]} />
                  ))}
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
      {xRays.length < 2 && (
        <p className="mt-2 text-sm text-muted">
          Com um só Raio-X ainda não há comparação; gere outro daqui a alguns dias.
        </p>
      )}
      {children}
    </Card>
  );
}
