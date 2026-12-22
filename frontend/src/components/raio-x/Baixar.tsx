"use client";

import Link from "next/link";
import { useState } from "react";
import type { XRayDetail } from "@/lib/api/raio-x";
import { dadosCartao, gerarCartao } from "@/lib/raio-x/cartao";
import { baixarArquivo, baixarTexto, markdownCompleto, nomeArquivo } from "@/lib/raio-x/exportar";
import { lerMetricas } from "@/lib/raio-x/metricas";

/**
 * Menu "Baixar": a versão para imprimir e salvar em PDF, o relatório em Markdown (como era antes) e um card em imagem
 * para compartilhar (pelo menu de compartilhar do celular, quando existe; senão, baixa o PNG).
 */
export function Baixar({ id, detail }: { id: number; detail: XRayDetail }) {
  const [gerando, setGerando] = useState(false);

  async function compartilhar() {
    setGerando(true);
    try {
      const fonte = getComputedStyle(document.querySelector("h1") ?? document.body).fontFamily;
      const png = await gerarCartao(dadosCartao(detail, lerMetricas(detail.metrics)), fonte);
      if (!png) return;
      const nome = nomeArquivo(detail.summary?.collectedAt, "png");
      const arquivo = new File([png], nome, { type: "image/png" });
      if (navigator.canShare?.({ files: [arquivo] })) {
        await navigator
          .share({ files: [arquivo], title: "Meu Raio-X de Dota 2 · Raio-X Coach" })
          .catch(() => undefined);
      } else {
        baixarArquivo(png, nome);
      }
    } finally {
      setGerando(false);
    }
  }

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
        <button
          type="button"
          disabled={gerando}
          onClick={compartilhar}
          className="block w-full border-t border-border px-3 py-2 text-left text-sm hover:bg-[color-mix(in_srgb,var(--gold)_10%,transparent)] disabled:opacity-60"
        >
          <strong>{gerando ? "Gerando imagem…" : "Imagem para compartilhar"}</strong>
          <span className="block text-xs text-muted">Um card com seus números e focos (PNG)</span>
        </button>
      </div>
    </details>
  );
}
