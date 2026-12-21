import { formatMetric, type FocusMetric, METRICS } from "@/lib/labels";

/**
 * Régua de uma meta: a faixa da meta fica verde, o ponto "antes" é cinza e o "agora" fica verde se a meta foi
 * atingida, dourado se avançou e vermelho se ficou para trás.
 */
export function BarraMeta({
  metric,
  baseline,
  current,
  target,
}: {
  metric: FocusMetric;
  baseline?: number | null;
  current?: number | null;
  target: number;
}) {
  const higher = METRICS[metric].higherIsBetter;
  // A régua começa no zero, para a distância até a meta ficar do tamanho real (e não exagerada).
  const valores = [baseline, current, target].filter((v): v is number => v != null);
  const min = 0;
  const max = Math.max(...valores, 0.0001) * 1.15;
  const pos = (v: number) => `${((v - min) / (max - min)) * 100}%`;

  const atingiu = current != null && (higher ? current >= target : current <= target);
  const avancou = current != null && baseline != null && (higher ? current > baseline : current < baseline) && !atingiu;
  const cor = current == null ? "var(--muted)" : atingiu ? "var(--good)" : avancou ? "var(--gold)" : "var(--bad)";

  const zona = higher ? { left: pos(target), right: "0%" } : { left: "0%", right: `calc(100% - ${pos(target)})` };

  return (
    <div className="space-y-1">
      <div className="relative h-3 rounded-full bg-border/60" role="img" aria-label={descricao()}>
        <div
          className="absolute inset-y-0 rounded-full"
          style={{ ...zona, background: "color-mix(in srgb, var(--good) 28%, transparent)" }}
        />
        <div className="absolute inset-y-[-3px] w-0.5 bg-good" style={{ left: pos(target) }} />
        {baseline != null && current != null && (
          <div
            className="absolute inset-y-[3px] rounded-full"
            style={{
              left: pos(Math.min(baseline, current)),
              width: `calc(${pos(Math.max(baseline, current))} - ${pos(Math.min(baseline, current))})`,
              background: cor,
              opacity: 0.55,
            }}
          />
        )}
        {baseline != null && (
          <span
            className="absolute top-1/2 h-3 w-3 -translate-x-1/2 -translate-y-1/2 rounded-full border-2 border-card bg-muted"
            style={{ left: pos(baseline) }}
          />
        )}
        {current != null && (
          <span
            className="absolute top-1/2 h-4 w-4 -translate-x-1/2 -translate-y-1/2 rounded-full border-2 border-card shadow"
            style={{ left: pos(current), background: cor }}
          />
        )}
      </div>
      <div className="flex flex-wrap justify-between gap-x-3 text-xs text-muted">
        {baseline != null && <span>antes {formatMetric(baseline, metric)}</span>}
        {current != null && (
          <span style={{ color: cor }} className="font-semibold">
            agora {formatMetric(current, metric)}
          </span>
        )}
        <span className="text-good">
          meta {higher ? "≥" : "≤"} {formatMetric(target, metric)}
        </span>
      </div>
    </div>
  );

  function descricao() {
    const partes = [];
    if (baseline != null) partes.push(`antes ${formatMetric(baseline, metric)}`);
    if (current != null) partes.push(`agora ${formatMetric(current, metric)}`);
    partes.push(`meta ${higher ? "pelo menos" : "no máximo"} ${formatMetric(target, metric)}`);
    return partes.join(", ");
  }
}
