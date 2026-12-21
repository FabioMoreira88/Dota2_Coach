import Link from "next/link";
import { HeroiRetrato } from "@/components/jogo/Imagens";
import { IconeMetrica } from "@/components/raio-x/Icones";
import { Card } from "@/components/ui/Card";
import type { Painel } from "@/lib/api/me";
import { formatDateTime, POSITION_LABELS } from "@/lib/labels";

/** Últimas partidas analisadas como cartões: o retrato do herói, a faixa verde ou vermelha do resultado e os selos. */
export function UltimasPartidas({ painel }: { painel: Painel }) {
  const reviews = painel.recentReviews ?? [];
  return (
    <Card
      title="Últimas partidas analisadas"
      action={
        <Link href="/partidas" className="text-sm text-muted hover:underline">
          todas as partidas
        </Link>
      }
    >
      {reviews.length === 0 ? (
        <div className="flex items-center gap-3 text-sm text-muted">
          <IconeMetrica tipo="partidas" size={36} />
          Nenhuma partida analisada ainda.
        </div>
      ) : (
        <ul className="grid gap-3 sm:grid-cols-2">
          {reviews.map((r, i) => {
            const cor = r.won == null ? "var(--border)" : r.won ? "var(--good)" : "var(--bad)";
            return (
              <li key={r.matchId} className="surge" style={{ animationDelay: `${i * 70}ms` }}>
                <Link
                  href={`/partidas/${r.matchId}`}
                  className="group flex items-center gap-3 overflow-hidden rounded-lg border border-border bg-card/60 pr-3 transition hover:border-gold/60"
                  style={{ borderLeft: `4px solid ${cor}` }}
                >
                  <span className="relative shrink-0 overflow-hidden">
                    <HeroiRetrato hero={r.heroName} width={96} />
                  </span>
                  <span className="min-w-0 flex-1 py-2">
                    <span className="flex items-center justify-between gap-2">
                      <span className="truncate font-semibold group-hover:underline">
                        {r.heroName ?? "Herói desconhecido"}
                      </span>
                      {r.won != null && (
                        <span
                          className="shrink-0 rounded-full px-2 py-0.5 text-xs font-bold"
                          style={{ color: cor, background: `color-mix(in srgb, ${cor} 14%, transparent)` }}
                        >
                          {r.won ? "vitória" : "derrota"}
                        </span>
                      )}
                    </span>
                    <span className="block text-xs text-muted">
                      {r.position ? POSITION_LABELS[r.position] : ""} · {formatDateTime(r.analyzedAt)}
                    </span>
                    <span className="mt-1 flex gap-2 text-[11px] text-muted">
                      <span
                        className={`inline-flex items-center gap-1 ${r.replayParsed ? "" : "line-through opacity-60"}`}
                        title={r.replayParsed ? "com replay" : "sem replay"}
                      >
                        <IconeMetrica tipo="raiox" size={14} />
                        {r.replayParsed ? "replay" : "sem replay"}
                      </span>
                      {r.commented && (
                        <span className="inline-flex items-center gap-1" title="com comentário do coach">
                          <IconeMetrica tipo="alvo" size={14} />
                          com comentário
                        </span>
                      )}
                    </span>
                  </span>
                </Link>
              </li>
            );
          })}
        </ul>
      )}
    </Card>
  );
}
