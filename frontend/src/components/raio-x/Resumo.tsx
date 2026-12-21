"use client";

import { HeroiRetrato } from "@/components/jogo/Imagens";
import { MedidorVitorias } from "@/components/painel/MedidorVitorias";
import { Card } from "@/components/ui/Card";
import type { XRayDetail } from "@/lib/api/raio-x";
import { formatDateTime } from "@/lib/labels";
import { diferenca, formatar, seta, TENDENCIA } from "@/lib/raio-x/formato";
import {
  type Change,
  heroisMaisJogados,
  mudanca,
  placar,
  porGrupo,
  taxa,
  type XRayMetrics,
} from "@/lib/raio-x/metricas";

/** Aba Resumo: os números grandes, o que mudou desde o último Raio-X, os heróis mais jogados e os focos atuais. */
export function Resumo({
  detail,
  metrics,
  irParaFocos,
}: {
  detail: XRayDetail;
  metrics: XRayMetrics;
  irParaFocos?: () => void;
}) {
  const evolution = detail.evolution;
  const recent = metrics.overview?.recent;
  const latest = metrics.fundamentals?.latest;
  const n = latest?.matches ?? 0;
  const goals = detail.diagnosis?.goals ?? [];

  return (
    <div className="space-y-6">
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <section className="card-edge flex flex-col justify-between gap-2 rounded-lg border border-border bg-card p-4">
          <h3 className="text-xs font-semibold tracking-wider text-muted uppercase">
            Vitórias nas últimas {recent?.games ?? 0}
          </h3>
          {recent?.games ? (
            <MedidorVitorias wins={recent.wins ?? 0} losses={(recent.games ?? 0) - (recent.wins ?? 0)} size={64} />
          ) : (
            <p className="text-sm text-muted">Sem partidas no recorte.</p>
          )}
          <Variacao change={mudanca(evolution, "Taxa de vitória")} />
        </section>
        <Numero
          titulo="KDA"
          valor={formatar(n ? latest?.kda : null, "DECIMAL")}
          detalhe={`média das últimas ${n} partidas`}
          change={mudanca(evolution, "KDA")}
        />
        <Numero
          titulo="Ouro por minuto"
          valor={formatar(n ? latest?.goldPerMin : null, "DECIMAL")}
          detalhe={`média das últimas ${n} partidas`}
          change={mudanca(evolution, "Ouro por minuto")}
        />
        <Numero
          titulo="Last hits aos 10 min"
          valor={formatar(metrics.details?.lastHitsAt10, "DECIMAL")}
          detalhe={`${metrics.details?.analyzedMatches ?? 0} partidas com replay analisado`}
          change={mudanca(evolution, "Last hits aos 10 min")}
        />
      </div>

      <Evolucao detail={detail} />

      <div className="grid gap-6 lg:grid-cols-2">
        <Card title="Heróis mais jogados">
          <HeroisDestaque metrics={metrics} />
        </Card>
        <Card
          title="Seus focos agora"
          action={
            goals.length > 0 && irParaFocos ? (
              <button type="button" onClick={irParaFocos} className="nao-imprimir text-sm text-gold hover:underline">
                Ver os focos →
              </button>
            ) : null
          }
        >
          {goals.length === 0 ? (
            <p className="text-sm text-muted">
              {detail.diagnosis ? "O coach não trouxe metas medíveis." : "Este Raio-X foi gerado sem diagnóstico."}
            </p>
          ) : (
            <ol className="space-y-2">
              {goals.map((g) => (
                <li key={`${g.ordinal}-${g.metric}`} className="flex items-start gap-3">
                  <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-accent font-display text-sm font-bold text-white">
                    {g.ordinal}
                  </span>
                  <span className="pt-0.5 font-medium">{g.title}</span>
                </li>
              ))}
            </ol>
          )}
        </Card>
      </div>
    </div>
  );
}

function Numero({
  titulo,
  valor,
  detalhe,
  change,
}: {
  titulo: string;
  valor: string;
  detalhe: string;
  change?: Change;
}) {
  return (
    <section className="card-edge flex flex-col justify-between gap-1 rounded-lg border border-border bg-card p-4">
      <h3 className="text-xs font-semibold tracking-wider text-muted uppercase">{titulo}</h3>
      <p className="font-display text-3xl font-bold tabular-nums">{valor}</p>
      <p className="text-xs text-muted">{detalhe}</p>
      <Variacao change={change} />
    </section>
  );
}

/** Seta e diferença em relação ao Raio-X comparado. */
function Variacao({ change }: { change?: Change }) {
  if (!change || !change.trend || change.trend === "NO_DATA") {
    return <p className="text-xs text-muted">Sem comparação anterior.</p>;
  }
  const t = TENDENCIA[change.trend];
  const d = diferenca(change);
  return (
    <p className={`text-sm font-semibold ${t.classe}`}>
      {seta(change)} {d ?? t.texto}{" "}
      <span className="font-normal text-muted">
        ({t.texto}; antes {formatar(change.before, change.format)})
      </span>
    </p>
  );
}

function Evolucao({ detail }: { detail: XRayDetail }) {
  const evolution = detail.evolution;
  if (!evolution) {
    return (
      <Card title="Desde o último Raio-X">
        <p className="text-sm text-muted">Este é o primeiro Raio-X da conta. O próximo já mostra o que mudou.</p>
      </Card>
    );
  }
  const changes = (evolution.changes ?? []).filter(
    (c) => !c.group?.endsWith("(média do jogador)") && c.trend !== "NO_DATA",
  );
  const p = placar(changes);
  const poucas = (evolution.newMatches ?? 0) < (evolution.recentWindow ?? 0);
  return (
    <Card title={evolution.sinceDiagnosis ? "Desde o último diagnóstico" : "Desde o último Raio-X"}>
      <p className="mb-3 text-sm text-muted">
        Comparado com o Raio-X de {formatDateTime(evolution.previousAt)} · {evolution.newMatches ?? 0} partidas novas
        {poucas ? " (o recorte ainda mistura partidas antigas, então as mudanças são um sinal, não uma conclusão)" : ""}
      </p>
      <div className="mb-4 flex flex-wrap gap-2">
        <Contador valor={p.melhorou} texto="melhoraram" classe="border-good text-good" />
        <Contador valor={p.piorou} texto="pioraram" classe="border-bad text-bad" />
        <Contador valor={p.igual} texto="ficaram iguais" classe="border-border text-muted" />
      </div>
      <div className="gap-6 md:columns-2">
        {porGrupo(changes).map((g) => (
          <div key={g.group} className="mb-4 break-inside-avoid">
            <h3 className="mb-1 text-xs font-semibold tracking-wider text-gold uppercase">{g.group}</h3>
            <ul className="divide-y divide-border text-sm">
              {g.changes.map((c) => {
                const t = TENDENCIA[c.trend ?? "NO_DATA"];
                return (
                  <li key={c.label} className="flex items-center justify-between gap-3 py-1.5">
                    <span>{c.label}</span>
                    <span className="flex items-center gap-2 tabular-nums">
                      <span className="text-muted">{formatar(c.before, c.format)}</span>
                      <span className="text-muted">→</span>
                      <strong>{formatar(c.after, c.format)}</strong>
                      <span className={`w-20 text-right text-xs font-semibold ${t.classe}`} title={t.texto}>
                        {seta(c)} {diferenca(c)}
                      </span>
                    </span>
                  </li>
                );
              })}
            </ul>
          </div>
        ))}
      </div>
    </Card>
  );
}

function Contador({ valor, texto, classe }: { valor: number; texto: string; classe: string }) {
  return (
    <span className={`rounded-full border px-3 py-1 text-sm ${classe}`}>
      <strong className="tabular-nums">{valor}</strong> {texto}
    </span>
  );
}

function HeroisDestaque({ metrics }: { metrics: XRayMetrics }) {
  const herois = heroisMaisJogados(metrics, 3);
  if (herois.length === 0) {
    return <p className="text-sm text-muted">Sem partidas recentes.</p>;
  }
  return (
    <ul className="grid grid-cols-3 gap-3">
      {herois.map((h) => {
        const t = taxa(h.recent);
        const boa = t != null && t >= 0.5;
        return (
          <li key={h.heroId ?? h.name} className="space-y-1 text-center">
            <div className={`overflow-hidden rounded border-2 ${boa ? "border-good" : "border-bad"}`} title={h.name}>
              <HeroiRetrato hero={h.heroId ?? h.name} width={128} />
            </div>
            <p className="truncate text-sm font-medium">{h.name}</p>
            <p className="text-xs text-muted">
              {h.recent?.games} partidas ·{" "}
              <span className={boa ? "text-good" : "text-bad"}>{formatar(t, "PERCENT")}</span>
            </p>
          </li>
        );
      })}
    </ul>
  );
}
