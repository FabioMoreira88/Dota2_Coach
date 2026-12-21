import type { ReactNode } from "react";
import { Contagem } from "@/components/raio-x/Animados";

/** Banner das páginas da aba Jogo: título, texto, um contador e um fundo animado. */
export function BannerJogo({
  titulo,
  texto,
  total,
  rotulo,
  fundo,
}: {
  titulo: string;
  texto: string;
  total: number;
  rotulo: string;
  fundo?: ReactNode;
}) {
  return (
    <header className="banner-raiox card-edge relative overflow-hidden rounded-lg border border-border bg-card">
      {fundo}
      <div className="relative flex flex-wrap items-center gap-4 p-4 sm:p-5">
        <div className="min-w-0 flex-1 basis-72">
          <h1 className="text-2xl font-semibold">{titulo}</h1>
          <p className="max-w-2xl text-sm text-muted">{texto}</p>
        </div>
        <div className="surge flex items-center gap-3 rounded-lg border border-border bg-background/60 px-4 py-3">
          <p className="text-3xl font-semibold leading-none tabular-nums">
            <Contagem valor={total} formatar={(v) => String(Math.round(v ?? 0))} />
          </p>
          <p className="text-xs text-muted">{rotulo}</p>
        </div>
      </div>
    </header>
  );
}
