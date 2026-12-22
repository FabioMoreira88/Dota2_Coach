/**
 * Heróis com ícone do DotA original (Warcraft III) guardado em public/dota1/{chave}.png. A chave é a mesma do
 * Dota 2 (ex.: "pudge"). Arte do Warcraft III © Blizzard Entertainment.
 */
export const DOTA1_ICONES: ReadonlySet<string> = new Set<string>([]);

export function dota1Icone(heroKey: string | undefined) {
  return heroKey && DOTA1_ICONES.has(heroKey) ? `/dota1/${heroKey}.png` : null;
}
