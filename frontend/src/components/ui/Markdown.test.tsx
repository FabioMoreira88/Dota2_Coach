import { screen, within } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { Markdown } from "./Markdown";

afterEach(() => vi.unstubAllGlobals());

const CONSTANTES = {
  heroes: [
    { id: 35, key: "sniper", name: "Sniper" },
    { id: 91, key: "wisp", name: "Io" },
  ],
  items: [
    { id: 116, key: "black_king_bar", name: "Black King Bar" },
    { id: 1, key: "blink", name: "Blink Dagger" },
  ],
};

describe("Markdown", () => {
  it("põe ícones nos heróis e itens das tabelas, sem mexer no texto corrido", async () => {
    stubApi({ "GET /api/v1/constantes": { body: CONSTANTES } });
    renderWithClient(
      <Markdown>
        {"Início com Sniper.\n\n| Herói | Item |\n|---|---|\n| Sniper (adversário) | Black King Bar |\n| Início | Io |"}
      </Markdown>,
    );

    await screen.findByAltText("Sniper");
    const cells = screen.getAllByRole("cell");
    expect(within(cells[0]).getByAltText("Sniper")).toBeInTheDocument();
    expect(cells[0]).toHaveTextContent("Sniper (adversário)");
    expect(within(cells[1]).getByAltText("Black King Bar")).toBeInTheDocument();
    expect(within(cells[2]).queryByRole("img")).not.toBeInTheDocument();
    expect(within(cells[3]).getByAltText("Io")).toBeInTheDocument();
    expect(screen.getByText("Início com Sniper.").querySelector("img")).toBeNull();
  });
});
