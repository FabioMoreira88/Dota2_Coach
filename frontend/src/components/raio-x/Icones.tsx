import type { TipoIcone } from "@/lib/raio-x/visual";

/** Cor de cada ícone: o desenho carrega a identidade; o texto ao lado continua na cor do texto. */
export const COR_ICONE: Record<TipoIcone, string> = {
  ouro: "var(--gold)",
  xp: "#8f7cf0",
  lasthit: "#e0913a",
  deny: "#4fb3c9",
  morte: "var(--bad)",
  kda: "var(--good)",
  dano: "#e0603a",
  tempo: "var(--muted)",
  vitoria: "var(--good)",
  partidas: "var(--accent)",
  grafico: "var(--accent)",
  alerta: "var(--bad)",
  alvo: "var(--good)",
  visao: "#4fb3c9",
  vida: "#e05a7a",
  item: "#c58f3a",
  rota: "#7fb069",
  raiox: "var(--accent)",
};

const DESENHOS: Record<TipoIcone, React.ReactNode> = {
  // Moeda com brilho.
  ouro: (
    <>
      <circle cx="12" cy="12" r="8.5" fill="currentColor" opacity="0.25" />
      <circle cx="12" cy="12" r="8.5" />
      <path d="M12 7.5v9M9.5 9.5c0-1 1.1-1.6 2.5-1.6s2.5.6 2.5 1.6-1.1 1.5-2.5 1.5-2.5.6-2.5 1.6 1.1 1.6 2.5 1.6 2.5-.6 2.5-1.6" />
    </>
  ),
  // Estrela de experiência.
  xp: (
    <path
      d="M12 3.5l2.5 5.3 5.8.7-4.3 4 1.1 5.7L12 16.4l-5.1 2.8 1.1-5.7-4.3-4 5.8-.7z"
      fill="currentColor"
      fillOpacity="0.25"
    />
  ),
  // Espada (o golpe final no creep).
  lasthit: (
    <>
      <path d="M19.5 4.5l-9 9M19.5 4.5h-4l-8 8M19.5 4.5v4l-8 8" />
      <path d="M6 15l3 3M4.5 19.5l3-3" />
    </>
  ),
  // Mão negando.
  deny: (
    <>
      <circle cx="12" cy="12" r="8.5" />
      <path d="M6 6l12 12" />
    </>
  ),
  // Caveira.
  morte: (
    <>
      <path
        d="M12 3.5c-4.4 0-7.5 3-7.5 7 0 2.3 1 4 2.5 5v3h10v-3c1.5-1 2.5-2.7 2.5-5 0-4-3.1-7-7.5-7z"
        fill="currentColor"
        fillOpacity="0.2"
      />
      <circle cx="9.2" cy="11" r="1.6" fill="currentColor" />
      <circle cx="14.8" cy="11" r="1.6" fill="currentColor" />
      <path d="M10 18.5v-2M14 18.5v-2M12 18.5v-2" />
    </>
  ),
  // Espadas cruzadas.
  kda: (
    <>
      <path d="M4.5 4.5l11 11M4.5 4.5h3l9 9M19.5 4.5l-11 11M19.5 4.5h-3l-9 9" />
      <path d="M15 18l3-3M6 15l3 3" />
    </>
  ),
  // Explosão.
  dano: (
    <path
      d="M12 2.5l2 5.5 5-3-2.5 5.5 5 1.5-5 2 2.5 5.5-5-3-2 5.5-2-5.5-5 3 2.5-5.5-5-2 5-1.5L5 5l5 3z"
      fill="currentColor"
      fillOpacity="0.25"
    />
  ),
  // Ampulheta.
  tempo: (
    <>
      <path d="M7 3.5h10M7 20.5h10M8 3.5c0 4 8 5 8 8.5s-8 4.5-8 8.5M16 3.5c0 4-8 5-8 8.5s8 4.5 8 8.5" />
    </>
  ),
  // Troféu.
  vitoria: (
    <>
      <path d="M8 4.5h8v5a4 4 0 01-8 0z" fill="currentColor" fillOpacity="0.25" />
      <path d="M8 6H5v1.5A3 3 0 008 10.5M16 6h3v1.5a3 3 0 01-3 3M12 13.5v3M8.5 20h7M9.5 20l.5-3.5h4l.5 3.5" />
    </>
  ),
  // Controle.
  partidas: (
    <>
      <rect x="3" y="8" width="18" height="9" rx="4.5" fill="currentColor" fillOpacity="0.2" />
      <path d="M7.5 11v3M6 12.5h3" />
      <circle cx="15.5" cy="11.5" r="1" fill="currentColor" />
      <circle cx="17.5" cy="13.5" r="1" fill="currentColor" />
    </>
  ),
  // Barras.
  grafico: (
    <>
      <path d="M4 20h16" />
      <rect x="5.5" y="12" width="3" height="6" rx="1" fill="currentColor" fillOpacity="0.3" />
      <rect x="10.5" y="7" width="3" height="11" rx="1" fill="currentColor" fillOpacity="0.3" />
      <rect x="15.5" y="9.5" width="3" height="8.5" rx="1" fill="currentColor" fillOpacity="0.3" />
    </>
  ),
  // Triângulo de alerta.
  alerta: (
    <>
      <path d="M12 4l9 15.5H3z" fill="currentColor" fillOpacity="0.2" />
      <path d="M12 10v4.5" />
      <circle cx="12" cy="17" r="0.9" fill="currentColor" />
    </>
  ),
  // Alvo.
  alvo: (
    <>
      <circle cx="12" cy="12" r="8.5" />
      <circle cx="12" cy="12" r="5" fill="currentColor" fillOpacity="0.2" />
      <circle cx="12" cy="12" r="1.6" fill="currentColor" />
    </>
  ),
  // Olho (visão e wards).
  visao: (
    <>
      <path
        d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12z"
        fill="currentColor"
        fillOpacity="0.2"
      />
      <circle cx="12" cy="12" r="3" fill="currentColor" />
    </>
  ),
  // Coração (sobrevivência).
  vida: (
    <path
      d="M12 20s-7.5-4.6-7.5-10A4.3 4.3 0 0112 7.6 4.3 4.3 0 0119.5 10c0 5.4-7.5 10-7.5 10z"
      fill="currentColor"
      fillOpacity="0.25"
    />
  ),
  // Bolsa de itens.
  item: (
    <>
      <path d="M5 9h14l-1.2 10.5H6.2z" fill="currentColor" fillOpacity="0.25" />
      <path d="M9 9V7a3 3 0 016 0v2" />
    </>
  ),
  // Rota (estrada com faixas).
  rota: (
    <>
      <path d="M8 20.5L10.5 3.5M16 20.5L13.5 3.5" />
      <path d="M12 6v2M12 11v2M12 16v2.5" />
    </>
  ),
  // Raio-X (olho com varredura).
  raiox: (
    <>
      <rect x="3.5" y="4.5" width="17" height="15" rx="3" fill="currentColor" fillOpacity="0.15" />
      <path d="M6.5 12S8.8 8.5 12 8.5s5.5 3.5 5.5 3.5-2.3 3.5-5.5 3.5-5.5-3.5-5.5-3.5z" />
      <circle cx="12" cy="12" r="1.4" fill="currentColor" />
      <path d="M3.5 12h2M18.5 12h2" />
    </>
  ),
};

/** Ícone desenhado de uma métrica (moeda para ouro, caveira para mortes...), decorativo. */
export function IconeMetrica({ tipo, size = 24, cor }: { tipo: TipoIcone; size?: number; cor?: string }) {
  return (
    <svg
      aria-hidden
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth={1.6}
      strokeLinecap="round"
      strokeLinejoin="round"
      style={{ color: cor ?? COR_ICONE[tipo] }}
      className="shrink-0"
    >
      {DESENHOS[tipo]}
    </svg>
  );
}

/** Ícone dentro de um disco com o fundo na cor do ícone, para cabeçalhos de cartão. */
export function Medalhao({ tipo, size = 40, cor }: { tipo: TipoIcone; size?: number; cor?: string }) {
  const c = cor ?? COR_ICONE[tipo];
  return (
    <span
      aria-hidden
      className="flex shrink-0 items-center justify-center rounded-full"
      style={{
        width: size,
        height: size,
        background: `color-mix(in srgb, ${c} 16%, transparent)`,
        boxShadow: `inset 0 0 0 1px color-mix(in srgb, ${c} 45%, transparent)`,
      }}
    >
      <IconeMetrica tipo={tipo} size={Math.round(size * 0.6)} cor={c} />
    </span>
  );
}
