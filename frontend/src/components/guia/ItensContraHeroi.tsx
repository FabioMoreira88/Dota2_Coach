"use client";

import Link from "next/link";
import { Card } from "@/components/ui/Card";
import { useGameItems } from "@/lib/api/jogo";
import { itensContra } from "@/lib/guia/guiaItens";
import { IconeItem } from "./IconeItem";

/** Na página do herói: os itens do guia que são essenciais contra ele, cada um com o motivo. */
export function ItensContraHeroi({ heroKey, heroName }: { heroKey: string; heroName: string }) {
  const itens = useGameItems();
  const porChave = new Map((itens.data ?? []).map((i) => [i.key, i]));
  const lista = itensContra(heroKey).flatMap((c) => {
    const item = porChave.get(c.key);
    return item ? [{ item, motivo: c.motivo }] : [];
  });
  if (lista.length === 0) {
    return null;
  }
  return (
    <Card title={`Itens contra ${heroName}`}>
      <ul className="grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
        {lista.map(({ item, motivo }, i) => (
          <li key={item.id} className="surge" style={{ animationDelay: `${i * 70}ms` }}>
            <Link
              href={`/jogo/itens/${item.id}`}
              className="flex items-center gap-3 rounded-lg border border-border bg-background/40 p-2 hover:border-good/60"
            >
              <span className="rounded-md ring-2 ring-good/70">
                <IconeItem item={item} size={56} />
              </span>
              <span className="min-w-0">
                <span className="block truncate text-sm font-semibold">{item.name}</span>
                <span className="block text-xs text-muted">{motivo}</span>
              </span>
            </Link>
          </li>
        ))}
      </ul>
    </Card>
  );
}
