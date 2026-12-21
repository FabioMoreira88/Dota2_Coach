/** Ícones do menu, desenhados aqui em traço simples (nada de arte do jogo). Herdam a cor do texto. */
const PATHS = {
  painel: "M4 4h7v7H4zM13 4h7v4h-7zM13 10h7v10h-7zM4 13h7v7H4z",
  raioX:
    "M12 5c-5 0-8.5 4.5-9.5 7 1 2.5 4.5 7 9.5 7s8.5-4.5 9.5-7c-1-2.5-4.5-7-9.5-7zM12 9a3 3 0 1 1 0 6 3 3 0 0 1 0-6zM3 3l3 3M21 3l-3 3",
  partidas: "M4 20l9-9M13 11l2-6 4-1-1 4-6 2M20 20l-9-9M11 11L9 5 5 4l1 4 6 2M6 16l2 2M18 16l-2 2",
  herois: "M12 3c-4 0-7 3-7 7v3l2 2v4h10v-4l2-2v-3c0-4-3-7-7-7zM9 12h.01M15 12h.01M9 16h6",
  evolucao: "M4 20h16M6 16l4-5 3 3 5-7M15 7h3v3",
  meta: "M4 18h16M5 18l-1-9 5 4 3-7 3 7 5-4-1 9",
  jogo: "M4 5.5h6.5v6.5H4zM13.5 5.5H20v6.5h-6.5zM4 15h6.5v4H4zM13.5 15H20v4h-6.5z",
  gravacao: "M12 4a8 8 0 1 0 0 16 8 8 0 0 0 0-16zM12 9.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5z",
} as const;

export type IconeMenu = keyof typeof PATHS;

export function Icone({ name, size = 18 }: { name: IconeMenu; size?: number }) {
  return (
    <svg
      aria-hidden
      viewBox="0 0 24 24"
      width={size}
      height={size}
      fill="none"
      stroke="currentColor"
      strokeWidth={1.8}
      strokeLinecap="round"
      strokeLinejoin="round"
      className="shrink-0"
    >
      <path d={PATHS[name]} />
    </svg>
  );
}
