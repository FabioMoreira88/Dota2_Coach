"use client";

import Link from "next/link";
import { isActive, useJob } from "@/lib/api/jobs";

/** Andamento de uma tarefa: passo atual enquanto roda, mensagem e link para o resultado no fim. */
export function JobProgress({ id }: { id: number }) {
  const job = useJob(id);
  const data = job.data;
  if (!data) {
    return job.isError ? <p role="alert">Não foi possível acompanhar a tarefa.</p> : null;
  }
  if (isActive(data)) {
    return (
      <p role="status" className="flex items-center gap-2 text-sm">
        <span className="inline-block h-3 w-3 animate-spin rounded-full border-2 border-accent border-t-transparent" />
        {data.step ?? "Na fila"}… <span className="text-muted">(leva de alguns segundos a uns 2 minutos)</span>
      </p>
    );
  }
  const href =
    data.resultId == null
      ? null
      : data.type === "RAIO_X"
        ? `/raio-x/${data.resultId}`
        : null; /* A tela da análise da partida chega no próximo passo. */
  return (
    <div role="status" className={`text-sm ${data.status === "FAILED" ? "text-bad" : ""}`}>
      <p>{data.message ?? (data.status === "FAILED" ? "A tarefa falhou." : "Pronto.")}</p>
      {href && (
        <Link href={href} className="underline">
          Abrir o resultado
        </Link>
      )}
    </div>
  );
}
