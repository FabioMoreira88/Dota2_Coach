"use client";

import Link from "next/link";
import { useState } from "react";
import { HeroiIcone } from "@/components/jogo/Imagens";
import { Anel } from "@/components/raio-x/Anel";
import { IconeMetrica, Medalhao } from "@/components/raio-x/Icones";
import { Card } from "@/components/ui/Card";
import type { Evolution } from "@/lib/api/evolucao";
import { AREA_LABELS, type ScoreArea } from "@/lib/labels";
import type { TipoIcone } from "@/lib/raio-x/visual";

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
      className={`inline-block min-w-6 rounded px-1 py-0.5 text-center text-xs font-semibold tabular-nums ${CORES[faixaNota(value)]}`}
    >
      {value.toLocaleString("pt-BR", { maximumFractionDigits: decimals, minimumFractionDigits: decimals })}
    </span>
  );
}

const ICONE_AREA: Record<ScoreArea, TipoIcone> = {
  LANE: "rota",
  FIGHTS: "kda",
  ITEMS: "item",
  VISION: "visao",
  SURVIVAL: "vida",
};

const COR_FAIXA = { boa: "var(--good)", regular: "var(--gold)", ruim: "var(--bad)" } as const;
const corNota = (v?: number) => (v == null ? "var(--muted)" : COR_FAIXA[faixaNota(v)]);

/**
 * Notas de 0 a 10 que o coach deu em cada área: a média de cada área num anel, e cada partida como cartão com o rosto
 * do herói, o resultado, uma coluna por área na cor da nota e a média. Clicando na partida aparece o motivo de cada
 * nota.
 */
export function NotasCoach({ scores }: { scores: Scores[] }) {
  const [todas, setTodas] = useState(false);
  const [aberta, setAberta] = useState<number | null>(null);
  if (scores.length === 0) {
    return (
      <Card title="Notas do coach por partida">
        <div className="flex items-center gap-3">
          <Medalhao tipo="kda" size={52} />
          <p className="text-sm text-muted">As notas aparecem depois da primeira partida analisada com o coach.</p>
        </div>
      </Card>
    );
  }
  const recentes = [...scores].reverse();
  const visiveis = todas ? recentes : recentes.slice(0, INICIAL);
  const mediaGeral = media(visiveis.map((s) => media(AREAS.map((a) => s[a.key]))));
  return (
    <div className="space-y-6">
      <Card title={`Média ${visiveis.length === 1 ? "da partida" : `das ${visiveis.length} partidas`}`}>
        <ul className="grid grid-cols-3 gap-3 sm:grid-cols-6">
          {AREAS.map((a, i) => {
            const m = media(visiveis.map((s) => s[a.key]));
            return (
              <li
                key={a.key}
                className="surge flex flex-col items-center gap-1 text-center"
                style={{ animationDelay: `${i * 70}ms` }}
              >
                <AnelNota valor={m} size={68} rotulo={AREA_LABELS[a.area]} />
                <span className="flex items-center gap-1 text-xs font-semibold">
                  <IconeMetrica tipo={ICONE_AREA[a.area]} size={14} />
                  {AREA_LABELS[a.area]}
                </span>
              </li>
            );
          })}
          <li className="surge flex flex-col items-center gap-1 text-center" style={{ animationDelay: "400ms" }}>
            <AnelNota valor={mediaGeral} size={68} rotulo="Média geral" />
            <span className="text-xs font-semibold text-gold">Geral</span>
          </li>
        </ul>
        <p className="mt-3 flex flex-wrap gap-x-4 text-xs text-muted">
          <span className="text-good">● 7 ou mais: boa</span>
          <span className="text-gold">● 5 e 6: regular</span>
          <span className="text-bad">● até 4: atenção</span>
        </p>
      </Card>
      <Card title="Partida a partida">
        <ul className="grid items-start gap-3 xl:grid-cols-2">
          {visiveis.map((s, i) => {
            const id = s.matchId ?? 0;
            const open = aberta === id;
            const reasons = s.reasons ?? {};
            const cor = s.won == null ? "var(--border)" : s.won ? "var(--good)" : "var(--bad)";
            return (
              <li
                key={id}
                className="surge overflow-hidden rounded-lg border border-border bg-card/60"
                style={{ borderLeft: `4px solid ${cor}`, animationDelay: `${Math.min(i, 8) * 60}ms` }}
              >
                <button
                  type="button"
                  aria-expanded={open}
                  onClick={() => setAberta(open ? null : id)}
                  className="flex w-full flex-wrap items-center gap-3 p-3 text-left hover:bg-background/40"
                >
                  <HeroiIcone hero={s.heroName} size={44} />
                  <span className="min-w-[9rem] flex-1">
                    <span className="block font-semibold">{s.heroName ?? `Partida ${id}`}</span>
                    <span className="block text-xs text-muted">
                      {s.won != null && (
                        <span className={s.won ? "text-good" : "text-bad"}>{s.won ? "vitória" : "derrota"} · </span>
                      )}
                      {s.scoredAt ? date.format(new Date(s.scoredAt)) : ""}
                    </span>
                  </span>
                  <span className="flex items-end gap-2" aria-label="Notas por área">
                    {AREAS.map((a) => (
                      <ColunaNota key={a.key} valor={s[a.key]} area={a.area} />
                    ))}
                  </span>
                  <AnelNota valor={media(AREAS.map((a) => s[a.key]))} size={52} rotulo="Média da partida" />
                  <span aria-hidden className={`text-muted transition ${open ? "rotate-90" : ""}`}>
                    ▸
                  </span>
                </button>
                {open && (
                  <div className="border-t border-border bg-background/40 px-4 py-3">
                    <ul className="space-y-2">
                      {AREAS.filter((a) => s[a.key] != null).map((a) => (
                        <li key={a.key} className="flex items-start gap-2 text-sm">
                          <IconeMetrica tipo={ICONE_AREA[a.area]} size={18} />
                          <Nota value={s[a.key]} />
                          <span>
                            <strong>{AREA_LABELS[a.area]}:</strong>{" "}
                            {reasons[a.area] ?? <span className="text-muted">sem motivo salvo</span>}
                          </span>
                        </li>
                      ))}
                    </ul>
                    <Link href={`/partidas/${id}`} className="mt-2 inline-block text-sm text-gold hover:underline">
                      Abrir a análise completa →
                    </Link>
                  </div>
                )}
              </li>
            );
          })}
        </ul>
        {recentes.length > INICIAL && (
          <button type="button" onClick={() => setTodas(!todas)} className="mt-3 text-sm underline">
            {todas ? `ver só as ${INICIAL} mais recentes` : `ver todas as ${recentes.length} partidas`}
          </button>
        )}
      </Card>
    </div>
  );
}

/** Anel da nota de 0 a 10, na cor da faixa, com a nota no meio. */
function AnelNota({ valor, size, rotulo }: { valor?: number; size: number; rotulo: string }) {
  return (
    <Anel
      valor={valor != null ? valor / 10 : null}
      size={size}
      rotulo={rotulo}
      cor={corNota(valor)}
      texto={valor == null ? "—" : valor.toLocaleString("pt-BR", { maximumFractionDigits: 1 })}
    />
  );
}

/** Coluna de uma área: a altura e a cor pela nota, o número em cima e o ícone da área embaixo. */
function ColunaNota({ valor, area }: { valor?: number; area: ScoreArea }) {
  return (
    <span className="flex w-7 flex-col items-center gap-0.5" title={`${AREA_LABELS[area]}: ${valor ?? "—"}`}>
      <Nota value={valor} />
      <span className="flex h-9 w-3 items-end overflow-hidden rounded-sm bg-border/50">
        <span
          className="coluna-cresce block w-full rounded-sm"
          style={{ height: `${(valor ?? 0) * 10}%`, background: corNota(valor) }}
        />
      </span>
      <IconeMetrica tipo={ICONE_AREA[area]} size={14} />
    </span>
  );
}
