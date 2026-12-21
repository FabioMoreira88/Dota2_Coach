import Link from "next/link";
import { HeroiIcone } from "@/components/jogo/Imagens";
import { Anel } from "@/components/raio-x/Anel";
import { BarraMeta } from "@/components/raio-x/BarraMeta";
import { IconeMetrica } from "@/components/raio-x/Icones";
import { Card } from "@/components/ui/Card";
import type { Painel } from "@/lib/api/me";
import { formatDateTime, GOAL_STATUS, METRICS } from "@/lib/labels";
import { iconeDaMetrica } from "@/lib/raio-x/visual";

type Goal = NonNullable<Painel["goals"]>[number];

const COR_STATUS: Record<string, { cor: string; simbolo: string }> = {
  REACHED: { cor: "var(--good)", simbolo: "✓" },
  ADVANCED: { cor: "var(--gold)", simbolo: "↗" },
  SAME: { cor: "var(--muted)", simbolo: "=" },
  WORSE: { cor: "var(--bad)", simbolo: "↘" },
  MISSED: { cor: "var(--bad)", simbolo: "✗" },
};

/** Quanto do caminho entre o "antes" e a meta já foi feito (0 a 1), na direção boa da métrica. */
export function caminhoAteMeta(g: Goal): number | null {
  if (g.baseline == null || g.current == null || g.target == null || g.target === g.baseline) return null;
  return Math.max(0, Math.min(1, (g.current - g.baseline) / (g.target - g.baseline)));
}

/**
 * Metas dos focos do último diagnóstico, conferidas com o Raio-X mais recente: um cartão por foco com o número na cor
 * da situação, o anel de quanto do caminho até a meta já foi feito e a régua antes, agora e meta.
 */
export function Focos({ painel }: { painel: Painel }) {
  const goals = painel.goals ?? [];
  return (
    <Card
      title="Seus focos"
      action={
        painel.latestXRay?.id != null && goals.length > 0 ? (
          <Link href={`/raio-x/${painel.latestXRay.id}`} className="text-sm text-gold hover:underline">
            Ver no Raio-X →
          </Link>
        ) : null
      }
    >
      {!painel.diagnosedAt ? (
        <p className="text-sm text-muted">
          Ainda não há diagnóstico do coach. Ele sai junto com um Raio-X gerado com diagnóstico e traz até 3 focos com
          metas.
        </p>
      ) : goals.length === 0 ? (
        <p className="text-sm text-muted">O último diagnóstico não trouxe metas que o app consiga medir.</p>
      ) : (
        <>
          <ol className="grid gap-3 md:grid-cols-2 xl:grid-cols-3">
            {goals.map((g, i) => (
              <CartaoFoco key={`${g.ordinal}-${g.metric}-${g.heroName ?? ""}`} g={g} atraso={i * 100} />
            ))}
          </ol>
          <p className="mt-3 text-xs text-muted">Diagnóstico de {formatDateTime(painel.diagnosedAt)}.</p>
        </>
      )}
    </Card>
  );
}

function CartaoFoco({ g, atraso }: { g: Goal; atraso: number }) {
  const metric = g.metric ? METRICS[g.metric] : undefined;
  const status = g.status ? GOAL_STATUS[g.status] : undefined;
  const visual = (g.status && COR_STATUS[g.status]) ?? { cor: "var(--muted)", simbolo: "·" };
  const caminho = caminhoAteMeta(g);
  return (
    <li
      className="surge card-edge relative flex flex-col gap-3 overflow-hidden rounded-lg border border-border bg-card p-3"
      style={{ animationDelay: `${atraso}ms` }}
    >
      <span aria-hidden className="absolute inset-x-0 top-0 h-1" style={{ background: visual.cor }} />
      <div className="flex items-start gap-3">
        <span
          className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full font-display text-lg font-bold text-white"
          style={{ background: visual.cor }}
          aria-label={`Foco ${g.ordinal}`}
        >
          {g.ordinal}
        </span>
        <div className="min-w-0 flex-1">
          <p className="leading-tight font-semibold">{g.title}</p>
          {status && (
            <span
              className="mt-1 inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-xs font-bold"
              style={{ color: visual.cor, background: `color-mix(in srgb, ${visual.cor} 14%, transparent)` }}
            >
              <span aria-hidden>{visual.simbolo}</span>
              {status.label}
            </span>
          )}
        </div>
        {caminho != null && (
          <div className="flex shrink-0 flex-col items-center">
            <Anel valor={caminho} size={56} bom={1} rotulo="Caminho até a meta" cor={visual.cor} />
            <span className="text-[10px] text-muted">da meta</span>
          </div>
        )}
      </div>
      {metric && g.metric && (
        <div className="space-y-1.5">
          <p className="flex items-center gap-1.5 text-xs text-muted">
            <IconeMetrica tipo={iconeDaMetrica(metric.label)} size={16} />
            {metric.label}
            {g.heroName && (
              <span className="inline-flex items-center gap-1">
                · <HeroiIcone hero={g.heroName} size={18} /> {g.heroName}
              </span>
            )}
          </p>
          <BarraMeta metric={g.metric} baseline={g.baseline} current={g.current} target={g.target ?? 0} />
        </div>
      )}
    </li>
  );
}
