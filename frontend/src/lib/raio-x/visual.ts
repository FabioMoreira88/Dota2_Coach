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
  | "alvo"
  | "visao"
  | "vida"
  | "item"
  | "rota"
  | "raiox";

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
  | { tipo: "tabela"; texto: string; tabela: Tabela }
  | { tipo: "mudancas"; texto: string; itens: MudancaTexto[] }
  | { tipo: "padroes"; texto: string; itens: PadraoTexto[] };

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
      const conteudos = bloco.map((l) => ITEM.exec(l)?.[1] ?? "");
      const mudancas = conteudos.map(lerMudancaTexto);
      const padroes = conteudos.map(lerPadrao);
      if (itens.length >= 2 && itens.every((x): x is ItemLista => x != null)) {
        fecharTexto();
        out.push({ tipo: "lista", texto: bloco.join("\n"), itens });
      } else if (mudancas.every((x): x is MudancaTexto => x != null)) {
        fecharTexto();
        out.push({ tipo: "mudancas", texto: bloco.join("\n"), itens: mudancas });
      } else if (padroes.every((x): x is PadraoTexto => x != null)) {
        fecharTexto();
        out.push({ tipo: "padroes", texto: bloco.join("\n"), itens: padroes });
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

/** Seções "## Título" de um trecho do coach (o fechamento: padrões, pool, ponto forte...). */
export function secoesCoach(texto: string): { titulo: string | null; texto: string }[] {
  const secoes: { titulo: string | null; linhas: string[] }[] = [{ titulo: null, linhas: [] }];
  for (const linha of texto.split("\n")) {
    const h2 = /^##\s+(.*)$/.exec(linha);
    if (h2) secoes.push({ titulo: h2[1].trim(), linhas: [] });
    else secoes[secoes.length - 1].linhas.push(linha);
  }
  return secoes
    .map((x) => ({ titulo: x.titulo, texto: x.linhas.join("\n").trim() }))
    .filter((x) => x.titulo != null || x.texto !== "");
}

export type MudancaTexto = {
  label: string;
  before: number;
  after: number;
  format: "PERCENT" | "DECIMAL" | "SECONDS";
};

function lerValor(t: string): { valor: number; format: MudancaTexto["format"] } | null {
  const tempo = /^(\d+):(\d{2})$/.exec(t);
  if (tempo) return { valor: Number(tempo[1]) * 60 + Number(tempo[2]), format: "SECONDS" };
  const n = lerNumero(t);
  return n ? { valor: n.valor, format: n.percentual ? "PERCENT" : "DECIMAL" } : null;
}

const MUDOU =
  /^(.+?)\s+(?:ca[íi]ram|caiu|subiram|subiu|foram|foi|passou|passaram|melhorou|melhoraram|piorou|pioraram|cresceu|cresceram)\s+de\s+\**(\d[\d,:]*(?:\.\d+)?%?)\**\s+para\s+\**(\d[\d,:]*(?:\.\d+)?%?)\**/i;

/** "Mortes de 0 a 10 min caíram de 1,0 para **0,6**." vira métrica, antes e depois. */
export function lerMudancaTexto(item: string): MudancaTexto | null {
  const m = MUDOU.exec(item.replace(/\*\*/g, "").trim());
  if (!m) return null;
  const antes = lerValor(m[2]);
  const depois = lerValor(m[3]);
  if (!antes || !depois) return null;
  const label = m[1].replace(/^(o|a|os|as)\s+/i, "").trim();
  return {
    label: label.charAt(0).toUpperCase() + label.slice(1),
    before: antes.valor,
    after: depois.valor,
    format: depois.format,
  };
}

export type AnelPadrao = { valor: number; rotulo: string; jogos: number | null };
export type PadraoTexto = {
  titulo: string;
  texto: string;
  aneis: AnelPadrao[];
  mortes: number | null;
  dica: string | null;
};

/** "51,6" (de um "51,6%") de 0 a 1, sem sobra de ponto flutuante. */
function percentual(t: string): number {
  return Math.round(Number(t.replace(",", ".")) * 10) / 1000;
}

/** Nome curto do grupo de um trecho ("Após derrota", "3ª partida", "Noite"...), pelo que o coach escreveu. */
function rotuloDoTrecho(t: string): string {
  const ordem = /(\d)ª partida/i.exec(t);
  if (ordem) return `${ordem[1]}ª partida`;
  const periodo = /\b(madrugada|manhã|tarde|noite)\b/i.exec(t);
  if (periodo) return periodo[1].charAt(0).toUpperCase() + periodo[1].slice(1).toLowerCase();
  const duracao = /(menos de \d+|mais de \d+|\d+ a \d+)\s*min/i.exec(t);
  if (duracao) return `${duracao[1]} min`;
  if (/derrota|perder/i.test(t)) return "Após derrota";
  if (/vit[óo]ria|vencer/i.test(t)) return "Após vitória";
  return "";
}

/**
 * Item de "Padrões para observar": "**Depois de uma vitória** você vence só 23,1% (13 partidas). Depois de uma
 * derrota, 51,6% (31). Vale testar...". Cada percentual vira um anel com o grupo e o número de partidas; a frase com
 * a sugestão vira a dica.
 */
export function lerPadrao(item: string): PadraoTexto | null {
  const m = /^\*\*(.+?)\*\*\s*,?\s*([\s\S]*)$/.exec(item.trim());
  if (!m || !/%/.test(m[2])) return null;
  const titulo = m[1].replace(/:$/, "").trim();
  const completo = `${titulo} ${m[2]}`;
  const aneis: AnelPadrao[] = [];
  // Trechos separados por ponto, ponto e vírgula ou "contra": cada um fala de um grupo.
  for (const trecho of completo.split(/[.;](?!\d)|\bcontra\b/)) {
    for (const p of trecho.matchAll(/(\d+(?:,\d+)?)%(?:\s*\((\d+)(?:\s*partidas?)?\))?/g)) {
      aneis.push({
        valor: percentual(p[1]),
        rotulo: rotuloDoTrecho(trecho) || titulo,
        jogos: p[2] ? Number(p[2]) : null,
      });
    }
  }
  const mortes = /(\d+(?:,\d+)?)\s+mortes/i.exec(m[2]);
  const dica = m[2]
    .split(/(?<=\.)\s+/)
    .find((f) => /\b(vale|tente|teste|testar|experimente|evite|pausa|fa[çc]a)\b/i.test(f));
  return {
    titulo,
    texto: m[2].trim(),
    aneis,
    mortes: mortes ? Number(mortes[1].replace(",", ".")) : null,
    dica: dica?.trim() ?? null,
  };
}

/** "**Ogre Magi** (50,5%)" no texto: nome e percentual (quem desenha confere se é herói). */
export function nomesComPercentual(texto: string): { nome: string; valor: number }[] {
  const out: { nome: string; valor: number }[] = [];
  for (const m of texto.matchAll(/\*{0,2}([A-Z][A-Za-z'-]*(?: [A-Z][A-Za-z'-]*)*)\*{0,2}\s*\((\d+(?:,\d+)?)%\)/g)) {
    if (!out.some((x) => x.nome === m[1])) out.push({ nome: m[1], valor: percentual(m[2]) });
  }
  return out;
}
