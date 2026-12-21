"use client";

import Link from "next/link";
import type { ReactNode } from "react";
import { Medalha } from "@/components/perfil/Medalha";
import { useGameConstants } from "@/lib/api/constantes";
import { heroImage } from "@/lib/assets";
import { formatDateTime, POSITION_LABELS, type Position } from "@/lib/labels";
import { heroisMaisJogados, type XRayMetrics } from "@/lib/raio-x/metricas";

/**
 * Topo do Raio-X: o retrato do herói mais jogado no recorte, esmaecido ao fundo, com o nome, a medalha, a posição e o
 * tamanho do recorte. Na impressão o retrato some e fica só o texto.
 */
export function Banner({
  metrics,
  collectedAt,
  position,
  recentWindow,
  acoes,
}: {
  metrics: XRayMetrics;
  collectedAt?: string;
  position?: Position | null;
  recentWindow?: number;
  acoes?: ReactNode;
}) {
  const constants = useGameConstants();
  const principal = heroisMaisJogados(metrics, 1)[0];
  const heroi = constants.data?.hero(principal?.heroId ?? principal?.name);
  const fundo = heroi?.key ? heroImage(heroi.key)[0] : null;
  return (
    <header className="banner-raiox card-edge relative overflow-hidden rounded-lg border border-border bg-card">
      {fundo && (
        <div
          aria-hidden
          className="banner-raiox-fundo nao-imprimir absolute inset-0 bg-cover bg-center"
          style={{ backgroundImage: `url(${fundo})` }}
        />
      )}
      <div className="relative flex flex-wrap items-end gap-4 p-5 sm:p-6">
        <div className="min-w-0 flex-1 space-y-2">
          <Link href="/raio-x" className="nao-imprimir text-sm text-muted hover:underline">
            ← Todos os Raio-X
          </Link>
          <p className="text-xs font-semibold tracking-[0.2em] text-gold uppercase">Raio-X do perfil</p>
          <h1 className="text-2xl font-semibold sm:text-3xl">{metrics.playerName ?? "Seu Raio-X"}</h1>
          <p className="text-sm text-muted">
            {formatDateTime(collectedAt)} · {position ? POSITION_LABELS[position] : "Posição não informada"} ·{" "}
            {recentWindow ?? metrics.recentWindow ?? "—"} partidas recentes
            {principal?.name ? ` · mais jogado: ${principal.name}` : ""}
          </p>
        </div>
        <div className="flex items-center gap-4">
          <Medalha rankTier={metrics.rankTier} size={64} />
          {acoes}
        </div>
      </div>
    </header>
  );
}
