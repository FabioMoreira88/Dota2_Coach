import type { Change } from "./metricas";

const decimal = new Intl.NumberFormat("pt-BR", { maximumFractionDigits: 1 });
const percent = new Intl.NumberFormat("pt-BR", { style: "percent", maximumFractionDigits: 1 });

type Formato = NonNullable<Change["format"]>;

/** Mostra um número no formato da comparação do backend (percentual, decimal ou segundos em m:ss). */
export function formatar(value: number | null | undefined, format: Formato | undefined): string {
  if (value == null) {
    return "—";
  }
  switch (format) {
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

/** Diferença com sinal, no mesmo formato (pontos percentuais para percentuais). */
export function diferenca(change: Change): string | null {
  if (change.before == null || change.after == null) {
    return null;
  }
  const d = change.after - change.before;
  const sinal = d > 0 ? "+" : d < 0 ? "−" : "±";
  const abs = Math.abs(d);
  if (change.format === "PERCENT") {
    return `${sinal}${decimal.format(abs * 100)} p.p.`;
  }
  return `${sinal}${formatar(abs, change.format)}`;
}

/** Cor de uma tendência, no padrão do app: verde melhorou, vermelho piorou, neutro igual. */
export const TENDENCIA = {
  IMPROVED: { classe: "text-good", texto: "melhorou" },
  WORSE: { classe: "text-bad", texto: "piorou" },
  SAME: { classe: "text-muted", texto: "igual" },
  NO_DATA: { classe: "text-muted", texto: "sem dados" },
} as const;

/**
 * Seta pela direção do número (subiu ou desceu); a cor é que diz se foi bom. Mortes que caem aparecem com seta para
 * baixo e em verde. Igual vira um ponto.
 */
export function seta(change: Change): string {
  if (change.trend === "SAME") return "●";
  if (change.before == null || change.after == null) return "";
  return change.after > change.before ? "▲" : change.after < change.before ? "▼" : "●";
}
