"use client";

import Link from "next/link";
import { STEAM_LOGIN_URL } from "@/lib/api/client";
import { useLogout, useMe } from "@/lib/api/me";

/** Canto do cabeçalho: entrar pela Steam ou o nome do jogador com o botão de sair. */
export function AccountMenu() {
  const me = useMe();
  const logout = useLogout();

  if (me.isPending) {
    return <span className="text-sm text-muted">Carregando…</span>;
  }
  if (!me.data) {
    return (
      <a href={STEAM_LOGIN_URL} className="rounded bg-accent px-3 py-1.5 text-sm font-medium text-white">
        Entrar com a Steam
      </a>
    );
  }
  return (
    <div className="flex items-center gap-3 text-sm">
      <nav className="flex items-center gap-3">
        <Link href="/painel" className="hover:underline">
          Painel
        </Link>
        <Link href="/raio-x" className="hover:underline">
          Raio-X
        </Link>
        <Link href="/partidas" className="hover:underline">
          Partidas
        </Link>
        <Link href="/evolucao" className="hover:underline">
          Evolução
        </Link>
      </nav>
      <span className="text-muted">{me.data.profile?.personaName ?? `Conta ${me.data.accountId}`}</span>
      <button
        type="button"
        onClick={() => logout.mutate()}
        disabled={logout.isPending}
        className="rounded border border-border px-2 py-1 text-muted hover:text-foreground"
      >
        Sair
      </button>
    </div>
  );
}
