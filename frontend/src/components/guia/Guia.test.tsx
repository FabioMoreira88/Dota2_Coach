import { fireEvent, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { HeroisGrade, SEM_FILTRO, filtrarHerois } from "./HeroisGrade";

afterEach(() => vi.unstubAllGlobals());

const HEROES = [
  {
    id: 1,
    key: "antimage",
    name: "Anti-Mage",
    primaryAttr: "agi",
    attackType: "Melee",
    roles: ["Carry", "Escape"],
    complexity: 1,
  },
  {
    id: 14,
    key: "pudge",
    name: "Pudge",
    primaryAttr: "str",
    attackType: "Melee",
    roles: ["Disabler", "Initiator"],
    complexity: 2,
  },
  {
    id: 35,
    key: "sniper",
    name: "Sniper",
    primaryAttr: "agi",
    attackType: "Ranged",
    roles: ["Carry", "Nuker"],
    complexity: 1,
  },
  {
    id: 74,
    key: "invoker",
    name: "Invoker",
    primaryAttr: "all",
    attackType: "Ranged",
    roles: ["Nuker"],
    complexity: 3,
  },
];

describe("Jogo: heróis", () => {
  it("filtra por busca sem acento, atributo, papel, ataque e complexidade", () => {
    const nomes = (f: Partial<typeof SEM_FILTRO>) => filtrarHerois(HEROES, { ...SEM_FILTRO, ...f }).map((h) => h.name);
    expect(nomes({ busca: "anti mage" })).toEqual(["Anti-Mage"]);
    expect(nomes({ atributos: ["agi"] })).toEqual(["Anti-Mage", "Sniper"]);
    expect(nomes({ papel: "Nuker", ataque: "Ranged" })).toEqual(["Sniper", "Invoker"]);
    expect(nomes({ complexidade: 3 })).toEqual(["Invoker"]);
  });

  it("mostra a grade por atributo com link para cada herói", async () => {
    stubApi({
      "GET /api/v1/me": { body: { steamId64: "1", accountId: 34839344, position: "MID" } },
      "GET /api/v1/jogo/herois": { body: HEROES },
    });
    renderWithClient(<HeroisGrade />);

    expect(await screen.findByRole("link", { name: /Pudge/ })).toHaveAttribute("href", "/jogo/herois/14");
    expect(screen.getByRole("heading", { name: /Força/ })).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: /Agilidade/ })).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Força" }));
    expect(screen.queryByRole("link", { name: /Sniper/ })).not.toBeInTheDocument();
    expect(screen.getByText(/Limpar filtros \(1 de 4\)/)).toBeInTheDocument();
  });
});
