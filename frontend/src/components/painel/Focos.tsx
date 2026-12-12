import { Badge } from "@/components/ui/Badge";
import { Card } from "@/components/ui/Card";
import type { Painel } from "@/lib/api/me";
import { formatDateTime, formatMetric, GOAL_STATUS, METRICS } from "@/lib/labels";

/** Metas dos focos do último diagnóstico, conferidas com o Raio-X mais recente. */
export function Focos({ painel }: { painel: Painel }) {
  const goals = painel.goals ?? [];
  return (
    <Card title="Seus focos">
      {!painel.diagnosedAt ? (
        <p className="text-sm text-muted">
          Ainda não há diagnóstico do coach. Ele sai junto com um Raio-X gerado com diagnóstico e traz até 3 focos com
          metas.
        </p>
      ) : goals.length === 0 ? (
        <p className="text-sm text-muted">O último diagnóstico não trouxe metas que o app consiga medir.</p>
      ) : (
        <>
          <ol className="space-y-3">
            {goals.map((g) => {
              const metric = g.metric ? METRICS[g.metric] : undefined;
              const status = g.status ? GOAL_STATUS[g.status] : undefined;
              return (
                <li key={`${g.ordinal}-${g.metric}-${g.heroName ?? ""}`} className="space-y-1">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="font-medium">
                      {g.ordinal}. {g.title}
                    </span>
                    {status && <Badge tone={status.tone}>{status.label}</Badge>}
                  </div>
                  {metric && g.metric && (
                    <p className="text-sm text-muted">
                      {metric.label}
                      {g.heroName ? ` (${g.heroName})` : ""}: era {formatMetric(g.baseline, g.metric)}, agora{" "}
                      {formatMetric(g.current, g.metric)}, meta {metric.higherIsBetter ? "≥" : "≤"}{" "}
                      {formatMetric(g.target, g.metric)}
                    </p>
                  )}
                </li>
              );
            })}
          </ol>
          <p className="mt-3 text-xs text-muted">Diagnóstico de {formatDateTime(painel.diagnosedAt)}.</p>
        </>
      )}
    </Card>
  );
}
