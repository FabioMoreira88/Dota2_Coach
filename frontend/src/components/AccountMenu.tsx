"use client";

import Link from "next/link";
import { Avatar } from "@/components/perfil/Avatar";
import { Medalha } from "@/components/perfil/Medalha";
import { STEAM_LOGIN_URL } from "@/lib/api/client";
import { useLogout, useMe } from "@/lib/api/me";

/** Canto do cabeçalho: entrar pela Steam, ou o menu com o avatar, o nome, a medalha e o botão de sair. */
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
  const name = me.data.profile?.personaName ?? `Conta ${me.data.accountId}`;
  return (
    <div className="flex flex-wrap items-center gap-3 text-sm">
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
        <Link href="/herois" className="hover:underline">
          Heróis
        </Link>
        <Link href="/evolucao" className="hover:underline">
          Evolução
        </Link>
      </nav>
      <span className="flex items-center gap-2">
        <Avatar url={me.data.profile?.avatarUrl} name={name} size={28} />
        <span className="hidden text-muted sm:inline">{name}</span>
        <Medalha
          rankTier={me.data.profile?.rankTier}
          leaderboardRank={me.data.profile?.leaderboardRank}
          size={28}
          compact
        />
      </span>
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
