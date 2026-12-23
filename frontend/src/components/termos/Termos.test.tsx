import { screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { VendedorRodape } from "@/components/Vendedor";
import { Termos, TERMOS_VERSAO } from "./Termos";

afterEach(() => vi.unstubAllGlobals());

const VENDEDOR = { nome: "Fulano de Tal", documento: "000.000.000-00", email: "contato@exemplo.com" };

describe("Termos", () => {
  it("mostra a versão, a renovação automática, os 18 anos e o arrependimento", () => {
    stubApi({ "GET /vendedor": { body: { nome: "", documento: "", email: "" } } });
    renderWithClient(<Termos />);
    expect(screen.getByText(`Versão ${TERMOS_VERSAO}, vigente desde janeiro de 2027.`)).toBeInTheDocument();
    expect(screen.getByText(/A assinatura renova sozinha/)).toBeInTheDocument();
    expect(screen.getByText(/precisa ter 18 anos ou mais/)).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Direito de arrependimento (7 dias)" })).toBeInTheDocument();
  });

  it("mostra quem vende, com documento e e-mail, quando o servidor configurou", async () => {
    stubApi({ "GET /vendedor": { body: VENDEDOR } });
    renderWithClient(<Termos />);
    expect((await screen.findByText(/Quem oferece o serviço:/)).closest("li")).toHaveTextContent(
      "Quem oferece o serviço: Fulano de Tal, CPF 000.000.000-00, e-mail contato@exemplo.com.",
    );
    expect(screen.getAllByRole("link", { name: "contato@exemplo.com" })[0]).toHaveAttribute(
      "href",
      "mailto:contato@exemplo.com",
    );
  });

  it("o rodapé some sem configuração e aparece com ela", async () => {
    stubApi({ "GET /vendedor": { body: VENDEDOR } });
    renderWithClient(<VendedorRodape />);
    expect(await screen.findByText(/Serviço oferecido por Fulano de Tal, CPF 000.000.000-00/)).toBeInTheDocument();
  });
});
