/** Anel pequeno de % (vitória, aderência...): verde a partir de {@code bom}, vermelho abaixo. */
export function Anel({
  valor,
  size = 44,
  bom = 0.5,
  rotulo,
  cor: corFixa,
  texto: textoFixo,
}: {
  valor: number | null;
  size?: number;
  bom?: number;
  rotulo: string;
  /** Cor no lugar do verde/vermelho (ex.: neutra quando o valor está na média). */
  cor?: string;
  /** Texto no meio no lugar do percentual arredondado. */
  texto?: string;
}) {
  const stroke = 5;
  const r = (size - stroke) / 2;
  const length = 2 * Math.PI * r;
  const v = valor == null ? 0 : Math.max(0, Math.min(1, valor));
  const cor = corFixa ?? (valor == null ? "var(--muted)" : valor >= bom ? "var(--good)" : "var(--bad)");
  const texto = textoFixo ?? (valor == null ? "—" : `${Math.round(v * 100)}%`);
  return (
    <svg width={size} height={size} viewBox={`0 0 ${size} ${size}`} role="img" aria-label={`${rotulo}: ${texto}`}>
      <circle cx={size / 2} cy={size / 2} r={r} fill="none" stroke="var(--border)" strokeWidth={stroke} />
      <circle
        cx={size / 2}
        cy={size / 2}
        r={r}
        fill="none"
        stroke={cor}
        strokeWidth={stroke}
        strokeLinecap="round"
        strokeDasharray={length}
        strokeDashoffset={length * (1 - v)}
        transform={`rotate(-90 ${size / 2} ${size / 2})`}
        className="anel-animado"
        style={{ "--anel-total": length } as React.CSSProperties}
      />
      <text
        x="50%"
        y="50%"
        dominantBaseline="central"
        textAnchor="middle"
        fontSize={size * 0.26}
        fontWeight={600}
        fill={cor}
      >
        {texto}
      </text>
    </svg>
  );
}
