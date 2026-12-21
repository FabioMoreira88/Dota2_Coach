/**
 * Separa o exercício do texto de um foco: o parágrafo que começa com "**Exercício...**" (ou "**Treino...**") vira um
 * destaque na tela; o resto continua como Markdown.
 */
export function separarExercicio(texto: string): { texto: string; exercicio: string | null } {
  const paragrafos = texto.split(/\n\s*\n/);
  const i = paragrafos.findIndex((p) => /^\s*\*\*(exerc[íi]cio|treino)[^*]*\*\*/i.test(p));
  if (i < 0) {
    return { texto, exercicio: null };
  }
  const corpo = paragrafos[i].replace(/^\s*\*\*(exerc[íi]cio|treino)[^*]*\*\*\s*:?\s*/i, "").trim();
  const exercicio = corpo.charAt(0).toUpperCase() + corpo.slice(1);
  const resto = paragrafos.filter((_, j) => j !== i).join("\n\n");
  return { texto: resto, exercicio: exercicio || null };
}
