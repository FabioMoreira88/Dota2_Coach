"use client";

import { useState } from "react";
import { useGameConstants } from "@/lib/api/constantes";
import { heroImage, itemImage } from "@/lib/assets";

/** Retrato do herói pelo id ou pelo nome; sem imagem, nada (o nome já aparece ao lado). */
export function HeroiRetrato({ hero, width = 72 }: { hero: number | string | null | undefined; width?: number }) {
  const constants = useGameConstants();
  const [broken, setBroken] = useState(false);
  const found = constants.data?.hero(hero);
  const height = Math.round((width * 144) / 256);
  if (!found?.key || broken) {
    return <span aria-hidden className="inline-block shrink-0 rounded bg-border" style={{ width, height }} />;
  }
  return (
    // Imagens do CDN da Valve, sem passar pelo otimizador do Next.
    // eslint-disable-next-line @next/next/no-img-element
    <img
      src={heroImage(found.key)}
      alt={found.name ?? ""}
      width={width}
      height={height}
      onError={() => setBroken(true)}
      className="shrink-0 rounded object-cover"
      style={{ width, height }}
    />
  );
}

/** Ícone do item pelo id ou pelo nome, com o nome no título; sem imagem, a sigla do nome. */
export function ItemIcone({
  item,
  size = 36,
  caption,
}: {
  item: number | string | null | undefined;
  size?: number;
  caption?: string;
}) {
  const constants = useGameConstants();
  const [broken, setBroken] = useState(false);
  const found = constants.data?.item(item);
  const name = found?.name ?? (typeof item === "string" ? item : "");
  const height = Math.round((size * 64) / 88);
  const title = caption ? `${name} · ${caption}` : name;
  return (
    <span className="inline-flex flex-col items-center gap-0.5" title={title}>
      {found?.key && !broken ? (
        // eslint-disable-next-line @next/next/no-img-element
        <img
          src={itemImage(found.key)}
          alt={name}
          width={size}
          height={height}
          onError={() => setBroken(true)}
          className="rounded-sm border border-border"
          style={{ width: size, height }}
        />
      ) : (
        <span
          className="inline-flex items-center justify-center rounded-sm border border-border bg-card text-[10px] text-muted"
          style={{ width: size, height }}
        >
          {name
            .split(" ")
            .map((w) => w[0])
            .join("")
            .slice(0, 3) || "?"}
        </span>
      )}
      {caption && <span className="text-[10px] text-muted">{caption}</span>}
    </span>
  );
}
