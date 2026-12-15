"use client";

import { Children, type ReactNode, useMemo } from "react";
import ReactMarkdown, { type Components } from "react-markdown";
import remarkGfm from "remark-gfm";
import { HeroiIcone, ItemIcone } from "@/components/jogo/Imagens";
import { type GameLookup, useGameConstants } from "@/lib/api/constantes";

type Matcher = { regex: RegExp; kind: Map<string, "hero" | "item"> };

/**
 * Procura nomes de heróis e itens (em inglês, como os relatórios escrevem) com borda de palavra, o mais longo
 * primeiro, para "Black King Bar" ganhar de nomes menores.
 */
function matcher(c: GameLookup): Matcher | null {
  const kind = new Map<string, "hero" | "item">();
  for (const i of c.items) if (i.name && i.name.length > 2) kind.set(i.name.toLowerCase(), "item");
  for (const h of c.heroes) if (h.name) kind.set(h.name.toLowerCase(), "hero");
  if (kind.size === 0) {
    return null;
  }
  const names = [...kind.keys()]
    .sort((a, b) => b.length - a.length)
    .map((n) => n.replace(/[.*+?^${}()|[\]\\]/g, "\\$&"));
  return { regex: new RegExp(`(?<![\\p{L}\\d])(${names.join("|")})(?![\\p{L}\\d])`, "giu"), kind };
}

/** Coloca o ícone antes de cada herói ou item citado no texto. */
function decorate(text: string, m: Matcher): ReactNode[] {
  const out: ReactNode[] = [];
  let last = 0;
  for (const found of text.matchAll(m.regex)) {
    const name = found[0];
    const at = found.index ?? 0;
    if (at > last) out.push(text.slice(last, at));
    const kind = m.kind.get(name.toLowerCase());
    out.push(
      <span key={`${at}-${name}`} className="inline-flex items-center gap-1 align-middle whitespace-nowrap">
        {kind === "hero" ? <HeroiIcone hero={name} size={20} /> : <ItemIcone item={name} size={24} />}
        {name}
      </span>,
    );
    last = at + name.length;
  }
  if (last < text.length) out.push(text.slice(last));
  return out;
}

function withIcons(children: ReactNode, m: Matcher | null): ReactNode {
  if (!m) return children;
  return Children.map(children, (child) => (typeof child === "string" ? decorate(child, m) : child));
}

/**
 * Relatórios e textos do coach, que o backend gera em Markdown (com tabelas). Nas tabelas e nos destaques em
 * negrito, heróis e itens citados ganham o ícone ao lado do nome; o texto corrido fica como está.
 */
export function Markdown({ children }: { children: string }) {
  const constants = useGameConstants();
  const m = useMemo(() => (constants.data ? matcher(constants.data) : null), [constants.data]);
  const components = useMemo<Components>(
    () => ({
      // eslint-disable-next-line @typescript-eslint/no-unused-vars
      td: ({ children: c, node, ...props }) => <td {...props}>{withIcons(c, m)}</td>,
      // eslint-disable-next-line @typescript-eslint/no-unused-vars
      strong: ({ children: c, node, ...props }) => <strong {...props}>{withIcons(c, m)}</strong>,
    }),
    [m],
  );
  return (
    <div className="markdown">
      <ReactMarkdown remarkPlugins={[remarkGfm]} components={components}>
        {children}
      </ReactMarkdown>
    </div>
  );
}
