import type { ItemCard } from "@/lib/api/jogo";

/** Categorias da loja, na ordem em que a grade mostra. */
export const CATEGORIAS: { key: string; nome: string; cor: string }[] = [
  { key: "consumable", nome: "Consumíveis", cor: "#1d80e7" },
  { key: "component", nome: "Básicos", cor: "#c9c9c9" },
  { key: "secret_shop", nome: "Loja secreta", cor: "#d8d8d8" },
  { key: "common", nome: "Comuns", cor: "#2bab01" },
  { key: "rare", nome: "Raros", cor: "#1a87f9" },
  { key: "epic", nome: "Épicos", cor: "#b812f9" },
  { key: "artifact", nome: "Artefatos", cor: "#e29b01" },
  { key: "neutral", nome: "Neutros", cor: "#7fb069" },
  { key: "other", nome: "Outros", cor: "#888888" },
];

/** Categoria do item: neutro pelo nível, senão a qualidade da loja (a OpenDota às vezes junta "consumable;laning"). */
export function categoria(item: ItemCard) {
  if (item.neutralTier != null) {
    return "neutral";
  }
  const q = (item.quality ?? "").split(";")[0];
  return CATEGORIAS.some((c) => c.key === q) ? q : "other";
}

export function corDaCategoria(key: string) {
  return CATEGORIAS.find((c) => c.key === key)?.cor ?? "#888888";
}

export type FaixaPreco = "todos" | "barato" | "medio" | "caro";

export const FAIXAS: { key: FaixaPreco; nome: string; cabe: (custo: number) => boolean }[] = [
  { key: "todos", nome: "Todos", cabe: () => true },
  { key: "barato", nome: "Até 1.000", cabe: (c) => c <= 1000 },
  { key: "medio", nome: "1.000 a 3.000", cabe: (c) => c > 1000 && c <= 3000 },
  { key: "caro", nome: "Mais de 3.000", cabe: (c) => c > 3000 },
];

export function ouro(custo: number | null | undefined) {
  return (custo ?? 0).toLocaleString("pt-BR");
}
