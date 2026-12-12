"use client";

import { STEAM_LOGIN_URL } from "@/lib/api/client";
import { POSITION_LABELS, useMe } from "@/lib/api/me";

/** Por enquanto só confirma a conta; focos, notas e partidas entram no próximo passo. */
export function Painel() {
  const me = useMe();

  if (me.isPending) {
    return <p className="text-muted">Carregando…</p>;
  }
  if (me.isError) {
    return <p role="alert">Não foi possível falar com o servidor. Confira se a API está rodando.</p>;
  }
  if (!me.data) {
    return (
      <p>
        Você precisa entrar para ver o painel.{" "}
        <a href={STEAM_LOGIN_URL} className="underline">
          Entrar com a Steam
        </a>
      </p>
    );
  }
  const position = me.data.position;
  return (
    <section className="space-y-2">
      <h1 className="text-2xl font-semibold">Olá, {me.data.profile?.personaName ?? `conta ${me.data.accountId}`}</h1>
      <p className="text-muted">Posição principal: {position ? POSITION_LABELS[position] : "ainda não informada"}</p>
    </section>
  );
}
