import { describe, expect, it } from "vitest";
import {
  blocosDoFoco,
  iconeDaMetrica,
  lerMudancaTexto,
  lerNumero,
  lerPadrao,
  menorEMelhor,
  nomesComPercentual,
  secoesCoach,
  segmentar,
} from "./visual";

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

describe("fechamento do coach", () => {
  it("separa as seções", () => {
    expect(secoesCoach("## Padrões\n\n- a\n\n## Ponto forte\n\nBom.")).toEqual([
      { titulo: "Padrões", texto: "- a" },
      { titulo: "Ponto forte", texto: "Bom." },
    ]);
  });

  it("lê 'caiu de X para Y', com tempo em m:ss", () => {
    expect(lerMudancaTexto("Mortes de 0 a 10 min caíram de 1,0 para **0,6**.")).toEqual({
      label: "Mortes de 0 a 10 min",
      before: 1,
      after: 0.6,
      format: "DECIMAL",
    });
    expect(lerMudancaTexto("O tempo morto por partida caiu de 5:59 para **5:10**.")).toMatchObject({
      label: "Tempo morto por partida",
      before: 359,
      after: 310,
      format: "SECONDS",
    });
    expect(lerMudancaTexto("Denies aos 10 min subiram de 8,6 para **11,8**.")?.after).toBe(11.8);
  });

  it("lê os padrões em anéis com o grupo, as partidas, as mortes e a dica", () => {
    const a = lerPadrao(
      "**Depois de uma vitória** você vence só 23,1% (13 partidas). Depois de uma derrota, 51,6% (31). Vale testar uma pausa de 15 min após vencer.",
    );
    expect(a?.titulo).toBe("Depois de uma vitória");
    expect(a?.aneis).toEqual([
      { valor: 0.231, rotulo: "Após vitória", jogos: 13 },
      { valor: 0.516, rotulo: "Após derrota", jogos: 31 },
    ]);
    expect(a?.dica).toBe("Vale testar uma pausa de 15 min após vencer.");
    const b = lerPadrao("**A 3ª partida da sessão** tem 30,0% de vitória e 8,6 mortes, mas são só 10 partidas.");
    expect(b?.aneis).toEqual([{ valor: 0.3, rotulo: "3ª partida", jogos: null }]);
    expect(b?.mortes).toBe(8.6);
    const c = lerPadrao("**À noite** são 36,4% de vitória (55 partidas), contra 45,9% à tarde (37 partidas).");
    expect(c?.aneis.map((x) => [x.rotulo, x.valor])).toEqual([
      ["Noite", 0.364],
      ["Tarde", 0.459],
    ]);
    expect(segmentar("- **À noite** são 36,4%.\n- **Tarde** 40%.").map((x) => x.tipo)).toEqual(["padroes"]);
  });

  it("acha nomes com percentual", () => {
    expect(nomesComPercentual("**Ogre Magi** (50,5%), **Pudge** (49,7%) e Sniper (50,8%)")).toEqual([
      { nome: "Ogre Magi", valor: 0.505 },
      { nome: "Pudge", valor: 0.497 },
      { nome: "Sniper", valor: 0.508 },
    ]);
  });
});
