"use client";

import { useState } from "react";
import { Imagem } from "@/components/ui/Imagem";
import { rank } from "@/lib/assets";

/**
 * Medalha do jogador com as estrelas por cima, e o nome dela ao lado (ou só no título, se {@code compact}). Tenta
 * cada endereço da imagem; se nenhum carregar, fica só o nome.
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
  const [failed, setFailed] = useState<{ tier?: number | null; count: number }>({ count: 0 });
  const r = rank(rankTier, leaderboardRank);
  if (!r) {
    return compact ? null : <span className="text-sm text-muted">Sem medalha</span>;
  }
  const index = failed.tier === rankTier ? failed.count : 0;
  const broken = index >= r.icon.length;
  return (
    <span className="inline-flex items-center gap-2" title={r.label}>
      {!broken && (
        <span className="relative inline-block shrink-0" style={{ width: size, height: size }}>
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img
            key={r.icon[index]}
            src={r.icon[index]}
            alt=""
            width={size}
            height={size}
            onError={() => setFailed({ tier: rankTier, count: index + 1 })}
            className="absolute inset-0"
          />
          {r.starsIcon.length > 0 && (
            <Imagem sources={r.starsIcon} alt="" width={size} height={size} className="absolute inset-0" />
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
