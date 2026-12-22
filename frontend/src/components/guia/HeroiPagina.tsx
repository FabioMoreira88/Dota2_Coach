"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useState } from "react";
import { Anel } from "@/components/raio-x/Anel";
import { IconeMetrica } from "@/components/raio-x/Icones";
import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { Card } from "@/components/ui/Card";
import { Imagem } from "@/components/ui/Imagem";
import { useMyHeroes } from "@/lib/api/herois";
import { type HeroDetail, useGameHero } from "@/lib/api/jogo";
import { heroRender } from "@/lib/assets";
import { NIVEL_MAXIMO, noNivel } from "@/lib/guia/nivel";
import { ATRIBUTOS, PAPEIS, ataque, atributo } from "@/lib/guia/rotulos";
import { Confrontos } from "./Confrontos";
import { Dota1Retrato } from "./Dota1Retrato";
import { HistoriaPatches } from "./HistoriaPatches";
import { ItensContraHeroi } from "./ItensContraHeroi";
import { Complexidade, IconeAtributo } from "./Marcas";
import { NavJogo } from "./NavJogo";
import { Profissionais } from "./Profissionais";
import { Skills } from "./Skills";
import { VoceVsMedia } from "./VoceVsMedia";

/** Página de um herói da aba Jogo: atributos, skills com vídeo e talentos. */
export function HeroiPagina() {
  const params = useParams<{ heroId: string }>();
  const heroId = Number(params.heroId);
  return <RequireMe>{() => <Conteudo heroId={heroId} />}</RequireMe>;
}

function Conteudo({ heroId }: { heroId: number }) {
  const hero = useGameHero(heroId);
  return (
    <section className="space-y-4">
      <NavJogo />
      <Link href="/jogo" className="inline-flex items-center gap-1 text-sm text-muted hover:text-foreground">
        ← Todos os heróis
      </Link>
      {hero.isPending ? (
        <div className="h-64 animate-pulse rounded-lg bg-border" />
      ) : hero.isError || !hero.data ? (
        <p role="alert">{hero.error?.message ?? SERVER_ERROR}</p>
      ) : (
        <Heroi d={hero.data} />
      )}
    </section>
  );
}

function Heroi({ d }: { d: HeroDetail }) {
  const h = d.hero;
  const key = h?.key ?? "";
  const attr = atributo(h?.primaryAttr);
  return (
    <>
      <header
        className="card-edge relative overflow-hidden rounded-lg border border-border bg-card"
        style={{
          background: `radial-gradient(90% 120% at 85% 30%, color-mix(in srgb, ${attr.cor} 30%, transparent), transparent 65%), var(--card)`,
        }}
      >
        <div className="nao-imprimir absolute inset-y-0 right-0 w-full opacity-30 sm:w-3/5 sm:opacity-100">
          <Imagem
            sources={heroRender(key)}
            alt=""
            width={600}
            height={600}
            className="heroi-render h-full w-full object-cover object-top"
            style={{ maskImage: "linear-gradient(90deg, transparent 0%, #000 45%)" }}
          />
        </div>
        <div className="relative max-w-xl space-y-3 p-5 sm:p-7">
          <p className="flex items-center gap-2 text-sm" style={{ color: attr.cor }}>
            <IconeAtributo attr={h?.primaryAttr} size={22} decorativo />
            {attr.nome}
            <span className="text-muted">· {ataque(h?.attackType)}</span>
            <span className="ml-1">
              <Complexidade nivel={h?.complexity} />
            </span>
          </p>
          <h1 className="text-4xl font-semibold tracking-wide sm:text-5xl">{h?.name}</h1>
          {d.tagline && <p className="text-lg text-foreground/90">{d.tagline}</p>}
          {d.hype && <p className="max-w-lg text-sm text-muted">{d.hype}</p>}
          <Papeis niveis={d.roleLevels ?? []} />
          <Dota1Retrato heroKey={key} nome={h?.name ?? ""} />
          <SeuHeroi heroId={h?.id ?? 0} />
        </div>
      </header>

      <VoceVsMedia heroId={h?.id ?? 0} heroName={h?.name ?? ""} />

      <Card title="Atributos">
        <Atributos d={d} />
      </Card>

      <Card title="Skills">
        <Skills heroKey={key} skills={d.abilities ?? []} />
      </Card>

      <Profissionais heroId={h?.id ?? 0} skills={d.abilities ?? []} />

      <Card title="Talentos">
        <Talentos d={d} />
      </Card>

      <HistoriaPatches heroId={h?.id ?? 0} skills={d.abilities ?? []} />

      <Confrontos heroId={h?.id ?? 0} heroName={h?.name ?? ""} />

      <ItensContraHeroi heroKey={key} heroName={h?.name ?? ""} />
    </>
  );
}

/** Papéis com o nível (1 a 3) em barrinhas, só os que o herói tem. */
function Papeis({ niveis }: { niveis: number[] }) {
  const papeis = PAPEIS.map((p, i) => ({ ...p, nivel: niveis[i] ?? 0 }))
    .filter((p) => p.nivel > 0)
    .sort((a, b) => b.nivel - a.nivel);
  if (papeis.length === 0) {
    return null;
  }
  return (
    <ul aria-label="Papéis" className="flex flex-wrap gap-x-4 gap-y-2">
      {papeis.map((p) => (
        <li key={p.key} className="space-y-1" aria-label={`${p.nome}: ${p.nivel} de 3`}>
          <span className="text-xs text-muted">{p.nome}</span>
          <span aria-hidden className="flex gap-0.5">
            {[1, 2, 3].map((n) => (
              <span
                key={n}
                className="barra-cresce h-1.5 w-5 rounded-full"
                style={{ background: n <= p.nivel ? "var(--gold)" : "var(--border)", animationDelay: `${n * 80}ms` }}
              />
            ))}
          </span>
        </li>
      ))}
    </ul>
  );
}

/** As partidas do jogador com o herói, quando ele já jogou. */
function SeuHeroi({ heroId }: { heroId: number }) {
  const meus = useMyHeroes();
  const meu = meus.data?.find((m) => m.heroId === heroId);
  if (!meu || !meu.games) {
    return null;
  }
  return (
    <Link
      href="/herois"
      className="surge inline-flex items-center gap-3 rounded-lg border border-border bg-background/70 px-3 py-2 text-sm hover:border-gold"
    >
      <Anel valor={meu.winRate ?? null} size={40} rotulo="Sua vitória com o herói" />
      <span>
        <strong>{meu.games}</strong> partidas suas
        <span className="block text-xs text-muted">{meu.wins ?? 0} vitórias</span>
      </span>
    </Link>
  );
}

function formatar(v: number, casas = 0) {
  return v.toLocaleString("pt-BR", { maximumFractionDigits: casas, minimumFractionDigits: casas });
}

/** Os três atributos, um controle de nível e vida, mana, dano e armadura crescendo com ele. */
function Atributos({ d }: { d: HeroDetail }) {
  const [nivel, setNivel] = useState(1);
  const s = d.stats;
  if (!s) {
    return null;
  }
  const primario = d.hero?.primaryAttr;
  const agora = noNivel(s, primario, nivel);
  const topo = noNivel(s, primario, NIVEL_MAXIMO);
  const atributos = [
    { key: "str", valor: agora.forca, ganho: s.strGain ?? 0 },
    { key: "agi", valor: agora.agilidade, ganho: s.agiGain ?? 0 },
    { key: "int", valor: agora.inteligencia, ganho: s.intGain ?? 0 },
  ];
  const barras = [
    { nome: "Vida", valor: agora.vida, max: topo.vida, cor: "var(--good)", icone: "vida" as const },
    { nome: "Mana", valor: agora.mana, max: topo.mana, cor: "#3f9be0", icone: "xp" as const },
    { nome: "Dano", valor: agora.dano, max: topo.dano, cor: "#e0603a", icone: "dano" as const },
    {
      nome: "Armadura",
      valor: agora.armadura,
      max: topo.armadura,
      cor: "var(--gold)",
      icone: "alvo" as const,
      casas: 1,
    },
  ];
  const outros = [
    { nome: "Velocidade", valor: formatar(s.moveSpeed ?? 0), icone: "rota" as const },
    { nome: "Alcance de ataque", valor: formatar(s.attackRange ?? 0), icone: "alvo" as const },
    { nome: "Tempo de ataque base", valor: `${formatar(s.attackRate ?? 0, 1)}s`, icone: "tempo" as const },
    { nome: "Resistência a magia", valor: `${formatar(s.magicResistance ?? 0)}%`, icone: "raiox" as const },
    {
      nome: "Visão dia / noite",
      valor: `${formatar(s.visionDay ?? 0)} / ${formatar(s.visionNight ?? 0)}`,
      icone: "visao" as const,
    },
  ];
  return (
    <div className="space-y-5">
      <ul className="grid gap-3 sm:grid-cols-3">
        {atributos.map((a) => {
          const info = ATRIBUTOS.find((x) => x.key === a.key)!;
          const principal = primario === a.key || primario === "all";
          return (
            <li
              key={a.key}
              className="flex items-center gap-3 rounded-lg border p-3"
              style={{
                borderColor: `color-mix(in srgb, ${info.cor} ${principal ? 70 : 30}%, transparent)`,
                background: `color-mix(in srgb, ${info.cor} ${principal ? 14 : 6}%, transparent)`,
              }}
            >
              <IconeAtributo attr={a.key} size={34} decorativo />
              <div>
                <p className="text-xs text-muted">
                  {info.nome}
                  {primario === a.key && <span className="ml-1 text-gold">· principal</span>}
                </p>
                <p className="text-2xl font-semibold tabular-nums">{formatar(a.valor)}</p>
                <p className="text-xs text-muted">+{formatar(a.ganho, 1)} por nível</p>
              </div>
            </li>
          );
        })}
      </ul>

      <div className="space-y-3 rounded-lg border border-border bg-background/40 p-3">
        <label htmlFor="nivel-heroi" className="flex items-center justify-between gap-3 text-sm">
          <span>Nível do herói</span>
          <span className="rounded-full bg-gold/15 px-2.5 py-0.5 text-lg font-semibold tabular-nums text-gold">
            {nivel}
          </span>
        </label>
        <input
          id="nivel-heroi"
          type="range"
          min={1}
          max={NIVEL_MAXIMO}
          value={nivel}
          onChange={(e) => setNivel(Number(e.target.value))}
          className="w-full accent-[var(--gold)]"
        />
        <ul className="grid gap-2 sm:grid-cols-2">
          {barras.map((b) => (
            <li key={b.nome} className="flex items-center gap-2.5">
              <IconeMetrica tipo={b.icone} size={20} cor={b.cor} />
              <div className="min-w-0 flex-1">
                <p className="flex justify-between text-xs">
                  <span className="text-muted">{b.nome}</span>
                  <span className="font-semibold tabular-nums">{formatar(b.valor, b.casas ?? 0)}</span>
                </p>
                <span className="mt-1 block h-2 overflow-hidden rounded-full bg-border">
                  <span
                    className="block h-full rounded-full transition-[width] duration-300"
                    style={{ width: `${Math.max(3, (b.valor / (b.max || 1)) * 100)}%`, background: b.cor }}
                  />
                </span>
              </div>
            </li>
          ))}
        </ul>
        <p className="text-xs text-muted">Só o crescimento natural, sem itens, talentos nem bônus de atributo.</p>
      </div>

      <ul className="grid grid-cols-2 gap-2 sm:grid-cols-5">
        {outros.map((o) => (
          <li
            key={o.nome}
            className="flex flex-col items-center gap-1 rounded-lg border border-border p-2.5 text-center"
          >
            <IconeMetrica tipo={o.icone} size={22} />
            <span className="text-base font-semibold tabular-nums">{o.valor}</span>
            <span className="text-[11px] text-muted">{o.nome}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}

/** Talentos em árvore: um nível por linha (25 em cima), uma escolha de cada lado. */
function Talentos({ d }: { d: HeroDetail }) {
  const talentos = d.talents ?? [];
  const niveis = [25, 20, 15, 10];
  if (talentos.length === 0) {
    return <p className="text-sm text-muted">Sem talentos para mostrar.</p>;
  }
  return (
    <ol className="space-y-2">
      {niveis.map((n, i) => {
        const doNivel = talentos.filter((t) => t.level === n);
        if (doNivel.length === 0) {
          return null;
        }
        return (
          <li
            key={n}
            className="surge grid grid-cols-[1fr_auto_1fr] items-center gap-2 sm:gap-3"
            style={{ animationDelay: `${i * 90}ms` }}
          >
            <span className="rounded-lg border border-border bg-background/40 px-3 py-2 text-right text-sm">
              {doNivel[0]?.name}
            </span>
            <span className="flex h-10 w-10 items-center justify-center rounded-full border-2 border-gold bg-gold/15 text-sm font-semibold text-gold">
              {n}
            </span>
            <span className="rounded-lg border border-border bg-background/40 px-3 py-2 text-sm">
              {doNivel[1]?.name ?? ""}
            </span>
          </li>
        );
      })}
    </ol>
  );
}
