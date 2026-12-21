/** Rótulos e cores da aba Jogo: atributos, papéis, tipo de dano. */

export type Atributo = "str" | "agi" | "int" | "all";

export const ATRIBUTOS: { key: Atributo; nome: string; cor: string }[] = [
  { key: "str", nome: "Força", cor: "#e0503a" },
  { key: "agi", nome: "Agilidade", cor: "#4fbf5a" },
  { key: "int", nome: "Inteligência", cor: "#3f9be0" },
  { key: "all", nome: "Universal", cor: "#b07be0" },
];

export function atributo(key: string | null | undefined) {
  return ATRIBUTOS.find((a) => a.key === key) ?? ATRIBUTOS[3];
}

/** Papéis na ordem da Valve, com o nome em português. */
export const PAPEIS: { key: string; nome: string }[] = [
  { key: "Carry", nome: "Carregador" },
  { key: "Support", nome: "Suporte" },
  { key: "Nuker", nome: "Dano explosivo" },
  { key: "Disabler", nome: "Controle" },
  { key: "Jungler", nome: "Selva" },
  { key: "Durable", nome: "Resistente" },
  { key: "Escape", nome: "Fuga" },
  { key: "Pusher", nome: "Empurrador" },
  { key: "Initiator", nome: "Iniciador" },
];

export function papel(key: string) {
  return PAPEIS.find((p) => p.key === key)?.nome ?? key;
}

export function ataque(tipo: string | null | undefined) {
  return tipo === "Ranged" ? "À distância" : tipo === "Melee" ? "Corpo a corpo" : "";
}

export const DANO: Record<string, { nome: string; cor: string }> = {
  physical: { nome: "Físico", cor: "#e0913a" },
  magical: { nome: "Mágico", cor: "#3f9be0" },
  pure: { nome: "Puro", cor: "#e8d27a" },
};

/** Busca sem acento e sem maiúsculas: "anti mage" acha "Anti-Mage". */
export function normalizar(texto: string) {
  return texto
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, " ")
    .trim();
}
