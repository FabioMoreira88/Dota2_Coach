"use client";

import Link from "next/link";
import { Fragment, useState } from "react";
import { HeroiIcone } from "@/components/jogo/Imagens";
import { Card } from "@/components/ui/Card";
import type { Evolution } from "@/lib/api/evolucao";
import { AREA_LABELS, type ScoreArea } from "@/lib/labels";

type Scores = NonNullable<Evolution["matchScores"]>[number];
type Key = "lane" | "fights" | "items" | "vision" | "survival";

export const AREAS: { key: Key; area: ScoreArea }[] = [
  { key: "lane", area: "LANE" },
  { key: "fights", area: "FIGHTS" },
  { key: "items", area: "ITEMS" },
  { key: "vision", area: "VISION" },
  { key: "survival", area: "SURVIVAL" },
];

/** Quantas partidas a tabela mostra antes de "ver todas". */
const INICIAL = 10;

const date = new Intl.DateTimeFormat("pt-BR", { day: "2-digit", month: "2-digit", year: "2-digit" });

/** Faixa da nota: até 4 ruim, 5 e 6 regular, 7 ou mais boa. */
export function faixaNota(score: number) {
  return score >= 7 ? "boa" : score >= 5 ? "regular" : "ruim";
}

const CORES = {
  boa: "bg-good/15 text-good",
  regular: "bg-gold/15 text-gold",
  ruim: "bg-bad/15 text-bad",
} as const;

function media(list: (number | undefined)[]) {
  const values = list.filter((v): v is number => v != null);
  return values.length ? values.reduce((a, b) => a + b, 0) / values.length : undefined;
}

function Nota({ value, decimals = 0 }: { value?: number; decimals?: number }) {
  if (value == null) {
    return <span className="text-muted">—</span>;
  }
  return (
    <span
      className={`inline-block min-w-9 rounded px-1.5 py-0.5 text-center font-semibold tabular-nums ${CORES[faixaNota(value)]}`}
    >
      {value.toLocaleString("pt-BR", { maximumFractionDigits: decimals, minimumFractionDigits: decimals })}
    </span>
  );
}

/**
 * Notas de 0 a 10 que o coach deu em cada área, uma linha por partida analisada (a mais recente em cima), com o
 * herói, o resultado e a data. Clicando na partida aparece o motivo de cada nota.
 */
export function NotasCoach({ scores }: { scores: Scores[] }) {
  const [todas, setTodas] = useState(false);
  const [aberta, setAberta] = useState<number | null>(null);
  if (scores.length === 0) {
    return (
      <Card title="Notas do coach por partida">
        <p className="text-sm text-muted">As notas aparecem depois da primeira partida analisada com o coach.</p>
      </Card>
    );
  }
  const recentes = [...scores].reverse();
  const visiveis = todas ? recentes : recentes.slice(0, INICIAL);
  return (
    <Card title="Notas do coach por partida">
      <p className="mb-3 text-sm text-muted">
        Nota de 0 a 10 que o coach deu em cada área ao comentar a partida:{" "}
        <span className="text-good">7 ou mais é boa</span>, <span className="text-gold">5 e 6 regular</span> e{" "}
        <span className="text-bad">até 4 precisa de atenção</span>. Clique na partida para ver o motivo de cada nota.
      </p>
      <div className="overflow-x-auto">
        <table className="w-full text-sm">
          <thead className="text-left text-xs text-muted">
            <tr className="border-b border-border">
              <th className="px-2 py-2 font-medium">Partida</th>
              {AREAS.map((a) => (
                <th key={a.key} className="px-2 py-2 text-center font-medium">
                  {AREA_LABELS[a.area]}
                </th>
              ))}
              <th className="px-2 py-2 text-center font-medium">Média</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-border">
            <tr className="bg-background/40">
              <td className="px-2 py-2 font-medium">
                Média {visiveis.length === 1 ? "da partida" : `das ${visiveis.length} partidas`}
              </td>
              {AREAS.map((a) => (
                <td key={a.key} className="px-2 py-2 text-center">
                  <Nota value={media(visiveis.map((s) => s[a.key]))} decimals={1} />
                </td>
              ))}
              <td className="px-2 py-2 text-center">
                <Nota value={media(visiveis.map((s) => media(AREAS.map((a) => s[a.key]))))} decimals={1} />
              </td>
            </tr>
            {visiveis.map((s) => {
              const id = s.matchId ?? 0;
              const open = aberta === id;
              const reasons = s.reasons ?? {};
              return (
                <Fragment key={id}>
                  <tr>
                    <td className="px-2 py-2">
                      <button
                        type="button"
                        aria-expanded={open}
                        onClick={() => setAberta(open ? null : id)}
                        className="flex items-center gap-2 text-left hover:text-gold"
                      >
                        <HeroiIcone hero={s.heroName} size={28} />
                        <span>
                          <span className="font-medium">{s.heroName ?? `Partida ${id}`}</span>
                          <span className="block text-xs text-muted">
                            {s.won != null && (
                              <span className={s.won ? "text-good" : "text-bad"}>
                                {s.won ? "vitória" : "derrota"} ·{" "}
                              </span>
                            )}
                            {s.scoredAt ? date.format(new Date(s.scoredAt)) : ""}
                          </span>
                        </span>
                      </button>
                    </td>
                    {AREAS.map((a) => (
                      <td key={a.key} className="px-2 py-2 text-center" title={reasons[a.area]}>
                        <Nota value={s[a.key]} />
                      </td>
                    ))}
                    <td className="px-2 py-2 text-center">
                      <Nota value={media(AREAS.map((a) => s[a.key]))} decimals={1} />
                    </td>
                  </tr>
                  {open && (
                    <tr>
                      <td colSpan={AREAS.length + 2} className="bg-background/40 px-3 py-3">
                        <ul className="space-y-1.5">
                          {AREAS.filter((a) => s[a.key] != null).map((a) => (
                            <li key={a.key} className="flex gap-2">
                              <Nota value={s[a.key]} />
                              <span>
                                <strong>{AREA_LABELS[a.area]}:</strong>{" "}
                                {reasons[a.area] ?? <span className="text-muted">sem motivo salvo</span>}
                              </span>
                            </li>
                          ))}
                        </ul>
                        <Link href={`/partidas/${id}`} className="mt-2 inline-block text-sm underline">
                          abrir a análise completa
                        </Link>
                      </td>
                    </tr>
                  )}
                </Fragment>
              );
            })}
          </tbody>
        </table>
      </div>
      {recentes.length > INICIAL && (
        <button type="button" onClick={() => setTodas(!todas)} className="mt-3 text-sm underline">
          {todas ? `ver só as ${INICIAL} mais recentes` : `ver todas as ${recentes.length} partidas`}
        </button>
      )}
    </Card>
  );
}
