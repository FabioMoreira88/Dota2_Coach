"use client";

import { useEffect, useRef, useState } from "react";
import { Contagem } from "@/components/raio-x/Animados";
import { Card } from "@/components/ui/Card";
import { Imagem } from "@/components/ui/Imagem";
import { type HeroAbility, type PatchChange, useHeroHistory } from "@/lib/api/jogo";
import { abilityImage } from "@/lib/assets";

/** Partes do herói que mudam num patch, com a cor de cada uma na coluna empilhada. */
export const PARTES = [
  { key: "skills", nome: "Skills", cor: "var(--gold)" },
  { key: "talents", nome: "Talentos", cor: "#b06ee6" },
  { key: "innate", nome: "Inata e facetas", cor: "#3f9be0" },
  { key: "general", nome: "Atributos e gerais", cor: "#8a8f98" },
] as const;

type Parte = (typeof PARTES)[number]["key"];

export function partes(p: PatchChange): Record<Parte, number> {
  const skills = (p.abilities ?? []).reduce((s, a) => s + (a.changes ?? 0), 0);
  return { skills, talents: p.talents ?? 0, innate: (p.innate ?? 0) + (p.facets ?? 0), general: p.general ?? 0 };
}

/** Skill mais mexida em todos os patches, com o total de notas. */
export function skillMaisMexida(patches: PatchChange[]) {
  const soma = new Map<string, number>();
  for (const p of patches) {
    for (const a of p.abilities ?? []) {
      soma.set(a.key ?? "", (soma.get(a.key ?? "") ?? 0) + (a.changes ?? 0));
    }
  }
  let melhor: { key: string; total: number } | null = null;
  for (const [key, total] of soma) {
    if (key && (!melhor || total > melhor.total)) {
      melhor = { key, total };
    }
  }
  return melhor;
}

/** Nome de uma skill que já saiu do jogo, pela chave: "pudge_flesh_heap" vira "Flesh heap". */
export function semPrefixo(key: string | undefined, heroKey: string) {
  const resto = (key ?? "").replace(`${heroKey}_`, "").replace(/_/g, " ").trim();
  return resto.charAt(0).toUpperCase() + resto.slice(1);
}

const ano = (data?: string) => (data ? new Date(data).getFullYear() : null);
const dataCurta = (data?: string) =>
  data ? new Date(data).toLocaleDateString("pt-BR", { month: "short", year: "numeric" }) : "";

/** O herói nas atualizações: uma coluna por patch em que ele mudou, e o detalhe do patch escolhido. */
export function HistoriaPatches({ heroId, skills }: { heroId: number; skills: HeroAbility[] }) {
  const historia = useHeroHistory(heroId);
  const heroKey = historia.data?.heroKey ?? "";
  const grafico = useRef<HTMLDivElement>(null);
  const quantos = historia.data?.patches?.length ?? 0;
  useEffect(() => {
    // Começa mostrando os patches mais novos, à direita.
    const el = grafico.current;
    if (el) {
      el.scrollLeft = el.scrollWidth;
    }
  }, [quantos]);
  const patches = historia.data?.patches ?? [];
  const [escolhido, setEscolhido] = useState<string | null>(null);
  if (patches.length === 0) {
    return null;
  }
  const nomeDaSkill = (key?: string) => skills.find((s) => s.key === key)?.name ?? semPrefixo(key, heroKey);
  const atual = patches.find((p) => p.patch === escolhido) ?? patches[patches.length - 1];
  const maior = patches.reduce((m, p) => ((p.total ?? 0) > (m.total ?? 0) ? p : m), patches[0]);
  const topo = Math.max(...patches.map((p) => p.total ?? 0), 1);
  const skill = skillMaisMexida(patches);

  return (
    <Card title="História nas atualizações">
      <div className="space-y-5">
        <div className="grid grid-cols-2 gap-2 sm:grid-cols-4">
          <Destaque titulo="Patches com mudanças">
            <Contagem valor={patches.length} formatar={(v) => String(Math.round(v ?? 0))} />
          </Destaque>
          <Destaque titulo="Desde">{patches[0].patch}</Destaque>
          <Destaque titulo="Maior mudança">
            {maior.patch} <span className="text-sm font-normal text-muted">· {maior.total} notas</span>
          </Destaque>
          {skill && (
            <Destaque titulo="Skill mais mexida">
              <span className="flex items-center gap-2">
                <Imagem sources={abilityImage(skill.key)} alt="" width={28} height={28} className="rounded" />
                <span className="truncate text-base">{nomeDaSkill(skill.key)}</span>
              </span>
            </Destaque>
          )}
        </div>

        <div ref={grafico} className="overflow-x-auto pb-1 pt-5">
          <ol className="flex h-44 min-w-max items-end gap-1.5 px-1" aria-label="Mudanças por patch">
            {patches.map((p, i) => {
              const v = partes(p);
              const on = p === atual;
              const novoAno = i === 0 || ano(p.date) !== ano(patches[i - 1].date);
              return (
                <li key={p.patch} className="relative flex h-full flex-col justify-end">
                  {novoAno && ano(p.date) && (
                    <span className="absolute -top-4 left-0 text-[10px] text-muted">{ano(p.date)}</span>
                  )}
                  <button
                    type="button"
                    onClick={() => setEscolhido(p.patch ?? null)}
                    aria-pressed={on}
                    aria-label={`Patch ${p.patch}: ${p.total} ${p.total === 1 ? "mudança" : "mudanças"}`}
                    className={`flex h-[calc(100%-2.5rem)] w-5 flex-col justify-end rounded-t ${on ? "ring-2 ring-gold ring-offset-2 ring-offset-card" : "opacity-80 hover:opacity-100"}`}
                  >
                    <span
                      className="coluna-cresce flex w-full flex-col-reverse gap-[2px]"
                      style={{
                        height: `${Math.max(6, ((p.total ?? 0) / topo) * 100)}%`,
                        animationDelay: `${i * 15}ms`,
                      }}
                    >
                      {PARTES.map((parte) =>
                        v[parte.key] > 0 ? (
                          <span
                            key={parte.key}
                            className="block w-full first:rounded-b-sm last:rounded-t"
                            style={{ flexGrow: v[parte.key], background: parte.cor }}
                          />
                        ) : null,
                      )}
                    </span>
                  </button>
                  <span
                    className={`mt-1 h-8 w-5 origin-top-left translate-x-2 rotate-45 whitespace-nowrap text-[9px] ${on ? "font-semibold text-gold" : "text-muted"}`}
                  >
                    {p.patch}
                  </span>
                </li>
              );
            })}
          </ol>
        </div>

        <ul className="flex flex-wrap gap-3 text-xs text-muted" aria-label="Legenda">
          {PARTES.map((p) => (
            <li key={p.key} className="flex items-center gap-1.5">
              <span aria-hidden className="h-2.5 w-2.5 rounded-sm" style={{ background: p.cor }} />
              {p.nome}
            </li>
          ))}
        </ul>

        <DetalheDoPatch patch={atual} nomeDaSkill={nomeDaSkill} />
      </div>
    </Card>
  );
}

function Destaque({ titulo, children }: { titulo: string; children: React.ReactNode }) {
  return (
    <div className="surge rounded-lg border border-border bg-background/40 p-3">
      <p className="text-xs text-muted">{titulo}</p>
      <p className="text-xl font-semibold tabular-nums">{children}</p>
    </div>
  );
}

function DetalheDoPatch({
  patch,
  nomeDaSkill,
}: {
  patch: PatchChange;
  nomeDaSkill: (key?: string) => string | undefined;
}) {
  const v = partes(patch);
  return (
    <section key={patch.patch} className="surge space-y-3 rounded-lg border border-gold/40 bg-gold/5 p-4">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <h3 className="text-lg font-semibold">
          Patch {patch.patch} <span className="text-sm font-normal text-muted">{dataCurta(patch.date)}</span>
        </h3>
        <a
          href={`https://www.dota2.com/patches/${patch.patch}`}
          target="_blank"
          rel="noreferrer"
          className="text-sm text-gold hover:underline"
        >
          Ver as notas oficiais ↗
        </a>
      </div>
      {(patch.abilities ?? []).length > 0 && (
        <ul className="flex flex-wrap gap-2">
          {patch.abilities?.map((a, i) => (
            <li
              key={a.key}
              className="surge flex items-center gap-2 rounded-lg border border-border bg-card p-1.5 pr-3"
              style={{ animationDelay: `${i * 60}ms` }}
            >
              <Imagem sources={abilityImage(a.key ?? "")} alt="" width={36} height={36} className="rounded" />
              <span className="text-sm">{nomeDaSkill(a.key)}</span>
              <span className="rounded-full bg-gold/20 px-1.5 text-xs font-semibold tabular-nums text-gold">
                {a.changes}
              </span>
            </li>
          ))}
        </ul>
      )}
      <ul className="flex flex-wrap gap-2 text-xs">
        {PARTES.filter((p) => p.key !== "skills" && v[p.key] > 0).map((p) => (
          <li key={p.key} className="flex items-center gap-1.5 rounded-full border border-border px-2.5 py-1">
            <span aria-hidden className="h-2 w-2 rounded-full" style={{ background: p.cor }} />
            {p.nome}: <strong className="tabular-nums">{v[p.key]}</strong>
          </li>
        ))}
      </ul>
    </section>
  );
}
