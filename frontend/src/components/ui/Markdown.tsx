"use client";

import { Children, type ReactNode, useMemo } from "react";
import ReactMarkdown, { type Components } from "react-markdown";
import remarkGfm from "remark-gfm";
import { HeroiIcone, ItemIcone } from "@/components/jogo/Imagens";
import { PizzaMini } from "./PizzaMini";
import { type GameLookup, useGameConstants } from "@/lib/api/constantes";

type Matcher = { regex: RegExp; kind: Map<string, "hero" | "item"> };

/**
 * Procura nomes de heróis e itens (em inglês, como os relatórios escrevem) com borda de palavra, o mais longo
 * primeiro, para "Black King Bar" ganhar de nomes menores.
 */
function matcher(c: GameLookup): Matcher | null {
  const kind = new Map<string, "hero" | "item">();
  for (const i of c.items) if (i.name && i.name.length > 2) kind.set(i.name, "item");
  for (const h of c.heroes) if (h.name) kind.set(h.name, "hero");
  if (kind.size === 0) {
    return null;
  }
  const names = [...kind.keys()]
    .sort((a, b) => b.length - a.length)
    .map((n) => n.replace(/[.*+?^${}()|[\]\\]/g, "\\$&"));
  // Com maiúsculas como os nomes oficiais, para não confundir com palavras comuns do texto em português.
  return { regex: new RegExp(`(?<![\\p{L}\\d])(${names.join("|")})(?![\\p{L}\\d])`, "gu"), kind };
}

const PERCENTUAL = /\d+(?:,\d+)?%/g;

/** Percentual do texto com uma pizza mini que enche ao aparecer. */
function realcar(text: string, chave: string): ReactNode[] {
  const out: ReactNode[] = [];
  let last = 0;
  for (const found of text.matchAll(PERCENTUAL)) {
    const at = found.index ?? 0;
    if (at > last) out.push(text.slice(last, at));
    const valor = Number(found[0].replace("%", "").replace(",", ".")) / 100;
    out.push(
      <span
        key={`${chave}-p${at}`}
        className="inline-flex items-center gap-1 font-semibold whitespace-nowrap text-gold"
      >
        <PizzaMini valor={valor} cor="var(--gold)" />
        {found[0]}
      </span>,
    );
    last = at + found[0].length;
  }
  if (last < text.length) out.push(text.slice(last));
  return out;
}

/** Coloca o ícone antes de cada herói ou item citado no texto (e, com {@code numeros}, realça os percentuais). */
function decorate(text: string, m: Matcher | null, numeros: boolean): ReactNode[] {
  const pedaco = (t: string, at: number) => (numeros ? realcar(t, String(at)) : [t]);
  if (!m) return pedaco(text, 0);
  const out: ReactNode[] = [];
  let last = 0;
  for (const found of text.matchAll(m.regex)) {
    const name = found[0];
    const at = found.index ?? 0;
    if (at > last) out.push(...pedaco(text.slice(last, at), last));
    const kind = m.kind.get(name);
    out.push(
      <span key={`${at}-${name}`} className="inline-flex items-center gap-1 align-middle font-medium whitespace-nowrap">
        {kind === "hero" ? <HeroiIcone hero={name} size={22} /> : <ItemIcone item={name} size={24} />}
        {name}
      </span>,
    );
    last = at + name.length;
  }
  if (last < text.length) out.push(...pedaco(text.slice(last), last));
  return out;
}

function withIcons(children: ReactNode, m: Matcher | null, numeros: boolean): ReactNode {
  if (!m && !numeros) return children;
  return Children.map(children, (child) => (typeof child === "string" ? decorate(child, m, numeros) : child));
}

/**
 * Relatórios e textos do coach, que o backend gera em Markdown (com tabelas). Todo herói ou item citado ganha o
 * ícone ao lado do nome, para quem ainda não associa o nome ao rosto. Com {@code realcarNumeros}, os percentuais do
 * texto ganham uma pizza mini animada.
 */
export function Markdown({ children, realcarNumeros = false }: { children: string; realcarNumeros?: boolean }) {
  const constants = useGameConstants();
  const m = useMemo(() => (constants.data ? matcher(constants.data) : null), [constants.data]);
  const components = useMemo<Components>(() => {
    const n = realcarNumeros;
    return {
      /* eslint-disable @typescript-eslint/no-unused-vars */
      td: ({ children: c, node, ...props }) => <td {...props}>{withIcons(c, m, false)}</td>,
      strong: ({ children: c, node, ...props }) => <strong {...props}>{withIcons(c, m, n)}</strong>,
      em: ({ children: c, node, ...props }) => <em {...props}>{withIcons(c, m, n)}</em>,
      p: ({ children: c, node, ...props }) => <p {...props}>{withIcons(c, m, n)}</p>,
      li: ({ children: c, node, ...props }) => <li {...props}>{withIcons(c, m, n)}</li>,
      /* eslint-enable @typescript-eslint/no-unused-vars */
    };
  }, [m, realcarNumeros]);
  return (
    <div className="markdown">
      <ReactMarkdown remarkPlugins={[remarkGfm]} components={components}>
        {children}
      </ReactMarkdown>
    </div>
  );
}
