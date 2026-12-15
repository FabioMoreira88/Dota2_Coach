import Link from "next/link";
import { HeroiIcone } from "@/components/jogo/Imagens";
import { Badge } from "@/components/ui/Badge";
import { Card } from "@/components/ui/Card";
import type { Painel } from "@/lib/api/me";
import { formatDateTime, POSITION_LABELS } from "@/lib/labels";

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
        <p className="text-sm text-muted">Nenhuma partida analisada ainda.</p>
      ) : (
        <ul className="divide-y divide-border">
          {reviews.map((r) => (
            <li key={r.matchId} className="flex flex-wrap items-center justify-between gap-2 py-2 text-sm">
              <div className="flex items-center gap-2">
                <HeroiIcone hero={r.heroName} size={28} />
                <Link href={`/partidas/${r.matchId}`} className="font-medium underline-offset-2 hover:underline">
                  {r.heroName ?? "Herói desconhecido"}
                </Link>{" "}
                <span className="text-muted">
                  {r.position ? POSITION_LABELS[r.position] : ""} · partida {r.matchId} · {formatDateTime(r.analyzedAt)}
                </span>
              </div>
              <div className="flex gap-2">
                {r.won != null && <Badge tone={r.won ? "good" : "bad"}>{r.won ? "vitória" : "derrota"}</Badge>}
                {!r.replayParsed && <Badge>sem replay</Badge>}
                {r.commented && <Badge>com comentário</Badge>}
              </div>
            </li>
          ))}
        </ul>
      )}
    </Card>
  );
}
