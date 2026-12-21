import Link from "next/link";
import { IconeMetrica, Medalhao } from "@/components/raio-x/Icones";
import { Card } from "@/components/ui/Card";
import type { Painel } from "@/lib/api/me";
import { formatDateTime, POSITION_LABELS } from "@/lib/labels";

/** O Raio-X mais recente em destaque: a data, a posição, quantas partidas leu e se tem diagnóstico. */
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
        <div className="flex items-center gap-3">
          <Medalhao tipo="raiox" size={52} />
          <p className="text-sm text-muted">
            Você ainda não tem Raio-X. Ele lê suas partidas recentes e mostra heróis, rotas, itens e o meta do patch.
          </p>
        </div>
      ) : (
        <div className="space-y-4">
          <div className="flex items-center gap-3">
            <Medalhao tipo="raiox" size={56} />
            <div>
              <p className="font-display text-lg font-bold">{formatDateTime(x.collectedAt)}</p>
              <p className="text-sm text-muted">{x.position ? POSITION_LABELS[x.position] : "—"}</p>
            </div>
          </div>
          <ul className="grid grid-cols-2 gap-2 text-center">
            <li className="rounded-md border border-border p-2">
              <span className="flex items-center justify-center gap-1.5 font-display text-2xl font-bold">
                <IconeMetrica tipo="partidas" size={22} />
                {x.recentWindow ?? "—"}
              </span>
              <span className="text-xs text-muted">partidas lidas</span>
            </li>
            <li className="rounded-md border border-border p-2">
              <span
                className={`flex items-center justify-center gap-1.5 font-display text-2xl font-bold ${x.diagnosed ? "text-good" : "text-muted"}`}
              >
                {x.diagnosed ? "✓" : "—"}
              </span>
              <span className="text-xs text-muted">{x.diagnosed ? "com diagnóstico" : "sem diagnóstico"}</span>
            </li>
          </ul>
          {x.id != null && (
            <Link
              href={`/raio-x/${x.id}`}
              className="block rounded bg-accent px-4 py-2 text-center font-medium text-white hover:opacity-90"
            >
              Abrir relatório
            </Link>
          )}
        </div>
      )}
    </Card>
  );
}
