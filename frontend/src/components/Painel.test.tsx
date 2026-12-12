import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { Painel } from "./Painel";

function renderWithClient() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={client}>
      <Painel />
    </QueryClientProvider>,
  );
}

afterEach(() => vi.unstubAllGlobals());

describe("Painel", () => {
  it("sem sessão oferece o login da Steam", async () => {
    vi.stubGlobal(
      "fetch",
      vi.fn(async () => new Response(JSON.stringify({ code: "UNAUTHORIZED" }), { status: 401 })),
    );
    renderWithClient();
    expect(await screen.findByText("Entrar com a Steam")).toHaveAttribute("href", "/api/v1/auth/steam/login");
  });

  it("logado mostra o nome e a posição informada", async () => {
    const me = { steamId64: "1", accountId: 34839344, profile: { personaName: "Fabio" }, position: "MID" };
    vi.stubGlobal(
      "fetch",
      vi.fn(
        async () => new Response(JSON.stringify(me), { status: 200, headers: { "Content-Type": "application/json" } }),
      ),
    );
    renderWithClient();
    expect(await screen.findByText("Olá, Fabio")).toBeInTheDocument();
    expect(screen.getByText("Posição principal: Meio (posição 2)")).toBeInTheDocument();
  });
});
