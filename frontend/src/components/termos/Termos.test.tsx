import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { Termos, TERMOS_VERSAO } from "./Termos";

describe("Termos", () => {
  it("mostra a versão, a renovação automática, os 18 anos e o arrependimento", () => {
    render(<Termos />);
    expect(screen.getByText(`Versão ${TERMOS_VERSAO}, vigente desde janeiro de 2027.`)).toBeInTheDocument();
    expect(screen.getByText(/A assinatura renova sozinha/)).toBeInTheDocument();
    expect(screen.getByText(/precisa ter 18 anos ou mais/)).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Direito de arrependimento (7 dias)" })).toBeInTheDocument();
  });
});
