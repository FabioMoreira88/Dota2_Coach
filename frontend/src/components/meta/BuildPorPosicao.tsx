"use client";

import { useState } from "react";
import { BuildComum } from "@/components/jogo/BuildComum";
import { useGameConstants, useHeroPositions } from "@/lib/api/constantes";

/** Abaixo disso a posição quase não é jogada com o herói e fica de fora dos botões. */
const MIN_SHARE = 0.03;

const NOMES: Record<number, string> = { 1: "Carry", 2: "Meio", 3: "Offlane", 4: "Suporte 4", 5: "Suporte 5" };

/**
 * Itens do herói por posição: botões com as posições em que ele é jogado (a mais jogada vem escolhida) e a build
 * de cada uma. Sem dados por posição (backend sem STRATZ), mostra a build geral.
 */
export function BuildPorPosicao({ heroName }: { heroName: string }) {
  const constants = useGameConstants();
  const hero = constants.data?.hero(heroName);
  const positions = useHeroPositions(hero?.id);
  const [chosen, setChosen] = useState<number | null>(null);

  const total = (positions.data ?? []).reduce((a, p) => a + (p.matches ?? 0), 0);
  const played = (positions.data ?? []).filter((p) => total > 0 && (p.matches ?? 0) / total >= MIN_SHARE);
  if (played.length === 0) {
    return <BuildComum heroName={heroName} yourItems={[]} />;
  }
  const position = chosen ?? played[0].position!;
  return (
    <BuildComum
      heroName={heroName}
      yourItems={[]}
      position={position}
      title={`Itens de ${hero?.name ?? heroName} na posição ${position}`}
      note="Itens mais comprados no herói nas partidas recentes em que ele foi jogado nessa posição, pela STRATZ. Servem de referência, não de regra: a escolha depende do jogo."
      action={
        <div role="group" aria-label="Posição" className="flex flex-wrap gap-1 text-xs">
          {[...played]
            .sort((a, b) => a.position! - b.position!)
            .map((p) => (
              <button
                key={p.position}
                type="button"
                aria-pressed={p.position === position}
                onClick={() => setChosen(p.position!)}
                className="rounded border border-border px-2 py-1 text-muted aria-pressed:border-gold aria-pressed:text-gold"
                title={`${NOMES[p.position!]}: ${Math.round(((p.matches ?? 0) / total) * 100)}% das partidas do herói`}
              >
                {p.position} · {NOMES[p.position!]}{" "}
                <span className="tabular-nums opacity-70">{Math.round(((p.matches ?? 0) / total) * 100)}%</span>
              </button>
            ))}
        </div>
      }
    />
  );
}
