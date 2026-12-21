"use client";

import Link from "next/link";
import { HeroiRetrato } from "@/components/jogo/Imagens";
import { Card } from "@/components/ui/Card";
import { type HeroCard, type ItemCard, useGameHeroes, useGameItems } from "@/lib/api/jogo";
import { FASES, type GuiaItem } from "@/lib/guia/guiaItens";
import { IconeItem } from "./IconeItem";

/** O guia curado do item: a fase da compra, contra quem ele é essencial e quem mais aproveita. */
export function GuiaDoItem({ guia, nome }: { guia: GuiaItem; nome: string }) {
  const herois = useGameHeroes();
  const itens = useGameItems();
  const heroi = new Map((herois.data ?? []).map((h) => [h.key, h]));
  const item = new Map((itens.data ?? []).map((i) => [i.key, i]));
  const achar = (keys: string[] = []) => keys.map((k) => heroi.get(k)).filter((h): h is HeroCard => h != null);
  const acharItens = (keys: string[] = []) => keys.map((k) => item.get(k)).filter((i): i is ItemCard => i != null);
  const contra = achar(guia.contra?.herois);
  const naoResolve = achar(guia.naoResolve?.herois);
  const melhores = achar(guia.melhores);
  const anula = acharItens(guia.anula);
  const anuladoPor = acharItens(guia.anuladoPor);

  return (
    <>
      <Card title="Quando comprar">
        <div className="space-y-4">
          <LinhaDoTempo fase={guia.fase} />
          <ul className="grid gap-2 sm:grid-cols-3">
            {guia.quando.map((q, i) => (
              <li
                key={q}
                className="surge flex items-start gap-2 rounded-lg border border-border bg-background/40 p-3 text-sm"
                style={{ animationDelay: `${i * 90}ms` }}
              >
                <span aria-hidden className="mt-0.5 text-gold">
                  ✓
                </span>
                {q}
              </li>
            ))}
          </ul>
        </div>
      </Card>

      {(contra.length > 0 || naoResolve.length > 0 || anula.length > 0 || anuladoPor.length > 0) && (
        <Card title="Contra quem">
          <div className="grid gap-5 md:grid-cols-2">
            {contra.length > 0 && (
              <GrupoHerois
                titulo="Essencial contra"
                motivo={guia.contra?.motivo}
                herois={contra}
                tom="var(--good)"
                marca="✓"
              />
            )}
            {naoResolve.length > 0 && (
              <GrupoHerois
                titulo="Não resolve contra"
                motivo={guia.naoResolve?.motivo}
                herois={naoResolve}
                tom="var(--bad)"
                marca="✕"
                apagado
              />
            )}
            {anula.length > 0 && <GrupoItens titulo={`${nome} anula`} itens={anula} tom="var(--good)" />}
            {anuladoPor.length > 0 && <GrupoItens titulo="Anulado por" itens={anuladoPor} tom="var(--bad)" />}
          </div>
        </Card>
      )}

      {melhores.length > 0 && (
        <Card title="Quem mais aproveita">
          <ul className="flex flex-wrap gap-3">
            {melhores.map((h, i) => (
              <li key={h.id} className="surge" style={{ animationDelay: `${i * 80}ms` }}>
                <Link
                  href={`/jogo/herois/${h.id}`}
                  className="flex flex-col items-center gap-1 rounded-lg p-1 text-xs hover:bg-background/60"
                >
                  <span className="rounded ring-2 ring-gold/70 shadow-[0_0_18px_color-mix(in_srgb,var(--gold)_35%,transparent)]">
                    <HeroiRetrato hero={h.id} width={112} />
                  </span>
                  {h.name}
                </Link>
              </li>
            ))}
          </ul>
        </Card>
      )}
    </>
  );
}

/** Barra da partida em três fases, com a fase da compra acesa e pulsando. */
function LinhaDoTempo({ fase }: { fase: GuiaItem["fase"] }) {
  return (
    <ol className="grid grid-cols-3 gap-1" aria-label="Fase da partida para comprar">
      {FASES.map((f) => {
        const on = f.key === fase;
        return (
          <li key={f.key} aria-current={on ? "step" : undefined} className="space-y-1 text-center">
            <span
              aria-hidden
              className={`barra-cresce block h-2.5 rounded-full ${on ? "pulsar bg-gold" : "bg-border"}`}
            />
            <span className={`block text-xs ${on ? "font-semibold text-gold" : "text-muted"}`}>
              {f.nome} <span className="font-normal text-muted">· {f.minutos}</span>
            </span>
          </li>
        );
      })}
    </ol>
  );
}

function GrupoHerois({
  titulo,
  motivo,
  herois,
  tom,
  marca,
  apagado = false,
}: {
  titulo: string;
  motivo?: string;
  herois: HeroCard[];
  tom: string;
  marca: string;
  apagado?: boolean;
}) {
  return (
    <section className="space-y-2">
      <h3 className="flex items-center gap-2 text-sm font-semibold" style={{ color: tom }}>
        <span aria-hidden>{marca}</span>
        {titulo}
      </h3>
      {motivo && <p className="text-xs text-muted">{motivo}</p>}
      <ul className="flex flex-wrap gap-2">
        {herois.map((h, i) => (
          <li key={h.id} className="surge" style={{ animationDelay: `${i * 60}ms` }}>
            <Link
              href={`/jogo/herois/${h.id}`}
              title={h.name}
              className="relative flex flex-col items-center gap-1 text-[11px] hover:opacity-90"
            >
              <span
                className={`relative rounded ${apagado ? "grayscale" : ""}`}
                style={{ boxShadow: `0 0 0 2px ${tom}` }}
              >
                <HeroiRetrato hero={h.id} width={72} />
                <span
                  aria-hidden
                  className="absolute -right-1.5 -top-1.5 flex h-4 w-4 items-center justify-center rounded-full text-[10px] font-bold text-background"
                  style={{ background: tom }}
                >
                  {marca}
                </span>
              </span>
              <span className="max-w-[72px] truncate">{h.name}</span>
            </Link>
          </li>
        ))}
      </ul>
    </section>
  );
}

function GrupoItens({ titulo, itens, tom }: { titulo: string; itens: ItemCard[]; tom: string }) {
  return (
    <section className="space-y-2">
      <h3 className="text-sm font-semibold" style={{ color: tom }}>
        {titulo}
      </h3>
      <ul className="flex flex-wrap gap-2">
        {itens.map((it, i) => (
          <li key={it.id} className="surge" style={{ animationDelay: `${i * 60}ms` }}>
            <Link
              href={`/jogo/itens/${it.id}`}
              className="flex flex-col items-center gap-1 text-[11px] hover:opacity-90"
            >
              <span className="rounded-md" style={{ boxShadow: `0 0 0 2px ${tom}` }}>
                <IconeItem item={it} size={56} />
              </span>
              <span className="max-w-16 truncate">{it.name}</span>
            </Link>
          </li>
        ))}
      </ul>
    </section>
  );
}
