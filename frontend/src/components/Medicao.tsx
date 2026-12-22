"use client";

import { useEffect } from "react";
import { capturarOrigem } from "@/lib/origem";

/** Endereço do Umami no mesmo domínio (o Caddy repassa /estatisticas para ele), dentro da CSP 'self'. */
export const UMAMI_CAMINHO = "/estatisticas";

/**
 * Guarda o código do link de indicação e liga a contagem de visitas do Umami, se o servidor tiver uma. O Umami não
 * usa cookies nem guarda quem é você: só conta visitas, páginas e de onde vieram.
 */
export function Medicao() {
  useEffect(() => {
    capturarOrigem(window.location.search);
    let cancelado = false;
    fetch("/medicao")
      .then((r) => (r.ok ? (r.json() as Promise<{ siteId?: string }>) : { siteId: "" }))
      .then(({ siteId }) => {
        if (cancelado || !siteId || document.getElementById("umami")) {
          return;
        }
        const script = document.createElement("script");
        script.id = "umami";
        script.defer = true;
        script.src = `${UMAMI_CAMINHO}/script.js`;
        script.dataset.websiteId = siteId;
        script.dataset.hostUrl = `${window.location.origin}${UMAMI_CAMINHO}`;
        script.dataset.doNotTrack = "true";
        document.head.appendChild(script);
      })
      .catch(() => {
        // Sem contagem: o site segue normal.
      });
    return () => {
      cancelado = true;
    };
  }, []);
  return null;
}
