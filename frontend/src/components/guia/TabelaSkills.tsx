"use client";

import Link from "next/link";
import { useState } from "react";
import { RequireMe } from "@/components/RequireMe";
import { Imagem } from "@/components/ui/Imagem";
import { type AbilityInteraction, useAbilityInteractions } from "@/lib/api/jogo";
import { abilityImage, heroIcon } from "@/lib/assets";
import { BannerJogo } from "./BannerJogo";
import { NavJogo } from "./NavJogo";

export type Bkb = "sim" | "nao";
export type Dispel = "yes" | "strong" | "no";

export const LINHAS: { key: Bkb; nome: string }[] = [
  { key: "sim", nome: "Atravessa BKB" },
  { key: "nao", nome: "Não atravessa BKB" },
];

export const COLUNAS: { key: Dispel; nome: string; dica: string }[] = [
  { key: "yes", nome: "Qualquer dissipação", dica: "Some com Eul, Manta, Lotus e qualquer dissipação básica." },
  { key: "strong", nome: "Só dissipação forte", dica: "Só sai com BKB, Abaddon, Legion e outras dissipações fortes." },
  { key: "no", nome: "Não dissipa", dica: "Nada tira: é esperar acabar." },
];

const DANOS = [
  { key: "physical", nome: "Físico" },
  { key: "magical", nome: "Mágico" },
  { key: "pure", nome: "Puro" },
] as const;

export interface Filtros {
  bkb: Bkb | null;
  dispel: Dispel | null;
  dano: string | null;
  ultimates: boolean;
  busca: string;
}

const bkbDe = (s: AbilityInteraction): Bkb | null =>
  s.piercesImmunity === true ? "sim" : s.piercesImmunity === false ? "nao" : null;

const semAcento = (t: string) =>
  t
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase();

/** As skills que passam por todos os filtros; a busca olha o nome da skill e do herói, sem acento. */
export function filtrar(skills: AbilityInteraction[], f: Filtros) {
  const busca = semAcento(f.busca.trim());
  return skills.filter(
    (s) =>
      (f.bkb === null || bkbDe(s) === f.bkb) &&
      (f.dispel === null || s.dispellable === f.dispel) &&
      (f.dano === null || s.damageType === f.dano) &&
      (!f.ultimates || s.ultimate) &&
      (!busca || semAcento(`${s.name} ${s.heroName}`).includes(busca)),
  );
}

/** Quantas skills caem em cada cruzamento de BKB com dissipação. */
export function matriz(skills: AbilityInteraction[]) {
  const m = new Map<string, number>();
  for (const s of skills) {
    const b = bkbDe(s);
    if (b && s.dispellable) {
      const k = `${b}:${s.dispellable}`;
      m.set(k, (m.get(k) ?? 0) + 1);
    }
  }
  return m;
}

/** Aba Skills: o que atravessa BKB e o que dá para dissipar, em todas as skills de herói. */
export function TabelaSkills() {
  return <RequireMe>{() => <Conteudo />}</RequireMe>;
}

function Conteudo() {
  const skills = useAbilityInteractions();
  const [f, setF] = useState<Filtros>({ bkb: null, dispel: null, dano: null, ultimates: false, busca: "" });
  const todas = skills.data?.skills ?? [];
  const montando = skills.data && !skills.data.ready ? skills.data : null;
  // A matriz conta com os outros filtros, para mostrar onde estão as skills da busca atual.
  const base = filtrar(todas, { ...f, bkb: null, dispel: null });
  const contagem = matriz(base);
  const maior = Math.max(1, ...contagem.values());
  const lista = filtrar(todas, f);
  const MOSTRAR = 120;

  return (
    <section className="space-y-4">
      <BannerJogo
        titulo="Skills"
        texto="O que atravessa BKB e o que dá para dissipar, em todas as skills de herói."
        total={todas.length}
        rotulo="skills"
      />
      <NavJogo />

      {skills.isPending && <p className="text-sm text-muted">Carregando as skills de todos os heróis…</p>}
      {montando && <Montando lidos={montando.loaded ?? 0} total={montando.total ?? 0} />}
      {skills.isError && <p className="text-sm text-bad">Não deu para carregar as skills agora.</p>}

      {todas.length > 0 && (
        <>
          <div className="card-edge overflow-x-auto rounded-lg border border-border bg-card p-3">
            <table className="w-full min-w-[520px] table-fixed border-separate border-spacing-1.5 text-sm">
              <caption className="pb-1 text-left text-xs text-muted">
                Clique num quadrado para ver só aquelas skills. Clique de novo para tirar o filtro.
              </caption>
              <thead>
                <tr>
                  <td className="w-40" />
                  {COLUNAS.map((c) => (
                    <th key={c.key} scope="col" className="px-2 text-center text-xs font-semibold" title={c.dica}>
                      {c.nome}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {LINHAS.map((l, i) => (
                  <tr key={l.key}>
                    <th scope="row" className="pr-2 text-left text-xs font-semibold">
                      {l.nome}
                    </th>
                    {COLUNAS.map((c, j) => {
                      const n = contagem.get(`${l.key}:${c.key}`) ?? 0;
                      const ativo = f.bkb === l.key && f.dispel === c.key;
                      const perigo = l.key === "sim" && c.key !== "yes";
                      return (
                        <td key={c.key} className="p-0">
                          <button
                            type="button"
                            aria-pressed={ativo}
                            aria-label={`${l.nome}, ${c.nome}: ${n} skills`}
                            onClick={() =>
                              setF(ativo ? { ...f, bkb: null, dispel: null } : { ...f, bkb: l.key, dispel: c.key })
                            }
                            className={`surge relative flex h-16 w-full flex-col items-center justify-center overflow-hidden rounded-md border text-center transition ${ativo ? "border-gold ring-2 ring-gold/60" : "border-border hover:border-gold/50"}`}
                            style={{ animationDelay: `${(i * 3 + j) * 60}ms` }}
                          >
                            <span
                              aria-hidden
                              className="coluna-cresce absolute inset-x-0 bottom-0"
                              style={{
                                height: `${(n / maior) * 100}%`,
                                background: perigo ? "var(--bad)" : "var(--gold)",
                                opacity: 0.18,
                              }}
                            />
                            <span className="relative text-xl font-bold tabular-nums">{n}</span>
                            {perigo && <span className="relative text-[10px] text-bad">BKB não salva</span>}
                          </button>
                        </td>
                      );
                    })}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <input
              type="search"
              value={f.busca}
              onChange={(e) => setF({ ...f, busca: e.target.value })}
              placeholder="Buscar skill ou herói"
              aria-label="Buscar skill ou herói"
              className="w-56 rounded-md border border-border bg-background px-3 py-1.5 text-sm"
            />
            <div role="group" aria-label="Tipo de dano" className="flex gap-1">
              {DANOS.map((d) => (
                <button
                  key={d.key}
                  type="button"
                  aria-pressed={f.dano === d.key}
                  onClick={() => setF({ ...f, dano: f.dano === d.key ? null : d.key })}
                  className={`rounded-full border px-3 py-1 text-xs ${f.dano === d.key ? "border-gold/60 bg-gold/10" : "border-border text-muted"}`}
                >
                  {d.nome}
                </button>
              ))}
            </div>
            <button
              type="button"
              aria-pressed={f.ultimates}
              onClick={() => setF({ ...f, ultimates: !f.ultimates })}
              className={`rounded-full border px-3 py-1 text-xs ${f.ultimates ? "border-gold/60 bg-gold/10" : "border-border text-muted"}`}
            >
              Só ultimates
            </button>
            <span className="ml-auto text-xs tabular-nums text-muted">{lista.length} skills</span>
          </div>

          <ul className="grid gap-2 sm:grid-cols-2 lg:grid-cols-3" aria-label="Skills">
            {lista.slice(0, MOSTRAR).map((s, i) => (
              <li
                key={`${s.heroId}-${s.key}`}
                className="surge flex items-center gap-3 rounded-lg border border-border bg-card p-2"
                style={{ animationDelay: `${Math.min(i, 20) * 25}ms` }}
              >
                <Imagem
                  sources={abilityImage(s.key ?? "")}
                  alt=""
                  width={44}
                  height={44}
                  className="h-11 w-11 shrink-0 rounded object-cover"
                  fallback={
                    <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded bg-border/40 text-xs font-bold">
                      {(s.name ?? "").slice(0, 2)}
                    </span>
                  }
                />
                <div className="min-w-0 flex-1 space-y-1">
                  <p className="truncate text-sm font-semibold">
                    {s.name}
                    {s.ultimate && <span className="ml-1 text-[10px] text-gold">ULT</span>}
                  </p>
                  <Link
                    href={`/jogo/herois/${s.heroId}`}
                    className="flex items-center gap-1 text-xs text-muted hover:text-foreground"
                  >
                    <Imagem
                      sources={heroIcon(s.heroKey ?? "")}
                      alt=""
                      width={16}
                      height={16}
                      className="h-4 w-4"
                      fallback={null}
                    />
                    {s.heroName}
                  </Link>
                  <div className="flex flex-wrap gap-1 text-[10px]">
                    {s.piercesImmunity === true && <Selo tom="bad">Atravessa BKB</Selo>}
                    {s.piercesImmunity === false && <Selo tom="good">BKB bloqueia</Selo>}
                    {s.dispellable === "yes" && <Selo tom="good">Dissipa</Selo>}
                    {s.dispellable === "strong" && <Selo tom="warn">Só dissipação forte</Selo>}
                    {s.dispellable === "no" && <Selo tom="bad">Não dissipa</Selo>}
                  </div>
                </div>
              </li>
            ))}
          </ul>
          {lista.length > MOSTRAR && (
            <p className="text-xs text-muted">
              Mostrando {MOSTRAR} de {lista.length}. Use a busca ou os filtros para achar uma skill.
            </p>
          )}
          <p className="text-xs text-muted">
            Do ponto de vista de quem toma a skill: &quot;Atravessa BKB&quot; quer dizer que a BKB não protege. Dados da
            Valve.
          </p>
        </>
      )}
    </section>
  );
}

/** Andamento da primeira montagem da tabela, que lê a página de cada herói. */
function Montando({ lidos, total }: { lidos: number; total: number }) {
  const fracao = total > 0 ? lidos / total : 0;
  return (
    <div className="card-edge space-y-2 rounded-lg border border-border bg-card p-4" role="status">
      <p className="text-sm">
        Montando a tabela pela primeira vez: lendo as skills de cada herói
        {total > 0 ? ` (${lidos} de ${total})` : ""}. Leva cerca de um minuto e depois fica guardada.
      </p>
      <div
        role="progressbar"
        aria-label="Heróis lidos"
        aria-valuemin={0}
        aria-valuemax={total}
        aria-valuenow={lidos}
        className="h-2 overflow-hidden rounded-full bg-border/40"
      >
        <div
          className="h-full rounded-full bg-gold transition-[width] duration-500"
          style={{ width: `${fracao * 100}%` }}
        />
      </div>
    </div>
  );
}

const TOM = { good: "var(--good)", bad: "var(--bad)", warn: "var(--gold)" } as const;

function Selo({ tom, children }: { tom: keyof typeof TOM; children: React.ReactNode }) {
  return (
    <span className="rounded border px-1.5 py-0.5" style={{ borderColor: TOM[tom], color: TOM[tom] }}>
      {children}
    </span>
  );
}
