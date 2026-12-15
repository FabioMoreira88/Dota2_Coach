/**
 * % de vitória num anel: verde a partir de 50%, vermelho abaixo. O anel enche ao abrir a tela, e as vitórias e
 * derrotas ficam ao lado, cada uma na sua cor.
 */
export function MedidorVitorias({ wins, losses, size = 72 }: { wins: number; losses: number; size?: number }) {
  const total = wins + losses;
  if (total === 0) {
    return null;
  }
  const rate = wins / total;
  const stroke = 7;
  const r = (size - stroke) / 2;
  const length = 2 * Math.PI * r;
  const good = rate >= 0.5;
  const percent = `${(rate * 100).toFixed(1)}%`;
  return (
    <div className="flex items-center gap-3">
      <svg
        width={size}
        height={size}
        viewBox={`0 0 ${size} ${size}`}
        role="img"
        aria-label={`${percent} de vitória`}
        className="shrink-0"
      >
        <circle cx={size / 2} cy={size / 2} r={r} fill="none" stroke="var(--border)" strokeWidth={stroke} />
        <circle
          cx={size / 2}
          cy={size / 2}
          r={r}
          fill="none"
          stroke={good ? "var(--good)" : "var(--bad)"}
          strokeWidth={stroke}
          strokeLinecap="round"
          strokeDasharray={length}
          strokeDashoffset={length * (1 - rate)}
          transform={`rotate(-90 ${size / 2} ${size / 2})`}
          className="anel-animado"
          style={{ "--anel-total": length } as React.CSSProperties}
        />
        <text
          x="50%"
          y="50%"
          dominantBaseline="central"
          textAnchor="middle"
          className={`text-[13px] font-semibold ${good ? "fill-good" : "fill-bad"}`}
        >
          {percent}
        </text>
      </svg>
      <div className="text-sm leading-tight">
        <div>
          <strong className="text-good tabular-nums">{wins.toLocaleString("pt-BR")}</strong> vitórias
        </div>
        <div>
          <strong className="text-bad tabular-nums">{losses.toLocaleString("pt-BR")}</strong> derrotas
        </div>
        <div className="text-xs text-muted">{total.toLocaleString("pt-BR")} partidas</div>
      </div>
    </div>
  );
}
