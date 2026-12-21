"use client";

import { Imagem } from "@/components/ui/Imagem";
import type { ItemCard } from "@/lib/api/jogo";
import { itemImage } from "@/lib/assets";

/** Ícone do item na proporção da Valve (88×64); sem imagem, a sigla do nome. */
export function IconeItem({ item, size }: { item: Pick<ItemCard, "key" | "name">; size: number }) {
  const altura = Math.round((size * 64) / 88);
  return (
    <Imagem
      sources={itemImage(item.key ?? "")}
      alt=""
      width={size}
      height={altura}
      className="rounded-md object-cover"
      fallback={
        <span
          className="flex items-center justify-center rounded-md border border-border bg-card text-xs text-muted"
          style={{ width: size, height: altura }}
        >
          {(item.name ?? "?")
            .split(" ")
            .map((w) => w[0])
            .join("")
            .slice(0, 3)}
        </span>
      }
    />
  );
}
