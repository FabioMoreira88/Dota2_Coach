"use client";

import { HeroiRetrato } from "@/components/jogo/Imagens";
import { MedidorVitorias } from "@/components/painel/MedidorVitorias";
import { Card } from "@/components/ui/Card";
import type { XRayDetail } from "@/lib/api/raio-x";
import { formatDateTime } from "@/lib/labels";
import { diferenca, formatar, seta, TENDENCIA } from "@/lib/raio-x/formato";
import { iconeDaMetrica } from "@/lib/raio-x/visual";
import { Contagem } from "./Animados";
import { CartaoMudanca } from "./CartaoMudanca";
import { IconeMetrica, Medalhao } from "./Icones";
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
          valor={n ? latest?.kda : null}
          detalhe={`média das últimas ${n} partidas`}
          change={mudanca(evolution, "KDA")}
        />
        <Numero
          titulo="Ouro por minuto"
          valor={n ? latest?.goldPerMin : null}
          detalhe={`média das últimas ${n} partidas`}
          change={mudanca(evolution, "Ouro por minuto")}
        />
        <Numero
          titulo="Last hits aos 10 min"
          valor={metrics.details?.lastHitsAt10}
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
  valor: number | null | undefined;
  detalhe: string;
  change?: Change;
}) {
  return (
    <section className="card-edge flex flex-col justify-between gap-1 rounded-lg border border-border bg-card p-4">
      <div className="flex items-center justify-between gap-2">
        <h3 className="text-xs font-semibold tracking-wider text-muted uppercase">{titulo}</h3>
        <Medalhao tipo={iconeDaMetrica(titulo)} size={34} />
      </div>
      <p className="font-display text-3xl font-bold">
        <Contagem valor={valor} formatar={(v) => formatar(v, "DECIMAL")} />
      </p>
      <p className="text-xs text-muted">{detalhe}</p>
      <Variacao change={change} />
    </section>
  );
}

/** Pílula com a seta e a diferença em relação ao Raio-X comparado, e o valor de antes. */
function Variacao({ change }: { change?: Change }) {
  if (!change || !change.trend || change.trend === "NO_DATA") {
    return <p className="text-xs text-muted">Sem comparação anterior.</p>;
  }
  const t = TENDENCIA[change.trend];
  const d = diferenca(change);
  return (
    <p className="flex flex-wrap items-center gap-2 text-xs" title={t.texto}>
      <span className={`rounded-full bg-border/50 px-2 py-0.5 font-bold tabular-nums ${t.classe}`}>
        {seta(change)} {change.trend === "SAME" ? "igual" : (d ?? t.texto)}
      </span>
      <span className="text-muted">antes {formatar(change.before, change.format)}</span>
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
      <p className="mb-3 text-xs text-muted">
        Comparado com {formatDateTime(evolution.previousAt)} · {evolution.newMatches ?? 0} partidas novas
        {poucas ? " · ainda mistura partidas antigas, é um sinal e não uma conclusão" : ""}
      </p>
      <Placar melhorou={p.melhorou} igual={p.igual} piorou={p.piorou} />
      <div className="mt-5 space-y-5">
        {porGrupo(changes).map((g) => (
          <section key={g.group} aria-label={g.group}>
            <h3 className="mb-2 flex items-center gap-2 text-xs font-semibold tracking-wider text-gold uppercase">
              <IconeMetrica tipo={iconeDoGrupo(g.group)} size={18} />
              {g.group}
            </h3>
            <ul className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
              {g.changes.map((c, i) => (
                <CartaoMudanca key={c.label} change={c} atraso={i * 80} />
              ))}
            </ul>
          </section>
        ))}
      </div>
    </Card>
  );
}

function iconeDoGrupo(grupo: string | undefined) {
  if (/replay/i.test(grupo ?? "")) return "partidas" as const;
  if (/fundamento/i.test(grupo ?? "")) return "grafico" as const;
  return "vitoria" as const;
}

/** Barra única dividida em melhorou, igual e piorou, com a contagem em cada pedaço. */
function Placar({ melhorou, igual, piorou }: { melhorou: number; igual: number; piorou: number }) {
  const total = melhorou + igual + piorou;
  if (total === 0) return null;
  const partes = [
    { n: melhorou, texto: "melhoraram", cor: "var(--good)", simbolo: "▲" },
    { n: igual, texto: "iguais", cor: "var(--muted)", simbolo: "●" },
    { n: piorou, texto: "pioraram", cor: "var(--bad)", simbolo: "▼" },
  ].filter((x) => x.n > 0);
  return (
    <div className="space-y-1.5">
      <div
        className="barra-cresce flex h-7 gap-0.5 overflow-hidden rounded-full"
        role="img"
        aria-label={`${melhorou} melhoraram, ${igual} ficaram iguais, ${piorou} pioraram`}
      >
        {partes.map((x) => (
          <span
            key={x.texto}
            className="flex items-center justify-center text-xs font-bold text-white"
            style={{ flex: x.n, background: x.cor }}
          >
            {x.simbolo} {x.n}
          </span>
        ))}
      </div>
      <div className="flex flex-wrap gap-x-4 text-xs text-muted">
        {partes.map((x) => (
          <span key={x.texto} className="flex items-center gap-1.5">
            <span className="inline-block h-2.5 w-2.5 rounded-full" style={{ background: x.cor }} />
            <strong className="tabular-nums">{x.n}</strong> {x.texto}
          </span>
        ))}
      </div>
    </div>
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
