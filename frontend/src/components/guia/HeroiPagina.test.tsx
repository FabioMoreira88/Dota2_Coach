import { fireEvent, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { HeroiPagina } from "./HeroiPagina";

vi.mock("next/navigation", () => ({ useParams: () => ({ heroId: "14" }), usePathname: () => "/jogo/herois/14" }));

afterEach(() => vi.unstubAllGlobals());

const PUDGE = {
  hero: {
    id: 14,
    key: "pudge",
    name: "Pudge",
    primaryAttr: "str",
    attackType: "Melee",
    roles: ["Disabler"],
    complexity: 2,
  },
  hype: "O açougueiro de Dota.",
  tagline: "Puxa inimigos com o gancho",
  roleLevels: [0, 0, 0, 3, 0, 3, 0, 0, 2],
  stats: {
    strBase: 25,
    strGain: 4,
    agiBase: 14,
    agiGain: 1.4,
    intBase: 16,
    intGain: 1.8,
    damageMin: 45,
    damageMax: 51,
    attackRate: 1.7,
    attackRange: 150,
    armor: 1.3,
    magicResistance: 25,
    moveSpeed: 285,
    visionDay: 1800,
    visionNight: 800,
    maxHealth: 670,
    maxMana: 267,
  },
  abilities: [
    {
      key: "pudge_meat_hook",
      name: "Gancho de Carne",
      description: "Puxa o primeiro alvo.",
      damageType: "pure",
      piercesImmunity: false,
      cooldowns: [14, 13, 12, 11],
      manaCosts: [110],
      healthCosts: [],
      selfDamage: false,
      values: [{ name: "damage", label: "Dano", values: [150, 220, 290, 360], percent: false }],
    },
    {
      key: "pudge_rot",
      name: "Podridão",
      description: "Causa dano em volta, inclusive no Pudge.",
      damageType: "magical",
      passive: false,
      cooldowns: [],
      manaCosts: [],
      healthCosts: [],
      selfDamage: true,
      values: [],
    },
    { key: "pudge_dismember", name: "Desmembrar", description: "Prende e devora.", ultimate: true, values: [] },
  ],
  talents: [
    { level: 10, name: "+8 de força" },
    { level: 10, name: "+150 de alcance do gancho" },
    { level: 25, name: "Podridão dá lentidão" },
  ],
};

describe("Jogo: página do herói", () => {
  it("mostra o herói, os atributos no nível, as skills e os talentos", async () => {
    stubApi({
      "GET /api/v1/me": { body: { steamId64: "1", accountId: 34839344, position: "MID" } },
      "GET /api/v1/jogo/herois/14": { body: PUDGE },
      "GET /api/v1/me/herois": { body: [{ heroId: 14, heroName: "Pudge", games: 1116, wins: 621, winRate: 0.5565 }] },
      "GET /api/v1/constantes": {
        body: {
          heroes: [
            { id: 14, key: "pudge", name: "Pudge" },
            { id: 1, key: "antimage", name: "Anti-Mage" },
            { id: 2, key: "axe", name: "Axe" },
          ],
          items: [{ id: 116, key: "black_king_bar", name: "Black King Bar" }],
        },
      },
      "GET /api/v1/constantes/herois/14/itens": {
        body: { heroId: 14, phases: [{ phase: "START", items: [{ itemId: 116, purchases: 10 }] }] },
      },
      "GET /api/v1/me/herois/14/comparacao": {
        body: {
          heroId: 14,
          games: 20,
          metrics: [
            {
              key: "gold_per_min",
              label: "Ouro/min",
              higherIsBetter: true,
              yours: 520,
              percentile: 0.72,
              curve: [
                { percentile: 0.1, value: 300 },
                { percentile: 0.5, value: 450 },
                { percentile: 0.99, value: 800 },
              ],
            },
            {
              key: "deaths_per_min",
              label: "Mortes/min",
              higherIsBetter: false,
              yours: 0.2,
              percentile: 0.8,
              curve: [{ percentile: 0.5, value: 0.15 }],
            },
          ],
        },
      },
      "GET /api/v1/jogo/herois/14/historia": {
        body: {
          heroId: 14,
          heroKey: "pudge",
          patches: [
            { patch: "7.41", date: "2026-08-01T00:00:00Z", total: 1, general: 1, abilities: [] },
            {
              patch: "7.42",
              date: "2026-11-18T00:00:00Z",
              total: 5,
              general: 0,
              talents: 1,
              innate: 1,
              facets: 0,
              abilities: [
                { key: "pudge_rot", changes: 2 },
                { key: "pudge_meat_hook", changes: 1 },
              ],
            },
          ],
        },
      },
      "GET /api/v1/jogo/herois/14/profissionais": {
        body: {
          heroId: 14,
          skillOrder: [
            { level: 1, ability: "pudge_meat_hook", talent: false, share: 0.9, winRate: 0.6 },
            { level: 2, ability: "pudge_rot", talent: false, share: 0.7, winRate: 0.5 },
            { level: 3, ability: "special_bonus_armor_5", talent: true, share: 0.5, winRate: 0.4 },
          ],
          games: [
            {
              matchId: 900,
              player: "Pro Um",
              league: "Liga A",
              won: true,
              kills: 5,
              deaths: 2,
              assists: 9,
              durationMinutes: 40,
              items: [{ item: "black_king_bar", minute: 21 }],
              skills: [],
            },
          ],
        },
      },
      "GET /api/v1/jogo/herois/14/confrontos": {
        body: {
          heroId: 14,
          heroWinRate: 0.5,
          strongAgainst: [{ id: 1, games: 1000, winRate: 0.58 }],
          weakAgainst: [{ id: 2, games: 900, winRate: 0.44 }],
          bestAllies: [],
          bestItems: [{ id: 116, games: 500, winRate: 0.6 }],
          worstItems: [],
        },
      },
    });
    renderWithClient(<HeroiPagina />);

    expect(await screen.findByRole("heading", { name: "Pudge" })).toBeInTheDocument();
    expect(screen.getByText("Puxa inimigos com o gancho")).toBeInTheDocument();
    expect(screen.getByLabelText("Controle: 3 de 3")).toBeInTheDocument();
    expect(await screen.findByText("1116")).toBeInTheDocument();

    expect(screen.getByText("670")).toBeInTheDocument();
    fireEvent.change(screen.getByLabelText(/Nível do herói/), { target: { value: "2" } });
    expect(screen.getByText("758")).toBeInTheDocument();

    expect(screen.getByRole("heading", { name: "Gancho de Carne" })).toBeInTheDocument();
    expect(screen.getByText("Dano puro")).toBeInTheDocument();
    expect(screen.getByRole("group", { name: "Dano: 150 / 220 / 290 / 360" })).toBeInTheDocument();
    expect(screen.queryByRole("note")).not.toBeInTheDocument();

    fireEvent.click(screen.getByRole("tab", { name: "Podridão" }));
    expect(screen.getByRole("note")).toHaveTextContent("machuca o próprio herói");

    expect(screen.getByText("+150 de alcance do gancho")).toBeInTheDocument();
    expect(screen.getByText("Podridão dá lentidão")).toBeInTheDocument();

    expect(await screen.findByRole("link", { name: "Anti-Mage: 58% de vitória, +8,0 p.p." })).toHaveAttribute(
      "href",
      "/jogo/herois/1",
    );
    expect(screen.getByRole("link", { name: "Axe: 44% de vitória, -6,0 p.p." })).toBeInTheDocument();
    expect(screen.getByText("Itens que mais ganham")).toBeInTheDocument();
    expect(screen.queryByText("Com quem ele combina")).not.toBeInTheDocument();

    expect(
      await screen.findByTitle(/Nível 1: Gancho de Carne em 90% das partidas, 60% de vitória/),
    ).toBeInTheDocument();
    expect(screen.getByRole("rowheader", { name: "Talento" })).toBeInTheDocument();
    expect(screen.getByText("Pro Um")).toBeInTheDocument();
    expect(screen.getByText("5/2/9 · 40 min")).toBeInTheDocument();
    expect(screen.getByText("21′")).toBeInTheDocument();

    expect(await screen.findByRole("meter", { name: "Ouro/min: percentil 72" })).toBeInTheDocument();
    expect(screen.getByText("Melhor que 72% dos jogadores")).toBeInTheDocument();
    expect(screen.getByText("Morre menos que 20% dos jogadores")).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Você vs quem joga Pudge" })).toBeInTheDocument();

    expect(await screen.findByRole("button", { name: "Patch 7.42: 5 mudanças" })).toHaveAttribute(
      "aria-pressed",
      "true",
    );
    expect(screen.getByRole("heading", { name: /Patch 7\.42/ })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /notas oficiais/ })).toHaveAttribute(
      "href",
      "https://www.dota2.com/patches/7.42",
    );
    expect(screen.getByText("Skill mais mexida").parentElement).toHaveTextContent("Podridão");
    fireEvent.click(screen.getByRole("button", { name: "Patch 7.41: 1 mudança" }));
    expect(screen.getByRole("heading", { name: /Patch 7\.41/ })).toBeInTheDocument();
    expect(screen.getByText("Atributos e gerais:", { exact: false })).toBeInTheDocument();
  });

  it("herói que não existe mostra o aviso", async () => {
    stubApi({
      "GET /api/v1/me": { body: { steamId64: "1", accountId: 34839344, position: "MID" } },
      "GET /api/v1/jogo/herois/14": { status: 404, body: { code: "NOT_FOUND" } },
    });
    renderWithClient(<HeroiPagina />);

    expect(await screen.findByRole("alert")).toHaveTextContent("Herói não encontrado.");
  });
});
