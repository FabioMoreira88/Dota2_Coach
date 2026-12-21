import { describe, expect, it } from "vitest";
import { dividirDiagnostico } from "./diagnostico";

const TEXTO = `# Diagnóstico de Heisenberg (Arconte 5, Meio)

## Como foram seus focos

**Ainda é cedo para concluir.** Foram só 5 partidas novas.

---

## 1. Mortes entre 10 e 20 minutos

**O que os números mostram:** 2,1 mortes.

## 2) Last hits aos 10 minutos

Treine 10 minutos.

---

## Ponto forte

Seu KDA subiu.
`;

describe("dividirDiagnostico", () => {
  it("separa a abertura, um trecho por foco e o fechamento, sem o título geral", () => {
    const d = dividirDiagnostico(TEXTO);
    expect(d.abertura).toBe("## Como foram seus focos\n\n**Ainda é cedo para concluir.** Foram só 5 partidas novas.");
    expect(d.focos).toEqual([
      { ordinal: 1, titulo: "Mortes entre 10 e 20 minutos", texto: "**O que os números mostram:** 2,1 mortes." },
      { ordinal: 2, titulo: "Last hits aos 10 minutos", texto: "Treine 10 minutos." },
    ]);
    expect(d.fechamento).toBe("## Ponto forte\n\nSeu KDA subiu.");
  });

  it("texto sem focos numerados fica todo na abertura", () => {
    const d = dividirDiagnostico("Texto livre.\n\n## Observação\n\nMais.");
    expect(d.focos).toEqual([]);
    expect(d.abertura).toBe("Texto livre.\n\n## Observação\n\nMais.");
    expect(d.fechamento).toBe("");
  });

  it("vazio não quebra", () => {
    expect(dividirDiagnostico(null)).toEqual({ abertura: "", focos: [], fechamento: "" });
  });
});
