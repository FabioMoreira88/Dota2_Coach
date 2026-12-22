import { Imagem } from "@/components/ui/Imagem";
import { dota1Icone } from "@/lib/guia/dota1";

/** O herói como era no DotA original, ao lado do banner; some quando não temos o ícone dele. */
export function Dota1Retrato({ heroKey, nome }: { heroKey: string; nome: string }) {
  const src = dota1Icone(heroKey);
  if (!src) {
    return null;
  }
  return (
    <figure className="surge inline-flex items-center gap-3 rounded-lg border border-border bg-background/60 p-2 pr-4">
      <Imagem
        sources={[src]}
        alt={`${nome} no DotA original`}
        width={56}
        height={56}
        className="rounded-md object-cover ring-2 ring-gold/60"
      />
      <figcaption className="text-xs leading-tight text-muted">
        <span className="block font-semibold text-foreground">No DotA original</span>
        Warcraft III, antes do Dota 2
      </figcaption>
    </figure>
  );
}
