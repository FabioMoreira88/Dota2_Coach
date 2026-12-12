export type Theme = "light" | "dark";

export const THEME_KEY = "tema";

/**
 * Roda antes da página aparecer (no <head>) para aplicar o tema guardado sem piscar.
 * Sem escolha guardada, o CSS segue o tema do sistema.
 */
export const THEME_BOOT_SCRIPT = `try{var t=localStorage.getItem("${THEME_KEY}");if(t==="light"||t==="dark")document.documentElement.dataset.theme=t}catch(e){}`;

/** Tema em uso agora: o escolhido, ou o do sistema. */
export function currentTheme(): Theme {
  const chosen = document.documentElement.dataset.theme;
  if (chosen === "light" || chosen === "dark") {
    return chosen;
  }
  return window.matchMedia?.("(prefers-color-scheme: dark)").matches ? "dark" : "light";
}

export function applyTheme(theme: Theme) {
  document.documentElement.dataset.theme = theme;
  try {
    localStorage.setItem(THEME_KEY, theme);
  } catch {
    // Sem localStorage (modo privado restrito) o tema vale só nesta página.
  }
}
