import { describe, expect, it } from "vitest";
import { noNivel } from "./nivel";

const AM = {
  strBase: 21,
  strGain: 1.6,
  agiBase: 24,
  agiGain: 2.8,
  intBase: 12,
  intGain: 1.8,
  damageMin: 29,
  damageMax: 33,
  armor: 2.4,
  maxHealth: 620,
  maxMana: 219,
};

describe("atributos por nível", () => {
  it("no nível 1 é o que a Valve manda", () => {
    expect(noNivel(AM, "agi", 1)).toMatchObject({ forca: 21, vida: 620, mana: 219, armadura: 2.4, dano: 31 });
  });

  it("cada nível soma o ganho dos atributos", () => {
    const n = noNivel(AM, "agi", 11);
    expect(n.forca).toBeCloseTo(37);
    expect(n.vida).toBeCloseTo(620 + 22 * 16);
    expect(n.mana).toBeCloseTo(219 + 12 * 18);
    expect(n.armadura).toBeCloseTo(2.4 + 28 / 6);
    expect(n.dano).toBeCloseTo(31 + 28);
  });

  it("universal ganha dano de todos os atributos", () => {
    expect(noNivel(AM, "all", 2).dano).toBeCloseTo(31 + 0.7 * (1.6 + 2.8 + 1.8));
  });
});
