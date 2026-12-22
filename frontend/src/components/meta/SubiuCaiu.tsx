"use client";

import Link from "next/link";
import { useState } from "react";
import { HeroiIcone } from "@/components/jogo/Imagens";
import { useGameConstants } from "@/lib/api/constantes";
import { type Mover, useHeroMovers } from "@/lib/api/meta";

/** Quantos heróis aparecem de cada lado. */
export const QUANTOS = 5;

const delta = (m: Mover) => (m.winRate ?? 0) - (m.previousWinRate ?? 0);

/** Os que mais subiram e os que mais caíram, cada lista do maior movimento para o menor. */
export function extremos(movers: Mover[], n = QUANTOS) {
  const ordem = [...movers].sort((a, b) => delta(b) - delta(a));
  return {
    subiram: ordem.filter((m) => delta(m) > 0).slice(0, n),
    cairam: ordem
      .filter((m) => delta(m) < 0)
      .reverse()
      .slice(0, n),
  };
}

const pct = (v?: number) => `${((v ?? 0) * 100).toFixed(1).replace(".", ",")}%`;
const pp = (d: number) => `${d > 0 ? "+" : ""}${(d * 100).toFixed(1).replace(".", ",")} p.p.`;

type Aba = "patch" | "semana";

/** Card do Meta: quem subiu e quem caiu, desde o patch anterior ou nos últimos dias. */
export function SubiuCaiu() {
  const movers = useHeroMovers();
  const temPatch = (movers.data?.sincePatch?.length ?? 0) > 0;
  const [escolha, setEscolha] = useState<Aba | null>(null);
  const aba: Aba = escolha ?? (temPatch ? "patch" : "semana");
  if (!movers.data) {
    return null;
  }
  const lista = (aba === "patch" ? movers.data.sincePatch : movers.data.thisWeek) ?? [];
  const { subiram, cairam } = extremos(lista);
  const maior = Math.max(0.005, ...[...subiram, ...cairam].map((m) => Math.abs(delta(m))));

  return (
    <section className="card-edge space-y-3 rounded-lg border border-border bg-card p-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h2 className="text-lg font-semibold">Quem subiu e quem caiu</h2>
        <div role="tablist" aria-label="Comparar com" className="flex gap-1 text-xs">
          <Botao ativo={aba === "patch"} onClick={() => setEscolha("patch")}>
            {movers.data.previousPatch ? `Desde o ${movers.data.previousPatch}` : "Desde o patch anterior"}
          </Botao>
          <Botao ativo={aba === "semana"} onClick={() => setEscolha("semana")}>
            Nos últimos dias
          </Botao>
        </div>
      </div>

      {lista.length === 0 ? (
        <p className="text-sm text-muted">
          {aba === "patch"
            ? "O app começou a guardar a vitória de cada herói neste patch. A comparação aparece quando sair o próximo patch; até lá, veja os últimos dias."
            : "Sem partidas suficientes nos últimos dias."}
        </p>
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          <Coluna titulo="Subiram" tom="good" lista={subiram} maior={maior} />
          <Coluna titulo="Caíram" tom="bad" lista={cairam} maior={maior} />
        </div>
      )}
      <p className="text-xs text-muted">
        {aba === "patch"
          ? `Vitória nas partidas ranqueadas agora comparada com o fim do patch ${movers.data.previousPatch ?? "anterior"}.`
          : "Vitória nas partidas ranqueadas da segunda metade dos últimos dias comparada com a primeira."}{" "}
        Só heróis com mil partidas ou mais. Dados da OpenDota.
      </p>
    </section>
  );
}

function Botao({ ativo, onClick, children }: { ativo: boolean; onClick: () => void; children: React.ReactNode }) {
  return (
    <button
      type="button"
      role="tab"
      aria-selected={ativo}
      onClick={onClick}
      className={`rounded-full border px-3 py-1 ${ativo ? "border-gold/60 bg-gold/10" : "border-border text-muted"}`}
    >
      {children}
    </button>
  );
}

function Coluna({ titulo, tom, lista, maior }: { titulo: string; tom: "good" | "bad"; lista: Mover[]; maior: number }) {
  const constants = useGameConstants();
  const cor = tom === "good" ? "var(--good)" : "var(--bad)";
  return (
    <div className="space-y-2">
      <h3 className="flex items-center gap-1.5 text-sm font-semibold" style={{ color: cor }}>
        <span aria-hidden>{tom === "good" ? "▲" : "▼"}</span>
        {titulo}
      </h3>
      {lista.length === 0 ? (
        <p className="text-xs text-muted">Nenhum herói.</p>
      ) : (
        <ol className="space-y-2" aria-label={titulo}>
          {lista.map((m, i) => {
            const d = delta(m);
            const nome = constants.data?.hero(m.heroId)?.name ?? `Herói ${m.heroId}`;
            return (
              <li key={m.heroId} className="surge flex items-center gap-3" style={{ animationDelay: `${i * 70}ms` }}>
                <Link
                  href={`/jogo/herois/${m.heroId}`}
                  className="flex w-40 shrink-0 items-center gap-2 hover:text-gold"
                >
                  <HeroiIcone hero={m.heroId} size={28} />
                  <span className="truncate text-sm font-medium">{nome}</span>
                </Link>
                <div className="min-w-0 flex-1 space-y-0.5">
                  <div className="h-2 overflow-hidden rounded-full bg-border/40">
                    <div
                      className="barra-cresce h-full rounded-full"
                      style={{
                        width: `${(Math.abs(d) / maior) * 100}%`,
                        background: cor,
                        animationDelay: `${i * 70}ms`,
                      }}
                    />
                  </div>
                  <p className="text-xs tabular-nums text-muted">
                    {pct(m.previousWinRate)} → <span className="text-foreground">{pct(m.winRate)}</span>
                  </p>
                </div>
                <span className="w-20 shrink-0 text-right text-sm font-semibold tabular-nums" style={{ color: cor }}>
                  {pp(d)}
                </span>
              </li>
            );
          })}
        </ol>
      )}
    </div>
  );
}
