import createClient, { type Middleware } from "openapi-fetch";
import type { paths } from "./schema";

/** Lê o token CSRF que o Spring deixa no cookie XSRF-TOKEN. */
export function csrfToken(cookie: string = typeof document === "undefined" ? "" : document.cookie) {
  const match = cookie.split("; ").find((part) => part.startsWith("XSRF-TOKEN="));
  return match ? decodeURIComponent(match.slice("XSRF-TOKEN=".length)) : null;
}

const SAFE_METHODS = new Set(["GET", "HEAD", "OPTIONS"]);

/** Toda chamada que muda algo leva o token CSRF; o backend recusa sem ele. */
export const csrfMiddleware: Middleware = {
  onRequest({ request }) {
    if (!SAFE_METHODS.has(request.method)) {
      const token = csrfToken();
      if (token) {
        request.headers.set("X-XSRF-TOKEN", token);
      }
    }
    return request;
  },
};

/** Cliente tipado da API, gerado do contrato OpenAPI do backend (npm run api:types). */
export const api = createClient<paths>({
  // No navegador a API está na mesma origem (o Next repassa /api para o backend).
  baseUrl: typeof window === "undefined" ? "" : window.location.origin,
  credentials: "same-origin",
  // Resolve o fetch na hora da chamada, para que testes possam substituí-lo.
  fetch: (request) => globalThis.fetch(request),
});
api.use(csrfMiddleware);

/** Caminhos que o navegador abre direto (redirecionamentos da Steam). */
export const STEAM_LOGIN_URL = "/api/v1/auth/steam/login";
