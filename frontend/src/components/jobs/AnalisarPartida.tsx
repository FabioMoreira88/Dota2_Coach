"use client";

import { useState } from "react";
import { Card } from "@/components/ui/Card";
import { useAiUsage, useStartMatch } from "@/lib/api/jobs";
import { POSITION_LABELS, POSITIONS, type Position } from "@/lib/labels";
import { JobProgress } from "./JobProgress";
import { useCurrentJob } from "./useCurrentJob";

/**
 * Analisa uma partida, com a posição informada (editável) e o comentário opcional do coach. Sem {@code matchId} o
 * jogador digita o id; com ele, o formulário vem sem a caixa (lista de partidas, tela da análise).
 */
export function AnalisarPartida({
  position,
  matchId: fixedMatchId,
  bare = false,
}: {
  position?: Position;
  matchId?: number;
  bare?: boolean;
}) {
  const [matchId, setMatchId] = useState(fixedMatchId != null ? String(fixedMatchId) : "");
  const [matchPosition, setMatchPosition] = useState<Position | undefined>(position);
  const [comment, setComment] = useState(true);
  const usage = useAiUsage();
  const start = useStartMatch();
  const { jobId, setStarted, anyRunning } = useCurrentJob("PARTIDA", fixedMatchId);
  const remaining = usage.data?.remaining;
  const noAi = remaining === 0;
  const id = Number(matchId);
  const validId = /^\d{6,12}$/.test(matchId) && Number.isSafeInteger(id);

  const content = (
    <>
      <form
        className="space-y-3"
        onSubmit={(e) => {
          e.preventDefault();
          if (validId) {
            start.mutate(
              { matchId: id, position: matchPosition, comment: comment && !noAi },
              { onSuccess: (job) => setStarted(job.id) },
            );
          }
        }}
      >
        <div className="flex flex-wrap gap-3">
          {fixedMatchId == null && (
            <label className="flex flex-col gap-1 text-sm">
              Id da partida
              <input
                inputMode="numeric"
                value={matchId}
                onChange={(e) => setMatchId(e.target.value.trim())}
                placeholder="9129262678"
                className="w-44 rounded border border-border bg-background px-2 py-1.5"
              />
            </label>
          )}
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
        {fixedMatchId == null && (
          <p className="text-xs text-muted">
            O id aparece no histórico de partidas do Dota, no Dotabuff e na OpenDota. Só partidas já terminadas.
          </p>
        )}
        {start.isError && (
          <p role="alert" className="text-sm text-bad">
            {start.error.message}
          </p>
        )}
        <button
          type="submit"
          disabled={!validId || start.isPending || anyRunning}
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
  return bare ? content : <Card title="Analisar uma partida">{content}</Card>;
}
