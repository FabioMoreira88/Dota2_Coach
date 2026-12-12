"use client";

import { useState } from "react";
import { useAiUsage, useStartMatch } from "@/lib/api/jobs";
import { POSITION_LABELS, POSITIONS, type Position } from "@/lib/labels";
import { JobProgress } from "./JobProgress";
import { useCurrentJob } from "./useCurrentJob";

/**
 * Analisa uma partida já escolhida (na lista de partidas ou na tela da análise), com a posição informada (editável)
 * e o comentário opcional do coach.
 */
export function AnalisarPartida({ position, matchId }: { position?: Position; matchId: number }) {
  const [matchPosition, setMatchPosition] = useState<Position | undefined>(position);
  const [comment, setComment] = useState(true);
  const usage = useAiUsage();
  const start = useStartMatch();
  const { jobId, setStarted, anyRunning } = useCurrentJob("PARTIDA", matchId);
  const remaining = usage.data?.remaining;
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
          {remaining != null && (
            <span className="text-muted">
              {noAi ? "(limite de hoje atingido)" : `(usa 1 dos ${remaining} usos de hoje)`}
            </span>
          )}
        </label>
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
