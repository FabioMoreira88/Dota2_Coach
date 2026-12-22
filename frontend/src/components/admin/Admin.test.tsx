import { fireEvent, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { Admin } from "./Admin";

const ME = { "GET /api/v1/me": { body: { steamId64: "1", accountId: 34839344, position: "MID" } } };

afterEach(() => vi.unstubAllGlobals());

describe("Admin", () => {
  it("quem não é admin vê a recusa", async () => {
    stubApi({
      ...ME,
      "GET /api/v1/admin/resumo": {
        status: 403,
        body: { code: "ADMIN_ONLY", message: "Página só para a administração." },
      },
    });
    renderWithClient(<Admin />);
    expect(await screen.findByRole("alert")).toHaveTextContent("Página só para a administração.");
  });

  it("mostra os números e dá Pro por 30 dias", async () => {
    const calls = stubApi({
      ...ME,
      "GET /api/v1/admin/resumo": {
        body: {
          pro: 12,
          fundador: 40,
          fundadorVagasRestantes: 60,
          reembolsos30Dias: 1,
          porOrigem: { "twitch-fulano": 7, direto: 5 },
        },
      },
      "PUT /api/v1/admin/contas/555/assinatura": {
        body: { plan: "PRO", planName: "Pro", status: "ATIVA", fimPeriodo: "2027-01-21T12:00:00Z" },
      },
    });
    renderWithClient(<Admin />);

    expect(await screen.findByText("Vagas de Fundador")).toBeInTheDocument();
    expect(screen.getByText("60")).toBeInTheDocument();
    expect(screen.getByText("twitch-fulano")).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText(/Conta/), { target: { value: "555" } });
    fireEvent.click(screen.getByRole("button", { name: "Dar plano" }));

    expect(await screen.findByText(/Plano atual:/)).toHaveTextContent("Pro");
    const put = calls.find((c) => c.method === "PUT");
    expect(await put?.json()).toEqual({ plano: "PRO", dias: 30 });
  });
});
