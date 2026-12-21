import type { XRayDetail } from "@/lib/api/raio-x";

/** O relatório como o jogador lia antes (números + diagnóstico do coach), num único arquivo Markdown. */
export function markdownCompleto(detail: XRayDetail): string {
  const partes = [detail.markdown?.trim() ?? ""];
  const texto = detail.diagnosis?.text?.trim();
  if (texto) {
    partes.push(/^#\s/m.test(texto) ? texto : `# Diagnóstico do coach\n\n${texto}`);
  }
  return `${partes.filter(Boolean).join("\n\n---\n\n")}\n`;
}

/** Nome do arquivo pela data do Raio-X, ex.: raio-x-2026-12-12.md. */
export function nomeArquivo(collectedAt: string | undefined, extensao: string): string {
  const data = collectedAt ? collectedAt.slice(0, 10) : "sem-data";
  return `raio-x-${data}.${extensao}`;
}

/** Baixa um texto como arquivo, pelo navegador. */
export function baixarTexto(conteudo: string, nome: string, tipo = "text/markdown;charset=utf-8") {
  baixarArquivo(new Blob([conteudo], { type: tipo }), nome);
}

/** Baixa um arquivo gerado no navegador. */
export function baixarArquivo(blob: Blob, nome: string) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = nome;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}
