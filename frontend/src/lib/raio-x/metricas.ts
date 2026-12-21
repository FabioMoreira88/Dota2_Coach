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
  laneCoverage?: number;
  fundamentals?: { latest?: StatBlock; previous?: StatBlock };
  details?: {
    analyzedMatches?: number;
    lastHitsAt10?: number | null;
    deniesAt10?: number | null;
    deathsByPhase?: DeathPhase[];
    secondsDeadPerMatch?: number;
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
