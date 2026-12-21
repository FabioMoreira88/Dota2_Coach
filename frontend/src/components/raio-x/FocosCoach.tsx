import { Badge } from "@/components/ui/Badge";
import { Card } from "@/components/ui/Card";
import { Markdown } from "@/components/ui/Markdown";
import type { XRayDetail } from "@/lib/api/raio-x";
import { formatDateTime, GOAL_STATUS, METRICS } from "@/lib/labels";
import { dividirDiagnostico } from "@/lib/raio-x/diagnostico";
import { separarExercicio } from "@/lib/raio-x/exercicio";
import { iconeDaMetrica, secoesCoach, type TipoIcone } from "@/lib/raio-x/visual";
import { HeroiIcone } from "@/components/jogo/Imagens";
import { BarraMeta } from "./BarraMeta";
import { IconeMetrica, Medalhao } from "./Icones";
import { ConteudoCoach, TextoCoach } from "./TextoCoach";

/**
 * Aba Focos do coach: como foram as metas anteriores (conferidas pelo app), um cartão por foco novo com a régua da
 * meta, o texto do coach e o exercício em destaque, e o ponto forte no fim.
 */
export function FocosCoach({ detail }: { detail: XRayDetail }) {
  const diagnosis = detail.diagnosis;
  const anteriores = detail.previousGoals ?? [];
  const partes = dividirDiagnostico(diagnosis?.text);
  const goals = diagnosis?.goals ?? [];
  const ordinais = new Set<number>([
    ...goals.map((g) => g.ordinal).filter((o): o is number => o != null),
    ...partes.focos.map((f) => f.ordinal),
  ]);

  return (
    <div className="space-y-6">
      {anteriores.length > 0 && (
        <Card title="Como foram seus focos">
          <ul className="grid gap-4 md:grid-cols-2">
            {anteriores.map((g) => {
              const status = g.status ? GOAL_STATUS[g.status] : undefined;
              return (
                <li key={`${g.ordinal}-${g.metric}`} className="space-y-2 rounded-md border border-border p-3">
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <span className="font-medium">
                      {g.ordinal}. {g.title}
                    </span>
                    {status && <Badge tone={status.tone}>{status.label}</Badge>}
                  </div>
                  {g.metric && (
                    <>
                      <p className="flex items-center gap-2 text-xs text-muted">
                        <IconeMetrica tipo={iconeDaMetrica(METRICS[g.metric].label)} size={18} />
                        {METRICS[g.metric].label}
                        {g.heroName && <HeroiNome nome={g.heroName} />}
                      </p>
                      <BarraMeta metric={g.metric} baseline={g.baseline} current={g.current} target={g.target ?? 0} />
                    </>
                  )}
                </li>
              );
            })}
          </ul>
          {partes.abertura && (
            <div className="mt-4 border-t border-border pt-4">
              <Markdown realcarNumeros>{partes.abertura.replace(/^##\s*Como foram seus focos\s*/i, "")}</Markdown>
            </div>
          )}
        </Card>
      )}

      {!diagnosis ? (
        <Card title="Focos do coach">
          <p className="text-sm text-muted">
            Este Raio-X foi gerado sem diagnóstico. Gere um Raio-X com diagnóstico para receber até 3 focos com metas.
          </p>
        </Card>
      ) : (
        <>
          {anteriores.length === 0 && partes.abertura && (
            <Card title="Diagnóstico do coach">
              <Markdown realcarNumeros>{partes.abertura}</Markdown>
            </Card>
          )}
          {[...ordinais]
            .sort((a, b) => a - b)
            .map((ordinal) => {
              const goal = goals.find((g) => g.ordinal === ordinal);
              const texto = partes.focos.find((f) => f.ordinal === ordinal);
              const { texto: corpo, exercicio } = separarExercicio(texto?.texto ?? "");
              return (
                <section
                  key={ordinal}
                  className="foco card-edge overflow-hidden rounded-lg border border-border bg-card"
                  aria-label={`Foco ${ordinal}`}
                >
                  <div className="flex items-center gap-3 border-b border-border bg-[color-mix(in_srgb,var(--accent)_8%,transparent)] px-4 py-3">
                    <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-accent font-display text-lg font-bold text-white">
                      {ordinal}
                    </span>
                    <h3 className="text-lg font-semibold">{goal?.title ?? texto?.titulo}</h3>
                  </div>
                  <div className="space-y-4 p-4">
                    {goal?.metric && (
                      <div className="space-y-1">
                        <p className="flex items-center gap-2 text-xs font-semibold tracking-wider text-gold uppercase">
                          <IconeMetrica tipo={iconeDaMetrica(goal.metricLabel)} size={18} />
                          Meta para o próximo Raio-X · {goal.metricLabel}
                          {goal.heroName && <HeroiNome nome={goal.heroName} />}
                        </p>
                        <BarraMeta metric={goal.metric} current={goal.baseline} target={goal.target ?? 0} />
                      </div>
                    )}
                    {corpo && <TextoCoach texto={corpo} />}
                    {exercicio && (
                      <div className="flex gap-3 rounded-md border border-gold/60 bg-[color-mix(in_srgb,var(--gold)_10%,transparent)] p-3">
                        <Medalhao tipo="alvo" size={34} />
                        <div>
                          <p className="text-xs font-semibold tracking-wider text-gold uppercase">
                            Exercício para as próximas partidas
                          </p>
                          <Markdown>{exercicio}</Markdown>
                        </div>
                      </div>
                    )}
                  </div>
                </section>
              );
            })}
          {partes.fechamento && <Fechamento texto={partes.fechamento} />}
          <p className="text-xs text-muted">Diagnóstico gerado em {formatDateTime(diagnosis.generatedAt)}.</p>
        </>
      )}
    </div>
  );
}

/** Ícone e cor de cada seção do fim do diagnóstico, pelo título. */
function estiloSecao(titulo: string | null): { icone: TipoIcone; cor: string } {
  const t = titulo ?? "";
  if (/ponto forte|acerto|bom/i.test(t)) return { icone: "xp", cor: "var(--good)" };
  if (/padr/i.test(t)) return { icone: "grafico", cor: "var(--gold)" };
  if (/pool|patch|meta|her[óo]i/i.test(t)) return { icone: "vitoria", cor: "var(--accent)" };
  return { icone: "grafico", cor: "var(--border)" };
}

/** O fim do diagnóstico (padrões, pool e patch, ponto forte): um cartão por seção, com o conteúdo em visual. */
function Fechamento({ texto }: { texto: string }) {
  return (
    <>
      {secoesCoach(texto).map((s, i) => {
        const titulo = s.titulo ?? "Ponto forte";
        const e = estiloSecao(titulo);
        return (
          <section
            key={i}
            className="card-edge rounded-lg border bg-card p-4"
            style={{ borderColor: `color-mix(in srgb, ${e.cor} 60%, transparent)` }}
            aria-label={titulo}
          >
            <h3 className="mb-3 flex items-center gap-2.5 text-lg font-semibold">
              <Medalhao tipo={e.icone} size={36} cor={e.cor} />
              {titulo}
            </h3>
            <ConteudoCoach texto={s.texto} />
          </section>
        );
      })}
    </>
  );
}

/** Nome do herói com o rosto ao lado, para quem ainda não associa um ao outro. */
function HeroiNome({ nome }: { nome: string }) {
  return (
    <span className="inline-flex items-center gap-1 normal-case">
      <HeroiIcone hero={nome} size={18} />
      {nome}
    </span>
  );
}
