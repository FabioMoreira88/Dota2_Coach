/**
 * Imagens do jogo servidas pelo CDN da Valve e, para as medalhas, pela OpenDota (como fazem os sites de estatística
 * de Dota). O app não guarda cópia delas; o rodapé credita a Valve. Cada imagem tem uma lista de endereços: se um
 * falha, a tela tenta o seguinte.
 */
const VALVE_CDN = "https://cdn.cloudflare.steamstatic.com/apps/dota2/images/dota_react";
const OPENDOTA_ASSETS = "https://www.opendota.com/assets/images/dota2";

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
  /** Endereços da imagem da medalha, na ordem em que a tela tenta. */
  icon: string[];
  /** Endereços da imagem das estrelas, que fica por cima da medalha; vazio sem estrelas. */
  starsIcon: string[];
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
    icon: [`${OPENDOTA_ASSETS}/rank_icons/rank_icon_${medal}.png`, `${VALVE_CDN}/rank_icons/rank_icon_${medal}.png`],
    starsIcon:
      stars > 0
        ? [`${OPENDOTA_ASSETS}/rank_icons/rank_star_${stars}.png`, `${VALVE_CDN}/rank_icons/rank_star_${stars}.png`]
        : [],
  };
}
/** Retrato do herói (paisagem, 256×144) pela chave, ex.: "sniper". */
export function heroImage(key: string) {
  return [`${VALVE_CDN}/heroes/${key}.png`];
}

/** Rosto do herói (ícone pequeno, quadrado), mais leve que o retrato, para listas e tabelas. */
export function heroIcon(key: string) {
  return [`${VALVE_CDN}/heroes/icons/${key}.png`, `${VALVE_CDN}/heroes/${key}.png`];
}

/** Ícone do item (88×64) pela chave interna, ex.: "blink". */
export function itemImage(key: string) {
  return [`${VALVE_CDN}/items/${key}.png`];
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

/** Mapa do jogo visto de cima (o mesmo que a OpenDota usa no mapa de wards), para o fundo do app. */
export const MAP_IMAGE = `${OPENDOTA_ASSETS}/map/detailed_740.jpg`;

/** Ícone da ward de observação do Iluminado, para as anotações do coach no fundo. */
export const WARD_ICON = `${OPENDOTA_ASSETS}/map/goodguys_observer.png`;

/** Ícone de uma skill pela chave interna, ex.: "antimage_blink". */
export function abilityImage(key: string) {
  return [`${VALVE_CDN}/abilities/${key}.png`];
}

/** Vídeo curto da skill (o mesmo da página oficial), pela chave do herói e da skill. */
export function abilityVideo(heroKey: string, abilityKey: string) {
  const base = "https://cdn.cloudflare.steamstatic.com/apps/dota2/videos/dota_react/abilities";
  return { webm: `${base}/${heroKey}/${abilityKey}.webm`, mp4: `${base}/${heroKey}/${abilityKey}.mp4` };
}

/** Imagem grande do herói em pé (a da página oficial), pela chave. */
export function heroRender(key: string) {
  return [`${VALVE_CDN}/heroes/renders/${key}.png`, `${VALVE_CDN}/heroes/${key}.png`];
}

/** Ícone do atributo principal ("str", "agi", "int" ou "all"). */
export function attributeIcon(attr: string) {
  const nome = { str: "strength", agi: "agility", int: "intelligence", all: "universal" }[attr] ?? "universal";
  return [`${VALVE_CDN}/icons/hero_${nome}.png`];
}
