"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useRef } from "react";
import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { useXRay } from "@/lib/api/raio-x";
import { lerMetricas } from "@/lib/raio-x/metricas";
import { Banner } from "./Banner";
import { Comparacao } from "./Comparacao";
import { Fases } from "./Fases";
import { FocosCoach } from "./FocosCoach";
import { Herois } from "./Herois";
import { Itens } from "./Itens";
import { Meta } from "./Meta";
import { Padroes } from "./Padroes";
import { RelatorioCompleto } from "./RaioXDetalhe";
import { Resumo } from "./Resumo";

/**
 * Versão para imprimir: todas as abas em sequência, em fundo claro e com quebra de página entre elas. Abre a janela de
 * impressão sozinha (onde dá para escolher "Salvar como PDF").
 */
export function RaioXImpressao() {
  const params = useParams<{ id: string }>();
  const id = Number(params.id);
  return <RequireMe>{() => <Impressao id={id} />}</RequireMe>;
}

function Impressao({ id }: { id: number }) {
  const valid = Number.isSafeInteger(id) && id > 0;
  const xRay = useXRay(id, valid);
  const impresso = useRef(false);
  const pronto = !!xRay.data;

  useEffect(() => {
    document.documentElement.classList.add("modo-impressao");
    return () => document.documentElement.classList.remove("modo-impressao");
  }, []);

  useEffect(() => {
    if (!pronto || impresso.current || typeof window.print !== "function") {
      return;
    }
    impresso.current = true;
    // Dá um tempo para as imagens e os gráficos aparecerem antes de abrir a janela de impressão.
    const t = window.setTimeout(() => window.print(), 1200);
    return () => window.clearTimeout(t);
  }, [pronto]);

  if (!valid || xRay.data === null) {
    return <p>Raio-X não encontrado.</p>;
  }
  if (xRay.isPending) {
    return <p className="text-muted">Preparando a versão para imprimir…</p>;
  }
  if (xRay.isError) {
    return <p role="alert">{SERVER_ERROR}</p>;
  }
  const detail = xRay.data;
  const metrics = lerMetricas(detail.metrics);
  return (
    <div className="impressao space-y-6">
      <div className="nao-imprimir flex flex-wrap items-center justify-between gap-3 rounded-lg border border-gold/60 bg-card p-3 text-sm">
        <span>
          Na janela de impressão, escolha <strong>Salvar como PDF</strong> para baixar o arquivo.
        </span>
        <span className="flex gap-3">
          <Link href={`/raio-x/${id}`} className="text-muted hover:underline">
            Voltar ao Raio-X
          </Link>
          <button
            type="button"
            onClick={() => window.print()}
            className="rounded bg-accent px-3 py-1.5 font-medium text-white"
          >
            Imprimir ou salvar PDF
          </button>
        </span>
      </div>
      <Banner
        metrics={metrics}
        collectedAt={detail.summary?.collectedAt}
        position={detail.summary?.position}
        recentWindow={detail.summary?.recentWindow}
      />
      <section className="secao-impressao space-y-4">
        <h2 className="font-display text-xl font-bold text-gold">Resumo</h2>
        <Resumo detail={detail} metrics={metrics} />
      </section>
      <section className="secao-impressao space-y-4">
        <h2 className="font-display text-xl font-bold text-gold">Focos do coach</h2>
        <FocosCoach detail={detail} />
      </section>
      <section className="secao-impressao space-y-4">
        <h2 className="font-display text-xl font-bold text-gold">Heróis</h2>
        <Herois metrics={metrics} />
      </section>
      <section className="secao-impressao space-y-4">
        <h2 className="font-display text-xl font-bold text-gold">Fases do jogo</h2>
        <Fases metrics={metrics} />
      </section>
      <section className="secao-impressao space-y-4">
        <h2 className="font-display text-xl font-bold text-gold">Itens</h2>
        <Itens metrics={metrics} />
      </section>
      <section className="secao-impressao space-y-4">
        <h2 className="font-display text-xl font-bold text-gold">Comparação</h2>
        <Comparacao metrics={metrics} />
      </section>
      <section className="secao-impressao space-y-4">
        <h2 className="font-display text-xl font-bold text-gold">Meta</h2>
        <Meta metrics={metrics} />
      </section>
      <section className="secao-impressao space-y-4">
        <h2 className="font-display text-xl font-bold text-gold">Padrões</h2>
        <Padroes metrics={metrics} />
      </section>
      <section className="secao-impressao space-y-4">
        <RelatorioCompleto markdown={detail.markdown} />
      </section>
    </div>
  );
}
