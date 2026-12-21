import Link from "next/link";
import { Medalhao } from "@/components/raio-x/Icones";
import { Card } from "@/components/ui/Card";

/** Atalho do painel para a lista de partidas, onde a análise começa. */
export function AnalisarPartidas() {
  return (
    <Card title="Analisar uma partida">
      <div className="flex items-start gap-4">
        <Medalhao tipo="kda" size={56} />
        <div className="flex-1 space-y-3">
          <p className="text-sm text-muted">
            Escolha uma partida terminada: o coach dá nota por área e explica o porquê.
          </p>
          <Link href="/partidas" className="inline-block rounded bg-accent px-4 py-2 font-medium text-white">
            Ver suas partidas
          </Link>
        </div>
      </div>
    </Card>
  );
}
