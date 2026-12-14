/** Emblema do app: um escudo com uma lâmina, desenhado aqui (nada do logo do jogo). */
export function Emblema({ size = 28 }: { size?: number }) {
  return (
    <svg aria-hidden viewBox="0 0 32 32" width={size} height={size}>
      <path d="M16 2 28 7v8c0 7.5-5.2 12.6-12 15C9.2 27.6 4 22.5 4 15V7z" fill="var(--accent)" />
      <path
        d="M16 5.2 25.2 9v6c0 5.9-3.9 10-9.2 12.1C10.7 25 6.8 20.9 6.8 15V9z"
        fill="none"
        stroke="var(--gold)"
        strokeWidth="1.2"
      />
      <path d="M16 8.5 18 19h-1.2v4h-1.6v-4H14z" fill="var(--gold)" />
      <path d="M12 19h8v1.4h-8z" fill="var(--gold)" />
    </svg>
  );
}
