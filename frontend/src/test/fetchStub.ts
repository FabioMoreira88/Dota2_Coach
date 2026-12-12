import { vi } from "vitest";

type Route = { status?: number; body?: unknown };

/**
 * Substitui o fetch global respondendo por "MÉTODO caminho?query" ou, sem essa chave, por "MÉTODO caminho"; guarda
 * as requisições feitas.
 */
export function stubApi(routes: Record<string, Route>) {
  const calls: Request[] = [];
  const fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const request = input instanceof Request ? input : new Request(new URL(String(input), "http://localhost"), init);
    calls.push(request);
    const url = new URL(request.url);
    const key = `${request.method} ${url.pathname}`;
    const route = routes[key + url.search] ?? routes[key];
    if (!route) {
      return new Response(JSON.stringify({ code: "NOT_FOUND" }), { status: 404 });
    }
    return new Response(route.body === undefined ? null : JSON.stringify(route.body), {
      status: route.status ?? 200,
      headers: { "Content-Type": "application/json" },
    });
  });
  vi.stubGlobal("fetch", fetchMock);
  return calls;
}
