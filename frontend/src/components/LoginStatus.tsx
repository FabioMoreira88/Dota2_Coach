"use client";

import { useSearchParams } from "next/navigation";

/** Mensagem da volta do login da Steam (?login=erro). */
export function LoginStatus() {
  const params = useSearchParams();
  if (params.get("login") !== "erro") {
    return null;
  }
  return (
    <p role="alert" className="rounded border border-accent px-3 py-2 text-sm">
      Não foi possível entrar com a Steam. Tente de novo.
    </p>
  );
}
