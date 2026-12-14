import Link from "next/link";
import { Avatar, SeloPlus } from "@/components/perfil/Avatar";
import { Medalha } from "@/components/perfil/Medalha";
import type { Me } from "@/lib/api/me";
import { POSITION_LABELS, type Position } from "@/lib/labels";

/** Topo do painel: avatar da Steam, nome, medalha atual, Dota Plus e a posição principal. */
export function Perfil({ me, position }: { me: Me; position?: Position }) {
  const profile = me.profile;
  const name = profile?.personaName ?? `conta ${me.accountId}`;
  return (
    <header className="card-edge flex flex-wrap items-center gap-4 rounded-lg border border-border bg-card p-4">
      <Avatar url={profile?.avatarUrl} name={name} size={72} />
      <div className="min-w-0 flex-1 space-y-1">
        <div className="flex flex-wrap items-center gap-2">
          <h1 className="text-2xl font-semibold">Olá, {name}</h1>
          {profile?.dotaPlus && <SeloPlus />}
        </div>
        <p className="text-sm text-muted">
          Posição principal: {position ? POSITION_LABELS[position] : "ainda não informada"} ·{" "}
          <Link href="/primeiro-acesso" className="underline">
            trocar
          </Link>
        </p>
        {profile?.totalMatches ? (
          <p className="text-sm text-muted">
            {profile.wins ?? 0} vitórias e {profile.losses ?? 0} derrotas · {((profile.winRate ?? 0) * 100).toFixed(1)}%
            de vitória
          </p>
        ) : null}
      </div>
      <Medalha rankTier={profile?.rankTier} leaderboardRank={profile?.leaderboardRank} size={72} />
    </header>
  );
}
