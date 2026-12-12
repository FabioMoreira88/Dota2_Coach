import Link from "next/link";
import { Card } from "@/components/ui/Card";
import type { Painel } from "@/lib/api/me";
import { formatDateTime, POSITION_LABELS } from "@/lib/labels";

export function UltimoRaioX({ painel }: { painel: Painel }) {
  const x = painel.latestXRay;
  return (
    <Card
      title="Último Raio-X"
      action={
        x && (
          <Link href="/raio-x" className="text-sm text-muted hover:underline">
            ver todos
          </Link>
        )
      }
    >
      {!x ? (
        <p className="text-sm text-muted">
          Você ainda não tem Raio-X. Ele lê suas partidas recentes e mostra heróis, rotas, itens e o meta do patch.
        </p>
      ) : (
        <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1 text-sm">
          <dt className="text-muted">Gerado em</dt>
          <dd>{formatDateTime(x.collectedAt)}</dd>
          <dt className="text-muted">Posição</dt>
          <dd>{x.position ? POSITION_LABELS[x.position] : "—"}</dd>
          <dt className="text-muted">Partidas recentes</dt>
          <dd>{x.recentWindow ?? "—"}</dd>
          <dt className="text-muted">Diagnóstico</dt>
          <dd>{x.diagnosed ? "sim" : "não"}</dd>
        </dl>
      )}
      {x?.id != null && (
        <Link href={`/raio-x/${x.id}`} className="mt-3 inline-block text-sm underline">
          Abrir relatório
        </Link>
      )}
    </Card>
  );
}
