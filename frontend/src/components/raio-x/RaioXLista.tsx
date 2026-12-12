"use client";

import Link from "next/link";
import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { Badge } from "@/components/ui/Badge";
import { useXRays } from "@/lib/api/raio-x";
import { formatDateTime, POSITION_LABELS } from "@/lib/labels";

export function RaioXLista() {
  return <RequireMe>{() => <Lista />}</RequireMe>;
}

function Lista() {
  const xRays = useXRays(true);
  return (
    <section className="space-y-4">
      <h1 className="text-2xl font-semibold">Seus Raio-X</h1>
      {xRays.isPending ? (
        <p className="text-muted">Carregando…</p>
      ) : xRays.isError ? (
        <p role="alert">{SERVER_ERROR}</p>
      ) : xRays.data.length === 0 ? (
        <p className="text-sm text-muted">
          Você ainda não tem Raio-X. Ele lê suas partidas recentes e mostra heróis, rotas, itens e o meta do patch.
        </p>
      ) : (
        <ul className="divide-y divide-border rounded-lg border border-border bg-card">
          {xRays.data.map((x) => (
            <li key={x.id}>
              <Link
                href={`/raio-x/${x.id}`}
                className="flex flex-wrap items-center justify-between gap-2 px-4 py-3 hover:bg-background"
              >
                <span>
                  <span className="font-medium">{formatDateTime(x.collectedAt)}</span>{" "}
                  <span className="text-sm text-muted">
                    {x.position ? POSITION_LABELS[x.position] : "posição não informada"} · {x.recentWindow ?? "—"}{" "}
                    partidas recentes
                  </span>
                </span>
                {x.diagnosed && <Badge tone="good">com diagnóstico</Badge>}
              </Link>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
