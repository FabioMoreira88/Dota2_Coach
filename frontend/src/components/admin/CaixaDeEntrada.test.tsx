import { fireEvent, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { prazo } from "@/lib/api/atendimento";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { CaixaDeEntrada } from "./CaixaDeEntrada";

afterEach(() => vi.unstubAllGlobals());

describe("CaixaDeEntrada", () => {
  it("mostra as novas com o prazo e responde", async () => {
    const calls = stubApi({
      "GET /api/v1/admin/mensagens/resumo": { body: { novas: 2, atrasadas: 1 } },
      "GET /api/v1/admin/mensagens?status=NOVA": {
        body: [
          {
            id: 9,
            accountId: 555,
            tipo: "RECLAMACAO",
            texto: "O diagnóstico demorou",
            contexto: "Página: /raio-x | Navegador: Firefox",
            status: "NOVA",
            criadaEm: "2020-01-01T12:00:00Z",
          },
          {
            id: 10,
            accountId: 556,
            tipo: "ELOGIO",
            texto: "Muito bom",
            status: "NOVA",
            criadaEm: "2020-01-02T12:00:00Z",
          },
        ],
      },
      "POST /api/v1/admin/mensagens/9/resposta": { body: { id: 9, status: "RESPONDIDA" } },
    });
    renderWithClient(<CaixaDeEntrada />);

    expect(await screen.findByText("O diagnóstico demorou")).toBeInTheDocument();
    expect(screen.getByText(/passaram do prazo de 5 dias/)).toBeInTheDocument();
    expect(screen.getByText("Página: /raio-x | Navegador: Firefox")).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText("Tipo"), { target: { value: "ELOGIO" } });
    expect(screen.queryByText("O diagnóstico demorou")).not.toBeInTheDocument();
    fireEvent.change(screen.getByLabelText("Tipo"), { target: { value: "" } });

    fireEvent.change(screen.getByLabelText("Resposta para a mensagem 9"), { target: { value: "Já melhoramos!" } });
    fireEvent.click(screen.getAllByRole("button", { name: "Responder" })[0]);
    await vi.waitFor(() => expect(calls.some((c) => c.method === "POST")).toBe(true));
    const post = calls.find((c) => c.method === "POST");
    expect(await post?.json()).toEqual({ texto: "Já melhoramos!" });
  });

  it("conta o prazo de 5 dias", () => {
    const criada = "2026-12-20T12:00:00Z";
    expect(prazo(criada, Date.parse("2026-12-21T12:00:00Z"))).toBe("Faltam 4 dias do prazo");
    expect(prazo(criada, Date.parse("2026-12-27T12:00:00Z"))).toBe("Prazo vencido há 2 dias");
  });
});
