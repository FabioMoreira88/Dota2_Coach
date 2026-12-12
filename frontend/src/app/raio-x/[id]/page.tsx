import { Suspense } from "react";
import { RaioXDetalhe } from "@/components/raio-x/RaioXDetalhe";

export default function RaioXDetalhePage() {
  // O id só existe em tempo de execução; com Cache Components o acesso fica dentro de um Suspense.
  return (
    <Suspense fallback={<p className="text-muted">Carregando…</p>}>
      <RaioXDetalhe />
    </Suspense>
  );
}
