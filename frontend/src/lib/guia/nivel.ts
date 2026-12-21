import type { HeroDetail } from "@/lib/api/jogo";

type Stats = NonNullable<HeroDetail["stats"]>;

/** Quanto cada ponto de atributo dá, nas regras atuais do jogo. */
const VIDA_POR_FORCA = 22;
const MANA_POR_INTELIGENCIA = 12;
const ARMADURA_POR_AGILIDADE = 1 / 6;
const DANO_UNIVERSAL = 0.7;

export const NIVEL_MAXIMO = 30;

export type NoNivel = {
  forca: number;
  agilidade: number;
  inteligencia: number;
  vida: number;
  mana: number;
  armadura: number;
  dano: number;
};

/**
 * Atributos do herói num nível, só com o crescimento natural (sem itens, talentos nem bônus de atributo). Vida, mana
 * e armadura do nível 1 já vêm com os atributos base; os outros níveis somam o que cada ponto novo dá.
 */
export function noNivel(s: Stats, primario: string | null | undefined, nivel: number): NoNivel {
  const n = Math.max(1, Math.min(NIVEL_MAXIMO, nivel)) - 1;
  const forca = (s.strBase ?? 0) + (s.strGain ?? 0) * n;
  const agilidade = (s.agiBase ?? 0) + (s.agiGain ?? 0) * n;
  const inteligencia = (s.intBase ?? 0) + (s.intGain ?? 0) * n;
  const ganho = {
    str: (s.strGain ?? 0) * n,
    agi: (s.agiGain ?? 0) * n,
    int: (s.intGain ?? 0) * n,
  };
  const danoExtra =
    primario === "all"
      ? DANO_UNIVERSAL * (ganho.str + ganho.agi + ganho.int)
      : (ganho[primario as keyof typeof ganho] ?? 0);
  return {
    forca,
    agilidade,
    inteligencia,
    vida: (s.maxHealth ?? 0) + VIDA_POR_FORCA * ganho.str,
    mana: (s.maxMana ?? 0) + MANA_POR_INTELIGENCIA * ganho.int,
    armadura: (s.armor ?? 0) + ARMADURA_POR_AGILIDADE * ganho.agi,
    dano: ((s.damageMin ?? 0) + (s.damageMax ?? 0)) / 2 + danoExtra,
  };
}
