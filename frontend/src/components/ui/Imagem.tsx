"use client";

import { type CSSProperties, useState } from "react";

/**
 * Imagem com endereços de reserva: se um falha, tenta o próximo; se todos falham, mostra {@code fallback}. As
 * imagens vêm de CDNs externos, sem passar pelo otimizador do Next.
 */
export function Imagem({
  sources,
  alt,
  width,
  height,
  className,
  style,
  fallback = null,
}: {
  sources: string[];
  alt: string;
  width: number;
  height: number;
  className?: string;
  style?: CSSProperties;
  fallback?: React.ReactNode;
}) {
  const [failed, setFailed] = useState<{ key: string; count: number }>({ key: "", count: 0 });
  const key = sources.join("|");
  const index = failed.key === key ? failed.count : 0;
  if (index >= sources.length) {
    return <>{fallback}</>;
  }
  return (
    // eslint-disable-next-line @next/next/no-img-element
    <img
      key={sources[index]}
      src={sources[index]}
      alt={alt}
      width={width}
      height={height}
      className={className}
      style={{ width, height, ...style }}
      onError={() => setFailed({ key, count: index + 1 })}
    />
  );
}
