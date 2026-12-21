"use client";

import { HeroiIcone } from "@/components/jogo/Imagens";
import { Markdown } from "@/components/ui/Markdown";
import { useGameConstants } from "@/lib/api/constantes";
import { formatar } from "@/lib/raio-x/formato";
import { type Change, faixaPercentil } from "@/lib/raio-x/metricas";
import {
  blocosDoFoco,
  iconeDaMetrica,
  type ItemLista,
  lerNumero,
  menorEMelhor,
  type MudancaTexto,
  nomesComPercentual,
  type NumeroLido,
  type PadraoTexto,
  segmentar,
  type Tabela,
  type TipoBloco,
  type TipoIcone,
} from "@/lib/raio-x/visual";
import { Anel } from "./Anel";
import { CartaoMudanca } from "./CartaoMudanca";
import { IconeMetrica, Medalhao } from "./Icones";
import { Desenho, type Simbolo } from "./Padroes";

const BLOCO: Record<TipoBloco, { icone: TipoIcone; cor: string }> = {
  numeros: { icone: "grafico", cor: "var(--gold)" },
  custo: { icone: "alerta", cor: "var(--bad)" },
  meta: { icone: "alvo", cor: "var(--good)" },
  info: { icone: "grafico", cor: "var(--border)" },
};

/**
 * Texto de um foco do coach em blocos com ícone (o que os números mostram, por que custa partidas, meta). Dentro dos
 * blocos, listas "herói: número" viram barras com o rosto do herói, tabelas de métricas viram comparativos com
 * barras, e o resto continua texto com o ícone de cada herói e os percentuais em destaque.
 */
export function TextoCoach({ texto }: { texto: string }) {
  const blocos = blocosDoFoco(texto);
  if (blocos.length === 0) return null;
  return (
    <div className="grid gap-3 md:grid-cols-2">
      {blocos.map((b, i) => {
        const estilo = BLOCO[b.tipo];
        const largo = blocos.length === 1 || segmentar(b.texto).some((s) => s.tipo !== "texto");
        return (
          <section
            key={i}
            className={`surge rounded-md border border-border p-3 ${largo ? "md:col-span-2" : ""}`}
            style={{ borderLeft: `3px solid ${estilo.cor}`, animationDelay: `${i * 90}ms` }}
            aria-label={b.rotulo ?? undefined}
          >
            {b.rotulo && (
              <h4 className="mb-2 flex items-center gap-2 text-xs font-semibold tracking-wider uppercase">
                <Medalhao tipo={estilo.icone} size={28} cor={estilo.cor} />
                {b.rotulo}
              </h4>
            )}
            <ConteudoCoach texto={b.texto.charAt(0).toUpperCase() + b.texto.slice(1)} />
          </section>
        );
      })}
    </div>
  );
}

/** Um trecho do coach: listas, tabelas, "caiu de X para Y" e padrões viram visual; o resto fica texto com ícones. */
export function ConteudoCoach({ texto }: { texto: string }) {
  const constants = useGameConstants();
  const ehHeroi = (nome: string) => constants.data?.hero(nome) != null;
  return (
    <div className="space-y-3">
      {segmentar(texto).map((s, i) => {
        if (s.tipo === "lista") {
          return <BarrasLista key={i} itens={s.itens} herois={s.itens.every((x) => ehHeroi(x.rotulo))} />;
        }
        if (s.tipo === "mudancas") {
          return (
            <ul key={i} className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
              {s.itens.map((m, j) => (
                <CartaoMudanca key={m.label} change={comoChange(m)} atraso={j * 80} />
              ))}
            </ul>
          );
        }
        if (s.tipo === "padroes") {
          return <PadroesCoach key={i} itens={s.itens} />;
        }
        if (s.tipo === "tabela") {
          if (s.tabela.cabecalho.some((c) => /percentil/i.test(c))) {
            return <TabelaPercentil key={i} tabela={s.tabela} ehHeroi={ehHeroi} />;
          }
          return colunasNumericas(s.tabela).length > 0 ? (
            <TabelaVisual key={i} tabela={s.tabela} ehHeroi={ehHeroi} />
          ) : (
            <Markdown key={i}>{s.texto}</Markdown>
          );
        }
        const herois = nomesComPercentual(s.texto).filter((h) => ehHeroi(h.nome));
        return (
          <div key={i} className="space-y-3">
            {herois.length > 0 && <HeroisPercentual herois={herois} />}
            <Markdown realcarNumeros>{herois.length > 0 ? semPercentuais(s.texto, herois) : s.texto}</Markdown>
          </div>
        );
      })}
    </div>
  );
}

/** Lista "nome: número (detalhe)" em barras: o rosto do herói (ou o ícone da métrica) e o número em destaque. */
function BarrasLista({ itens, herois }: { itens: ItemLista[]; herois: boolean }) {
  const max = Math.max(...itens.map((x) => Math.abs(x.numero.valor)), 0.0001);
  return (
    <ul className="space-y-2">
      {itens.map((x, i) => (
        <li key={x.rotulo} className="flex items-center gap-3">
          {herois ? <HeroiIcone hero={x.rotulo} size={36} /> : <Medalhao tipo={iconeDaMetrica(x.rotulo)} size={36} />}
          <div className="min-w-0 flex-1">
            <div className="flex items-baseline justify-between gap-2 text-sm">
              <span className="truncate font-medium">{x.rotulo}</span>
              <span className="shrink-0 tabular-nums">
                <strong className="text-base">{x.numero.texto}</strong>{" "}
                {x.resto && <span className="text-xs text-muted">{x.resto.replace(/^\((.*)\)$/, "$1")}</span>}
              </span>
            </div>
            <div className="mt-1 h-2 overflow-hidden rounded-full bg-border/50">
              <div
                className="barra-cresce h-full rounded-full bg-gold"
                style={{ width: `${(Math.abs(x.numero.valor) / max) * 100}%`, animationDelay: `${i * 70}ms` }}
              />
            </div>
          </div>
        </li>
      ))}
    </ul>
  );
}

/** Colunas (depois da primeira) em que quase todas as células são números. */
function colunasNumericas(t: Tabela): number[] {
  const out: number[] = [];
  for (let c = 1; c < t.cabecalho.length; c++) {
    const lidos = t.linhas.filter((l) => lerNumero(l[c]) != null).length;
    if (t.linhas.length > 0 && lidos >= Math.ceil(t.linhas.length * 0.75)) out.push(c);
  }
  return out;
}

/**
 * Tabela do coach como comparativo. Linhas de métrica: uma barra por coluna (a primeira em destaque), na mesma
 * escala da linha, e a diferença entre as duas primeiras colunas numa pílula verde ou vermelha. Linhas de herói: o
 * rosto do herói e a escala de cada coluna entre os heróis.
 */
function TabelaVisual({ tabela, ehHeroi }: { tabela: Tabela; ehHeroi: (nome: string) => boolean }) {
  const colunas = colunasNumericas(tabela);
  const herois = tabela.linhas.every((l) => ehHeroi(l[0] ?? ""));
  const numeros = tabela.linhas.map((l) => colunas.map((c) => lerNumero(l[c])));
  const maxColuna = colunas.map((_, j) => Math.max(...numeros.map((n) => Math.abs(n[j]?.valor ?? 0)), 0.0001));
  return (
    <div className="space-y-2" role="table" aria-label={tabela.cabecalho.join(", ")}>
      <div className="flex flex-wrap gap-x-4 gap-y-1 text-xs text-muted" role="row">
        {colunas.map((c, j) => (
          <span key={c} className="flex items-center gap-1.5" role="columnheader">
            <span
              className="inline-block h-2.5 w-2.5 rounded-full"
              style={{ background: j === 0 ? "var(--gold)" : "var(--muted)" }}
            />
            {tabela.cabecalho[c]}
          </span>
        ))}
      </div>
      <ul className="grid gap-2 sm:grid-cols-2">
        {tabela.linhas.map((l, i) => {
          const rotulo = l[0] ?? "";
          const ns = numeros[i];
          const maxLinha = Math.max(...ns.map((n) => Math.abs(n?.valor ?? 0)), 0.0001);
          return (
            <li key={`${rotulo}-${i}`} className="surge rounded-md border border-border bg-card/60 p-2.5" role="row">
              <div className="mb-1.5 flex items-center gap-2">
                {herois ? <HeroiIcone hero={rotulo} size={30} /> : <Medalhao tipo={iconeDaMetrica(rotulo)} size={30} />}
                <span className="flex-1 text-sm font-medium" role="rowheader">
                  {rotulo}
                </span>
                {!herois && ns.length >= 2 && <Pilula rotulo={rotulo} agora={ns[0]} antes={ns[1]} />}
              </div>
              <div className="space-y-1">
                {colunas.map((c, j) => {
                  const n = ns[j];
                  const max = herois ? maxColuna[j] : maxLinha * 1.05;
                  return (
                    <div key={c} className="flex items-center gap-2 text-[11px]" role="cell">
                      <div className="h-2 flex-1 overflow-hidden rounded-full bg-border/50">
                        <div
                          className="barra-cresce h-full rounded-full"
                          style={{
                            width: `${n ? Math.max(3, (Math.abs(n.valor) / max) * 100) : 0}%`,
                            background: j === 0 ? "var(--gold)" : "var(--muted)",
                            opacity: j === 0 ? 1 : 0.6,
                          }}
                        />
                      </div>
                      <span className={`w-14 text-right tabular-nums ${j === 0 ? "font-semibold" : "text-muted"}`}>
                        {n?.texto ?? l[c]}
                      </span>
                    </div>
                  );
                })}
              </div>
            </li>
          );
        })}
      </ul>
    </div>
  );
}

function Pilula({ rotulo, agora, antes }: { rotulo: string; agora: NumeroLido | null; antes: NumeroLido | null }) {
  if (!agora || !antes || antes.valor === 0) return null;
  const variacao = (agora.valor - antes.valor) / Math.abs(antes.valor);
  if (Math.abs(variacao) < 0.02) {
    return <span className="rounded-full bg-border/60 px-2 py-0.5 text-xs font-bold text-muted">● igual</span>;
  }
  const subiu = variacao > 0;
  const bom = menorEMelhor(rotulo) ? !subiu : subiu;
  const cor = bom ? "var(--good)" : "var(--bad)";
  return (
    <span
      className="rounded-full px-2 py-0.5 text-xs font-bold tabular-nums"
      style={{ color: cor, background: `color-mix(in srgb, ${cor} 14%, transparent)` }}
    >
      {subiu ? "▲" : "▼"} {Math.round(Math.abs(variacao) * 100)}%
    </span>
  );
}

/** "caiu de X para Y" do coach no formato dos cartões de mudança, com a cor pela direção boa da métrica. */
function comoChange(m: MudancaTexto): Change {
  const d = m.after - m.before;
  const relevante = Math.abs(d) > Math.abs(m.before) * 0.02;
  const bom = menorEMelhor(m.label) ? d < 0 : d > 0;
  return { ...m, trend: !relevante ? "SAME" : bom ? "IMPROVED" : "WORSE" };
}

/** Heróis citados com o percentual (vitória na faixa), cada um com o rosto e um anel. */
function HeroisPercentual({ herois }: { herois: { nome: string; valor: number }[] }) {
  return (
    <ul className="flex flex-wrap gap-3">
      {herois.map((h, i) => (
        <li
          key={h.nome}
          className="surge flex items-center gap-2 rounded-lg border border-border bg-card/60 py-1.5 pr-3 pl-1.5"
          style={{ animationDelay: `${i * 80}ms` }}
        >
          <HeroiIcone hero={h.nome} size={40} />
          <span className="text-sm font-medium">{h.nome}</span>
          <Anel
            valor={h.valor}
            size={60}
            rotulo={`${h.nome}, vitórias`}
            texto={`${String(Math.round(h.valor * 1000) / 10).replace(".", ",")}%`}
            cor={Math.abs(h.valor - 0.5) < 0.02 ? "var(--gold)" : undefined}
          />
        </li>
      ))}
    </ul>
  );
}

/** Desenho do padrão pelo grupo de que fala (horário, ordem na sessão, duração, vitória ou derrota). */
function simboloDoPadrao(p: PadraoTexto): { desenho?: Simbolo; icone?: TipoIcone } {
  const t = `${p.titulo} ${p.texto}`;
  if (/madrugada|noite/i.test(p.titulo)) return { desenho: "lua" };
  if (/tarde/i.test(p.titulo)) return { desenho: "sol" };
  if (/manhã/i.test(p.titulo)) return { desenho: "nascer" };
  if (/ª partida|sess[ãa]o/i.test(t)) return { desenho: "jogo" };
  if (/dura|\d+ min/i.test(p.titulo)) return { desenho: "ampulheta" };
  if (/derrota|perder/i.test(p.titulo)) return { icone: "alerta" };
  if (/vit[óo]ria|vencer/i.test(p.titulo)) return { icone: "vitoria" };
  return { icone: "grafico" };
}

/**
 * "Padrões para observar" como cartões: o desenho do grupo, um anel por percentual (com o grupo e as partidas),
 * as mortes com caveira e a dica do coach em destaque. O texto inteiro fica guardado em "ver o texto do coach".
 */
function PadroesCoach({ itens }: { itens: PadraoTexto[] }) {
  return (
    <ul className="grid gap-3 md:grid-cols-2 xl:grid-cols-3">
      {itens.map((p, i) => {
        const s = simboloDoPadrao(p);
        return (
          <li
            key={p.titulo}
            className="surge card-edge flex flex-col gap-3 rounded-lg border border-border bg-card p-3"
            style={{ animationDelay: `${i * 100}ms` }}
            aria-label={p.titulo}
          >
            <div className="flex items-center gap-2.5">
              <span
                className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-border/40"
                aria-hidden
              >
                {s.desenho ? <Desenho simbolo={s.desenho} size={28} /> : <Medalhao tipo={s.icone ?? "grafico"} />}
              </span>
              <h5 className="font-semibold">{p.titulo}</h5>
            </div>
            <div className="flex flex-wrap items-start justify-around gap-3">
              {p.aneis.map((a, j) => (
                <div key={j} className="flex flex-col items-center gap-0.5 text-center">
                  <Anel valor={a.valor} size={72} rotulo={a.rotulo} />
                  <span className="text-xs font-semibold">{a.rotulo}</span>
                  {a.jogos != null && <span className="text-[11px] text-muted">{a.jogos} partidas</span>}
                </div>
              ))}
              {p.mortes != null && (
                <div className="flex flex-col items-center gap-0.5 text-center">
                  <span className="flex h-[72px] items-center gap-1 font-display text-2xl font-bold text-bad">
                    <IconeMetrica tipo="morte" size={30} />
                    {formatar(p.mortes, "DECIMAL")}
                  </span>
                  <span className="text-xs font-semibold">mortes</span>
                  <span className="text-[11px] text-muted">por partida</span>
                </div>
              )}
            </div>
            {p.dica && (
              <p className="flex items-center gap-2 rounded-md border border-gold/50 bg-[color-mix(in_srgb,var(--gold)_10%,transparent)] p-2 text-sm">
                <Medalhao tipo="alvo" size={28} />
                {p.dica}
              </p>
            )}
            <details className="nao-imprimir mt-auto text-xs text-muted">
              <summary className="cursor-pointer select-none">Ver o texto do coach</summary>
              <div className="mt-1 text-sm text-foreground">
                <Markdown>{`**${p.titulo}** ${p.texto}`}</Markdown>
              </div>
            </details>
          </li>
        );
      })}
    </ul>
  );
}

/**
 * Tabela com coluna de percentil (ex.: Métrica | Valor | Percentil): cada linha vira o ícone, o valor em destaque e
 * a régua de faixa (abaixo, bronze, prata, ouro), já invertida nas métricas em que menos é melhor.
 */
function TabelaPercentil({ tabela, ehHeroi }: { tabela: Tabela; ehHeroi: (nome: string) => boolean }) {
  const colP = tabela.cabecalho.findIndex((c) => /percentil/i.test(c));
  const colV = tabela.cabecalho.findIndex((c, i) => i > 0 && i !== colP);
  return (
    <ul className="grid gap-2 sm:grid-cols-2 xl:grid-cols-3">
      {tabela.linhas.map((l, i) => {
        const rotulo = l[0] ?? "";
        const p = lerNumero(l[colP]?.replace(/^p/i, ""));
        const f = p ? faixaPercentil(p.valor / 100, !menorEMelhor(rotulo)) : null;
        return (
          <li
            key={`${rotulo}-${i}`}
            className="surge rounded-md border border-border bg-card/60 p-2.5"
            style={{ animationDelay: `${i * 80}ms` }}
          >
            <div className="flex items-center gap-2">
              {ehHeroi(rotulo) ? (
                <HeroiIcone hero={rotulo} size={30} />
              ) : (
                <Medalhao tipo={iconeDaMetrica(rotulo)} size={30} />
              )}
              <span className="flex-1 text-sm">{rotulo}</span>
              {colV > 0 && <strong className="font-display text-lg tabular-nums">{l[colV]}</strong>}
            </div>
            {f && (
              <>
                <div className="relative mt-2 h-2.5 overflow-hidden rounded-full">
                  <div className="absolute inset-0 flex opacity-30">
                    <span className="flex-1 bg-bad" />
                    <span className="flex-1 bg-[#b0703a]" />
                    <span className="flex-1 bg-[#9aa3ad]" />
                    <span className="flex-1 bg-gold" />
                  </div>
                  <div
                    className="barra-cresce absolute inset-y-0 left-0 rounded-full"
                    style={{ width: `${f.p * 100}%`, background: f.cor }}
                  />
                </div>
                <p className="mt-1 text-right text-xs font-semibold" style={{ color: f.cor }}>
                  {f.nome} · {l[colP]}
                </p>
              </>
            )}
          </li>
        );
      })}
    </ul>
  );
}

/** Tira o "(50,5%)" depois dos heróis que já aparecem nos cartões, para o texto não repetir o número. */
function semPercentuais(texto: string, herois: { nome: string }[]): string {
  return herois.reduce(
    (t, h) =>
      t.replace(
        new RegExp(`(\\*{0,2}${h.nome.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")}\\*{0,2})\\s*\\(\\d+(?:,\\d+)?%\\)`),
        "$1",
      ),
    texto,
  );
}
