"use client";

import { HeroiIcone } from "@/components/jogo/Imagens";
import { Markdown } from "@/components/ui/Markdown";
import { useGameConstants } from "@/lib/api/constantes";
import {
  blocosDoFoco,
  iconeDaMetrica,
  type ItemLista,
  lerNumero,
  menorEMelhor,
  type NumeroLido,
  segmentar,
  type Tabela,
  type TipoBloco,
  type TipoIcone,
} from "@/lib/raio-x/visual";
import { Medalhao } from "./Icones";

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
            <Conteudo texto={b.texto.charAt(0).toUpperCase() + b.texto.slice(1)} />
          </section>
        );
      })}
    </div>
  );
}

function Conteudo({ texto }: { texto: string }) {
  const constants = useGameConstants();
  const ehHeroi = (nome: string) => constants.data?.hero(nome) != null;
  return (
    <div className="space-y-3">
      {segmentar(texto).map((s, i) => {
        if (s.tipo === "lista") {
          return <BarrasLista key={i} itens={s.itens} herois={s.itens.every((x) => ehHeroi(x.rotulo))} />;
        }
        if (s.tipo === "tabela") {
          return colunasNumericas(s.tabela).length > 0 ? (
            <TabelaVisual key={i} tabela={s.tabela} ehHeroi={ehHeroi} />
          ) : (
            <Markdown key={i}>{s.texto}</Markdown>
          );
        }
        return (
          <Markdown key={i} realcarNumeros>
            {s.texto}
          </Markdown>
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
