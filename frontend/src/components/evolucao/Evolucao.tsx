"use client";

import { useState } from "react";
import { Medalha } from "@/components/perfil/Medalha";
import { Abas } from "@/components/raio-x/Abas";
import { Contagem } from "@/components/raio-x/Animados";
import { Medalhao } from "@/components/raio-x/Icones";
import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { type Evolution, useEvolution, useRankHistory } from "@/lib/api/evolucao";
import type { TipoIcone } from "@/lib/raio-x/visual";
import { Classificacao } from "./Classificacao";
import { Metas } from "./Metas";
import { NotasCoach } from "./NotasCoach";
import { Numeros } from "./Numeros";

export function Evolucao() {
  return <RequireMe>{() => <Conteudo />}</RequireMe>;
}

const ABAS = [
  { id: "numeros", titulo: "Seus números" },
  { id: "medalha", titulo: "Medalha" },
  { id: "notas", titulo: "Notas do coach" },
  { id: "metas", titulo: "Metas" },
];

function Conteudo() {
  const evolution = useEvolution();
  const [aba, setAba] = useState("numeros");
  if (evolution.isPending) {
    return (
      <div className="space-y-4" aria-busy>
        <div className="h-36 animate-pulse rounded-lg border border-border bg-card" />
        <div className="grid gap-3 sm:grid-cols-3">
          {[0, 1, 2].map((i) => (
            <div key={i} className="h-32 animate-pulse rounded-lg border border-border bg-card" />
          ))}
        </div>
      </div>
    );
  }
  if (evolution.isError) {
    return <p role="alert">{SERVER_ERROR}</p>;
  }
  const e = evolution.data;
  return (
    <div className="space-y-6">
      <Topo e={e} />
      <Abas abas={ABAS} ativa={aba} onChange={setAba} rotulo="Partes da evolução">
        {aba === "numeros" && <Numeros xRays={e.xRays ?? []} />}
        {aba === "medalha" && <Classificacao />}
        {aba === "notas" && <NotasCoach scores={e.matchScores ?? []} />}
        {aba === "metas" && <Metas goals={e.goals ?? []} />}
      </Abas>
    </div>
  );
}

/** Topo: a medalha atual e quatro contadores (Raio-X, partidas com nota, metas atingidas e dias acompanhando). */
function Topo({ e }: { e: Evolution }) {
  const rank = useRankHistory();
  const [agora] = useState(() => Date.now());
  const atual = rank.data?.changes?.filter((c) => c.rankTier != null).at(-1);
  const xRays = e.xRays ?? [];
  const goals = e.goals ?? [];
  const atingidas = goals.filter((g) => g.reachedAt || g.status === "REACHED").length;
  const inicio = [xRays[0]?.collectedAt, e.matchScores?.[0]?.scoredAt]
    .filter((d): d is string => !!d)
    .map((d) => Date.parse(d))
    .sort((a, b) => a - b)[0];
  const dias = inicio ? Math.max(1, Math.round((agora - inicio) / 86_400_000)) : null;
  return (
    <header className="card-edge relative overflow-hidden rounded-lg border border-border bg-card">
      <div
        aria-hidden
        className="absolute inset-0 opacity-60"
        style={{
          background:
            "radial-gradient(circle at 85% 20%, color-mix(in srgb, var(--gold) 22%, transparent), transparent 55%), radial-gradient(circle at 10% 90%, color-mix(in srgb, var(--accent) 18%, transparent), transparent 50%)",
        }}
      />
      <div className="relative flex flex-wrap items-center gap-6 p-5 sm:p-6">
        <div className="min-w-[14rem] flex-1 space-y-1">
          <p className="text-xs font-semibold tracking-[0.2em] text-gold uppercase">Sua jornada</p>
          <h1 className="text-2xl font-semibold sm:text-3xl">Sua evolução</h1>
          <p className="text-sm text-muted">Medalha, números, notas do coach e metas ao longo do tempo.</p>
        </div>
        <ul className="flex flex-wrap gap-3">
          <Contador icone="raiox" valor={xRays.length} rotulo="Raio-X" />
          <Contador icone="kda" valor={e.matchScores?.length ?? 0} rotulo="partidas com nota" />
          <Contador icone="vitoria" valor={atingidas} rotulo={`de ${goals.length} metas batidas`} />
          {dias != null && <Contador icone="tempo" valor={dias} rotulo="dias acompanhando" />}
        </ul>
        {atual && (
          <div className="flex flex-col items-center gap-1">
            <Medalha rankTier={atual.rankTier} leaderboardRank={atual.leaderboardRank} size={84} />
          </div>
        )}
      </div>
    </header>
  );
}

function Contador({ icone, valor, rotulo }: { icone: TipoIcone; valor: number; rotulo: string }) {
  return (
    <li className="surge flex min-w-28 items-center gap-2 rounded-lg border border-border bg-card/70 px-3 py-2">
      <Medalhao tipo={icone} size={36} />
      <span>
        <span className="block font-display text-2xl leading-none font-bold">
          <Contagem valor={valor} formatar={(v) => (v == null ? "—" : Math.round(v).toLocaleString("pt-BR"))} />
        </span>
        <span className="text-[11px] text-muted">{rotulo}</span>
      </span>
    </li>
  );
}
