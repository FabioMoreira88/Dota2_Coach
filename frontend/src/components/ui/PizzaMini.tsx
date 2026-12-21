/** Pizza mini (para o percentual dentro do texto), que enche ao aparecer. */
export function PizzaMini({ valor, size = 16, cor = "var(--accent)" }: { valor: number; size?: number; cor?: string }) {
  const r = size / 2 - 1.5;
  const c = 2 * Math.PI * r;
  const v = Math.max(0, Math.min(1, valor));
  return (
    <svg aria-hidden width={size} height={size} viewBox={`0 0 ${size} ${size}`} className="inline-block align-[-3px]">
      <circle cx={size / 2} cy={size / 2} r={r} fill="none" stroke="var(--border)" strokeWidth={3} />
      <circle
        cx={size / 2}
        cy={size / 2}
        r={r}
        fill="none"
        stroke={cor}
        strokeWidth={3}
        strokeDasharray={c}
        strokeDashoffset={c * (1 - v)}
        transform={`rotate(-90 ${size / 2} ${size / 2})`}
        className="anel-animado"
        style={{ "--anel-total": c } as React.CSSProperties}
      />
    </svg>
  );
}
