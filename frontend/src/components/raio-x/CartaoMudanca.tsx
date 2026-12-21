import { diferenca, formatar, seta } from "@/lib/raio-x/formato";
import type { Change } from "@/lib/raio-x/metricas";
import { iconeDaMetrica } from "@/lib/raio-x/visual";
import { Contagem } from "./Animados";
import { Medalhao } from "./Icones";

const COR_TENDENCIA = {
  IMPROVED: "var(--good)",
  WORSE: "var(--bad)",
  SAME: "var(--muted)",
  NO_DATA: "var(--muted)",
} as const;

/**
 * Cartão de uma métrica que mudou: ícone, o valor de agora contando até o número, a diferença numa pílula colorida e
 * duas barras (antes e agora) que crescem ao abrir.
 */
export function CartaoMudanca({ change, atraso = 0 }: { change: Change; atraso?: number }) {
  const trend = change.trend ?? "NO_DATA";
  const cor = COR_TENDENCIA[trend];
  const antes = change.before ?? 0;
  const agora = change.after ?? 0;
  const max = Math.max(Math.abs(antes), Math.abs(agora), 0.0001) * 1.1;
  const d = diferenca(change);
  const fmt = (v: number | null | undefined) => formatar(v, change.format);
  return (
    <li
      className="surge card-edge relative flex flex-col gap-2 overflow-hidden rounded-lg border border-border bg-card p-3"
      style={{ animationDelay: `${atraso}ms` }}
      aria-label={`${change.label}: antes ${fmt(change.before)}, agora ${fmt(change.after)}`}
    >
      <span aria-hidden className="absolute inset-x-0 top-0 h-0.5" style={{ background: cor }} />
      <div className="flex items-center gap-2.5">
        <Medalhao tipo={iconeDaMetrica(change.label)} size={36} />
        <div className="min-w-0 flex-1">
          <p className="truncate text-xs text-muted" title={change.label}>
            {change.label}
          </p>
          <p className="font-display text-2xl leading-tight font-bold">
            <Contagem valor={change.after} formatar={fmt} />
          </p>
        </div>
        {d && (
          <span
            className="shrink-0 rounded-full px-2 py-0.5 text-xs font-bold tabular-nums"
            style={{ color: cor, background: `color-mix(in srgb, ${cor} 14%, transparent)` }}
          >
            {seta(change)} {trend === "SAME" ? "igual" : d}
          </span>
        )}
      </div>
      <div className="space-y-1" aria-hidden>
        <Barra rotulo="antes" texto={fmt(change.before)} fracao={Math.abs(antes) / max} cor="var(--muted)" />
        <Barra rotulo="agora" texto={fmt(change.after)} fracao={Math.abs(agora) / max} cor={cor} forte />
      </div>
    </li>
  );
}

function Barra({
  rotulo,
  texto,
  fracao,
  cor,
  forte,
}: {
  rotulo: string;
  texto: string;
  fracao: number;
  cor: string;
  forte?: boolean;
}) {
  return (
    <div className="flex items-center gap-2 text-[11px]">
      <span className="w-9 text-muted">{rotulo}</span>
      <div className="h-2 flex-1 overflow-hidden rounded-full bg-border/50">
        <div
          className="barra-cresce h-full rounded-full"
          style={{ width: `${Math.max(3, fracao * 100)}%`, background: cor, opacity: forte ? 1 : 0.55 }}
        />
      </div>
      <span className={`w-12 text-right tabular-nums ${forte ? "font-semibold" : "text-muted"}`}>{texto}</span>
    </div>
  );
}
