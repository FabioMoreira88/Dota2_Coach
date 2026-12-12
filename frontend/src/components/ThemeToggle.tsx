"use client";

import { useSyncExternalStore } from "react";
import { applyTheme, currentTheme, type Theme } from "@/lib/theme";

const listeners = new Set<() => void>();

function subscribe(listener: () => void) {
  listeners.add(listener);
  const media = window.matchMedia?.("(prefers-color-scheme: dark)");
  media?.addEventListener("change", listener);
  return () => {
    listeners.delete(listener);
    media?.removeEventListener("change", listener);
  };
}

/** Alterna entre fundo claro e escuro; a escolha fica guardada no navegador. */
export function ThemeToggle() {
  // No servidor não se sabe o tema; o botão fica neutro até a página carregar.
  const theme = useSyncExternalStore<Theme | null>(subscribe, currentTheme, () => null);
  const next: Theme = theme === "dark" ? "light" : "dark";
  return (
    <button
      type="button"
      onClick={() => {
        applyTheme(next);
        listeners.forEach((l) => l());
      }}
      aria-label={theme ? `Mudar para o tema ${next === "dark" ? "escuro" : "claro"}` : "Mudar o tema"}
      title={theme ? `Tema ${next === "dark" ? "escuro" : "claro"}` : undefined}
      className="rounded border border-border px-2 py-1 text-sm text-muted hover:text-foreground"
    >
      {theme === "dark" ? "☀" : theme === "light" ? "☾" : "◐"}
    </button>
  );
}
