import { existsSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";
import { DOTA1_ICONES, dota1Icone } from "./dota1";

describe("ícones do DotA original", () => {
  it("aponta só para heróis que existiam no DotA e têm arquivo", () => {
    expect(dota1Icone("pudge")).toBe("/dota1/pudge.png");
    expect(dota1Icone("mars")).toBeNull();
    expect(dota1Icone(undefined)).toBeNull();
    for (const key of DOTA1_ICONES) {
      expect(existsSync(join(process.cwd(), "public", "dota1", `${key}.png`))).toBe(true);
    }
  });
});
