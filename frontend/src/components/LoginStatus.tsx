"use client";

import { useRouter, useSearchParams } from "next/navigation";
import { useEffect } from "react";

/** Volta do login da Steam: ?login=ok segue para o painel, ?login=erro mostra o aviso. */
export function LoginStatus() {
  const params = useSearchParams();
  const router = useRouter();
  const login = params.get("login");

  useEffect(() => {
    if (login === "ok") {
      router.replace("/painel");
    }
  }, [login, router]);

  if (login !== "erro") {
    return null;
  }
  return (
    <p role="alert" className="rounded border border-accent px-3 py-2 text-sm">
      Não foi possível entrar com a Steam. Tente de novo.
    </p>
  );
}
