import { describe, expect, it } from "vitest";
import { dadosCartao } from "./cartao";
import { lerMetricas } from "./metricas";

describe("card para compartilhar", () => {
  it("monta os textos com números, variação e focos", () => {
    const d = dadosCartao(
      {
        summary: { collectedAt: "2026-12-12T20:28:00Z", position: "MID", recentWindow: 100 },
        evolution: {
          changes: [
            {
              group: "Fundamentos (últimas 20 partidas)",
              label: "KDA",
              before: 3,
              after: 3.4,
              format: "DECIMAL",
              trend: "IMPROVED",
            },
          ],
        },
        diagnosis: { goals: [{ ordinal: 1, title: "Morrer menos", target: 1 }] },
      },
      lerMetricas({
        playerName: "Heisenberg",
        overview: { recent: { games: 100, wins: 42 } },
        fundamentals: { latest: { matches: 20, kda: 3.4, goldPerMin: 449.4 } },
        heroes: [{ name: "Void Spirit", recent: { games: 18, wins: 10 } }],
      }),
    );
    expect(d.jogador).toBe("Heisenberg");
    expect(d.subtitulo).toContain("Meio (posição 2)");
    expect(d.numeros.map((n) => n.valor)).toEqual(["42%", "3,4", "449,4", "—"]);
    expect(d.numeros[1]).toMatchObject({ variacao: "+0,4", bom: true });
    expect(d.herois).toEqual(["Void Spirit"]);
    expect(d.focos).toEqual(["Morrer menos"]);
  });
});
