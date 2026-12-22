import { fireEvent, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { EVENTOS, minutosDoEvento, proximos } from "@/lib/guia/mapa";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { MapaGuia } from "./MapaGuia";

vi.mock("next/navigation", () => ({ usePathname: () => "/jogo/mapa" }));

afterEach(() => vi.unstubAllGlobals());

const evento = (id: string) => EVENTOS.find((e) => e.id === id)!;

describe("Jogo: mapa", () => {
  it("calcula os minutos de cada evento", () => {
    expect(minutosDoEvento(evento("agua"), 30)).toEqual([2, 4]);
    expect(minutosDoEvento(evento("poder"), 12)).toEqual([6, 8, 10, 12]);
    expect(minutosDoEvento(evento("sabedoria"), 30)).toEqual([7, 14, 21, 28]);
    expect(proximos(9).find((p) => p.e.id === "poder")?.em).toBe(10);
    expect(proximos(9).some((p) => p.e.id === "agua")).toBe(false);
  });

  it("mostra os pontos, as camadas e acende o mapa pelo relógio", async () => {
    stubApi({ "GET /api/v1/me": { body: { steamId64: "1", accountId: 34839344, position: "MID" } } });
    renderWithClient(<MapaGuia />);

    const roshan = await screen.findByRole("button", { name: "Covil do Roshan (de cima)" });
    expect(screen.getByRole("link", { name: /Mapa/ })).toHaveAttribute("aria-current", "page");

    fireEvent.click(roshan);
    expect(screen.getByRole("heading", { name: "Covil do Roshan (de cima)" })).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Roshan" }));
    expect(screen.queryByRole("button", { name: "Covil do Roshan (de cima)" })).not.toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: /Runa de poder$/ }));
    expect(screen.getByRole("button", { name: "Runa de poder (rio de cima)" })).toHaveAttribute(
      "aria-pressed",
      "false",
    );

    fireEvent.change(screen.getByLabelText("Minuto"), { target: { value: "9" } });
    expect(screen.getByText("A partir de 9:00")).toBeInTheDocument();
    const poder = screen.getAllByRole("listitem").find((li) => li.textContent?.includes("A partir dos 6 minutos"));
    expect(poder).toHaveTextContent("10:00");
  });
});
