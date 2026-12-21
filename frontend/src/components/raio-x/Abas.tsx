"use client";

import { type ReactNode, useId, useRef } from "react";

export type Aba = { id: string; titulo: string; icone?: ReactNode };

/** Abas acessíveis (setas do teclado trocam de aba). O conteúdo da aba ativa fica em {@code children}. */
export function Abas({
  abas,
  ativa,
  onChange,
  rotulo = "Partes do Raio-X",
  children,
}: {
  rotulo?: string;
  abas: Aba[];
  ativa: string;
  onChange: (id: string) => void;
  children: ReactNode;
}) {
  const base = useId();
  const refs = useRef<(HTMLButtonElement | null)[]>([]);
  const atual = Math.max(
    0,
    abas.findIndex((a) => a.id === ativa),
  );

  function mover(delta: number) {
    const proxima = (atual + delta + abas.length) % abas.length;
    onChange(abas[proxima].id);
    refs.current[proxima]?.focus();
  }

  return (
    <div>
      <div
        role="tablist"
        aria-label={rotulo}
        className="abas nao-imprimir flex gap-1 overflow-x-auto border-b border-border"
        onKeyDown={(e) => {
          if (e.key === "ArrowRight") mover(1);
          if (e.key === "ArrowLeft") mover(-1);
        }}
      >
        {abas.map((a, i) => {
          const selecionada = i === atual;
          return (
            <button
              key={a.id}
              ref={(el) => {
                refs.current[i] = el;
              }}
              type="button"
              role="tab"
              id={`${base}-${a.id}`}
              aria-selected={selecionada}
              aria-controls={`${base}-painel`}
              tabIndex={selecionada ? 0 : -1}
              onClick={() => onChange(a.id)}
              className={`-mb-px flex shrink-0 items-center gap-1.5 border-b-2 px-3 py-2 text-sm font-medium transition-colors ${
                selecionada ? "border-accent text-foreground" : "border-transparent text-muted hover:text-foreground"
              }`}
            >
              {a.icone}
              {a.titulo}
            </button>
          );
        })}
      </div>
      <div role="tabpanel" id={`${base}-painel`} aria-labelledby={`${base}-${abas[atual]?.id}`} className="pt-5">
        {children}
      </div>
    </div>
  );
}
