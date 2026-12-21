"use client";

import Link from "next/link";
import { useMemo, useState } from "react";
import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { Imagem } from "@/components/ui/Imagem";
import { type ItemCard, useGameItems } from "@/lib/api/jogo";
import { itemImage } from "@/lib/assets";
import { CATEGORIAS, FAIXAS, type FaixaPreco, categoria, ouro } from "@/lib/guia/itens";
import { normalizar } from "@/lib/guia/rotulos";
import { BannerJogo } from "./BannerJogo";
import { Moeda } from "./Moeda";
import { NavJogo } from "./NavJogo";

export type FiltrosItens = { busca: string; categorias: string[]; preco: FaixaPreco };

export const ITENS_SEM_FILTRO: FiltrosItens = { busca: "", categorias: [], preco: "todos" };

/** Itens que passam nos filtros; a busca vale para o nome em português e em inglês. */
export function filtrarItens(itens: ItemCard[], f: FiltrosItens) {
  const busca = normalizar(f.busca);
  const faixa = FAIXAS.find((x) => x.key === f.preco) ?? FAIXAS[0];
  return itens.filter(
    (i) =>
      (!busca ||
        normalizar(i.name ?? "").includes(busca) ||
        normalizar(i.englishName ?? "").includes(busca) ||
        normalizar(i.key ?? "").includes(busca)) &&
      (f.categorias.length === 0 || f.categorias.includes(categoria(i))) &&
      faixa.cabe(i.cost ?? 0),
  );
}

/** Grade de todos os itens do jogo, por categoria da loja. */
export function ItensGrade() {
  return <RequireMe>{() => <Grade />}</RequireMe>;
}

function Grade() {
  const itens = useGameItems();
  const [f, setF] = useState<FiltrosItens>(ITENS_SEM_FILTRO);
  const lista = useMemo(() => filtrarItens(itens.data ?? [], f), [itens.data, f]);
  const total = itens.data?.length ?? 0;
  const algumFiltro = JSON.stringify(f) !== JSON.stringify(ITENS_SEM_FILTRO);
  const presentes = new Set((itens.data ?? []).map(categoria));

  return (
    <section className="space-y-4">
      <BannerJogo
        titulo="Jogo"
        texto="Todos os itens do Dota 2: o que cada um dá, a receita, quando comprar e contra quem ele faz diferença."
        total={total}
        rotulo="itens"
      />

      <NavJogo />

      <div className="card-edge space-y-3 rounded-lg border border-border bg-card p-3 sm:p-4">
        <div className="flex flex-wrap items-center gap-2">
          <label htmlFor="busca-item" className="sr-only">
            Buscar item
          </label>
          <input
            id="busca-item"
            type="search"
            value={f.busca}
            onChange={(e) => setF({ ...f, busca: e.target.value })}
            placeholder="Buscar item (português ou inglês)…"
            className="w-full rounded border border-border bg-background px-3 py-1.5 text-sm sm:w-72"
          />
          <div
            role="group"
            aria-label="Preço"
            className="flex overflow-hidden rounded-full border border-border text-xs"
          >
            {FAIXAS.map((p) => (
              <button
                key={p.key}
                type="button"
                aria-pressed={f.preco === p.key}
                onClick={() => setF({ ...f, preco: p.key })}
                className="flex items-center gap-1 px-2.5 py-1 aria-pressed:bg-accent aria-pressed:text-white"
              >
                {p.key !== "todos" && <Moeda size={11} />}
                {p.nome}
              </button>
            ))}
          </div>
        </div>
        <div role="group" aria-label="Categoria" className="flex flex-wrap gap-1.5">
          {CATEGORIAS.filter((c) => presentes.has(c.key)).map((c) => {
            const on = f.categorias.includes(c.key);
            return (
              <button
                key={c.key}
                type="button"
                aria-pressed={on}
                onClick={() =>
                  setF({ ...f, categorias: on ? f.categorias.filter((x) => x !== c.key) : [...f.categorias, c.key] })
                }
                className="flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-xs"
                style={{
                  borderColor: on ? c.cor : "var(--border)",
                  background: on ? `color-mix(in srgb, ${c.cor} 18%, transparent)` : undefined,
                }}
              >
                <span aria-hidden className="h-2 w-2 rounded-full" style={{ background: c.cor }} />
                {c.nome}
              </button>
            );
          })}
          {algumFiltro && (
            <button
              type="button"
              onClick={() => setF(ITENS_SEM_FILTRO)}
              className="ml-auto text-xs text-muted underline"
            >
              Limpar filtros ({lista.length} de {total})
            </button>
          )}
        </div>
      </div>

      {itens.isPending ? (
        <div className="grid grid-cols-4 gap-2 sm:grid-cols-6 lg:grid-cols-10">
          {Array.from({ length: 20 }, (_, i) => (
            <div key={i} className="aspect-[88/64] animate-pulse rounded bg-border" />
          ))}
        </div>
      ) : itens.isError ? (
        <p role="alert">{SERVER_ERROR}</p>
      ) : lista.length === 0 ? (
        <p className="text-muted">Nenhum item com esses filtros.</p>
      ) : (
        CATEGORIAS.map((c) => {
          const daCategoria = lista.filter((i) => categoria(i) === c.key);
          if (daCategoria.length === 0) {
            return null;
          }
          return (
            <section key={c.key} aria-labelledby={`cat-${c.key}`} className="space-y-2">
              <h2
                id={`cat-${c.key}`}
                className="flex items-center gap-2 text-sm font-semibold uppercase tracking-wider"
              >
                <span aria-hidden className="h-3 w-3 rounded-sm" style={{ background: c.cor }} />
                <span style={{ color: c.cor }}>{c.nome}</span>
                <span className="font-normal normal-case tracking-normal text-muted">{daCategoria.length}</span>
                <span
                  aria-hidden
                  className="h-px flex-1"
                  style={{ background: `linear-gradient(90deg, ${c.cor}, transparent)` }}
                />
              </h2>
              <ul className="grid grid-cols-4 gap-2 sm:grid-cols-6 lg:grid-cols-10">
                {daCategoria.map((i, n) => (
                  <CartaoItem key={i.id} item={i} cor={c.cor} atraso={Math.min(n * 15, 450)} />
                ))}
              </ul>
            </section>
          );
        })
      )}
    </section>
  );
}

function CartaoItem({ item, cor, atraso }: { item: ItemCard; cor: string; atraso: number }) {
  const sigla = (item.name ?? "?")
    .split(" ")
    .map((w) => w[0])
    .join("")
    .slice(0, 3);
  return (
    <li className="surge" style={{ animationDelay: `${atraso}ms` }}>
      <Link
        href={`/jogo/itens/${item.id}`}
        title={item.name}
        className="group block rounded-md border border-border bg-background/40 p-1 transition hover:-translate-y-0.5 hover:shadow-lg focus-visible:outline-2 focus-visible:outline-gold"
        style={{ ["--cor" as string]: cor }}
      >
        <span className="relative block aspect-[88/64] overflow-hidden rounded">
          <Imagem
            sources={itemImage(item.key ?? "")}
            alt=""
            width={88}
            height={64}
            className="h-full w-full object-cover transition duration-300 group-hover:scale-110"
            fallback={
              <span className="flex h-full w-full items-center justify-center bg-card text-xs text-muted">{sigla}</span>
            }
          />
          <span
            aria-hidden
            className="absolute inset-0 rounded opacity-0 transition group-hover:opacity-100"
            style={{ boxShadow: `inset 0 0 0 2px ${cor}, inset 0 0 14px color-mix(in srgb, ${cor} 45%, transparent)` }}
          />
          {item.neutralTier != null && (
            <span className="absolute left-0.5 top-0.5 rounded bg-black/70 px-1 text-[9px] font-semibold text-white">
              N{item.neutralTier}
            </span>
          )}
        </span>
        <span className="mt-1 block truncate text-[11px] leading-tight">{item.name}</span>
        {(item.cost ?? 0) > 0 && (
          <span className="flex items-center gap-1 text-[11px] tabular-nums text-gold">
            <Moeda size={10} />
            {ouro(item.cost)}
          </span>
        )}
      </Link>
    </li>
  );
}
