"use client";

import type { ReactNode } from "react";
import { STEAM_LOGIN_URL } from "@/lib/api/client";
import { type Me, useMe } from "@/lib/api/me";

export const SERVER_ERROR = "Não foi possível falar com o servidor. Confira se a API está rodando.";

/** Mostra o conteúdo só com sessão; sem ela, oferece o login da Steam. */
export function RequireMe({ children }: { children: (me: Me) => ReactNode }) {
  const me = useMe();
  if (me.isPending) {
    return <p className="text-muted">Carregando…</p>;
  }
  if (me.isError) {
    return <p role="alert">{SERVER_ERROR}</p>;
  }
  if (!me.data) {
    return (
      <p>
        Você precisa entrar para ver esta página.{" "}
        <a href={STEAM_LOGIN_URL} className="underline">
          Entrar com a Steam
        </a>
      </p>
    );
  }
  return children(me.data);
}
