import type { Metadata } from "next";
import { Suspense } from "react";
import { MinhaAssinatura } from "@/components/assinatura/MinhaAssinatura";

export const metadata: Metadata = { title: "Minha assinatura · Dota 2 Coach" };

export default function AssinaturaPage() {
  return (
    <Suspense fallback={null}>
      <MinhaAssinatura />
    </Suspense>
  );
}
