import { Suspense } from "react";
import { ItemPagina } from "@/components/guia/ItemPagina";

export default function ItemPage() {
  // O id só existe em tempo de execução; com Cache Components o acesso fica dentro de um Suspense.
  return (
    <Suspense fallback={<p className="text-muted">Carregando…</p>}>
      <ItemPagina />
    </Suspense>
  );
}
