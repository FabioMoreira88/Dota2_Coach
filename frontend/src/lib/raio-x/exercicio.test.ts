import { describe, expect, it } from "vitest";
import { separarExercicio } from "./exercicio";

describe("separarExercicio", () => {
  it("tira o parágrafo do exercício do texto", () => {
    const r = separarExercicio(
      "**O que os números mostram:** 2,1.\n\n**Exercício (20 partidas):** volte à base aos 9 min.\n\n**Meta:** ≤ 1,8.",
    );
    expect(r.exercicio).toBe("Volte à base aos 9 min.");
    expect(r.texto).toBe("**O que os números mostram:** 2,1.\n\n**Meta:** ≤ 1,8.");
  });

  it("sem exercício, o texto fica igual", () => {
    expect(separarExercicio("Só texto.")).toEqual({ texto: "Só texto.", exercicio: null });
  });
});
