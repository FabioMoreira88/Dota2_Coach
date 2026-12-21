"use client";

import Link from "next/link";
import { useMemo, useState } from "react";
import { Contagem } from "@/components/raio-x/Animados";
import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { Imagem } from "@/components/ui/Imagem";
import { type HeroCard, useGameHeroes } from "@/lib/api/jogo";
import { heroIcon, heroImage } from "@/lib/assets";
import { ATRIBUTOS, type Atributo, PAPEIS, normalizar, papel } from "@/lib/guia/rotulos";
import { Complexidade, IconeAtributo } from "./Marcas";
import { NavJogo } from "./NavJogo";

type Ataque = "todos" | "Melee" | "Ranged";

export type Filtros = {
  busca: string;
  atributos: Atributo[];
  papel: string | null;
  ataque: Ataque;
  complexidade: number | null;
};

export const SEM_FILTRO: Filtros = { busca: "", atributos: [], papel: null, ataque: "todos", complexidade: null };

/** Heróis que passam nos filtros, na ordem em que vieram (alfabética). */
export function filtrarHerois(herois: HeroCard[], f: Filtros) {
  const busca = normalizar(f.busca);
  return herois.filter(
    (h) =>
      (!busca || normalizar(h.name ?? "").includes(busca) || normalizar(h.key ?? "").includes(busca)) &&
      (f.atributos.length === 0 || f.atributos.includes(h.primaryAttr as Atributo)) &&
      (!f.papel || (h.roles ?? []).includes(f.papel)) &&
      (f.ataque === "todos" || h.attackType === f.ataque) &&
      (!f.complexidade || h.complexity === f.complexidade),
  );
}

/** Grade de todos os heróis do jogo, separados pelo atributo principal. */
export function HeroisGrade() {
  return <RequireMe>{() => <Grade />}</RequireMe>;
}

function Grade() {
  const herois = useGameHeroes();
  const [f, setF] = useState<Filtros>(SEM_FILTRO);
  const lista = useMemo(() => filtrarHerois(herois.data ?? [], f), [herois.data, f]);
  const total = herois.data?.length ?? 0;
  const algumFiltro = JSON.stringify(f) !== JSON.stringify(SEM_FILTRO);

  return (
    <section className="space-y-4">
      <header className="banner-raiox card-edge relative overflow-hidden rounded-lg border border-border bg-card">
        <FaixaDeRostos herois={herois.data ?? []} />
        <div className="relative flex flex-wrap items-center gap-4 p-4 sm:p-5">
          <div className="min-w-0 flex-1 basis-72">
            <h1 className="text-2xl font-semibold">Jogo</h1>
            <p className="max-w-2xl text-sm text-muted">
              Todos os heróis e itens do Dota 2: skills com vídeo, atributos, talentos, aliados, inimigos e os itens que
              mais funcionam.
            </p>
          </div>
          <div className="surge flex items-center gap-3 rounded-lg border border-border bg-background/60 px-4 py-3">
            <p className="text-3xl font-semibold leading-none tabular-nums">
              <Contagem valor={total} formatar={(v) => String(Math.round(v ?? 0))} />
            </p>
            <p className="text-xs text-muted">heróis</p>
          </div>
        </div>
      </header>

      <NavJogo />

      <div className="card-edge space-y-3 rounded-lg border border-border bg-card p-3 sm:p-4">
        <div className="flex flex-wrap items-center gap-2">
          <label htmlFor="busca-heroi" className="sr-only">
            Buscar herói
          </label>
          <input
            id="busca-heroi"
            type="search"
            value={f.busca}
            onChange={(e) => setF({ ...f, busca: e.target.value })}
            placeholder="Buscar herói…"
            className="w-full rounded border border-border bg-background px-3 py-1.5 text-sm sm:w-56"
          />
          <div role="group" aria-label="Atributo principal" className="flex gap-1">
            {ATRIBUTOS.map((a) => {
              const on = f.atributos.includes(a.key);
              return (
                <button
                  key={a.key}
                  type="button"
                  aria-pressed={on}
                  title={a.nome}
                  onClick={() =>
                    setF({
                      ...f,
                      atributos: on ? f.atributos.filter((x) => x !== a.key) : [...f.atributos, a.key],
                    })
                  }
                  className="flex items-center gap-1.5 rounded-full border px-2.5 py-1 text-xs transition"
                  style={{
                    borderColor: on ? a.cor : "var(--border)",
                    background: on ? `color-mix(in srgb, ${a.cor} 18%, transparent)` : undefined,
                  }}
                >
                  <IconeAtributo attr={a.key} size={16} decorativo />
                  <span className="sr-only sm:not-sr-only">{a.nome}</span>
                </button>
              );
            })}
          </div>
          <div
            role="group"
            aria-label="Tipo de ataque"
            className="flex overflow-hidden rounded-full border border-border text-xs"
          >
            {(
              [
                ["todos", "Todos"],
                ["Melee", "Corpo a corpo"],
                ["Ranged", "À distância"],
              ] as [Ataque, string][]
            ).map(([k, nome]) => (
              <button
                key={k}
                type="button"
                aria-pressed={f.ataque === k}
                onClick={() => setF({ ...f, ataque: k })}
                className="px-2.5 py-1 aria-pressed:bg-accent aria-pressed:text-white"
              >
                {nome}
              </button>
            ))}
          </div>
          <div role="group" aria-label="Complexidade" className="flex gap-1">
            {[1, 2, 3].map((n) => (
              <button
                key={n}
                type="button"
                aria-pressed={f.complexidade === n}
                onClick={() => setF({ ...f, complexidade: f.complexidade === n ? null : n })}
                className="rounded-full border border-border px-2 py-1 aria-pressed:border-gold aria-pressed:bg-gold/15"
              >
                <Complexidade nivel={n} />
              </button>
            ))}
          </div>
        </div>
        <div role="group" aria-label="Papel" className="flex flex-wrap gap-1.5">
          {PAPEIS.map((p) => (
            <button
              key={p.key}
              type="button"
              aria-pressed={f.papel === p.key}
              onClick={() => setF({ ...f, papel: f.papel === p.key ? null : p.key })}
              className="rounded-full border border-border px-2.5 py-0.5 text-xs text-muted aria-pressed:border-accent aria-pressed:bg-accent/20 aria-pressed:text-foreground"
            >
              {p.nome}
            </button>
          ))}
          {algumFiltro && (
            <button type="button" onClick={() => setF(SEM_FILTRO)} className="ml-auto text-xs text-muted underline">
              Limpar filtros ({lista.length} de {total})
            </button>
          )}
        </div>
      </div>

      {herois.isPending ? (
        <div className="grid grid-cols-3 gap-2 sm:grid-cols-5 lg:grid-cols-8">
          {Array.from({ length: 16 }, (_, i) => (
            <div key={i} className="aspect-[16/9] animate-pulse rounded bg-border" />
          ))}
        </div>
      ) : herois.isError ? (
        <p role="alert">{SERVER_ERROR}</p>
      ) : lista.length === 0 ? (
        <p className="text-muted">Nenhum herói com esses filtros.</p>
      ) : (
        ATRIBUTOS.map((a) => {
          const doAtributo = lista.filter((h) => (h.primaryAttr ?? "all") === a.key);
          if (doAtributo.length === 0) {
            return null;
          }
          return (
            <section key={a.key} aria-labelledby={`attr-${a.key}`} className="space-y-2">
              <h2
                id={`attr-${a.key}`}
                className="flex items-center gap-2 text-sm font-semibold uppercase tracking-wider"
              >
                <IconeAtributo attr={a.key} size={22} decorativo />
                <span style={{ color: a.cor }}>{a.nome}</span>
                <span className="font-normal normal-case tracking-normal text-muted">{doAtributo.length}</span>
                <span
                  aria-hidden
                  className="h-px flex-1"
                  style={{ background: `linear-gradient(90deg, ${a.cor}, transparent)` }}
                />
              </h2>
              <ul className="grid grid-cols-3 gap-2 sm:grid-cols-5 lg:grid-cols-8">
                {doAtributo.map((h, i) => (
                  <CartaoHeroi key={h.id} heroi={h} cor={a.cor} atraso={Math.min(i * 18, 500)} />
                ))}
              </ul>
            </section>
          );
        })
      )}
    </section>
  );
}

function CartaoHeroi({ heroi, cor, atraso }: { heroi: HeroCard; cor: string; atraso: number }) {
  const key = heroi.key ?? "";
  return (
    <li className="surge" style={{ animationDelay: `${atraso}ms` }}>
      <Link
        href={`/jogo/herois/${heroi.id}`}
        className="group relative block aspect-[16/9] overflow-hidden rounded-md border border-border bg-border shadow-sm transition hover:z-10 hover:-translate-y-0.5 hover:shadow-xl focus-visible:outline-2 focus-visible:outline-gold"
        style={{ ["--cor" as string]: cor }}
      >
        <Imagem
          sources={[...heroImage(key), ...heroIcon(key)]}
          alt=""
          width={256}
          height={144}
          className="h-full w-full object-cover transition duration-300 group-hover:scale-110 group-hover:saturate-125"
          fallback={<span className="absolute inset-0 bg-border" />}
        />
        <span
          aria-hidden
          className="absolute inset-0 opacity-0 transition group-hover:opacity-100"
          style={{ boxShadow: `inset 0 0 0 2px ${cor}` }}
        />
        <span className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-black/85 via-black/40 to-transparent px-1.5 pb-1 pt-4">
          <span className="block truncate text-xs font-medium text-white">{heroi.name}</span>
          <span className="flex max-h-0 flex-wrap gap-x-1 overflow-hidden text-[10px] text-white/75 transition-all duration-300 group-hover:max-h-8">
            {(heroi.roles ?? []).slice(0, 3).map(papel).join(" · ")}
          </span>
        </span>
        <span className="absolute right-1 top-1 rounded bg-black/50 px-1 py-0.5 opacity-0 transition group-hover:opacity-100">
          <Complexidade nivel={heroi.complexity} size={7} />
        </span>
      </Link>
    </li>
  );
}

/** Rostos de vários heróis passando devagar atrás do título. */
function FaixaDeRostos({ herois }: { herois: HeroCard[] }) {
  if (herois.length === 0) {
    return null;
  }
  const rostos = herois.filter((_, i) => i % 3 === 0).slice(0, 24);
  return (
    <div aria-hidden className="banner-raiox-fundo nao-imprimir absolute inset-0 overflow-hidden">
      <div className="faixa-rolar flex h-full w-max items-center gap-2">
        {[...rostos, ...rostos].map((h, i) => (
          <Imagem
            key={`${h.id}-${i}`}
            sources={heroImage(h.key ?? "")}
            alt=""
            width={128}
            height={72}
            className="h-16 w-28 rounded object-cover"
          />
        ))}
      </div>
    </div>
  );
}
