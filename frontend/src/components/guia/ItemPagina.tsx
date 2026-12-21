"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { Contagem } from "@/components/raio-x/Animados";
import { IconeMetrica } from "@/components/raio-x/Icones";
import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { Card } from "@/components/ui/Card";
import { Imagem } from "@/components/ui/Imagem";
import { type ItemCard, type ItemDetail, useGameItem, useGameItems } from "@/lib/api/jogo";
import { itemImage } from "@/lib/assets";
import { categoria, corDaCategoria, CATEGORIAS, ouro } from "@/lib/guia/itens";
import type { TipoIcone } from "@/lib/raio-x/visual";
import { IconeAtributo } from "./Marcas";
import { Moeda } from "./Moeda";
import { NavJogo } from "./NavJogo";

/** Ícone de cada bônus de item, pela chave que o back-end manda ("damage", "armor"...). */
const ICONE_BONUS: Record<string, TipoIcone> = {
  damage: "dano",
  armor: "alvo",
  hp: "vida",
  health: "vida",
  hp_regen: "vida",
  lifesteal: "vida",
  spell_lifesteal: "vida",
  mana: "xp",
  mana_regen: "xp",
  attack: "tempo",
  move_speed: "rota",
  evasion: "visao",
  vision: "visao",
  spell_resist: "raiox",
  magic_resist: "raiox",
  status_resist: "raiox",
  spell_amp: "dano",
  cast_range: "alvo",
  attack_range: "alvo",
  cooldown_reduction: "tempo",
};

const ATRIBUTO_BONUS: Record<string, string> = {
  str: "str",
  agi: "agi",
  int: "int",
  all: "all",
  selected_attrib: "all",
  primary_attribute: "all",
};

/** Página de um item da aba Jogo: o que ele dá, ativa e passiva, e a receita. */
export function ItemPagina() {
  const params = useParams<{ itemId: string }>();
  const itemId = Number(params.itemId);
  return <RequireMe>{() => <Conteudo itemId={itemId} />}</RequireMe>;
}

function Conteudo({ itemId }: { itemId: number }) {
  const item = useGameItem(itemId);
  return (
    <section className="space-y-4">
      <NavJogo />
      <Link href="/jogo/itens" className="inline-flex items-center gap-1 text-sm text-muted hover:text-foreground">
        ← Todos os itens
      </Link>
      {item.isPending ? (
        <div className="h-56 animate-pulse rounded-lg bg-border" />
      ) : item.isError || !item.data ? (
        <p role="alert">{item.error?.message ?? SERVER_ERROR}</p>
      ) : (
        <Item d={item.data} />
      )}
    </section>
  );
}

function IconeItem({ item, size }: { item: Pick<ItemCard, "key" | "name">; size: number }) {
  const altura = Math.round((size * 64) / 88);
  return (
    <Imagem
      sources={itemImage(item.key ?? "")}
      alt=""
      width={size}
      height={altura}
      className="rounded-md object-cover"
      fallback={
        <span
          className="flex items-center justify-center rounded-md border border-border bg-card text-xs text-muted"
          style={{ width: size, height: altura }}
        >
          {(item.name ?? "?")
            .split(" ")
            .map((w) => w[0])
            .join("")
            .slice(0, 3)}
        </span>
      }
    />
  );
}

function Item({ d }: { d: ItemDetail }) {
  const it = d.item;
  const cat = it ? categoria(it) : "other";
  const cor = corDaCategoria(cat);
  const nomeCat = CATEGORIAS.find((c) => c.key === cat)?.nome ?? "";
  return (
    <>
      <header
        className="card-edge relative overflow-hidden rounded-lg border border-border"
        style={{
          background: `radial-gradient(70% 120% at 15% 40%, color-mix(in srgb, ${cor} 26%, transparent), transparent 70%), var(--card)`,
        }}
      >
        <div className="relative flex flex-wrap items-center gap-5 p-5 sm:p-7">
          <span
            className="item-flutuar rounded-lg p-1"
            style={{ boxShadow: `0 0 0 2px ${cor}, 0 0 28px color-mix(in srgb, ${cor} 55%, transparent)` }}
          >
            {it && <IconeItem item={it} size={132} />}
          </span>
          <div className="min-w-0 flex-1 space-y-2">
            <p className="flex items-center gap-2 text-sm" style={{ color: cor }}>
              <span aria-hidden className="h-2.5 w-2.5 rounded-full" style={{ background: cor }} />
              {nomeCat}
              {it?.neutralTier != null && <span className="text-muted">· nível {it.neutralTier}</span>}
            </p>
            <h1 className="text-3xl font-semibold sm:text-4xl">{it?.name}</h1>
            {it?.englishName && it.englishName !== it.name && (
              <p className="text-sm text-muted">Em inglês: {it.englishName}</p>
            )}
            <div className="flex flex-wrap items-center gap-3">
              {(it?.cost ?? 0) > 0 && (
                <span className="flex items-center gap-2 rounded-full bg-gold/15 px-3 py-1 text-xl font-semibold tabular-nums text-gold">
                  <Moeda size={20} />
                  <Contagem valor={it?.cost ?? 0} formatar={(v) => ouro(Math.round(v ?? 0))} />
                </span>
              )}
              {d.cooldown != null && (
                <span className="flex items-center gap-1.5 rounded-full border border-border px-2.5 py-1 text-sm">
                  <IconeMetrica tipo="tempo" size={16} />
                  {d.cooldown}s de recarga
                </span>
              )}
              {d.manaCost != null && (
                <span className="flex items-center gap-1.5 rounded-full border border-border px-2.5 py-1 text-sm">
                  <span aria-hidden className="h-3 w-3 rounded-sm bg-[#3f9be0]" />
                  {d.manaCost} de mana
                </span>
              )}
            </div>
            {d.lore && <p className="max-w-xl text-sm italic text-muted">“{d.lore}”</p>}
          </div>
        </div>
      </header>

      {(d.bonuses ?? []).length > 0 && (
        <Card title="O que ele dá">
          <ul className="grid grid-cols-2 gap-2 sm:grid-cols-4">
            {d.bonuses?.map((b, i) => (
              <li
                key={`${b.key}-${i}`}
                className="surge flex items-center gap-3 rounded-lg border border-border bg-background/40 p-3"
                style={{ animationDelay: `${i * 70}ms` }}
              >
                {ATRIBUTO_BONUS[b.key ?? ""] ? (
                  <IconeAtributo attr={ATRIBUTO_BONUS[b.key ?? ""]} size={30} decorativo />
                ) : (
                  <IconeMetrica tipo={ICONE_BONUS[b.key ?? ""] ?? "item"} size={30} />
                )}
                <div>
                  <p className="text-xl font-semibold tabular-nums">{b.value}</p>
                  <p className="text-xs text-muted">{b.label}</p>
                </div>
              </li>
            ))}
          </ul>
        </Card>
      )}

      {(d.sections ?? []).length > 0 && (
        <Card title="Como funciona">
          <div className="grid gap-3 lg:grid-cols-2">
            {d.sections?.map((s, i) => {
              const ativa = /^ativ/i.test(s.title ?? "");
              const tom = ativa ? "var(--gold)" : "#3f9be0";
              return (
                <div
                  key={i}
                  className="surge rounded-lg border p-3"
                  style={{
                    animationDelay: `${i * 90}ms`,
                    borderColor: s.title ? `color-mix(in srgb, ${tom} 50%, transparent)` : "var(--border)",
                    background: s.title ? `color-mix(in srgb, ${tom} 8%, transparent)` : undefined,
                  }}
                >
                  {s.title && (
                    <p className="mb-1.5 text-sm font-semibold" style={{ color: tom }}>
                      {s.title}
                    </p>
                  )}
                  <p className="whitespace-pre-line text-sm">{s.text}</p>
                </div>
              );
            })}
          </div>
          {(d.notes ?? []).length > 0 && (
            <ul className="mt-3 list-disc space-y-1 pl-5 text-sm text-muted">
              {d.notes?.map((n) => (
                <li key={n}>{n}</li>
              ))}
            </ul>
          )}
        </Card>
      )}

      <Receita d={d} />
    </>
  );
}

/** Receita: os componentes se juntando no item e, embaixo, os itens que usam este. */
function Receita({ d }: { d: ItemDetail }) {
  const itens = useGameItems();
  const porChave = new Map((itens.data ?? []).map((i) => [i.key, i]));
  const componentes = (d.item?.components ?? []).map((k) => porChave.get(k) ?? { key: k, name: k, id: 0, cost: 0 });
  const usadoEm = (d.buildsInto ?? []).map((k) => porChave.get(k)).filter((i): i is ItemCard => i != null);
  if (componentes.length === 0 && usadoEm.length === 0) {
    return null;
  }
  const somaComponentes = componentes.reduce((s, c) => s + (c.cost ?? 0), 0);
  const receita = (d.item?.cost ?? 0) - somaComponentes;
  return (
    <Card title="Receita">
      <div className="space-y-5">
        {componentes.length > 0 && (
          <div className="flex flex-wrap items-center justify-center gap-2 sm:gap-3">
            {componentes.map((c, i) => (
              <span key={`${c.key}-${i}`} className="flex items-center gap-2 sm:gap-3">
                {i > 0 && (
                  <span aria-hidden className="text-xl text-muted">
                    +
                  </span>
                )}
                <LinkItem item={c} atraso={i * 120} />
              </span>
            ))}
            {receita > 0 && (
              <span className="flex items-center gap-2 sm:gap-3">
                <span aria-hidden className="text-xl text-muted">
                  +
                </span>
                <span
                  className="surge flex flex-col items-center gap-1 text-center"
                  style={{ animationDelay: `${componentes.length * 120}ms` }}
                >
                  <span className="flex h-[47px] w-16 items-center justify-center rounded-md border border-dashed border-gold/60 text-xs text-gold">
                    Receita
                  </span>
                  <span className="flex items-center gap-1 text-[11px] tabular-nums text-gold">
                    <Moeda size={10} />
                    {ouro(receita)}
                  </span>
                </span>
              </span>
            )}
            <span aria-hidden className="receita-seta px-1 text-2xl text-gold">
              →
            </span>
            {d.item && <LinkItem item={d.item} atraso={(componentes.length + 1) * 120} destaque />}
          </div>
        )}
        {usadoEm.length > 0 && (
          <div>
            <p className="mb-2 text-sm text-muted">Usado para montar</p>
            <ul className="flex flex-wrap gap-3">
              {usadoEm.map((u, i) => (
                <li key={u.id}>
                  <LinkItem item={u} atraso={i * 60} />
                </li>
              ))}
            </ul>
          </div>
        )}
      </div>
    </Card>
  );
}

function LinkItem({ item, atraso, destaque = false }: { item: ItemCard; atraso: number; destaque?: boolean }) {
  const conteudo = (
    <>
      <span className={destaque ? "rounded-md ring-2 ring-gold" : ""}>
        <IconeItem item={item} size={destaque ? 80 : 64} />
      </span>
      <span className="max-w-20 truncate text-[11px]">{item.name}</span>
      {(item.cost ?? 0) > 0 && (
        <span className="flex items-center gap-1 text-[11px] tabular-nums text-gold">
          <Moeda size={10} />
          {ouro(item.cost)}
        </span>
      )}
    </>
  );
  return item.id ? (
    <Link
      href={`/jogo/itens/${item.id}`}
      className="surge flex flex-col items-center gap-1 text-center hover:opacity-90"
      style={{ animationDelay: `${atraso}ms` }}
    >
      {conteudo}
    </Link>
  ) : (
    <span className="surge flex flex-col items-center gap-1 text-center" style={{ animationDelay: `${atraso}ms` }}>
      {conteudo}
    </span>
  );
}
