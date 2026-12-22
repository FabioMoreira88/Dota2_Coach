import { fireEvent, screen, within } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { extremos, SubiuCaiu } from "./SubiuCaiu";

afterEach(() => vi.unstubAllGlobals());

const m = (heroId: number, previousWinRate: number, winRate: number) => ({
  heroId,
  previousWinRate,
  winRate,
  games: 5000,
});

describe("Meta: quem subiu e quem caiu", () => {
  it("separa quem subiu de quem caiu, do maior movimento para o menor", () => {
    const { subiram, cairam } = extremos([m(1, 0.5, 0.51), m(2, 0.5, 0.48), m(3, 0.5, 0.53), m(4, 0.5, 0.45)]);
    expect(subiram.map((x) => x.heroId)).toEqual([3, 1]);
    expect(cairam.map((x) => x.heroId)).toEqual([4, 2]);
  });

  it("começa pelos últimos dias enquanto não há patch anterior guardado", async () => {
    stubApi({
      "GET /api/v1/constantes": {
        body: {
          heroes: [
            { id: 14, key: "pudge", name: "Pudge" },
            { id: 35, key: "sniper", name: "Sniper" },
          ],
          items: [],
        },
      },
      "GET /api/v1/constantes/meta/tendencias": {
        body: { patch: "7.42", sincePatch: [], thisWeek: [m(14, 0.48, 0.521), m(35, 0.52, 0.5)] },
      },
    });
    renderWithClient(<SubiuCaiu />);

    expect(await screen.findByRole("tab", { name: "Nos últimos dias" })).toHaveAttribute("aria-selected", "true");
    const subiram = screen.getByRole("list", { name: "Subiram" });
    expect(await within(subiram).findByText("Pudge")).toBeInTheDocument();
    expect(within(subiram).getByText("+4,1 p.p.")).toBeInTheDocument();
    expect(within(screen.getByRole("list", { name: "Caíram" })).getByText("-2,0 p.p.")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("tab", { name: "Desde o patch anterior" }));
    expect(screen.getByText(/A comparação aparece quando sair o próximo patch/)).toBeInTheDocument();
  });
});
