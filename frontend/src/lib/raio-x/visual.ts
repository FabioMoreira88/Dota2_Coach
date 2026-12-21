/**
 * Ajudantes para trocar texto e tabela por visual: o ícone de cada métrica, a leitura de números em português e a
 * separação do texto do coach em pedaços (listas de heróis e tabelas viram gráfico; o resto continua Markdown).
 */

export type TipoIcone =
  | "ouro"
  | "xp"
  | "lasthit"
  | "deny"
  | "morte"
  | "kda"
  | "dano"
  | "tempo"
  | "vitoria"
  | "partidas"
  | "grafico"
  | "alerta"
  | "alvo";

const REGRAS: [RegExp, TipoIcone][] = [
  [/tempo morto/i, "tempo"],
  [/morte|morre/i, "morte"],
  [/ouro|gpm|\bgold\b|farm/i, "ouro"],
  [/\bxp\b|experi[êe]ncia|xpm/i, "xp"],
  [/last ?hit|\blh\b|abate de creep/i, "lasthit"],
  [/\bden(y|ies)\b|negad/i, "deny"],
  [/\bkda\b/i, "kda"],
  [/dano/i, "dano"],
  [/vit[óo]ria|win/i, "vitoria"],
  [/partida/i, "partidas"],
  [/tempo|dura[çc][ãa]o|minuto/i, "tempo"],
];

/** Escolhe o ícone pelo nome da métrica (como o backend e o coach escrevem). */
export function iconeDaMetrica(label: string | null | undefined): TipoIcone {
  for (const [re, tipo] of REGRAS) if (re.test(label ?? "")) return tipo;
  return "grafico";
}

/** Métricas em que menos é melhor (mortes, tempo morto). */
export function menorEMelhor(label: string | null | undefined): boolean {
  return /morte|morre|tempo morto/i.test(label ?? "");
}

export type NumeroLido = { valor: number; texto: string; percentual: boolean };

const NUMERO = /-?\d{1,3}(?:\.\d{3})+(?:,\d+)?|-?\d+(?:[.,]\d+)?/;

/** Lê o primeiro número de um texto em português ("48,5", "1.234", "55,6%"). Percentuais voltam de 0 a 1. */
export function lerNumero(texto: string | null | undefined): NumeroLido | null {
  const m = NUMERO.exec(texto ?? "");
  if (!m) return null;
  const bruto = m[0];
  // "1.234,5" (milhar com ponto) ou "48,5" / "5.2" (decimal com vírgula ou ponto).
  const milhar = /^-?\d{1,3}(?:\.\d{3})+(?:,\d+)?$/.test(bruto);
  const normal = (milhar ? bruto.replace(/\./g, "") : bruto).replace(",", ".");
  const valor = Number(normal);
  if (!Number.isFinite(valor)) return null;
  const percentual = (texto ?? "").charAt((m.index ?? 0) + bruto.length) === "%";
  return { valor: percentual ? valor / 100 : valor, texto: percentual ? `${bruto}%` : bruto, percentual };
}

export type ItemLista = { rotulo: string; numero: NumeroLido; resto: string };
export type Tabela = { cabecalho: string[]; linhas: string[][] };
export type Segmento =
  | { tipo: "texto"; texto: string }
  | { tipo: "lista"; texto: string; itens: ItemLista[] }
  | { tipo: "tabela"; texto: string; tabela: Tabela };

const ITEM = /^\s*[-*+]\s+(.*)$/;
const SEPARADOR = /^\s*\|?\s*:?-{2,}:?\s*(\|\s*:?-{2,}:?\s*)*\|?\s*$/;

function celulas(linha: string): string[] {
  return linha
    .trim()
    .replace(/^\|/, "")
    .replace(/\|$/, "")
    .split("|")
    .map((c) => c.trim().replace(/^\*\*(.*)\*\*$/, "$1"));
}

/** "**Ogre Magi**: 48,5 (6 partidas)" vira rótulo, número e o resto; sem os dois pontos ou sem número, null. */
function lerItem(texto: string): ItemLista | null {
  const m = /^\**([^:*]+?)\**\s*:\s*\**\s*(.+)$/.exec(texto.trim());
  if (!m) return null;
  const numero = lerNumero(m[2]);
  if (!numero) return null;
  const resto = m[2].replace(/\*\*/g, "").replace(numero.texto.replace("%", ""), "").replace(/^%/, "").trim();
  return { rotulo: m[1].trim(), numero, resto };
}

/**
 * Separa o Markdown do coach em texto, listas "nome: número" e tabelas. Quem desenha decide se a lista ou a tabela
 * vira gráfico (por exemplo, só quando os rótulos são heróis); senão usa o texto original.
 */
export function segmentar(markdown: string): Segmento[] {
  const linhas = markdown.split("\n");
  const out: Segmento[] = [];
  let texto: string[] = [];
  const fecharTexto = () => {
    const t = texto.join("\n").trim();
    if (t) out.push({ tipo: "texto", texto: t });
    texto = [];
  };
  let i = 0;
  while (i < linhas.length) {
    const linha = linhas[i];
    if (linha.trim().startsWith("|") && i + 1 < linhas.length && SEPARADOR.test(linhas[i + 1])) {
      const bloco = [linha, linhas[i + 1]];
      let j = i + 2;
      while (j < linhas.length && linhas[j].trim().startsWith("|")) bloco.push(linhas[j++]);
      fecharTexto();
      out.push({
        tipo: "tabela",
        texto: bloco.join("\n"),
        tabela: { cabecalho: celulas(bloco[0]), linhas: bloco.slice(2).map(celulas) },
      });
      i = j;
      continue;
    }
    if (ITEM.test(linha)) {
      const bloco: string[] = [];
      let j = i;
      while (j < linhas.length && ITEM.test(linhas[j])) bloco.push(linhas[j++]);
      const itens = bloco.map((l) => lerItem(ITEM.exec(l)?.[1] ?? ""));
      if (itens.length >= 2 && itens.every((x): x is ItemLista => x != null)) {
        fecharTexto();
        out.push({ tipo: "lista", texto: bloco.join("\n"), itens });
      } else {
        texto.push(...bloco);
      }
      i = j;
      continue;
    }
    texto.push(linha);
    i++;
  }
  fecharTexto();
  return out;
}

export type TipoBloco = "numeros" | "custo" | "meta" | "info";
export type BlocoFoco = { tipo: TipoBloco; rotulo: string | null; texto: string };

function tipoDoRotulo(rotulo: string): TipoBloco {
  if (/n[úu]mero|mostra|dado/i.test(rotulo)) return "numeros";
  if (/custa|por que|porque|impacto/i.test(rotulo)) return "custo";
  if (/meta|objetivo|alvo/i.test(rotulo)) return "meta";
  return "info";
}

/**
 * Corta o texto de um foco nos parágrafos que começam com "**Rótulo:**" ("O que os números mostram", "Por que custa
 * partidas", "Meta"). Parágrafos sem rótulo (uma lista, uma tabela) ficam no bloco de cima.
 */
export function blocosDoFoco(texto: string): BlocoFoco[] {
  const blocos: BlocoFoco[] = [];
  for (const p of texto.split(/\n\s*\n/)) {
    const par = p.trim();
    if (!par || /^-{3,}$/.test(par)) continue;
    const m = /^\*\*([^*]+?):?\*\*\s*:?\s*([\s\S]*)$/.exec(par);
    if (m && m[1].length <= 60) {
      const rotulo = m[1].replace(/:$/, "").trim();
      blocos.push({ tipo: tipoDoRotulo(rotulo), rotulo, texto: m[2].trim() });
    } else if (blocos.length > 0) {
      const ultimo = blocos[blocos.length - 1];
      ultimo.texto = ultimo.texto ? `${ultimo.texto}\n\n${par}` : par;
    } else {
      blocos.push({ tipo: "info", rotulo: null, texto: par });
    }
  }
  return blocos;
}
