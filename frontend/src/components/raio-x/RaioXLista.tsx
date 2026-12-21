"use client";

import Link from "next/link";
import { GerarRaioX } from "@/components/jobs/GerarRaioX";
import { HeroiIcone } from "@/components/jogo/Imagens";
import { Medalha } from "@/components/perfil/Medalha";
import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { useGameConstants } from "@/lib/api/constantes";
import { useXRays, type XRaySummary } from "@/lib/api/raio-x";
import { heroImage } from "@/lib/assets";
import { formatDateTime, POSITION_LABELS } from "@/lib/labels";
import { formatar } from "@/lib/raio-x/formato";
import { Anel } from "./Anel";
import { IconeMetrica, Medalhao } from "./Icones";

export function RaioXLista() {
  return <RequireMe>{() => <Lista />}</RequireMe>;
}

const DIA = 24 * 60 * 60 * 1000;

/** "hoje", "ontem", "há 5 dias", "há 3 semanas", "há 2 meses". */
export function haQuanto(iso: string | undefined, agora = Date.now()): string {
  if (!iso) return "";
  const dias = Math.floor((agora - new Date(iso).getTime()) / DIA);
  if (dias <= 0) return "hoje";
  if (dias === 1) return "ontem";
  if (dias < 14) return `há ${dias} dias`;
  if (dias < 60) return `há ${Math.round(dias / 7)} semanas`;
  return `há ${Math.round(dias / 30)} meses`;
}

function taxa(x: XRaySummary): number | null {
  const h = x.highlights;
  return h?.games ? (h.wins ?? 0) / h.games : null;
}

/**
 * Lista dos Raio-X como linha do tempo: o mais recente em destaque com o retrato do herói mais jogado ao fundo, e cada
 * Raio-X com os heróis mais jogados, o anel de vitórias, KDA, ouro por minuto e a medalha. Entre um e outro, quanto a
 * taxa de vitória mudou.
 */
function Lista() {
  const xRays = useXRays(true);
  return (
    <section className="space-y-6">
      <header className="flex flex-wrap items-end justify-between gap-3">
        <div className="flex items-center gap-3">
          <Medalhao tipo="raiox" size={48} />
          <div>
            <h1 className="text-2xl font-semibold">Seus Raio-X</h1>
            <p className="text-sm text-muted">
              {xRays.data?.length
                ? `${xRays.data.length} Raio-X · do mais recente para o mais antigo`
                : "Uma foto das suas partidas recentes, com o que mudou desde a anterior."}
            </p>
          </div>
        </div>
      </header>
      {xRays.isPending ? (
        <ul className="space-y-3" aria-busy>
          {[0, 1, 2].map((i) => (
            <li key={i} className="h-28 animate-pulse rounded-lg border border-border bg-card" />
          ))}
        </ul>
      ) : xRays.isError ? (
        <p role="alert">{SERVER_ERROR}</p>
      ) : xRays.data.length === 0 ? (
        <div className="grid gap-6 lg:grid-cols-2">
          <div className="card-edge flex items-center gap-4 rounded-lg border border-border bg-card p-5">
            <Medalhao tipo="raiox" size={72} />
            <p className="text-sm text-muted">
              Você ainda não tem Raio-X. Ele lê suas partidas recentes e mostra heróis, rotas, itens e o meta do patch.
            </p>
          </div>
          <GerarRaioX first />
        </div>
      ) : (
        <ol className="relative space-y-4 before:absolute before:top-4 before:bottom-4 before:left-[19px] before:w-0.5 before:bg-border sm:before:left-[27px]">
          {xRays.data.map((x, i) => (
            <Item key={x.id} x={x} anterior={xRays.data[i + 1]} destaque={i === 0} indice={i} />
          ))}
        </ol>
      )}
    </section>
  );
}

function Item({
  x,
  anterior,
  destaque,
  indice,
}: {
  x: XRaySummary;
  anterior?: XRaySummary;
  destaque: boolean;
  indice: number;
}) {
  const constants = useGameConstants();
  const h = x.highlights;
  const herois = h?.topHeroIds ?? [];
  const principal = constants.data?.hero(herois[0]);
  const fundo = destaque && principal?.key ? heroImage(principal.key)[0] : null;
  const t = taxa(x);
  const tAnterior = anterior ? taxa(anterior) : null;
  const mudou = t != null && tAnterior != null ? t - tAnterior : null;
  return (
    <li className="surge relative pl-12 sm:pl-16" style={{ animationDelay: `${indice * 80}ms` }}>
      <span
        aria-hidden
        className={`absolute top-6 left-[8px] flex h-6 w-6 items-center justify-center rounded-full border-2 sm:left-[16px] ${
          destaque ? "pulsar border-gold bg-gold" : "border-border bg-card"
        }`}
      >
        {x.diagnosed && <span className={`h-2 w-2 rounded-full ${destaque ? "bg-card" : "bg-good"}`} />}
      </span>
      <Link
        href={`/raio-x/${x.id}`}
        className={`group card-edge relative block overflow-hidden rounded-lg border bg-card transition hover:-translate-y-0.5 hover:border-gold/60 ${
          destaque ? "border-gold/50" : "border-border"
        }`}
      >
        {fundo && (
          <div
            aria-hidden
            className="banner-raiox-fundo absolute inset-0 bg-cover bg-center"
            style={{ backgroundImage: `url(${fundo})` }}
          />
        )}
        <div className={`relative flex flex-wrap items-center gap-4 ${destaque ? "p-5" : "p-4"}`}>
          {herois.length > 0 && (
            <div className="flex -space-x-3" aria-label="Heróis mais jogados">
              {herois.map((id, j) => (
                <span
                  key={id}
                  className="overflow-hidden rounded-full border-2 border-card shadow"
                  style={{ zIndex: 3 - j }}
                >
                  <HeroiIcone hero={id} size={destaque ? 52 : 40} />
                </span>
              ))}
            </div>
          )}
          <div className="min-w-[13rem] flex-1">
            {destaque && <p className="text-xs font-semibold tracking-[0.2em] text-gold uppercase">Mais recente</p>}
            <p className={`font-display font-bold ${destaque ? "text-2xl" : "text-lg"}`}>
              {formatDateTime(x.collectedAt)}
            </p>
            <p className="text-sm text-muted">
              {haQuanto(x.collectedAt)} · {x.position ? POSITION_LABELS[x.position] : "posição não informada"} ·{" "}
              {x.recentWindow ?? "—"} partidas
            </p>
            <div className="mt-2 flex flex-wrap gap-2 text-xs">
              {x.diagnosed ? (
                <span className="inline-flex items-center gap-1 rounded-full bg-[color-mix(in_srgb,var(--good)_14%,transparent)] px-2 py-0.5 font-semibold text-good">
                  <IconeMetrica tipo="alvo" size={14} /> com diagnóstico
                </span>
              ) : (
                <span className="rounded-full bg-border/50 px-2 py-0.5 text-muted">sem diagnóstico</span>
              )}
              {mudou != null && Math.abs(mudou) >= 0.005 && (
                <span
                  className={`rounded-full px-2 py-0.5 font-semibold ${mudou > 0 ? "text-good" : "text-bad"}`}
                  style={{
                    background: `color-mix(in srgb, ${mudou > 0 ? "var(--good)" : "var(--bad)"} 14%, transparent)`,
                  }}
                >
                  {mudou > 0 ? "▲" : "▼"} {formatar(Math.abs(mudou) * 100, "DECIMAL")} p.p. de vitória
                </span>
              )}
            </div>
          </div>
          <div className="ml-auto flex items-center gap-4">
            {t != null && <Anel valor={t} size={destaque ? 64 : 52} rotulo="Vitórias no recorte" />}
            {h?.kda != null && <Numero icone="kda" valor={formatar(h.kda, "DECIMAL")} rotulo="KDA" />}
            {h?.goldPerMin != null && (
              <Numero icone="ouro" valor={formatar(Math.round(h.goldPerMin), "DECIMAL")} rotulo="ouro/min" />
            )}
            {h?.rankTier != null && <Medalha rankTier={h.rankTier} size={destaque ? 56 : 44} />}
            <span aria-hidden className="text-xl text-muted transition group-hover:translate-x-1 group-hover:text-gold">
              →
            </span>
          </div>
        </div>
      </Link>
    </li>
  );
}

function Numero({ icone, valor, rotulo }: { icone: "kda" | "ouro"; valor: string; rotulo: string }) {
  return (
    <span className="hidden flex-col items-center sm:flex">
      <span className="flex items-center gap-1 font-display text-lg font-bold">
        <IconeMetrica tipo={icone} size={18} />
        {valor}
      </span>
      <span className="text-[11px] text-muted">{rotulo}</span>
    </span>
  );
}
