import Link from "next/link";
import { Card } from "@/components/ui/Card";

/** Atalho do painel para a lista de partidas, onde a análise começa. */
export function AnalisarPartidas() {
  return (
    <Card title="Analisar uma partida">
      <p className="mb-3 text-sm text-muted">
        Escolha uma das suas partidas recentes, ou abra uma antiga pelo id. Só partidas já terminadas.
      </p>
      <Link href="/partidas" className="inline-block rounded bg-accent px-4 py-2 font-medium text-white">
        Ver suas partidas
      </Link>
    </Card>
  );
}
