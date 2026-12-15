/**
 * Imagens do jogo servidas pelo CDN da própria Valve (como fazem os sites de estatística de Dota). O app não guarda
 * cópia delas; o rodapé credita a Valve.
 */
const VALVE_CDN = "https://cdn.cloudflare.steamstatic.com/apps/dota2/images/dota_react";

/** Nomes das medalhas no cliente em português, pela dezena do rank_tier. */
export const MEDALS = [
  "Sem medalha",
  "Arauto",
  "Guardião",
  "Cruzado",
  "Arconte",
  "Lenda",
  "Ancestral",
  "Divino",
  "Imortal",
];

export type Rank = {
  /** 0 a 8: a dezena do rank_tier. */
  medal: number;
  /** 0 a 5: a unidade do rank_tier (o Imortal não tem estrelas). */
  stars: number;
  label: string;
  icon: string;
  /** Imagem das estrelas, que fica por cima da medalha; null sem estrelas. */
  starsIcon: string | null;
};

/** Lê o rank_tier da OpenDota (ex.: 53 é Lenda 3). Null quando o jogador não tem medalha. */
export function rank(rankTier: number | null | undefined, leaderboardRank?: number | null): Rank | null {
  if (rankTier == null || rankTier < 10) {
    return null;
  }
  const medal = Math.min(8, Math.floor(rankTier / 10));
  const stars = medal === 8 ? 0 : Math.min(5, rankTier % 10);
  const name = MEDALS[medal];
  const label = medal === 8 ? (leaderboardRank ? `${name} #${leaderboardRank}` : name) : `${name} ${stars}`;
  return {
    medal,
    stars,
    label,
    icon: `${VALVE_CDN}/rank_icons/rank_icon_${medal}.png`,
    starsIcon: stars > 0 ? `${VALVE_CDN}/rank_icons/rank_star_${stars}.png` : null,
  };
}
/** Retrato do herói (paisagem, 256×144) pela chave, ex.: "sniper". */
export function heroImage(key: string) {
  return `${VALVE_CDN}/heroes/${key}.png`;
}

/** Ícone do item (88×64) pela chave interna, ex.: "blink". */
export function itemImage(key: string) {
  return `${VALVE_CDN}/items/${key}.png`;
}

/**
 * Degrau da medalha numa escala contínua para gráficos: Arauto 1 é 1, Arauto 5 é 5, Guardião 1 é 6 e assim por
 * diante; o Imortal é 36.
 */
export function rankStep(rankTier: number) {
  const medal = Math.min(8, Math.floor(rankTier / 10));
  if (medal >= 8) {
    return 36;
  }
  return (medal - 1) * 5 + Math.max(1, Math.min(5, rankTier % 10));
}
