import { Suspense } from "react";
import { AnalisePartida } from "@/components/partidas/AnalisePartida";

export default function AnalisePartidaPage() {
  // O id só existe em tempo de execução; com Cache Components o acesso fica dentro de um Suspense.
  return (
    <Suspense fallback={<p className="text-muted">Carregando…</p>}>
      <AnalisePartida />
    </Suspense>
  );
}
