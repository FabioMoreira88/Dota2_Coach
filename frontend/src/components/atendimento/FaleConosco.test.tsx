import { fireEvent, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { FaleConosco } from "./FaleConosco";

const ME = { "GET /api/v1/me": { body: { steamId64: "1", accountId: 34839344, position: "MID" } } };

afterEach(() => vi.unstubAllGlobals());

describe("FaleConosco", () => {
  it("envia um bug e mostra a resposta em Minhas mensagens", async () => {
    const calls = stubApi({
      ...ME,
      "GET /api/v1/me/mensagens": {
        body: [
          {
            id: 1,
            tipo: "SUGESTAO",
            texto: "Coloquem modo escuro",
            status: "RESPONDIDA",
            criadaEm: "2026-12-20T12:00:00Z",
            resposta: "Já tem, no botão do canto!",
            respondidaEm: "2026-12-21T12:00:00Z",
          },
        ],
      },
      "POST /api/v1/me/mensagens": { status: 201, body: { id: 2, status: "NOVA" } },
    });
    renderWithClient(<FaleConosco />);

    expect(await screen.findByText("Já tem, no botão do canto!")).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText("Assunto"), { target: { value: "BUG" } });
    expect(screen.getByText(/a página de onde você veio e o navegador/)).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText("Mensagem"), { target: { value: "  O Raio-X travou  " } });
    fireEvent.click(screen.getByRole("button", { name: "Enviar" }));

    expect(await screen.findByRole("status")).toHaveTextContent("Mensagem enviada");
    const post = calls.find((c) => c.method === "POST");
    expect(await post?.json()).toEqual({ tipo: "BUG", texto: "O Raio-X travou" });
  });

  it("mostra o limite do dia", async () => {
    stubApi({
      ...ME,
      "GET /api/v1/me/mensagens": { body: [] },
      "POST /api/v1/me/mensagens": {
        status: 429,
        body: { code: "MESSAGE_LIMIT_REACHED", message: "Você já mandou 5 mensagens hoje." },
      },
    });
    renderWithClient(<FaleConosco />);

    expect(await screen.findByText("Você ainda não mandou nenhuma mensagem.")).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText("Mensagem"), { target: { value: "Mais uma ideia" } });
    fireEvent.click(screen.getByRole("button", { name: "Enviar" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("Você já mandou 5 mensagens hoje.");
  });
});
