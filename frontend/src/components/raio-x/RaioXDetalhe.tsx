"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { Card } from "@/components/ui/Card";
import { Markdown } from "@/components/ui/Markdown";
import { type XRayDetail, useXRay } from "@/lib/api/raio-x";
import { formatDateTime, formatMetric, POSITION_LABELS } from "@/lib/labels";

export function RaioXDetalhe() {
  const params = useParams<{ id: string }>();
  const id = Number(params.id);
  return <RequireMe>{() => <Detalhe id={id} />}</RequireMe>;
}

function Detalhe({ id }: { id: number }) {
  const valid = Number.isSafeInteger(id) && id > 0;
  const xRay = useXRay(id, valid);

  if (!valid || xRay.data === null) {
    return (
      <p>
        Raio-X não encontrado.{" "}
        <Link href="/raio-x" className="underline">
          Ver todos
        </Link>
      </p>
    );
  }
  if (xRay.isPending) {
    return <p className="text-muted">Carregando…</p>;
  }
  if (xRay.isError) {
    return <p role="alert">{SERVER_ERROR}</p>;
  }
  const { summary, markdown } = xRay.data;
  return (
    <div className="space-y-6">
      <header className="space-y-1">
        <Link href="/raio-x" className="text-sm text-muted hover:underline">
          ← Todos os Raio-X
        </Link>
        <h1 className="text-2xl font-semibold">Raio-X de {formatDateTime(summary?.collectedAt)}</h1>
        <p className="text-sm text-muted">
          {summary?.position ? POSITION_LABELS[summary.position] : "Posição não informada"} ·{" "}
          {summary?.recentWindow ?? "—"} partidas recentes
        </p>
      </header>
      <Diagnostico detail={xRay.data} />
      <Card title="Relatório">
        {markdown ? <Markdown>{markdown}</Markdown> : <p className="text-sm text-muted">Relatório vazio.</p>}
      </Card>
    </div>
  );
}

function Diagnostico({ detail }: { detail: XRayDetail }) {
  const diagnosis = detail.diagnosis;
  if (!diagnosis) {
    return (
      <Card title="Diagnóstico do coach">
        <p className="text-sm text-muted">Este Raio-X foi gerado sem diagnóstico.</p>
      </Card>
    );
  }
  const goals = diagnosis.goals ?? [];
  return (
    <Card title="Diagnóstico do coach">
      {goals.length > 0 && (
        <div className="mb-4 rounded border border-border p-3">
          <h3 className="mb-2 text-sm font-semibold">Metas dos focos</h3>
          <ol className="space-y-1 text-sm">
            {goals.map((g) => (
              <li key={`${g.ordinal}-${g.metric}-${g.heroName ?? ""}`}>
                <span className="font-medium">
                  {g.ordinal}. {g.title}
                </span>
                {g.metric && (
                  <span className="text-muted">
                    {" "}
                    · {g.metricLabel}
                    {g.heroName ? ` (${g.heroName})` : ""}: de {formatMetric(g.baseline, g.metric)} para{" "}
                    {g.higherIsBetter ? "≥" : "≤"} {formatMetric(g.target, g.metric)}
                  </span>
                )}
              </li>
            ))}
          </ol>
        </div>
      )}
      {diagnosis.text ? <Markdown>{diagnosis.text}</Markdown> : null}
      <p className="mt-3 text-xs text-muted">Gerado em {formatDateTime(diagnosis.generatedAt)}.</p>
    </Card>
  );
}
