import type { components } from "@/lib/api/schema";

/**
 * Números do Raio-X no formato salvo pelo backend (ProfileXRay). A API manda como JSON livre, porque o formato cresce
 * sem migração: Raio-X antigos podem não ter alguns campos, então tudo aqui é opcional.
 */
export type WinLoss = { games?: number; wins?: number };

export type HeroLine = {
  heroId?: number;
  name?: string;
  recent?: WinLoss;
  allTime?: WinLoss;
  kda?: number;
  goldPerMin?: number;
  xpPerMin?: number;
  bracketWinRate?: number | null;
  bracketPickRate?: number | null;
  mainLane?: string | null;
};

export type StatBlock = {
  matches?: number;
  winRate?: number;
  goldPerMin?: number;
  xpPerMin?: number;
  lastHitsPerMin?: number;
  deaths?: number;
  kda?: number;
  heroDamagePerMin?: number;
  durationMinutes?: number;
};

export type DeathPhase = { label?: string; deathsPerMatch?: number; share?: number };

export type Lane = "SAFE_LANE" | "MID_LANE" | "OFF_LANE" | "JUNGLE" | "ROAMING" | "UNKNOWN";

export const LANE_LABELS: Record<Lane, string> = {
  SAFE_LANE: "Rota segura",
  MID_LANE: "Meio",
  OFF_LANE: "Rota difícil",
  JUNGLE: "Selva",
  ROAMING: "Roaming",
  UNKNOWN: "Desconhecida",
};

export type ItemUse = { itemId?: number; name?: string; matches?: number; meta?: boolean };

export type HeroItems = {
  heroId?: number;
  heroName?: string;
  matchesWithItems?: number;
  playerTop?: ItemUse[];
  metaTop?: string[];
  adherence?: number;
  missingMeta?: string[];
};

export type ItemTiming = { heroName?: string; itemName?: string; matches?: number; medianMinute?: number };

export type VersusLine = { heroId?: number; heroName?: string; games?: number; wins?: number };

export type PatternBucket = { label?: string; result?: WinLoss; deathsPerMatch?: number };

export type Patterns = {
  matches?: number;
  versus?: VersusLine[];
  byDuration?: PatternBucket[];
  afterWin?: WinLoss;
  afterLoss?: WinLoss;
  bySessionGame?: PatternBucket[];
  byPeriod?: PatternBucket[];
};

export type BenchmarkMetric =
  "GOLD_PER_MIN" | "XP_PER_MIN" | "LAST_HITS_PER_MIN" | "HERO_DAMAGE_PER_MIN" | "DEATHS_PER_MIN";

/** Mesmos nomes do backend (BenchmarkMetric); em mortes, percentil alto é ruim. */
export const BENCHMARKS: Record<BenchmarkMetric, { label: string; higherIsBetter: boolean }> = {
  GOLD_PER_MIN: { label: "Ouro/min", higherIsBetter: true },
  XP_PER_MIN: { label: "XP/min", higherIsBetter: true },
  LAST_HITS_PER_MIN: { label: "Last hits/min", higherIsBetter: true },
  HERO_DAMAGE_PER_MIN: { label: "Dano em heróis/min", higherIsBetter: true },
  DEATHS_PER_MIN: { label: "Mortes/min", higherIsBetter: false },
};

export type HeroBenchmark = {
  heroId?: number;
  name?: string;
  games?: number;
  metrics?: Partial<Record<BenchmarkMetric, { playerValue?: number; percentile?: number }>>;
};

export type MetaHero = {
  heroId?: number;
  name?: string;
  bracketWinRate?: number;
  bracketPickRate?: number;
  laneWinRate?: number | null;
  laneGames?: number;
  yourRecent?: WinLoss | null;
};

export type PatchMeta = {
  patch?: string | null;
  patchSince?: string | null;
  lane?: Lane | null;
  laneData?: boolean;
  topForPosition?: MetaHero[];
  yourHeroes?: MetaHero[];
  suggestions?: {
    heroId?: number;
    name?: string;
    bracketWinRate?: number;
    laneWinRate?: number | null;
    similarTo?: string | null;
    counters?: { enemyName?: string; games?: number; enemyWinRate?: number }[];
  }[];
};

export type XRayMetrics = {
  playerName?: string;
  rankTier?: number | null;
  collectedAt?: string;
  mainPosition?: string | null;
  recentWindow?: number;
  overview?: {
    allTime?: WinLoss;
    recent?: WinLoss;
    rankedRecent?: number;
    last30Days?: number;
  };
  heroes?: HeroLine[];
  heroPoolSize?: number;
  lanes?: { lane?: Lane; result?: WinLoss }[];
  laneCoverage?: number;
  items?: HeroItems[];
  patterns?: Patterns | null;
  benchmarks?: HeroBenchmark[];
  shareOnWinningMetaHeroes?: number;
  patchMeta?: PatchMeta | null;
  fundamentals?: { latest?: StatBlock; previous?: StatBlock };
  details?: {
    analyzedMatches?: number;
    lastHitsAt10?: number | null;
    deniesAt10?: number | null;
    laningByHero?: { heroName?: string; matches?: number; lastHitsAt10?: number }[];
    deathsByPhase?: DeathPhase[];
    secondsDeadPerMatch?: number;
    itemTimings?: ItemTiming[];
  };
};

export type Evolution = components["schemas"]["XRayEvolution"];
export type Change = components["schemas"]["Change"];

/** Lê o JSON das métricas sem confiar no formato: o que não for objeto vira vazio. */
export function lerMetricas(json: unknown): XRayMetrics {
  return json && typeof json === "object" && !Array.isArray(json) ? (json as XRayMetrics) : {};
}

/** Taxa de vitória de um recorte; null sem partidas. */
export function taxa(result: WinLoss | undefined): number | null {
  const games = result?.games ?? 0;
  return games > 0 ? (result?.wins ?? 0) / games : null;
}

/** Heróis do recorte recente, do mais jogado para o menos. */
export function heroisMaisJogados(m: XRayMetrics, limit = 3): HeroLine[] {
  return [...(m.heroes ?? [])]
    .filter((h) => (h.recent?.games ?? 0) > 0)
    .sort((a, b) => (b.recent?.games ?? 0) - (a.recent?.games ?? 0))
    .slice(0, limit);
}

/** Mudança de uma métrica geral (fora dos blocos por herói) desde o Raio-X comparado, pelo nome dela. */
export function mudanca(evolution: Evolution | undefined, label: string): Change | undefined {
  return evolution?.changes?.find((c) => c.label === label && !c.group?.endsWith("(média do jogador)"));
}

/** Quantas métricas melhoraram, pioraram ou ficaram iguais. */
export function placar(changes: Change[]) {
  return {
    melhorou: changes.filter((c) => c.trend === "IMPROVED").length,
    piorou: changes.filter((c) => c.trend === "WORSE").length,
    igual: changes.filter((c) => c.trend === "SAME").length,
  };
}

/** Agrupa as mudanças pelo bloco do relatório, na ordem em que vieram. */
export function porGrupo(changes: Change[]): { group: string; changes: Change[] }[] {
  const groups = new Map<string, Change[]>();
  for (const c of changes) {
    const key = c.group ?? "";
    groups.set(key, [...(groups.get(key) ?? []), c]);
  }
  return [...groups].map(([group, list]) => ({ group, changes: list }));
}

/** Heróis inimigos com pelo menos {@code minGames} partidas, dos piores para você aos melhores. */
export function contraQuem(m: XRayMetrics, minGames = 3): { piores: VersusLine[]; melhores: VersusLine[] } {
  const lista = (m.patterns?.versus ?? []).filter((v) => (v.games ?? 0) >= minGames);
  const rate = (v: VersusLine) => (v.wins ?? 0) / (v.games ?? 1);
  const ordenada = [...lista].sort((a, b) => rate(a) - rate(b) || (b.games ?? 0) - (a.games ?? 0));
  return {
    piores: ordenada.filter((v) => rate(v) < 0.5).slice(0, 5),
    melhores: ordenada
      .filter((v) => rate(v) > 0.5)
      .reverse()
      .slice(0, 5),
  };
}

/** Faixa do percentil, já virado para "maior é melhor" (em mortes, percentil baixo é bom). */
export function faixaPercentil(percentile: number, higherIsBetter: boolean) {
  const p = higherIsBetter ? percentile : 1 - percentile;
  if (p >= 0.75) return { nome: "Ouro", cor: "var(--gold)", p };
  if (p >= 0.5) return { nome: "Prata", cor: "#9aa3ad", p };
  if (p >= 0.25) return { nome: "Bronze", cor: "#b0703a", p };
  return { nome: "Abaixo", cor: "var(--bad)", p };
}
