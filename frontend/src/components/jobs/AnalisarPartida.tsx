"use client";

import { useState } from "react";
import { Badge } from "@/components/ui/Badge";
import { aiRemaining, aiUsageNote, useAiUsage, useStartMatch } from "@/lib/api/jobs";
import { POSITION_LABELS, POSITIONS, type Position } from "@/lib/labels";
import { AssineOPro } from "./AssineOPro";
import { JobProgress } from "./JobProgress";
import { useCurrentJob } from "./useCurrentJob";

/** Posição estimada pela rota e pelo farm da partida, e de onde veio. */
export type EstimatedPosition = { position: Position; basis?: string };

/**
 * Analisa uma partida já escolhida (na lista de partidas ou na tela da análise), com a posição e o comentário
 * opcional do coach. A posição vem da estimativa da partida, quando há, ou da posição principal; o jogador confere
 * e troca se precisar, e a análise usa a que ele deixou.
 */
export function AnalisarPartida({
  position,
  matchId,
  estimated,
}: {
  position?: Position;
  matchId: number;
  estimated?: EstimatedPosition;
}) {
  const [matchPosition, setMatchPosition] = useState<Position | undefined>(estimated?.position ?? position);
  const showEstimate = estimated != null && matchPosition === estimated.position;
  const [comment, setComment] = useState(true);
  const usage = useAiUsage();
  const start = useStartMatch();
  const { jobId, setStarted, anyRunning } = useCurrentJob("PARTIDA", matchId);
  const remaining = aiRemaining(usage.data, "comment");
  const noAi = remaining === 0;

  return (
    <>
      <form
        className="space-y-3"
        onSubmit={(e) => {
          e.preventDefault();
          start.mutate(
            { matchId, position: matchPosition, comment: comment && !noAi },
            { onSuccess: (job) => setStarted(job.id) },
          );
        }}
      >
        <div className="flex flex-wrap gap-3">
          <label className="flex flex-col gap-1 text-sm">
            Sua posição nesta partida
            <select
              value={matchPosition ?? ""}
              onChange={(e) => setMatchPosition(e.target.value as Position)}
              className="rounded border border-border bg-background px-2 py-1.5"
            >
              {POSITIONS.map((p) => (
                <option key={p} value={p}>
                  {POSITION_LABELS[p]}
                </option>
              ))}
            </select>
          </label>
          {showEstimate && (
            <p className="self-end pb-1.5 text-xs text-muted">
              <Badge>estimada</Badge> pela partida{estimated.basis ? ` (${estimated.basis})` : ""}. Confira antes de
              analisar.
            </p>
          )}
        </div>
        <label className="flex items-center gap-2 text-sm">
          <input
            type="checkbox"
            checked={comment && !noAi}
            disabled={noAi}
            onChange={(e) => setComment(e.target.checked)}
            className="accent-(--accent)"
          />
          Com comentário do coach
          {remaining != null && <span className="text-muted">{aiUsageNote(usage.data, "comment")}</span>}
        </label>
        <AssineOPro usage={usage.data} show={noAi} />
        {start.isError && (
          <p role="alert" className="text-sm text-bad">
            {start.error.message}
          </p>
        )}
        <button
          type="submit"
          disabled={start.isPending || anyRunning}
          className="rounded bg-accent px-4 py-2 font-medium text-white disabled:opacity-50"
        >
          {start.isPending ? "Começando…" : "Analisar"}
        </button>
      </form>
      {jobId != null && (
        <div className="mt-3">
          <JobProgress id={jobId} />
        </div>
      )}
    </>
  );
}
