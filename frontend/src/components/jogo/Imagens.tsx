"use client";

import { Imagem } from "@/components/ui/Imagem";
import { useGameConstants } from "@/lib/api/constantes";
import { heroIcon, heroImage, itemImage } from "@/lib/assets";

/** Retrato do herói (paisagem) pelo id ou pelo nome; se não carregar, tenta o rosto e depois um espaço neutro. */
export function HeroiRetrato({ hero, width = 72 }: { hero: number | string | null | undefined; width?: number }) {
  const constants = useGameConstants();
  const found = constants.data?.hero(hero);
  const height = Math.round((width * 144) / 256);
  const empty = <span aria-hidden className="inline-block shrink-0 rounded bg-border" style={{ width, height }} />;
  if (!found?.key) {
    return empty;
  }
  return (
    <Imagem
      sources={[...heroImage(found.key), ...heroIcon(found.key)]}
      alt={found.name ?? ""}
      width={width}
      height={height}
      className="shrink-0 rounded object-cover"
      fallback={empty}
    />
  );
}

/** Rosto do herói (ícone quadrado e leve) para listas, tabelas e texto. */
export function HeroiIcone({ hero, size = 24 }: { hero: number | string | null | undefined; size?: number }) {
  const constants = useGameConstants();
  const found = constants.data?.hero(hero);
  const empty = (
    <span aria-hidden className="inline-block shrink-0 rounded-sm bg-border" style={{ width: size, height: size }} />
  );
  if (!found?.key) {
    return empty;
  }
  return (
    <Imagem
      sources={heroIcon(found.key)}
      alt={found.name ?? ""}
      width={size}
      height={size}
      className="inline-block shrink-0 rounded-sm object-cover align-middle"
      fallback={empty}
    />
  );
}

/** Ícone do item pelo id ou pelo nome, com o nome no título; sem imagem, a sigla do nome. */
export function ItemIcone({
  item,
  size = 36,
  caption,
  nome,
}: {
  item: number | string | null | undefined;
  size?: number;
  caption?: string;
  /** Nome para o título e a sigla quando o id não está na lista de itens. */
  nome?: string;
}) {
  const constants = useGameConstants();
  const found = constants.data?.item(item) ?? (nome ? constants.data?.item(nome) : undefined);
  const name = found?.name ?? (typeof item === "string" ? item : (nome ?? ""));
  const height = Math.round((size * 64) / 88);
  const title = caption ? `${name} · ${caption}` : name;
  const initials = (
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
  );
  return (
    <span className="inline-flex flex-col items-center gap-0.5" title={title}>
      {found?.key ? (
        <Imagem
          sources={itemImage(found.key)}
          alt={name}
          width={size}
          height={height}
          className="rounded-sm border border-border"
          fallback={initials}
        />
      ) : (
        initials
      )}
      {caption && <span className="text-[10px] text-muted">{caption}</span>}
    </span>
  );
}
