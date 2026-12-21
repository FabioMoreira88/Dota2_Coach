import { fireEvent, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { ItemPagina } from "./ItemPagina";
import { ITENS_SEM_FILTRO, ItensGrade, filtrarItens } from "./ItensGrade";

vi.mock("next/navigation", () => ({ useParams: () => ({ itemId: "116" }), usePathname: () => "/jogo/itens" }));

afterEach(() => vi.unstubAllGlobals());

const ME = { "GET /api/v1/me": { body: { steamId64: "1", accountId: 34839344, position: "MID" } } };

const ITENS = [
  { id: 44, key: "tango", name: "Tango", englishName: "Tango", cost: 90, quality: "consumable", components: [] },
  {
    id: 22,
    key: "ogre_axe",
    name: "Machado de Ogro",
    englishName: "Ogre Axe",
    cost: 1000,
    quality: "component",
    components: [],
  },
  {
    id: 24,
    key: "mithril_hammer",
    name: "Martelo de Mithril",
    englishName: "Mithril Hammer",
    cost: 1600,
    quality: "component",
    components: [],
  },
  {
    id: 116,
    key: "black_king_bar",
    name: "Bastão Preto da Realeza",
    englishName: "Black King Bar",
    cost: 4050,
    quality: "epic",
    components: ["mithril_hammer", "ogre_axe"],
  },
  {
    id: 334,
    key: "imp_claw",
    name: "Garra de Duende",
    englishName: "Imp Claw",
    cost: 0,
    components: [],
    neutralTier: 2,
  },
];

describe("Jogo: itens", () => {
  it("filtra por nome em português ou inglês, categoria e preço", () => {
    const nomes = (f: Partial<typeof ITENS_SEM_FILTRO>) =>
      filtrarItens(ITENS, { ...ITENS_SEM_FILTRO, ...f }).map((i) => i.key);
    expect(nomes({ busca: "bkb" })).toEqual([]);
    expect(nomes({ busca: "black king" })).toEqual(["black_king_bar"]);
    expect(nomes({ busca: "bastao" })).toEqual(["black_king_bar"]);
    expect(nomes({ categorias: ["neutral"] })).toEqual(["imp_claw"]);
    expect(nomes({ preco: "medio" })).toEqual(["mithril_hammer"]);
  });

  it("mostra a grade por categoria com o preço", async () => {
    stubApi({ ...ME, "GET /api/v1/jogo/itens": { body: ITENS } });
    renderWithClient(<ItensGrade />);

    expect(await screen.findByRole("link", { name: /Bastão Preto da Realeza/ })).toHaveAttribute(
      "href",
      "/jogo/itens/116",
    );
    expect(screen.getByRole("heading", { name: /Épicos/ })).toBeInTheDocument();
    expect(screen.getByText("N2")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Consumíveis" }));
    expect(screen.queryByRole("link", { name: /Bastão/ })).not.toBeInTheDocument();
  });

  it("mostra o item com bônus, ativa e a receita", async () => {
    stubApi({
      ...ME,
      "GET /api/v1/jogo/itens": { body: ITENS },
      "GET /api/v1/jogo/itens/116": {
        body: {
          item: ITENS[3],
          bonuses: [
            { key: "str", label: "Força", value: "+10" },
            { key: "damage", label: "Dano", value: "+24" },
          ],
          sections: [{ title: "Ativa: Avatar", text: "Imunidade a magia por 9 / 8 / 7s." }],
          lore: "Um bastão poderoso.",
          notes: ["Não reinicia a duração."],
          cooldown: 95,
          manaCost: 50,
          values: [],
          buildsInto: [],
        },
      },
    });
    renderWithClient(<ItemPagina />);

    expect(await screen.findByRole("heading", { name: "Bastão Preto da Realeza" })).toBeInTheDocument();
    expect(screen.getByText("Em inglês: Black King Bar")).toBeInTheDocument();
    expect(screen.getByText("+24")).toBeInTheDocument();
    expect(screen.getByText("Ativa: Avatar")).toBeInTheDocument();
    expect(screen.getByText("95s de recarga")).toBeInTheDocument();
    expect(await screen.findByRole("link", { name: /Martelo de Mithril/ })).toHaveAttribute("href", "/jogo/itens/24");
    expect(screen.getByRole("heading", { name: "Receita" })).toBeInTheDocument();
  });
});
