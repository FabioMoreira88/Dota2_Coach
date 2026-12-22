import Link from "next/link";
import type { AiUsage } from "@/lib/api/jobs";

/** Convite para o Pro quando um limite do Grátis acabou. Nada nos outros planos. */
export function AssineOPro({ usage, show }: { usage: AiUsage | undefined; show: boolean }) {
  if (!show || usage?.plan !== "GRATIS") {
    return null;
  }
  return (
    <p className="text-sm">
      <Link href="/assinatura" className="font-medium text-gold underline">
        Assine o Pro
      </Link>{" "}
      para ter mais diagnósticos, comentários do coach e Raio-X.
    </p>
  );
}
