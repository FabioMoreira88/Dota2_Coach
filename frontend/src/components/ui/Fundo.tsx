import { MAP_IMAGE, WARD_ICON } from "@/lib/assets";
import { FundoHerois } from "./FundoHerois";

/**
 * Fundo do app: a sala de estratégia do coach. O mapa real do jogo, escurecido e com vinheta, e por cima as
 * anotações de uma jogada (rotação tracejada que se desenha devagar, smoke circulado, X onde não ir e wards
 * plantadas). Com o jogador logado, os 5 heróis que ele mais joga entram como peças nas posições do mapa. Tudo fica
 * fixo, atrás do conteúdo e apagado o bastante para não competir com ele; a animação para quando o sistema pede
 * menos movimento. O mapa e os ícones vêm da OpenDota (arte da Valve, creditada no rodapé).
 */

/** Wards plantadas, em coordenadas do mapa (0 a 1000, Iluminado embaixo à esquerda). */
const WARDS: [number, number][] = [
  [455, 395],
  [640, 610],
  [300, 520],
  [735, 300],
];

export function Fundo() {
  return (
    <div aria-hidden="true" className="fundo">
      <div className="fundo-quadro">
        <div className="fundo-mapa-real" style={{ backgroundImage: `url(${MAP_IMAGE})` }} />
        <svg className="fundo-jogada" viewBox="0 0 1000 1000">
          <defs>
            <marker
              id="fundo-seta"
              viewBox="0 0 10 10"
              refX="8"
              refY="5"
              markerWidth="6"
              markerHeight="6"
              orient="auto"
            >
              <path d="M0 0 L10 5 L0 10 Z" className="jogada-seta" />
            </marker>
          </defs>
          {/* Rotação do meio para a rota de baixo, e do suporte para o topo. */}
          <path d="M500 500 C 560 600, 640 700, 770 820" className="jogada desenha" markerEnd="url(#fundo-seta)" />
          <path
            d="M330 640 C 260 560, 200 440, 175 330"
            className="jogada desenha atrasada"
            markerEnd="url(#fundo-seta)"
          />
          {/* Smoke no meio do rio e o X da área perigosa. */}
          <ellipse cx="600" cy="420" rx="85" ry="55" className="jogada circulo" />
          <path d="M790 470 l26 26 m0 -26 l-26 26" className="jogada forte" />
          {WARDS.map(([x, y]) => (
            <g key={`${x}-${y}`} className="jogada-ward">
              <circle cx={x} cy={y} r="22" className="jogada-ward-anel" />
              <image href={WARD_ICON} x={x - 16} y={y - 16} width="32" height="32" />
            </g>
          ))}
        </svg>
        <FundoHerois />
      </div>
      <div className="fundo-vinheta" />
    </div>
  );
}
