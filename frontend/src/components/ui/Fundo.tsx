/**
 * Fundo próprio do app, desenhado em código e sem arte do jogo: a prancheta tática de um coach. Um mapa genérico
 * de três rotas em traço fino (duas bases nos cantos, rotas, rio e torres), com anotações de jogada por cima
 * (rotação tracejada com seta, área circulada, marcações de visão e um X), e um calor de brasa embaixo. Tudo fica
 * fixo, atrás do conteúdo e apagado o bastante para não competir com ele.
 */

/** Torres ao longo de cada rota, nas duas metades do mapa. */
const TORRES: [number, number][] = [
  // rota de cima
  [150, 640],
  [150, 450],
  [300, 150],
  [520, 150],
  // meio
  [300, 700],
  [400, 600],
  [600, 400],
  [700, 300],
  // rota de baixo
  [480, 850],
  [700, 850],
  [850, 550],
  [850, 360],
];

/** Visões marcadas pelo coach: triângulos pequenos. */
const WARDS: [number, number][] = [
  [420, 330],
  [610, 690],
  [255, 560],
  [760, 470],
];

export function Fundo() {
  return (
    <div aria-hidden="true" className="fundo">
      <div className="fundo-brasa" />
      <svg className="fundo-mapa" viewBox="0 0 1000 1000" preserveAspectRatio="xMidYMid meet">
        <defs>
          <pattern id="fundo-grade" width="40" height="40" patternUnits="userSpaceOnUse">
            <path d="M40 0H0V40" fill="none" className="mapa-grade" />
          </pattern>
          <marker id="fundo-seta" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="7" markerHeight="7" orient="auto">
            <path d="M0 0 L10 5 L0 10 Z" className="nota-seta" />
          </marker>
        </defs>

        <rect x="60" y="60" width="880" height="880" rx="28" fill="url(#fundo-grade)" />
        <rect x="60" y="60" width="880" height="880" rx="28" className="mapa-traco" />

        {/* Rio: faixa dupla atravessando o mapa na diagonal. */}
        <path d="M70 330 C 300 380, 420 520, 520 640 S 680 900, 690 930" className="mapa-rio" />
        <path d="M110 290 C 340 340, 470 470, 570 590 S 720 860, 740 930" className="mapa-traco fino" />
        <path d="M70 370 C 280 430, 380 560, 470 680 S 620 900, 640 930" className="mapa-traco fino" />

        {/* Rotas. */}
        <path d="M150 820 L150 150 L820 150" className="mapa-rota" />
        <path d="M200 800 L800 200" className="mapa-rota" />
        <path d="M180 850 L850 850 L850 180" className="mapa-rota" />

        {/* Bases nos cantos. */}
        <path d="M95 905 L95 815 L140 775 L225 775 L225 860 L185 905 Z" className="mapa-base" />
        <path d="M905 95 L905 185 L860 225 L775 225 L775 140 L815 95 Z" className="mapa-base" />

        {TORRES.map(([x, y]) => (
          <rect key={`${x}-${y}`} x={x - 7} y={y - 7} width="14" height="14" rx="2" className="mapa-torre" />
        ))}

        {/* Anotações do coach. */}
        <path d="M470 530 C 560 640, 640 720, 790 800" className="nota" markerEnd="url(#fundo-seta)" />
        <path d="M330 220 C 260 300, 230 380, 210 470" className="nota" markerEnd="url(#fundo-seta)" />
        <ellipse cx="560" cy="250" rx="90" ry="55" className="nota" />
        <path d="M640 600 l24 24 m0 -24 l-24 24" className="nota forte" />
        {WARDS.map(([x, y]) => (
          <path
            key={`${x}-${y}`}
            d={`M${x} ${y - 11} L${x + 10} ${y + 7} L${x - 10} ${y + 7} Z`}
            className="nota-ward"
          />
        ))}
        <circle cx="760" cy="800" r="16" className="nota forte" />
      </svg>
    </div>
  );
}
