import { Suspense } from "react";
import { RaioXImpressao } from "@/components/raio-x/RaioXImpressao";

export default function RaioXImpressaoPage() {
  return (
    <Suspense fallback={<p className="text-muted">Carregando…</p>}>
      <RaioXImpressao />
    </Suspense>
  );
}
