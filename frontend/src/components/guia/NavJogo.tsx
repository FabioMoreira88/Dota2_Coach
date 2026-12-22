"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { IconeMetrica } from "@/components/raio-x/Icones";

const SECOES = [
  { href: "/jogo/itens", nome: "Itens", icone: "item" },
  { href: "/jogo/mapa", nome: "Mapa", icone: "rota" },
  { href: "/jogo/skills", nome: "Skills", icone: "alvo" },
] as const;

/** Troca entre as partes da aba Jogo: heróis (o padrão), itens, mapa e skills. */
export function NavJogo() {
  const pathname = usePathname() ?? "";
  const atual = SECOES.find((s) => pathname.startsWith(s.href));
  const links = [
    { href: "/jogo", nome: "Heróis", ativo: !atual, icone: <IconeMetrica tipo="kda" size={18} /> },
    ...SECOES.map((s) => ({
      href: s.href,
      nome: s.nome,
      ativo: atual?.href === s.href,
      icone: <IconeMetrica tipo={s.icone} size={18} />,
    })),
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
