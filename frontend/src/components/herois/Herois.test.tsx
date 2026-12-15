import { fireEvent, screen, within } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { HeroisLista } from "./HeroisLista";

afterEach(() => vi.unstubAllGlobals());

const HEROES = [
  { heroId: 14, heroName: "Pudge", games: 1116, wins: 621, winRate: 0.5565, percentRank: 0.93, analyzed: 0 },
  { heroId: 35, heroName: "Sniper", games: 481, wins: 241, winRate: 0.501, percentRank: 0.71, analyzed: 2 },
  { heroId: 84, heroName: "Ogre Magi", games: 40, wins: 30, winRate: 0.75, lastPlayed: "2026-12-10T20:00:00Z" },
  { heroId: 1, heroName: "Anti-Mage", games: 3, wins: 3, winRate: 1 },
];

function names() {
  return screen
    .getAllByRole("row")
    .slice(1)
    .map((r) => within(r).getAllByRole("cell")[0].textContent);
}

describe("Heróis", () => {
  it("lista os heróis, ordena e filtra", async () => {
    stubApi({
      "GET /api/v1/me": { body: { steamId64: "1", accountId: 34839344, position: "MID" } },
      "GET /api/v1/me/herois": { body: HEROES },
    });
    renderWithClient(<HeroisLista />);

    expect(await screen.findByText("Pudge")).toBeInTheDocument();
    expect(names()).toEqual(["Pudge", "Sniper", "Ogre Magi"]);
    expect(screen.getByText("melhor que 93%")).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText("Ordenar por"), { target: { value: "winRate" } });
    expect(names()).toEqual(["Ogre Magi", "Pudge", "Sniper"]);

    fireEvent.click(screen.getByLabelText(/Só com 10 partidas/));
    expect(names()[0]).toBe("Anti-Mage");

    fireEvent.change(screen.getByLabelText("Buscar herói"), { target: { value: "sni" } });
    expect(names()).toEqual(["Sniper"]);
  });
});
