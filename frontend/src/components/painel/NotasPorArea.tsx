import { Card } from "@/components/ui/Card";
import type { Painel } from "@/lib/api/me";
import { AREA_LABELS, formatDecimal } from "@/lib/labels";

/** Média das notas do coach por área nas partidas analisadas, recentes contra anteriores. */
export function NotasPorArea({ painel }: { painel: Painel }) {
  const trends = painel.areaTrends ?? [];
  return (
    <Card title="Notas por área">
      {trends.length === 0 ? (
        <p className="text-sm text-muted">As notas aparecem depois da primeira partida analisada com comentário.</p>
      ) : (
        <ul className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {trends.map((t) => {
            const diff =
              t.recentAverage != null && t.previousAverage != null ? t.recentAverage - t.previousAverage : null;
            return (
              <li key={t.area} className="rounded border border-border p-3">
                <div className="text-sm text-muted">{t.area ? AREA_LABELS[t.area] : "—"}</div>
                <div className="text-2xl font-semibold">{formatDecimal(t.recentAverage)}</div>
                <div className="text-xs text-muted">
                  {diff == null
                    ? `${t.matches ?? 0} partida(s)`
                    : `antes ${formatDecimal(t.previousAverage)} (${diff >= 0 ? "+" : ""}${formatDecimal(diff)})`}
                </div>
                {t.lastScores && t.lastScores.length > 0 && (
                  <div className="mt-1 text-xs text-muted">Últimas: {t.lastScores.join(", ")}</div>
                )}
              </li>
            );
          })}
        </ul>
      )}
    </Card>
  );
}
