"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { Icone, type IconeMenu } from "@/components/ui/IconesMenu";
import { Avatar } from "@/components/perfil/Avatar";
import { Medalha } from "@/components/perfil/Medalha";
import { STEAM_LOGIN_URL } from "@/lib/api/client";
import { useLogout, useMe } from "@/lib/api/me";

const LINKS: { href: string; label: string; icon: IconeMenu }[] = [
  { href: "/painel", label: "Painel", icon: "painel" },
  { href: "/raio-x", label: "Raio-X", icon: "raioX" },
  { href: "/partidas", label: "Partidas", icon: "partidas" },
  { href: "/herois", label: "Meus heróis", icon: "herois" },
  { href: "/evolucao", label: "Evolução", icon: "evolucao" },
  { href: "/meta", label: "Meta", icon: "meta" },
  { href: "/jogo", label: "Jogo", icon: "jogo" },
  { href: "/gravacao", label: "Gravação", icon: "gravacao" },
];

/** Canto do cabeçalho: entrar pela Steam, ou o menu com o avatar, o nome, a medalha e o botão de sair. */
export function AccountMenu() {
  const me = useMe();
  const pathname = usePathname() ?? "";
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
      <nav className="flex flex-wrap items-center gap-1">
        {LINKS.map((l) => (
          <Link
            key={l.href}
            href={l.href}
            aria-current={pathname.startsWith(l.href) ? "page" : undefined}
            className="flex items-center gap-1.5 rounded px-2 py-1 text-muted hover:bg-card hover:text-foreground aria-[current=page]:text-gold"
          >
            <Icone name={l.icon} />
            <span>{l.label}</span>
          </Link>
        ))}
      </nav>
      <span className="flex items-center gap-2">
        <Avatar url={me.data.profile?.avatarUrl} name={name} size={28} />
        <span className="sr-only">{name}</span>
        <Medalha
          rankTier={me.data.profile?.rankTier}
          leaderboardRank={me.data.profile?.leaderboardRank}
          size={28}
          compact
        />
      </span>
      <Link
        href="/fale-conosco"
        aria-current={pathname.startsWith("/fale-conosco") ? "page" : undefined}
        className="rounded px-2 py-1 text-muted hover:bg-card hover:text-foreground aria-[current=page]:text-gold"
      >
        Fale conosco
      </Link>
      <Link
        href="/assinatura"
        aria-current={pathname.startsWith("/assinatura") ? "page" : undefined}
        className="rounded px-2 py-1 text-muted hover:bg-card hover:text-foreground aria-[current=page]:text-gold"
      >
        Assinatura
      </Link>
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
