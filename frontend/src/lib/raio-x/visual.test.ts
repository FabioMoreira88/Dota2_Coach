import { describe, expect, it } from "vitest";
import { blocosDoFoco, iconeDaMetrica, lerNumero, menorEMelhor, segmentar } from "./visual";

describe("visual do Raio-X", () => {
  it("escolhe o ícone pela métrica", () => {
    expect(iconeDaMetrica("Ouro por minuto")).toBe("ouro");
    expect(iconeDaMetrica("GPM")).toBe("ouro");
    expect(iconeDaMetrica("Last hits/min")).toBe("lasthit");
    expect(iconeDaMetrica("Mortes de 10 a 20 min")).toBe("morte");
    expect(iconeDaMetrica("Tempo morto por partida")).toBe("tempo");
    expect(iconeDaMetrica("Dano em heróis/min")).toBe("dano");
    expect(iconeDaMetrica("XP/min")).toBe("xp");
    expect(iconeDaMetrica("Taxa de vitória")).toBe("vitoria");
    expect(menorEMelhor("Mortes por partida")).toBe(true);
    expect(menorEMelhor("KDA")).toBe(false);
  });

  it("lê números em português", () => {
    expect(lerNumero("48,5 (6 partidas)")).toEqual({ valor: 48.5, texto: "48,5", percentual: false });
    expect(lerNumero("1.234")?.valor).toBe(1234);
    expect(lerNumero("5.2")?.valor).toBe(5.2);
    expect(lerNumero("55,6%")).toEqual({ valor: 0.556, texto: "55,6%", percentual: true });
    expect(lerNumero("sem número")).toBeNull();
  });

  it("separa listas de heróis com número e tabelas do texto", () => {
    const md =
      "Seus heróis:\n\n- Ogre Magi: 48,5 (6 partidas)\n- **Sniper**: 49,7 (5 partidas)\n\n" +
      "| Métrica | Últimas 20 | 80 anteriores |\n|---|---:|---:|\n| GPM | 449 | 455 |\n\nFim.";
    const s = segmentar(md);
    expect(s.map((x) => x.tipo)).toEqual(["texto", "lista", "tabela", "texto"]);
    const lista = s[1];
    expect(lista.tipo === "lista" && lista.itens.map((i) => [i.rotulo, i.numero.valor, i.resto])).toEqual([
      ["Ogre Magi", 48.5, "(6 partidas)"],
      ["Sniper", 49.7, "(5 partidas)"],
    ]);
    const tabela = s[2];
    expect(tabela.tipo === "tabela" && tabela.tabela).toEqual({
      cabecalho: ["Métrica", "Últimas 20", "80 anteriores"],
      linhas: [["GPM", "449", "455"]],
    });
  });

  it("listas sem número continuam texto", () => {
    expect(segmentar("- olhe o minimapa\n- compre ward").map((x) => x.tipo)).toEqual(["texto"]);
  });

  it("corta o foco pelos rótulos em negrito e junta o que vem depois", () => {
    const b = blocosDoFoco(
      "**O que os números mostram:** 2,1 mortes.\n\n- A: 1\n- B: 2\n\n**Por que custa partidas:** torres.\n\n**Meta:** 1,8.",
    );
    expect(b.map((x) => [x.tipo, x.rotulo])).toEqual([
      ["numeros", "O que os números mostram"],
      ["custo", "Por que custa partidas"],
      ["meta", "Meta"],
    ]);
    expect(b[0].texto).toBe("2,1 mortes.\n\n- A: 1\n- B: 2");
  });
});
