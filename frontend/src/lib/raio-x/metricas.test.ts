import { describe, expect, it } from "vitest";
import {
  contraQuem,
  faixaPercentil,
  heroisMaisJogados,
  lerMetricas,
  mudanca,
  placar,
  porGrupo,
  taxa,
} from "./metricas";

describe("métricas do Raio-X", () => {
  it("lê só objetos", () => {
    expect(lerMetricas(null)).toEqual({});
    expect(lerMetricas([1])).toEqual({});
    expect(lerMetricas({ playerName: "X" }).playerName).toBe("X");
  });

  it("taxa de vitória pelo games e wins salvos", () => {
    expect(taxa({ games: 20, wins: 9 })).toBeCloseTo(0.45);
    expect(taxa({ games: 0, wins: 0 })).toBeNull();
    expect(taxa(undefined)).toBeNull();
  });

  it("heróis mais jogados no recorte recente", () => {
    const m = lerMetricas({
      heroes: [
        { name: "Lina", recent: { games: 3, wins: 1 } },
        { name: "Puck", recent: { games: 8, wins: 5 } },
        { name: "Sniper", recent: { games: 0, wins: 0 } },
      ],
    });
    expect(heroisMaisJogados(m).map((h) => h.name)).toEqual(["Puck", "Lina"]);
  });

  it("acha a mudança geral pelo nome, ignorando os blocos por herói", () => {
    const changes = [
      { group: "Puck (média do jogador)", label: "KDA", trend: "WORSE" as const },
      { group: "Fundamentos (últimas 20 partidas)", label: "KDA", trend: "IMPROVED" as const },
      { group: "Fundamentos (últimas 20 partidas)", label: "Ouro por minuto", trend: "SAME" as const },
    ];
    expect(mudanca({ changes }, "KDA")?.trend).toBe("IMPROVED");
    expect(placar(changes)).toEqual({ melhorou: 1, piorou: 1, igual: 1 });
    expect(porGrupo(changes).map((g) => [g.group, g.changes.length])).toEqual([
      ["Puck (média do jogador)", 1],
      ["Fundamentos (últimas 20 partidas)", 2],
    ]);
  });
});

describe("contra quem", () => {
  it("separa os inimigos em piores e melhores, com amostra mínima", () => {
    const m = lerMetricas({
      patterns: {
        versus: [
          { heroName: "Pudge", games: 6, wins: 1 },
          { heroName: "Lina", games: 4, wins: 3 },
          { heroName: "Axe", games: 2, wins: 0 },
          { heroName: "Lion", games: 4, wins: 2 },
          { heroName: "Zeus", games: 5, wins: 2 },
        ],
      },
    });
    const r = contraQuem(m);
    expect(r.piores.map((v) => v.heroName)).toEqual(["Pudge", "Zeus"]);
    expect(r.melhores.map((v) => v.heroName)).toEqual(["Lina"]);
  });
});

describe("faixa do percentil", () => {
  it("vira o percentil das mortes, em que alto é ruim", () => {
    expect(faixaPercentil(0.8, true).nome).toBe("Ouro");
    expect(faixaPercentil(0.8, false).nome).toBe("Abaixo");
    expect(faixaPercentil(0.3, false).nome).toBe("Prata");
    expect(faixaPercentil(0.3, true).nome).toBe("Bronze");
  });
});
