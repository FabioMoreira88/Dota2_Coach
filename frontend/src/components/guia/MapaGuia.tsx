"use client";

import { useEffect, useState } from "react";
import { RequireMe } from "@/components/RequireMe";
import { Card } from "@/components/ui/Card";
import { Imagem } from "@/components/ui/Imagem";
import { MAP_IMAGE } from "@/lib/assets";
import {
  CAMADAS,
  type Camada,
  EMPILHAR,
  EVENTOS,
  minutosDoEvento,
  PONTOS,
  type PontoDoMapa,
  proximos,
} from "@/lib/guia/mapa";
import { BannerJogo } from "./BannerJogo";
import { NavJogo } from "./NavJogo";

/** Até que minuto a linha do tempo mostra. */
export const ATE = 30;

/** Aba Mapa: os pontos fixos no mapa e o relógio da partida com o que acontece em cada minuto. */
export function MapaGuia() {
  return <RequireMe>{() => <Conteudo />}</RequireMe>;
}

function Conteudo() {
  const [camadas, setCamadas] = useState<Camada[]>(CAMADAS.map((c) => c.key));
  const [escolhido, setEscolhido] = useState<string | null>(null);
  const [evento, setEvento] = useState<string | null>(null);
  const acesos = new Set(EVENTOS.find((e) => e.id === evento)?.pontos ?? []);
  const ponto = PONTOS.find((p) => p.id === escolhido) ?? null;

  return (
    <section className="space-y-4">
      <BannerJogo
        titulo="Mapa"
        texto="Onde ficam as runas, o Roshan e os portais, e o que acontece em cada minuto da partida."
        total={PONTOS.length}
        rotulo="pontos no mapa"
      />
      <NavJogo />

      <div className="grid gap-4 lg:grid-cols-[minmax(0,560px)_1fr]">
        <div className="card-edge space-y-3 rounded-lg border border-border bg-card p-3">
          <div role="group" aria-label="Camadas do mapa" className="flex flex-wrap gap-1.5">
            {CAMADAS.map((c) => {
              const on = camadas.includes(c.key);
              return (
                <button
                  key={c.key}
                  type="button"
                  aria-pressed={on}
                  onClick={() => setCamadas(on ? camadas.filter((k) => k !== c.key) : [...camadas, c.key])}
                  className={`flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs ${on ? "border-gold/60 bg-gold/10" : "border-border text-muted"}`}
                >
                  <span aria-hidden className="h-2.5 w-2.5 rounded-full" style={{ background: c.cor }} />
                  {c.nome}
                </button>
              );
            })}
          </div>
          <div className="relative aspect-square w-full overflow-hidden rounded-md">
            <Imagem
              sources={[MAP_IMAGE]}
              alt=""
              width={560}
              height={560}
              className="h-full w-full object-cover brightness-[0.8]"
              fallback={<span className="block h-full w-full bg-background" />}
            />
            <svg viewBox="0 0 1000 1000" className="absolute inset-0 h-full w-full" aria-label="Pontos do mapa">
              {PONTOS.filter((p) => camadas.includes(p.camada)).map((p, i) => (
                <Marcador
                  key={p.id}
                  p={p}
                  ordem={i}
                  ativo={p.id === escolhido}
                  aceso={acesos.has(p.id)}
                  onEscolher={() => setEscolhido(p.id === escolhido ? null : p.id)}
                />
              ))}
            </svg>
          </div>
        </div>

        <Detalhe ponto={ponto} />
      </div>

      <Relogio evento={evento} onEvento={(id) => setEvento(id === evento ? null : id)} />
    </section>
  );
}

function corDa(camada: Camada) {
  return CAMADAS.find((c) => c.key === camada)?.cor ?? "var(--gold)";
}

function Marcador({
  p,
  ordem,
  ativo,
  aceso,
  onEscolher,
}: {
  p: PontoDoMapa;
  ordem: number;
  ativo: boolean;
  aceso: boolean;
  onEscolher: () => void;
}) {
  const cor = corDa(p.camada);
  return (
    <g
      role="button"
      tabIndex={0}
      aria-label={p.nome}
      aria-pressed={ativo}
      onClick={onEscolher}
      onKeyDown={(e) => {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          onEscolher();
        }
      }}
      className="surge cursor-pointer outline-none"
      style={{ animationDelay: `${ordem * 70}ms` }}
    >
      {(ativo || aceso) && (
        <circle cx={p.x} cy={p.y} r={46} fill="none" stroke={cor} strokeWidth={6} className="mapa-onda" />
      )}
      <circle cx={p.x} cy={p.y} r={34} fill="transparent" />
      <circle
        cx={p.x}
        cy={p.y}
        r={ativo || aceso ? 20 : 15}
        fill={cor}
        stroke="var(--background)"
        strokeWidth={5}
        className={aceso ? "pulsar" : undefined}
      />
    </g>
  );
}

function Detalhe({ ponto }: { ponto: PontoDoMapa | null }) {
  if (!ponto) {
    return (
      <Card title="Toque num ponto do mapa">
        <ul className="space-y-2 text-sm">
          {CAMADAS.map((c) => (
            <li key={c.key} className="flex items-center gap-2">
              <span aria-hidden className="h-3 w-3 rounded-full" style={{ background: c.cor }} />
              <strong>{c.nome}</strong>
              <span className="text-muted">· {PONTOS.filter((p) => p.camada === c.key).length} no mapa</span>
            </li>
          ))}
        </ul>
        <p className="mt-3 text-xs text-muted">
          Use também o relógio abaixo: ao escolher um evento, os pontos ligados a ele acendem no mapa.
        </p>
      </Card>
    );
  }
  const cor = corDa(ponto.camada);
  return (
    <section
      key={ponto.id}
      className="surge card-edge space-y-2 rounded-lg border bg-card p-4"
      style={{ borderColor: `color-mix(in srgb, ${cor} 60%, transparent)` }}
    >
      <p className="flex items-center gap-2 text-sm" style={{ color: cor }}>
        <span aria-hidden className="h-2.5 w-2.5 rounded-full" style={{ background: cor }} />
        {CAMADAS.find((c) => c.key === ponto.camada)?.nome}
      </p>
      <h2 className="text-xl font-semibold">{ponto.nome}</h2>
      <p className="text-sm">{ponto.texto}</p>
    </section>
  );
}

/** Relógio da partida: uma faixa por evento com as marcas de cada minuto, um cursor e os próximos eventos. */
function Relogio({ evento, onEvento }: { evento: string | null; onEvento: (id: string) => void }) {
  const [minuto, setMinuto] = useState(0);
  const [tocando, setTocando] = useState(false);
  useEffect(() => {
    if (!tocando) {
      return;
    }
    const t = setInterval(() => setMinuto((m) => (m >= ATE ? 0 : m + 1)), 700);
    return () => clearInterval(t);
  }, [tocando]);
  const pct = (m: number) => `${(m / ATE) * 100}%`;
  const vem = proximos(minuto);

  return (
    <Card title="Relógio da partida">
      <div className="space-y-4">
        <div className="flex flex-wrap items-center gap-3">
          <button
            type="button"
            onClick={() => setTocando(!tocando)}
            className="rounded-full border border-gold/60 px-3 py-1 text-sm text-gold hover:bg-gold/10"
          >
            {tocando ? "❚❚ Pausar" : "▶ Tocar"}
          </button>
          <label htmlFor="minuto-partida" className="text-sm text-muted">
            Minuto
          </label>
          <input
            id="minuto-partida"
            type="range"
            min={0}
            max={ATE}
            value={minuto}
            onChange={(e) => setMinuto(Number(e.target.value))}
            className="w-48 accent-[var(--gold)]"
          />
          <strong className="tabular-nums text-lg">{minuto}:00</strong>
        </div>

        <div className="space-y-2">
          {EVENTOS.map((e) => {
            const on = evento === e.id;
            return (
              <button
                key={e.id}
                type="button"
                aria-pressed={on}
                onClick={() => onEvento(e.id)}
                className={`grid w-full grid-cols-[9rem_1fr] items-center gap-3 rounded-md p-1 text-left text-xs sm:grid-cols-[12rem_1fr] ${on ? "bg-gold/10" : "hover:bg-background/60"}`}
              >
                <span className="truncate font-semibold" style={{ color: e.cor }}>
                  {e.nome}
                </span>
                <span className="relative block h-4 rounded-full bg-border/50">
                  <span
                    aria-hidden
                    className="absolute -inset-y-1 w-0.5 bg-foreground/70 transition-[left] duration-500"
                    style={{ left: pct(minuto) }}
                  />
                  {minutosDoEvento(e, ATE).map((m) => (
                    <span
                      key={m}
                      aria-hidden
                      className={`absolute top-1/2 h-3 w-3 -translate-x-1/2 -translate-y-1/2 rounded-full ${m <= minuto ? "" : "opacity-40"}`}
                      style={{ left: pct(m), background: e.cor }}
                    />
                  ))}
                </span>
              </button>
            );
          })}
          <div className="grid grid-cols-[9rem_1fr] items-center gap-3 p-1 text-xs sm:grid-cols-[12rem_1fr]">
            <span className="font-semibold text-gold">Empilhar ({`x:${EMPILHAR.inicio}–x:${EMPILHAR.fim}`})</span>
            <span className="relative block h-4 rounded-full bg-border/50">
              <span
                aria-hidden
                className="absolute -inset-y-1 w-0.5 bg-foreground/70 transition-[left] duration-500"
                style={{ left: pct(minuto) }}
              />
              {Array.from({ length: ATE }, (_, i) => i + 1).map((m) => (
                <span
                  key={m}
                  aria-hidden
                  className="absolute top-1/2 h-3 w-[3px] -translate-y-1/2 rounded bg-gold/70"
                  style={{ left: `calc(${pct(m - 1)} + ${(EMPILHAR.inicio / 60 / ATE) * 100}%)` }}
                />
              ))}
            </span>
          </div>
        </div>

        <div className="grid grid-cols-[9rem_1fr] gap-3 px-1 text-[10px] text-muted sm:grid-cols-[12rem_1fr]">
          <span />
          <span className="relative block h-3">
            {[0, 5, 10, 15, 20, 25, 30].map((m) => (
              <span key={m} className="absolute -translate-x-1/2" style={{ left: pct(m) }}>
                {m}:00
              </span>
            ))}
          </span>
        </div>

        <div>
          <h3 className="mb-2 text-sm font-semibold">A partir de {minuto}:00</h3>
          <ul className="grid gap-2 sm:grid-cols-2">
            {vem.map(({ e, em }) => (
              <li
                key={e.id}
                className="flex items-start gap-2 rounded-lg border border-border bg-background/40 p-2.5 text-sm"
              >
                <span
                  className="mt-0.5 rounded-full px-2 py-0.5 text-xs font-semibold tabular-nums text-background"
                  style={{ background: e.cor }}
                >
                  {em === minuto ? "agora" : `${em}:00`}
                </span>
                <span>
                  <strong className="block">{e.nome}</strong>
                  <span className="text-xs text-muted">{e.texto}</span>
                </span>
              </li>
            ))}
            <li className="flex items-start gap-2 rounded-lg border border-border bg-background/40 p-2.5 text-sm">
              <span className="mt-0.5 rounded-full bg-gold px-2 py-0.5 text-xs font-semibold tabular-nums text-background">
                {minuto}:{EMPILHAR.inicio}
              </span>
              <span>
                <strong className="block">Empilhar acampamentos</strong>
                <span className="text-xs text-muted">
                  Os acampamentos voltam a cada minuto cheio. Puxe os monstros entre x:53 e x:55 para dobrar o
                  acampamento.
                </span>
              </span>
            </li>
          </ul>
        </div>
      </div>
    </Card>
  );
}
