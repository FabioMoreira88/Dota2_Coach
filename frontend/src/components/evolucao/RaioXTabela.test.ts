import { describe, expect, it } from "vitest";
import { tendencia } from "./RaioXTabela";

describe("tendência do Raio-X", () => {
  it("usa o sentido de cada métrica", () => {
    expect(tendencia("GOLD_PER_MIN", 520, 480)).toBe("melhorou");
    expect(tendencia("DEATHS_0_10", 2, 3)).toBe("melhorou");
    expect(tendencia("SECONDS_DEAD", 240, 180)).toBe("piorou");
    expect(tendencia("WIN_RATE", 0.48, 0.55)).toBe("piorou");
  });

  it("diferença pequena fica igual e sem anterior não compara", () => {
    expect(tendencia("GOLD_PER_MIN", 481, 480)).toBe("igual");
    expect(tendencia("WIN_RATE", 0.505, 0.5)).toBe("igual");
    expect(tendencia("KDA", 3, undefined)).toBeNull();
  });
});
