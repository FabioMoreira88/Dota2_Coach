import type { components } from "@/lib/api/schema";

type Schemas = components["schemas"];
export type Position = NonNullable<Schemas["MeResponse"]["position"]>;
export type FocusMetric = NonNullable<Schemas["FocusGoalCheck"]["metric"]>;
export type GoalStatus = NonNullable<Schemas["FocusGoalCheck"]["status"]>;
export type ScoreArea = NonNullable<Schemas["AreaTrend"]["area"]>;

export const POSITIONS: Position[] = ["CARRY", "MID", "OFFLANE", "SOFT_SUPPORT", "HARD_SUPPORT"];

export const POSITION_LABELS: Record<Position, string> = {
  CARRY: "Carry (posição 1)",
  MID: "Meio (posição 2)",
  OFFLANE: "Offlane (posição 3)",
  SOFT_SUPPORT: "Suporte (posição 4)",
  HARD_SUPPORT: "Suporte (posição 5)",
};

type Unit = "PERCENT" | "NUMBER" | "SECONDS";

/** Mesmos nomes e unidades do backend (FocusMetric), para a tela falar igual ao relatório. */
export const METRICS: Record<FocusMetric, { label: string; higherIsBetter: boolean; unit: Unit }> = {
  WIN_RATE: { label: "Taxa de vitória", higherIsBetter: true, unit: "PERCENT" },
  GOLD_PER_MIN: { label: "Ouro por minuto", higherIsBetter: true, unit: "NUMBER" },
  XP_PER_MIN: { label: "XP por minuto", higherIsBetter: true, unit: "NUMBER" },
  LAST_HITS_PER_MIN: { label: "Last hits por minuto", higherIsBetter: true, unit: "NUMBER" },
  HERO_DAMAGE_PER_MIN: { label: "Dano em heróis por minuto", higherIsBetter: true, unit: "NUMBER" },
  DEATHS_PER_MATCH: { label: "Mortes por partida", higherIsBetter: false, unit: "NUMBER" },
  KDA: { label: "KDA", higherIsBetter: true, unit: "NUMBER" },
  LAST_HITS_AT_10: { label: "Last hits aos 10 min", higherIsBetter: true, unit: "NUMBER" },
  DENIES_AT_10: { label: "Denies aos 10 min", higherIsBetter: true, unit: "NUMBER" },
  DEATHS_0_10: { label: "Mortes de 0 a 10 min", higherIsBetter: false, unit: "NUMBER" },
  DEATHS_10_20: { label: "Mortes de 10 a 20 min", higherIsBetter: false, unit: "NUMBER" },
  DEATHS_20_30: { label: "Mortes de 20 a 30 min", higherIsBetter: false, unit: "NUMBER" },
  DEATHS_30_PLUS: { label: "Mortes depois dos 30 min", higherIsBetter: false, unit: "NUMBER" },
  SECONDS_DEAD: { label: "Tempo morto por partida", higherIsBetter: false, unit: "SECONDS" },
};

/** Mesmas palavras do relatório (FocusGoalCheck.Status). */
export const GOAL_STATUS: Record<GoalStatus, { label: string; tone: "good" | "bad" | "neutral" }> = {
  REACHED: { label: "atingiu a meta", tone: "good" },
  ADVANCED: { label: "avançou, ainda sem a meta", tone: "neutral" },
  SAME: { label: "igual", tone: "neutral" },
  WORSE: { label: "piorou", tone: "bad" },
  MISSED: { label: "não atingiu", tone: "bad" },
  NO_DATA: { label: "sem dados", tone: "neutral" },
  NOT_APPLICABLE: { label: "não se aplica", tone: "neutral" },
};

export const AREA_LABELS: Record<ScoreArea, string> = {
  LANE: "Rota",
  FIGHTS: "Lutas",
  ITEMS: "Itens",
  VISION: "Visão",
  SURVIVAL: "Sobrevivência",
};

const decimal = new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 1 });
const percent = new Intl.NumberFormat("pt-BR", { style: "percent", maximumFractionDigits: 1 });

export function formatMetric(value: number | undefined | null, metric: FocusMetric): string {
  if (value == null) {
    return "—";
  }
  switch (METRICS[metric].unit) {
    case "PERCENT":
      return percent.format(value);
    case "SECONDS": {
      const s = Math.round(value);
      return `${Math.floor(s / 60)}:${String(s % 60).padStart(2, "0")}`;
    }
    default:
      return decimal.format(value);
  }
}

export function formatDecimal(value: number | undefined | null): string {
  return value == null ? "—" : decimal.format(value);
}

const dateTime = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short", timeStyle: "short" });

export function formatDateTime(iso: string | undefined | null): string {
  return iso ? dateTime.format(new Date(iso)) : "—";
}
