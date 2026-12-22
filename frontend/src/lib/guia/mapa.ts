/**
 * Guia do mapa: pontos fixos desenhados sobre o mapa da OpenDota (coordenadas de 0 a 1000, Iluminado embaixo à
 * esquerda, como no fundo do app) e os horários que se repetem em toda partida. Texto nosso.
 */

export type Camada = "runas" | "roshan" | "portais" | "bases";

export const CAMADAS: { key: Camada; nome: string; cor: string }[] = [
  { key: "runas", nome: "Runas", cor: "#3f9be0" },
  { key: "roshan", nome: "Roshan", cor: "#e2603f" },
  { key: "portais", nome: "Portais", cor: "#b06ee6" },
  { key: "bases", nome: "Bases", cor: "var(--gold)" },
];

export interface PontoDoMapa {
  id: string;
  camada: Camada;
  nome: string;
  x: number;
  y: number;
  texto: string;
}

export const PONTOS: PontoDoMapa[] = [
  {
    id: "runa-poder-cima",
    camada: "runas",
    nome: "Runa de poder (rio de cima)",
    x: 375,
    y: 425,
    texto:
      "Dupla de dano, velocidade, ilusão, invisibilidade, regeneração, escudo ou arcana. Quem controla o rio leva.",
  },
  {
    id: "runa-poder-baixo",
    camada: "runas",
    nome: "Runa de poder (rio de baixo)",
    x: 625,
    y: 575,
    texto: "Só uma das duas runas de poder aparece por vez. Olhe as duas antes de sair da rota.",
  },
  {
    id: "runa-sabedoria-iluminado",
    camada: "runas",
    nome: "Runa de sabedoria (Iluminado)",
    x: 35,
    y: 470,
    texto: "Dá experiência para o herói que pegar, mais para quem está atrás. Os suportes costumam buscar.",
  },
  {
    id: "runa-sabedoria-temido",
    camada: "runas",
    nome: "Runa de sabedoria (Temido)",
    x: 965,
    y: 530,
    texto: "Fica no fundo da selva inimiga: vá com visão ou com o time por perto.",
  },
  {
    id: "roshan-cima",
    camada: "roshan",
    nome: "Covil do Roshan (de cima)",
    x: 300,
    y: 340,
    texto:
      "O Roshan troca de covil com o dia e a noite. Matar ele dá o Aegis e, nas próximas vezes, queijo e fragmento.",
  },
  {
    id: "roshan-baixo",
    camada: "roshan",
    nome: "Covil do Roshan (de baixo)",
    x: 660,
    y: 665,
    texto: "Antes de fazer Roshan, tenha visão em volta do covil e saiba onde estão os heróis inimigos.",
  },
  {
    id: "portal-cima",
    camada: "portais",
    nome: "Portal (canto de cima)",
    x: 50,
    y: 30,
    texto: "Os portais gêmeos levam de um canto do mapa ao outro depois de alguns segundos canalizando.",
  },
  {
    id: "portal-baixo",
    camada: "portais",
    nome: "Portal (canto de baixo)",
    x: 930,
    y: 960,
    texto: "Bom para rotacionar entre as rotas laterais sem gastar um Teleporte.",
  },
  {
    id: "base-iluminado",
    camada: "bases",
    nome: "Base do Iluminado",
    x: 35,
    y: 925,
    texto: "Fonte e Ancestral do Iluminado.",
  },
  {
    id: "base-temido",
    camada: "bases",
    nome: "Base do Temido",
    x: 915,
    y: 95,
    texto: "Fonte e Ancestral do Temido.",
  },
];

export interface EventoDoRelogio {
  id: string;
  /** Primeiro minuto em que acontece. */
  minuto: number;
  /** De quantos em quantos minutos se repete; nulo quando acontece uma vez. */
  repete: number | null;
  nome: string;
  texto: string;
  /** Pontos do mapa que o evento acende. */
  pontos: string[];
  cor: string;
}

export const EVENTOS: EventoDoRelogio[] = [
  {
    id: "agua",
    minuto: 2,
    repete: null,
    nome: "Runas de água (2:00 e 4:00)",
    texto: "Recuperam vida e mana na fase de rotas. Aparecem só aos 2 e aos 4 minutos.",
    pontos: ["runa-poder-cima", "runa-poder-baixo"],
    cor: "#3f9be0",
  },
  {
    id: "poder",
    minuto: 6,
    repete: 2,
    nome: "Runa de poder",
    texto: "A partir dos 6 minutos, uma runa de poder a cada 2 minutos, num dos dois pontos do rio.",
    pontos: ["runa-poder-cima", "runa-poder-baixo"],
    cor: "#3f9be0",
  },
  {
    id: "sabedoria",
    minuto: 7,
    repete: 7,
    nome: "Runas de sabedoria",
    texto: "Aos 7 minutos e depois a cada 7, uma em cada lado do mapa.",
    pontos: ["runa-sabedoria-iluminado", "runa-sabedoria-temido"],
    cor: "#5fbf6f",
  },
  {
    id: "dia-noite",
    minuto: 5,
    repete: 5,
    nome: "Dia e noite",
    texto: "O ciclo muda a cada 5 minutos. De noite quase todo herói enxerga menos, e o Roshan muda de covil.",
    pontos: ["roshan-cima", "roshan-baixo"],
    cor: "#8a8f98",
  },
];

/** Acampamentos voltam a cada minuto cheio: empilhe puxando os monstros entre x:53 e x:55. */
export const EMPILHAR = { inicio: 53, fim: 55 };

/** Minutos (até o limite) em que um evento acontece. */
export function minutosDoEvento(e: EventoDoRelogio, ate: number) {
  if (e.id === "agua") {
    return [2, 4].filter((m) => m <= ate);
  }
  if (e.repete == null) {
    return e.minuto <= ate ? [e.minuto] : [];
  }
  const out: number[] = [];
  for (let m = e.minuto; m <= ate; m += e.repete) {
    out.push(m);
  }
  return out;
}

/** O próximo evento de cada tipo a partir de um minuto da partida. */
export function proximos(minuto: number) {
  return EVENTOS.map((e) => ({ e, em: minutosDoEvento(e, 90).find((m) => m >= minuto) ?? null })).filter(
    (p): p is { e: EventoDoRelogio; em: number } => p.em != null,
  );
}
