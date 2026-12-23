"use client";

import { useQuery } from "@tanstack/react-query";

/** Quem vende o serviço; campos vazios quando o servidor não configurou. */
export type Vendedor = { nome: string; documento: string; email: string };

const VAZIO: Vendedor = { nome: "", documento: "", email: "" };

export function useVendedor() {
  return useQuery({
    queryKey: ["vendedor"],
    staleTime: Infinity,
    queryFn: async (): Promise<Vendedor> => {
      const r = await fetch("/vendedor");
      if (!r.ok) {
        return VAZIO;
      }
      const v = (await r.json()) as Partial<Vendedor>;
      return { nome: v.nome ?? "", documento: v.documento ?? "", email: v.email ?? "" };
    },
  });
}
