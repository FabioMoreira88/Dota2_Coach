import { fireEvent, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { Privacidade } from "./Privacidade";

afterEach(() => vi.unstubAllGlobals());

describe("Privacidade", () => {
  it("sem login mostra a política e não mostra o botão de excluir", async () => {
    stubApi({ "GET /api/v1/me": { status: 401, body: {} } });
    renderWithClient(<Privacidade />);

    expect(screen.getByRole("heading", { name: "Com quem compartilhamos" })).toBeInTheDocument();
    expect(screen.getByText(/Anthropic/)).toBeInTheDocument();
    await new Promise((r) => setTimeout(r, 0));
    expect(screen.queryByRole("button", { name: "Excluir tudo" })).not.toBeInTheDocument();
  });

  it("só exclui depois de digitar a confirmação", async () => {
    const calls = stubApi({
      "GET /api/v1/me": { body: { steamId64: "1", accountId: 34839344, position: "MID" } },
      "DELETE /api/v1/me/conta": { status: 204 },
    });
    renderWithClient(<Privacidade />);

    const botao = await screen.findByRole("button", { name: "Excluir tudo" });
    expect(botao).toBeDisabled();
    fireEvent.change(screen.getByLabelText(/Para confirmar/), { target: { value: "excluir" } });
    expect(botao).toBeEnabled();
    fireEvent.click(botao);

    expect(await screen.findByRole("status")).toHaveTextContent("apagamos todos os seus dados");
    expect(calls.some((c) => c.method === "DELETE" && c.url.endsWith("/api/v1/me/conta"))).toBe(true);
  });
});
