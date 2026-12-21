/**
 * Divide o texto do coach (Markdown) em partes para as abas: o que vem antes dos focos (ex.: "Como foram seus
 * focos"), um trecho por foco numerado ("## 1. ...") e o que vem depois (ex.: o ponto forte). O título geral (#) sai,
 * porque o cabeçalho da página já mostra.
 */
export type DiagnosticoDividido = {
  abertura: string;
  focos: { ordinal: number; titulo: string; texto: string }[];
  fechamento: string;
};

type Secao = { titulo: string | null; linhas: string[] };

export function dividirDiagnostico(texto: string | null | undefined): DiagnosticoDividido {
  const secoes: Secao[] = [{ titulo: null, linhas: [] }];
  for (const linha of (texto ?? "").split(/\r?\n/)) {
    if (/^#\s/.test(linha)) {
      continue;
    }
    const h2 = /^##\s+(.*)$/.exec(linha);
    if (h2) {
      secoes.push({ titulo: h2[1].trim(), linhas: [] });
    } else {
      secoes[secoes.length - 1].linhas.push(linha);
    }
  }

  const resultado: DiagnosticoDividido = { abertura: "", focos: [], fechamento: "" };
  const abertura: string[] = [];
  const fechamento: string[] = [];
  for (const s of secoes) {
    const corpo = limpar(s.linhas);
    const foco = s.titulo ? /^(\d+)[.)]\s*(.+)$/.exec(s.titulo) : null;
    if (foco) {
      resultado.focos.push({ ordinal: Number(foco[1]), titulo: foco[2].trim(), texto: corpo });
      continue;
    }
    const bloco = s.titulo ? `## ${s.titulo}\n\n${corpo}`.trim() : corpo;
    if (!bloco) {
      continue;
    }
    (resultado.focos.length === 0 ? abertura : fechamento).push(bloco);
  }
  resultado.abertura = abertura.join("\n\n");
  resultado.fechamento = fechamento.join("\n\n");
  return resultado;
}

/** Tira linhas em branco e separadores (---) das pontas. */
function limpar(linhas: string[]): string {
  const l = [...linhas];
  const vazia = (s: string) => s.trim() === "" || /^\s*(-{3,}|\*{3,}|_{3,})\s*$/.test(s);
  while (l.length && vazia(l[0])) l.shift();
  while (l.length && vazia(l[l.length - 1])) l.pop();
  return l.join("\n");
}
