import { describe, expect, it } from "vitest";
import { markdownCompleto, nomeArquivo } from "./exportar";

describe("exportar o Raio-X", () => {
  it("junta o relatório e o diagnóstico, com título quando o coach não pôs", () => {
    expect(markdownCompleto({ markdown: "# Raio-X\n\nNúmeros.", diagnosis: { text: "## Focos\n\nTexto." } })).toBe(
      "# Raio-X\n\nNúmeros.\n\n---\n\n# Diagnóstico do coach\n\n## Focos\n\nTexto.\n",
    );
    expect(markdownCompleto({ markdown: "# Raio-X", diagnosis: { text: "# Diagnóstico de X\n\nTexto." } })).toBe(
      "# Raio-X\n\n---\n\n# Diagnóstico de X\n\nTexto.\n",
    );
    expect(markdownCompleto({ markdown: "# Raio-X" })).toBe("# Raio-X\n");
  });

  it("nome do arquivo pela data", () => {
    expect(nomeArquivo("2026-12-12T20:28:00Z", "md")).toBe("raio-x-2026-12-12.md");
    expect(nomeArquivo(undefined, "md")).toBe("raio-x-sem-data.md");
  });
});
