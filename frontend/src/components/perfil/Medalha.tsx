"use client";

import { useState } from "react";
import { rank } from "@/lib/assets";

/**
 * Medalha do jogador com as estrelas por cima, e o nome dela ao lado (ou só no título, se {@code compact}). Se a
 * imagem não carregar, fica só o nome.
 */
export function Medalha({
  rankTier,
  leaderboardRank,
  size = 56,
  compact = false,
}: {
  rankTier?: number | null;
  leaderboardRank?: number | null;
  size?: number;
  compact?: boolean;
}) {
  const [broken, setBroken] = useState(false);
  const r = rank(rankTier, leaderboardRank);
  if (!r) {
    return compact ? null : <span className="text-sm text-muted">Sem medalha</span>;
  }
  return (
    <span className="inline-flex items-center gap-2" title={r.label}>
      {!broken && (
        <span className="relative inline-block shrink-0" style={{ width: size, height: size }}>
          {/* Imagens do CDN da Valve, sem passar pelo otimizador do Next. */}
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img
            src={r.icon}
            alt=""
            width={size}
            height={size}
            onError={() => setBroken(true)}
            className="absolute inset-0"
          />
          {r.starsIcon && (
            // eslint-disable-next-line @next/next/no-img-element
            <img src={r.starsIcon} alt="" width={size} height={size} className="absolute inset-0" />
          )}
          {r.medal === 8 && leaderboardRank && (
            <span className="absolute inset-x-0 bottom-0 text-center text-[10px] font-bold text-white drop-shadow">
              {leaderboardRank}
            </span>
          )}
        </span>
      )}
      <span className={compact && !broken ? "sr-only" : "text-sm font-medium"}>{r.label}</span>
    </span>
  );
}
