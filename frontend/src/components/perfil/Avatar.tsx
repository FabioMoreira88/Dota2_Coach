/** Avatar da Steam; sem foto, a inicial do nome num círculo. */
export function Avatar({ url, name, size = 32 }: { url?: string | null; name: string; size?: number }) {
  if (!url) {
    return (
      <span
        aria-hidden
        className="inline-flex shrink-0 items-center justify-center rounded-full border border-gold bg-card font-display text-gold"
        style={{ width: size, height: size, fontSize: size * 0.45 }}
      >
        {name.slice(0, 1).toUpperCase()}
      </span>
    );
  }
  return (
    // Avatar vem do CDN da Steam, sem passar pelo otimizador do Next.
    // eslint-disable-next-line @next/next/no-img-element
    <img
      src={url}
      alt=""
      width={size}
      height={size}
      className="shrink-0 rounded-full border border-gold object-cover"
      style={{ width: size, height: size }}
    />
  );
}

/** Selo de quem tem Dota Plus. */
export function SeloPlus() {
  return (
    <span className="inline-flex items-center gap-1 rounded-full border border-gold px-2 py-0.5 text-xs font-medium text-gold">
      <svg aria-hidden viewBox="0 0 12 12" className="h-3 w-3 fill-current">
        <path d="M6 0l1.6 4.4H12L8.4 7.1 9.8 12 6 9.1 2.2 12l1.4-4.9L0 4.4h4.4z" />
      </svg>
      Dota Plus
    </span>
  );
}
