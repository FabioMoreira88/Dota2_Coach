"use client";

import Link from "next/link";
import type { XRayDetail } from "@/lib/api/raio-x";
import { baixarTexto, markdownCompleto, nomeArquivo } from "@/lib/raio-x/exportar";

/** Menu "Baixar": o relatório em Markdown (como era antes) ou a versão para imprimir e salvar em PDF. */
export function Baixar({ id, detail }: { id: number; detail: XRayDetail }) {
  return (
    <details className="nao-imprimir relative">
      <summary className="cursor-pointer list-none rounded border border-gold px-3 py-1.5 text-sm font-medium text-gold hover:bg-[color-mix(in_srgb,var(--gold)_12%,transparent)]">
        ⤓ Baixar
      </summary>
      <div className="absolute right-0 z-20 mt-1 w-60 overflow-hidden rounded-md border border-border bg-card shadow-lg">
        <Link
          href={`/raio-x/${id}/imprimir`}
          target="_blank"
          className="block px-3 py-2 text-sm hover:bg-[color-mix(in_srgb,var(--gold)_10%,transparent)]"
        >
          <strong>PDF</strong>
          <span className="block text-xs text-muted">Abre a versão para imprimir ou salvar em PDF</span>
        </Link>
        <button
          type="button"
          onClick={() => baixarTexto(markdownCompleto(detail), nomeArquivo(detail.summary?.collectedAt, "md"))}
          className="block w-full border-t border-border px-3 py-2 text-left text-sm hover:bg-[color-mix(in_srgb,var(--gold)_10%,transparent)]"
        >
          <strong>Markdown (.md)</strong>
          <span className="block text-xs text-muted">O relatório em texto, igual ao de antes</span>
        </button>
      </div>
    </details>
  );
}
