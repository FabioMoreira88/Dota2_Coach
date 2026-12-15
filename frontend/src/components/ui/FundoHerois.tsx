"use client";

import { HeroiIcone } from "@/components/jogo/Imagens";
import { useMyHeroes } from "@/lib/api/herois";
import { useMe } from "@/lib/api/me";

/** Onde cada peça fica no mapa (em % do quadro): carry na rota segura, meio, offlane e os dois suportes. */
const LUGARES = [
  { left: 74, top: 86 },
  { left: 49, top: 52 },
  { left: 15, top: 24 },
  { left: 31, top: 62 },
  { left: 66, top: 80 },
];

/** Os 5 heróis que o jogador mais joga, como peças na prancheta. Sem login, não aparece. */
export function FundoHerois() {
  const me = useMe();
  const heroes = useMyHeroes(!!me.data);
  const top = [...(heroes.data ?? [])].sort((a, b) => (b.games ?? 0) - (a.games ?? 0)).slice(0, LUGARES.length);
  return (
    <>
      {top.map((h, i) => (
        <span
          key={h.heroId}
          className="fundo-peca"
          style={{ left: `${LUGARES[i].left}%`, top: `${LUGARES[i].top}%`, animationDelay: `${i * 0.6}s` }}
        >
          <HeroiIcone hero={h.heroId} size={44} />
        </span>
      ))}
    </>
  );
}
