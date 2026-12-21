import { describe, expect, it } from "vitest";
import { diferenca, formatar, seta } from "./formato";

describe("formato das comparações", () => {
  it("seta segue a direção do número, não se foi bom", () => {
    expect(seta({ before: 6.9, after: 6.1, trend: "IMPROVED" })).toBe("▼");
    expect(seta({ before: 3, after: 3.4, trend: "IMPROVED" })).toBe("▲");
    expect(seta({ before: 452.7, after: 449.4, trend: "SAME" })).toBe("●");
  });

  it("diferença em pontos percentuais, decimal e tempo", () => {
    expect(diferenca({ before: 0.4, after: 0.55, format: "PERCENT" })).toBe("+15 p.p.");
    expect(diferenca({ before: 6.9, after: 6.1, format: "DECIMAL" })).toBe("−0,8");
    expect(diferenca({ before: 150, after: 171, format: "SECONDS" })).toBe("+0:21");
    expect(diferenca({ after: 1 })).toBeNull();
    expect(formatar(171, "SECONDS")).toBe("2:51");
  });
});
