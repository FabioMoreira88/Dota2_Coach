"use client";

import { Imagem } from "@/components/ui/Imagem";
import { attributeIcon } from "@/lib/assets";
import { atributo } from "@/lib/guia/rotulos";

/** Ícone do atributo principal; sem a imagem da Valve, um disco na cor do atributo. */
export function IconeAtributo({
  attr,
  size = 20,
  decorativo = false,
}: {
  attr: string | null | undefined;
  size?: number;
  /** Com o nome do atributo escrito ao lado, a imagem fica sem texto alternativo. */
  decorativo?: boolean;
}) {
  const a = atributo(attr);
  const disco = (
    <svg aria-hidden viewBox="0 0 20 20" width={size} height={size} className="shrink-0">
      <circle cx="10" cy="10" r="8.5" fill={a.cor} fillOpacity="0.25" stroke={a.cor} strokeWidth="1.5" />
      <circle cx="10" cy="10" r="3.5" fill={a.cor} />
    </svg>
  );
  return (
    <Imagem
      sources={attributeIcon(a.key)}
      alt={decorativo ? "" : a.nome}
      width={size}
      height={size}
      className="shrink-0"
      fallback={disco}
    />
  );
}

/** Complexidade de 1 a 3 em losangos, como no cliente do jogo. */
export function Complexidade({ nivel, size = 9 }: { nivel: number | null | undefined; size?: number }) {
  if (!nivel) {
    return null;
  }
  return (
    <span
      role="img"
      aria-label={`Complexidade ${nivel} de 3`}
      title={`Complexidade ${nivel} de 3`}
      className="inline-flex gap-0.5"
    >
      {[1, 2, 3].map((n) => (
        <svg key={n} aria-hidden viewBox="0 0 10 10" width={size} height={size}>
          <path
            d="M5 0.6 9.4 5 5 9.4 0.6 5z"
            fill={n <= nivel ? "var(--gold)" : "transparent"}
            stroke="var(--gold)"
            strokeWidth="1"
          />
        </svg>
      ))}
    </span>
  );
}
