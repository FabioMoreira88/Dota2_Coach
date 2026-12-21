"use client";

import { useEffect, useState } from "react";

function podeAnimar(): boolean {
  if (typeof window === "undefined" || typeof window.matchMedia !== "function") return false;
  if (document.documentElement.classList.contains("modo-impressao")) return false;
  return !window.matchMedia("(prefers-reduced-motion: reduce)").matches && !window.matchMedia("print").matches;
}

/**
 * Número que conta de zero até o valor em menos de um segundo. Sem animação (movimento reduzido, impressão, testes)
 * mostra o valor final direto.
 */
export function Contagem({
  valor,
  formatar,
  duracao = 900,
}: {
  valor: number | null | undefined;
  formatar: (v: number | null | undefined) => string;
  duracao?: number;
}) {
  // Só existe enquanto anima; parado, mostra o valor recebido.
  const [animado, setAnimado] = useState<number | null>(null);
  useEffect(() => {
    if (valor == null || !podeAnimar()) {
      return;
    }
    let quadro = 0;
    let inicio: number | null = null;
    const passo = (agora: number) => {
      // O relógio começa no primeiro quadro: o horário do quadro pode vir antes de um performance.now() anterior.
      inicio ??= agora;
      const t = Math.max(0, Math.min(1, (agora - inicio) / duracao));
      const suave = 1 - Math.pow(1 - t, 3);
      setAnimado(t < 1 ? valor * suave : null);
      if (t < 1) quadro = requestAnimationFrame(passo);
    };
    quadro = requestAnimationFrame(passo);
    return () => cancelAnimationFrame(quadro);
  }, [valor, duracao]);
  return <span className="tabular-nums">{formatar(animado ?? valor)}</span>;
}
