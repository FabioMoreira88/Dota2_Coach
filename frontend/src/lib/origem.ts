/**
 * De onde o jogador veio: o código de um link de indicação (?ref=fulano) ou de uma campanha (?utm_source=...).
 * Fica no navegador por 60 dias; vale o primeiro link. Vai junto na assinatura para o admin ver qual canal traz
 * assinantes. Não identifica ninguém: é só o código do link.
 */
const CHAVE = "origem";
const VALIDADE_MS = 60 * 24 * 60 * 60 * 1000;
const FORMATO = /^[a-z0-9_-]{1,40}$/;

type Guardada = { codigo: string; em: number };

/** Normaliza o código do link; null se não serve. */
export function normalizarOrigem(texto: string | null | undefined): string | null {
  const codigo = (texto ?? "").trim().toLowerCase();
  return FORMATO.test(codigo) ? codigo : null;
}

function lerGuardada(agora: number): Guardada | null {
  try {
    const bruto = window.localStorage.getItem(CHAVE);
    const g = bruto ? (JSON.parse(bruto) as Guardada) : null;
    return g && normalizarOrigem(g.codigo) && agora - g.em < VALIDADE_MS ? g : null;
  } catch {
    return null;
  }
}

/** Guarda o código do link da página aberta, se houver um e ainda não houver outro guardado. */
export function capturarOrigem(busca: string, agora = Date.now()) {
  const params = new URLSearchParams(busca);
  const codigo = normalizarOrigem(params.get("ref") ?? params.get("utm_source"));
  if (!codigo || lerGuardada(agora)) {
    return;
  }
  try {
    window.localStorage.setItem(CHAVE, JSON.stringify({ codigo, em: agora } satisfies Guardada));
  } catch {
    // Navegador sem armazenamento: segue sem a origem.
  }
}

/** O código guardado, ou undefined. */
export function lerOrigem(agora = Date.now()): string | undefined {
  return lerGuardada(agora)?.codigo;
}
