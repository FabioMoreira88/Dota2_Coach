import { Suspense } from "react";
import { HeroiPagina } from "@/components/guia/HeroiPagina";

export default function HeroiPage() {
  // O id só existe em tempo de execução; com Cache Components o acesso fica dentro de um Suspense.
  return (
    <Suspense fallback={<p className="text-muted">Carregando…</p>}>
      <HeroiPagina />
    </Suspense>
  );
}
