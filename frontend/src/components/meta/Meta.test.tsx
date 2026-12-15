import { fireEvent, screen, within } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { linhas, MetaHerois } from "./MetaHerois";

afterEach(() => vi.unstubAllGlobals());

const zeros = [0, 0, 0, 0, 0, 0, 0, 0];
// Duas partidas em Arauto (20 escolhas) e uma em Imortal (10), para as contas fecharem redondas.
const HEROES = [
  { heroId: 35, picks: [10, 0, 0, 0, 0, 0, 0, 2], wins: [6, 0, 0, 0, 0, 0, 0, 0], proPick: 8, proWin: 6, proBan: 3 },
  { heroId: 14, picks: [6, 0, 0, 0, 0, 0, 0, 8], wins: [2, 0, 0, 0, 0, 0, 0, 6], proPick: 2, proWin: 2, proBan: 20 },
  { heroId: 1, picks: [4, ...zeros.slice(1)], wins: [4, ...zeros.slice(1)], proPick: 0, proWin: 0, proBan: 0 },
];

function names() {
  return screen
    .getAllByRole("row")
    .slice(1)
    .map((r) => within(r).getAllByRole("cell")[0].textContent);
}

describe("Meta", () => {
  it("calcula a taxa de escolha sobre as partidas da faixa", () => {
    const arauto = linhas(HEROES, 1);
    expect(arauto.find((l) => l.heroId === 35)).toMatchObject({ picks: 10, pickRate: 5, winRate: 0.6 });
    const imortal = linhas(HEROES, 8);
    expect(imortal.find((l) => l.heroId === 14)).toMatchObject({ pickRate: 8, winRate: 0.75 });
    const pro = linhas(HEROES, "pro");
    expect(pro.find((l) => l.heroId === 14)?.bans).toBe(20);
  });

  it("troca de faixa, ordena e abre os itens do herói", async () => {
    stubApi({
      "GET /api/v1/me": { body: { steamId64: "1", accountId: 34839344, position: "MID" } },
      "GET /api/v1/constantes": {
        body: {
          heroes: [
            { id: 35, key: "sniper", name: "Sniper" },
            { id: 14, key: "pudge", name: "Pudge" },
            { id: 1, key: "antimage", name: "Anti-Mage" },
          ],
          items: [{ id: 116, key: "black_king_bar", name: "Black King Bar" }],
        },
      },
      "GET /api/v1/constantes/meta": { body: { patch: "7.40", patchDate: "2026-11-20T00:00:00Z", heroes: HEROES } },
      "GET /api/v1/constantes/herois/14/itens": {
        body: { heroId: 14, phases: [{ phase: "LATE", items: [{ itemId: 116, purchases: 50 }] }] },
      },
    });
    renderWithClient(<MetaHerois />);

    expect(await screen.findByRole("heading", { name: "Meta do patch 7.40" })).toBeInTheDocument();
    expect(await screen.findByText("Sniper")).toBeInTheDocument();
    expect(names()).toEqual(["Pudge", "Sniper", "Anti-Mage"]);

    fireEvent.click(screen.getByRole("button", { name: "Arauto" }));
    expect(names()).toEqual(["Sniper", "Pudge", "Anti-Mage"]);
    fireEvent.change(screen.getByLabelText("Ordenar por"), { target: { value: "winRate" } });
    expect(names()).toEqual(["Anti-Mage", "Sniper", "Pudge"]);

    fireEvent.click(screen.getByRole("button", { name: "Pro" }));
    expect(names()).toEqual(["Sniper"]);
    expect(screen.getByText(/5 escolhas ou mais/)).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText("Ordenar por"), { target: { value: "bans" } });
    expect(names()).toEqual(["Pudge", "Sniper"]);

    fireEvent.click(screen.getByRole("button", { name: /Pudge/ }));
    expect(await screen.findByText("Build comum de Pudge")).toBeInTheDocument();
    expect(screen.getByAltText("Black King Bar")).toBeInTheDocument();
  });

  it("com dados por posição, abre na posição mais jogada e deixa trocar", async () => {
    stubApi({
      "GET /api/v1/me": { body: { steamId64: "1", accountId: 34839344, position: "MID" } },
      "GET /api/v1/constantes": {
        body: {
          heroes: [{ id: 14, key: "pudge", name: "Pudge" }],
          items: [
            { id: 116, key: "black_king_bar", name: "Black King Bar" },
            { id: 1, key: "blink", name: "Blink Dagger" },
          ],
        },
      },
      "GET /api/v1/constantes/meta": { body: { patch: "7.40", heroes: [HEROES[1]] } },
      "GET /api/v1/constantes/herois/14/posicoes": {
        body: [
          { position: 4, matches: 600 },
          { position: 3, matches: 380 },
          { position: 1, matches: 20 },
        ],
      },
      "GET /api/v1/constantes/herois/14/itens?posicao=4": {
        body: { heroId: 14, phases: [{ phase: "MID", items: [{ itemId: 1, purchases: 90 }] }] },
      },
      "GET /api/v1/constantes/herois/14/itens?posicao=3": {
        body: { heroId: 14, phases: [{ phase: "LATE", items: [{ itemId: 116, purchases: 70 }] }] },
      },
    });
    renderWithClient(<MetaHerois />);

    fireEvent.click(await screen.findByRole("button", { name: /Pudge/ }));
    expect(await screen.findByText("Itens de Pudge na posição 4")).toBeInTheDocument();
    expect(await screen.findByAltText("Blink Dagger")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Carry/ })).not.toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: /Offlane/ }));
    expect(await screen.findByText("Itens de Pudge na posição 3")).toBeInTheDocument();
    expect(await screen.findByAltText("Black King Bar")).toBeInTheDocument();
  });
});
