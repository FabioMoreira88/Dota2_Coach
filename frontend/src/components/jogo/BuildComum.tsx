"use client";

import { Card } from "@/components/ui/Card";
import { useGameConstants, useHeroItems } from "@/lib/api/constantes";
import { ItemIcone } from "./Imagens";

const PHASES: Record<string, string> = {
  START: "Início",
  EARLY: "Começo (até 10 min)",
  MID: "Meio (10 a 25 min)",
  LATE: "Fim (depois dos 25 min)",
};

/**
 * Itens mais comprados no herói nas partidas públicas, por fase, marcando os que o jogador fez nesta partida. Só
 * compara; a escolha de itens depende do jogo e a análise do coach explica o porquê.
 */
export function BuildComum({
  heroName,
  yourItems,
  position,
  title,
  note,
  action,
}: {
  heroName?: string;
  yourItems: string[];
  /** 1 a 5: só as partidas em que o herói foi jogado nessa posição. */
  position?: number;
  title?: string;
  note?: string;
  action?: React.ReactNode;
}) {
  const constants = useGameConstants();
  const hero = constants.data?.hero(heroName);
  const build = useHeroItems(hero?.id, position);
  const phases = (build.data?.phases ?? []).filter((p) => (p.items?.length ?? 0) > 0);
  if (!hero || phases.length === 0) {
    return null;
  }
  const yours = new Set(
    yourItems.map((name) => constants.data?.item(name)?.id).filter((id): id is number => id != null),
  );
  const compared = phases.filter((p) => p.phase === "MID" || p.phase === "LATE").flatMap((p) => p.items ?? []);
  const hits = compared.filter((i) => i.itemId != null && yours.has(i.itemId)).length;

  return (
    <Card title={title ?? `Build comum de ${hero.name}`} action={action}>
      <div className="grid gap-4 sm:grid-cols-2">
        {phases.map((p) => (
          <div key={p.phase}>
            <h3 className="mb-2 text-sm font-medium text-muted">{PHASES[p.phase ?? ""] ?? p.phase}</h3>
            <ul className="flex flex-wrap gap-2">
              {p.items?.map((i) => {
                const made = i.itemId != null && yours.has(i.itemId);
                return (
                  <li
                    key={i.itemId}
                    className={`rounded p-0.5 ${made ? "ring-2 ring-gold" : ""}`}
                    aria-label={made ? "você fez" : undefined}
                  >
                    <ItemIcone item={i.itemId} size={40} />
                  </li>
                );
              })}
            </ul>
          </div>
        ))}
      </div>
      {yours.size > 0 && compared.length > 0 && (
        <p className="mt-3 text-sm">
          Você fez <strong>{hits}</strong> dos {compared.length} itens mais comprados do meio e do fim de jogo{" "}
          <span className="text-muted">(contorno dourado).</span>
        </p>
      )}
      <p className="mt-2 text-xs text-muted">
        {note ??
          "Itens mais comprados no herói nas partidas públicas da OpenDota. Servem de referência, não de regra: a escolha depende do jogo."}
      </p>
    </Card>
  );
}
