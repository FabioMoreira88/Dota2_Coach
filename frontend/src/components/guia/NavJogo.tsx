"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { IconeMetrica } from "@/components/raio-x/Icones";

/** Troca entre os heróis e os itens do jogo. */
export function NavJogo() {
  const pathname = usePathname() ?? "";
  const itens = pathname.startsWith("/jogo/itens");
  const links = [
    { href: "/jogo", nome: "Heróis", ativo: !itens, icone: <IconeMetrica tipo="kda" size={18} /> },
    { href: "/jogo/itens", nome: "Itens", ativo: itens, icone: <IconeMetrica tipo="item" size={18} /> },
  ];
  return (
    <nav aria-label="Partes do jogo" className="abas flex gap-1 border-b border-border">
      {links.map((l) => (
        <Link
          key={l.href}
          href={l.href}
          aria-current={l.ativo ? "page" : undefined}
          className="-mb-px flex items-center gap-2 border-b-2 border-transparent px-4 py-2 text-sm text-muted hover:text-foreground aria-[current=page]:border-gold aria-[current=page]:text-foreground"
        >
          {l.icone}
          {l.nome}
        </Link>
      ))}
    </nav>
  );
}
