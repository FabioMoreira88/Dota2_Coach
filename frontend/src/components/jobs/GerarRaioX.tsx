"use client";

import { useState } from "react";
import { Medalhao } from "@/components/raio-x/Icones";
import { Card } from "@/components/ui/Card";
import { useAiUsage, useStartXRay } from "@/lib/api/jobs";
import { JobProgress } from "./JobProgress";
import { useCurrentJob } from "./useCurrentJob";

/** Começa um Raio-X novo, com ou sem o diagnóstico do coach, e mostra o andamento. */
export function GerarRaioX({ first }: { first: boolean }) {
  const [diagnose, setDiagnose] = useState(true);
  const usage = useAiUsage();
  const start = useStartXRay();
  const { jobId, setStarted, anyRunning } = useCurrentJob("RAIO_X");
  const remaining = usage.data?.remaining;
  const noAi = remaining === 0;

  return (
    <Card title={first ? "Gere seu primeiro Raio-X" : "Gerar novo Raio-X"}>
      <form
        className="space-y-3"
        onSubmit={(e) => {
          e.preventDefault();
          start.mutate({ diagnose: diagnose && !noAi }, { onSuccess: (job) => setStarted(job.id) });
        }}
      >
        <div className="flex items-start gap-4">
          <Medalhao tipo="raiox" size={56} />
          <p className="text-sm text-muted">
            Lê suas partidas recentes e compara com o Raio-X anterior. Com o diagnóstico, o coach escreve até 3 focos
            com metas.
          </p>
        </div>
        <label className="flex items-center gap-2 text-sm">
          <input
            type="checkbox"
            checked={diagnose && !noAi}
            disabled={noAi}
            onChange={(e) => setDiagnose(e.target.checked)}
            className="accent-(--accent)"
          />
          Com diagnóstico do coach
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
          {start.isPending ? "Começando…" : "Gerar Raio-X"}
        </button>
      </form>
      {jobId != null && (
        <div className="mt-3">
          <JobProgress id={jobId} />
        </div>
      )}
    </Card>
  );
}
