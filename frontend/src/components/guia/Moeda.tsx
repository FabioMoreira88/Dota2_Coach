/** Moeda de ouro desenhada, ao lado do preço. */
export function Moeda({ size = 14 }: { size?: number }) {
  return (
    <svg aria-hidden viewBox="0 0 16 16" width={size} height={size} className="inline-block shrink-0">
      <circle cx="8" cy="8" r="7" fill="#e8b84a" stroke="#a8781a" strokeWidth="1" />
      <circle cx="8" cy="8" r="4.2" fill="none" stroke="#a8781a" strokeWidth="0.9" opacity="0.8" />
      <path d="M6 5.5h3a1.5 1.5 0 0 1 0 3H6.5" fill="none" stroke="#7a5410" strokeWidth="0.9" opacity="0.7" />
    </svg>
  );
}
