/**
 * Guia curado dos itens mais decisivos: quando comprar, contra quem o item é essencial, contra quem ele não resolve,
 * o que o anula e os heróis que mais aproveitam. Texto nosso, curto, para ler de relance.
 *
 * As chaves são as internas do jogo: item sem o prefixo "item_" e herói sem "npc_dota_hero_" (ex.: "zuus" é o Zeus).
 */

export type Fase = "inicio" | "meio" | "fim";

export const FASES: { key: Fase; nome: string; minutos: string }[] = [
  { key: "inicio", nome: "Início", minutos: "0–15 min" },
  { key: "meio", nome: "Meio", minutos: "15–30 min" },
  { key: "fim", nome: "Fim", minutos: "30+ min" },
];

export interface GuiaItem {
  fase: Fase;
  /** Situações em que o item é a compra certa, uma frase curta cada. */
  quando: string[];
  /** Heróis contra quem o item é essencial, e o motivo em uma linha. */
  contra?: { motivo: string; herois: string[] };
  /** Heróis contra quem o item não adianta, e o motivo. */
  naoResolve?: { motivo: string; herois: string[] };
  /** Itens do inimigo que este item anula. */
  anula?: string[];
  /** Itens do inimigo que anulam este. */
  anuladoPor?: string[];
  /** Heróis que mais aproveitam o item. */
  melhores?: string[];
}

const REVELAM_INVISIVEL = ["gem", "dust", "ward_sentry"];
const INVISIVEIS = ["riki", "clinkz", "bounty_hunter", "nyx_assassin", "weaver"];
const ESCAPISTAS = ["antimage", "queenofpain", "storm_spirit", "ember_spirit", "puck", "void_spirit"];
const FISICOS = ["phantom_assassin", "ursa", "troll_warlord", "juggernaut", "slark", "sven"];
const MAGICOS = ["zuus", "lina", "leshrac", "skywrath_mage", "invoker"];
const ILUSOES = ["phantom_lancer", "naga_siren", "chaos_knight", "meepo", "terrorblade"];
const CURA = ["huskar", "alchemist", "necrolyte", "abaddon", "omniknight"];
const FURAM_IMUNIDADE = ["doom_bringer", "enigma", "bane", "beastmaster", "magnataur"];

export const GUIA_ITENS: Record<string, GuiaItem> = {
  black_king_bar: {
    fase: "meio",
    quando: ["O outro time tem muito controle", "Você precisa bater sem ser travado", "Magias estão te matando"],
    contra: { motivo: "Imunidade a magia corta stuns e dano mágico", herois: ["lion", "shadow_shaman", ...MAGICOS] },
    naoResolve: { motivo: "As ultimates deles atravessam a imunidade", herois: FURAM_IMUNIDADE },
    melhores: ["troll_warlord", "sven", "faceless_void", "gyrocopter", "drow_ranger"],
  },
  monkey_king_bar: {
    fase: "fim",
    quando: ["Você erra ataques demais", "O inimigo tem evasão"],
    contra: {
      motivo: "Ataques que não erram ignoram a evasão",
      herois: ["phantom_assassin", "windrunner", "brewmaster"],
    },
    anula: ["butterfly", "heavens_halberd"],
    melhores: ["troll_warlord", "sniper", "gyrocopter", "drow_ranger"],
  },
  silver_edge: {
    fase: "meio",
    quando: ["O inimigo vive de uma passiva", "Você quer iniciar invisível"],
    contra: {
      motivo: "Quebra desliga as passivas do alvo",
      herois: ["bristleback", "phantom_assassin", "spectre", "huskar", "tidehunter"],
    },
    anuladoPor: REVELAM_INVISIVEL,
    melhores: ["sven", "slardar", "monkey_king"],
  },
  nullifier: {
    fase: "fim",
    quando: ["O alvo foge com itens de salvar", "Você precisa travar o alvo em um lugar"],
    anula: ["ghost", "cyclone", "glimmer_cape", "aeon_disk", "wind_waker"],
    melhores: ["medusa", "gyrocopter", "troll_warlord"],
  },
  sheepstick: {
    fase: "fim",
    quando: ["Você precisa desligar um herói por inteiro", "O alvo tem muitas formas de fugir"],
    contra: { motivo: "Transformado, o alvo não usa skill nem item", herois: [...ESCAPISTAS, "slark"] },
    melhores: ["zuus", "invoker", "skywrath_mage"],
  },
  orchid: {
    fase: "inicio",
    quando: ["O alvo foge com skills", "Você quer matar sozinho"],
    contra: { motivo: "Silêncio impede a fuga e o revide", herois: ESCAPISTAS },
    anuladoPor: ["manta", "lotus_orb"],
    melhores: ["queenofpain", "storm_spirit", "riki"],
  },
  bloodthorn: {
    fase: "fim",
    quando: ["Você precisa de silêncio e dano juntos", "O alvo tem evasão"],
    contra: { motivo: "Silêncio mais acerto garantido", herois: [...ESCAPISTAS, "phantom_assassin"] },
    anuladoPor: ["manta", "lotus_orb"],
    melhores: ["troll_warlord", "sniper"],
  },
  abyssal_blade: {
    fase: "fim",
    quando: ["Você não consegue segurar o alvo", "Você precisa de um stun que fura imunidade"],
    contra: {
      motivo: "O stun da ativa passa até por BKB",
      herois: ["antimage", "slark", "ember_spirit", "storm_spirit"],
    },
    melhores: ["faceless_void", "phantom_assassin", "sven", "troll_warlord"],
  },
  butterfly: {
    fase: "fim",
    quando: ["O dano deles é de ataque", "Você quer mais agilidade e velocidade"],
    contra: { motivo: "Evasão faz os ataques errarem", herois: FISICOS },
    anuladoPor: ["monkey_king_bar", "bloodthorn"],
    melhores: ["terrorblade", "phantom_lancer", "faceless_void"],
  },
  spirit_vessel: {
    fase: "inicio",
    quando: ["O inimigo se cura muito", "Você quer pressão cedo nas lutas"],
    contra: { motivo: "Corta a cura e a regeneração do alvo", herois: CURA },
    melhores: ["spirit_breaker", "bounty_hunter", "nyx_assassin", "undying"],
  },
  shivas_guard: {
    fase: "meio",
    quando: ["Eles batem rápido", "Muitas ilusões ou unidades"],
    contra: { motivo: "Lentidão de ataque e dano em área", herois: [...ILUSOES, "troll_warlord"] },
  },
  blade_mail: {
    fase: "inicio",
    quando: ["Eles te focam com muito dano", "Você quer punir quem te bate"],
    contra: { motivo: "Devolve o dano que você recebe", herois: ["huskar", "ursa", "troll_warlord"] },
    melhores: ["axe", "centaur", "bristleback"],
  },
  heavens_halberd: {
    fase: "meio",
    quando: ["Um carregador decide as lutas batendo", "Você precisa ganhar tempo"],
    contra: { motivo: "Desarma: o alvo para de atacar", herois: FISICOS },
  },
  ghost: {
    fase: "meio",
    quando: ["Um herói físico pula em você", "Você precisa sobreviver alguns segundos"],
    contra: { motivo: "Forma etérea não leva ataque", herois: FISICOS },
    naoResolve: { motivo: "Etéreo, você leva mais dano mágico", herois: ["lina", "zuus", "skywrath_mage", "lion"] },
    anuladoPor: ["nullifier"],
  },
  glimmer_cape: {
    fase: "inicio",
    quando: ["Salvar um aliado focado", "Muito dano mágico no outro time"],
    contra: { motivo: "Invisível e com resistência mágica", herois: ["lina", "skywrath_mage", "lion"] },
    naoResolve: { motivo: "Eles enxergam quem está invisível", herois: ["bounty_hunter", "slardar"] },
    anuladoPor: [...REVELAM_INVISIVEL, "nullifier"],
  },
  lotus_orb: {
    fase: "meio",
    quando: ["Um herói te trava com uma skill de alvo", "Você quer devolver a magia"],
    contra: {
      motivo: "Reflete a skill de alvo para quem lançou",
      herois: ["doom_bringer", "legion_commander", "lion", "shadow_shaman", "bane"],
    },
    anula: ["orchid", "bloodthorn"],
  },
  pipe: {
    fase: "meio",
    quando: ["Dano mágico em área nas lutas", "Proteger o time todo de uma vez"],
    contra: { motivo: "Escudo mágico para todos ao redor", herois: MAGICOS },
    melhores: ["centaur", "tidehunter", "mars"],
  },
  crimson_guard: {
    fase: "meio",
    quando: ["Muitos ataques físicos ao mesmo tempo", "Ilusões batendo no time"],
    contra: { motivo: "Bloqueia dano de cada ataque para o time", herois: ILUSOES },
    melhores: ["centaur", "mars"],
  },
  eternal_shroud: {
    fase: "meio",
    quando: ["Você é o alvo do dano mágico", "Você quer mana de volta ao apanhar"],
    contra: { motivo: "Resistência mágica e escudo", herois: MAGICOS },
  },
  gem: {
    fase: "meio",
    quando: ["Herói invisível no outro time", "Você quer limpar as sentinelas deles"],
    contra: { motivo: "Revela invisíveis o tempo todo", herois: INVISIVEIS },
    anula: ["invis_sword", "silver_edge", "glimmer_cape"],
  },
  dust: {
    fase: "inicio",
    quando: ["Invisível tentando fugir ou matar", "Barato para ter sempre na bolsa"],
    contra: { motivo: "Revela invisíveis por alguns segundos", herois: INVISIVEIS },
    anula: ["invis_sword", "silver_edge", "glimmer_cape"],
  },
  ward_sentry: {
    fase: "inicio",
    quando: ["Invisível rondando a sua rota", "Limpar as wards deles"],
    contra: { motivo: "Mostra invisíveis numa área fixa", herois: INVISIVEIS },
    anula: ["invis_sword", "silver_edge", "glimmer_cape"],
  },
  manta: {
    fase: "meio",
    quando: ["Silêncio ou raiz te prendem", "Você quer ilusões para farmar"],
    contra: { motivo: "Ao ativar, limpa silêncio e raiz", herois: ["silencer", "riki"] },
    anula: ["orchid", "bloodthorn", "rod_of_atos"],
    melhores: ["antimage", "juggernaut", "terrorblade", "morphling"],
  },
  satanic: {
    fase: "fim",
    quando: ["Você precisa ficar de pé batendo", "Seu dano é alto e falta vida"],
    anuladoPor: ["spirit_vessel", "skadi"],
    melhores: ["skeleton_king", "sven", "chaos_knight"],
  },
  radiance: {
    fase: "meio",
    quando: ["Você quer farmar rápido", "Ilusões e unidades no outro time"],
    contra: { motivo: "Queima em área e faz errar ataques", herois: ["phantom_lancer", "naga_siren", "chaos_knight"] },
    melhores: ["spectre"],
  },
  bfury: {
    fase: "inicio",
    quando: ["Seu herói ataca corpo a corpo", "Você precisa farmar acampamentos rápido"],
    melhores: ["antimage", "juggernaut"],
  },
  mjollnir: {
    fase: "meio",
    quando: ["Ilusões e unidades no outro time", "Você quer velocidade de ataque"],
    contra: { motivo: "Raios pulam entre os alvos", herois: ["phantom_lancer", "naga_siren", "meepo"] },
  },
  sphere: {
    fase: "meio",
    quando: ["Uma skill de alvo decide a luta", "Você é o alvo de sempre"],
    contra: {
      motivo: "Bloqueia uma skill de alvo",
      herois: ["lion", "doom_bringer", "legion_commander", "bane", "bloodseeker"],
    },
  },
  aeon_disk: {
    fase: "fim",
    quando: ["Você morre antes de reagir", "Dano explosivo no outro time"],
    contra: { motivo: "Abaixo de 70% de vida, fica intocável por um instante", herois: ["lina", "lion", "zuus"] },
    anuladoPor: ["nullifier"],
  },
  rod_of_atos: {
    fase: "inicio",
    quando: ["O alvo foge andando ou com blink", "Você precisa segurar alguém de longe"],
    contra: { motivo: "Raiz impede andar e usar blink", herois: ["antimage", "queenofpain", "slark"] },
    anuladoPor: ["manta"],
  },
  skadi: {
    fase: "fim",
    quando: ["Você precisa de vida e mana", "O alvo se cura muito"],
    contra: { motivo: "Ataque gelado corta a cura do alvo", herois: ["huskar", "alchemist", "necrolyte"] },
    anula: ["satanic"],
    melhores: ["medusa"],
  },
  refresher: {
    fase: "fim",
    quando: ["Sua ultimate decide a luta", "Você quer duas ultimates seguidas"],
    melhores: ["enigma", "tidehunter", "magnataur", "faceless_void"],
  },
  invis_sword: {
    fase: "meio",
    quando: ["Você quer chegar sem ser visto", "Fugir de uma luta perdida"],
    anuladoPor: REVELAM_INVISIVEL,
  },
  force_staff: {
    fase: "inicio",
    quando: ["Tirar um aliado do perigo", "Fugir de quem corre atrás"],
    naoResolve: { motivo: "Prendem você numa área fechada", herois: ["mars", "disruptor"] },
  },
  hand_of_midas: {
    fase: "inicio",
    quando: ["Seu herói escala com nível e ouro", "A partida vai ser longa"],
  },
  travel_boots: {
    fase: "fim",
    quando: ["Defender e empurrar o mapa todo", "Você já tem os itens principais"],
  },
  mekansm: {
    fase: "inicio",
    quando: ["Lutas cedo com o time junto", "Muito dano em área do outro lado"],
  },
  guardian_greaves: {
    fase: "meio",
    quando: ["Seu time luta junto", "Precisa de cura e limpeza para todos"],
  },
};

export function guiaDoItem(key: string | undefined) {
  return key ? GUIA_ITENS[key] : undefined;
}

/** Itens do guia que são essenciais contra um herói, na ordem do guia. */
export function itensContra(heroKey: string) {
  return Object.entries(GUIA_ITENS)
    .filter(([, g]) => g.contra?.herois.includes(heroKey))
    .map(([key, g]) => ({ key, motivo: g.contra?.motivo ?? "" }));
}
