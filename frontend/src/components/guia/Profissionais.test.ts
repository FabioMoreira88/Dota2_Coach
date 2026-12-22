import { describe, expect, it } from "vitest";
import { linhasDaGrade } from "./Profissionais";

describe("linhasDaGrade", () => {
  it("lista as skills na ordem em que aparecem e junta os talentos no fim", () => {
    expect(
      linhasDaGrade([
        { level: 1, ability: "b", talent: false },
        { level: 2, ability: "special_bonus_x", talent: true },
        { level: 3, ability: "a", talent: false },
        { level: 4, ability: "b", talent: false },
      ]),
    ).toEqual(["b", "a", "talento"]);
  });
});
