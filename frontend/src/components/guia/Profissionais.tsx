"use client";

import Link from "next/link";
import { Card } from "@/components/ui/Card";
import { Imagem } from "@/components/ui/Imagem";
import { type HeroAbility, type ItemCard, type ProBuilds, useGameItems, useProBuilds } from "@/lib/api/jogo";
import { abilityImage } from "@/lib/assets";
import { IconeItem } from "./IconeItem";

type Escolha = NonNullable<ProBuilds["skillOrder"]>[number];

const TALENTO = "talento";

/** Linhas da grade de skills: cada skill na ordem em que aparece pela primeira vez, e os talentos numa linha só. */
export function linhasDaGrade(ordem: Escolha[]) {
  const linhas: string[] = [];
  for (const e of ordem) {
    const key = e.talent ? TALENTO : (e.ability ?? "");
    if (key && !linhas.includes(key)) {
      linhas.push(key);
    }
  }
  return linhas.sort((a, b) => (a === TALENTO ? 1 : b === TALENTO ? -1 : 0));
}

const pct = (v?: number) => `${Math.round((v ?? 0) * 100)}%`;

/** Como os profissionais jogam o herói: a skill de cada nível e a build de cada partida recente. */
export function Profissionais({ heroId, skills }: { heroId: number; skills: HeroAbility[] }) {
  const pro = useProBuilds(heroId);
  const ordem = pro.data?.skillOrder ?? [];
  const jogos = pro.data?.games ?? [];
  if (ordem.length === 0 && jogos.length === 0) {
    return null;
  }
  const nome = (key: string) =>
    key === TALENTO ? "Talento" : (skills.find((s) => s.key === key)?.name ?? key.replace(/_/g, " "));
  const linhas = linhasDaGrade(ordem);

  return (
    <>
      {ordem.length > 0 && (
        <Card title="Ordem de skills dos profissionais">
          <div className="overflow-x-auto">
            <table className="w-full min-w-[640px] border-separate border-spacing-1 text-xs">
              <thead>
                <tr>
                  <th className="w-36 text-left font-normal text-muted">Nível</th>
                  {ordem.map((e) => (
                    <th key={e.level} className="w-8 text-center font-normal tabular-nums text-muted">
                      {e.level}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {linhas.map((linha) => (
                  <tr key={linha}>
                    <th scope="row" className="truncate pr-2 text-left font-semibold">
                      {nome(linha)}
                    </th>
                    {ordem.map((e, i) => {
                      const aqui = (e.talent ? TALENTO : e.ability) === linha;
                      return (
                        <td key={e.level} className="h-8 rounded bg-border/30 p-0 text-center align-middle">
                          {aqui && (
                            <span
                              className="surge flex h-8 w-8 items-center justify-center overflow-hidden rounded ring-2 ring-gold/70"
                              style={{ animationDelay: `${i * 50}ms`, opacity: 0.45 + 0.55 * (e.share ?? 0) }}
                              title={`Nível ${e.level}: ${nome(linha)} em ${pct(e.share)} das partidas, ${pct(e.winRate)} de vitória`}
                            >
                              {linha === TALENTO ? (
                                <span className="text-[10px] font-bold text-gold">T</span>
                              ) : (
                                <Imagem
                                  sources={abilityImage(e.ability ?? "")}
                                  alt={`Nível ${e.level}: ${nome(linha)}`}
                                  width={32}
                                  height={32}
                                  className="h-8 w-8 object-cover"
                                  fallback={<span className="text-[10px] font-bold">{nome(linha).slice(0, 2)}</span>}
                                />
                              )}
                            </span>
                          )}
                        </td>
                      );
                    })}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <p className="mt-2 text-xs text-muted">
            A escolha mais comum em cada nível nas últimas {jogos.length} partidas profissionais com o herói (OpenDota).
            Quanto mais forte o ícone, mais profissionais fizeram a mesma escolha.
          </p>
        </Card>
      )}

      {jogos.length > 0 && <Builds jogos={jogos} />}
    </>
  );
}

function Builds({ jogos }: { jogos: NonNullable<ProBuilds["games"]> }) {
  const itens = useGameItems();
  const porChave = new Map((itens.data ?? []).map((i) => [i.key, i]));
  return (
    <Card title="Builds dos profissionais">
      <ul className="space-y-3">
        {jogos.map((g, i) => (
          <li
            key={g.matchId}
            className="surge space-y-2 rounded-lg border border-border bg-background/40 p-3"
            style={{ animationDelay: `${i * 80}ms` }}
          >
            <div className="flex flex-wrap items-center gap-x-3 gap-y-1 text-sm">
              <span
                className={`rounded px-1.5 py-0.5 text-xs font-bold ${g.won ? "bg-good/20 text-good" : "bg-bad/20 text-bad"}`}
              >
                {g.won ? "Vitória" : "Derrota"}
              </span>
              <strong>{g.player ?? "Jogador"}</strong>
              <span className="text-muted">{g.league}</span>
              <span className="tabular-nums text-muted">
                {g.kills}/{g.deaths}/{g.assists} · {g.durationMinutes} min
              </span>
              <Link
                href={`https://www.opendota.com/matches/${g.matchId}`}
                target="_blank"
                rel="noreferrer"
                className="ml-auto text-xs text-gold hover:underline"
              >
                Ver partida ↗
              </Link>
            </div>
            <ol className="flex flex-wrap items-end gap-1.5" aria-label={`Itens de ${g.player ?? "Jogador"}`}>
              {(g.items ?? []).map((it, j) => {
                const card: Pick<ItemCard, "key" | "name"> = porChave.get(it.item) ?? { key: it.item, name: it.item };
                const destino = porChave.get(it.item)?.id;
                const icone = (
                  <span className="flex flex-col items-center gap-0.5">
                    <IconeItem item={card} size={44} />
                    <span className="text-[10px] tabular-nums text-muted">{it.minute}′</span>
                  </span>
                );
                return (
                  <li
                    key={`${it.item}-${j}`}
                    className="surge"
                    style={{ animationDelay: `${j * 40}ms` }}
                    title={card.name}
                  >
                    {destino ? <Link href={`/jogo/itens/${destino}`}>{icone}</Link> : icone}
                  </li>
                );
              })}
            </ol>
          </li>
        ))}
      </ul>
    </Card>
  );
}
