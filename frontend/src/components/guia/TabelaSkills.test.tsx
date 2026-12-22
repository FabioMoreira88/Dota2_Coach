import { fireEvent, screen, within } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { filtrar, matriz, TabelaSkills } from "./TabelaSkills";

vi.mock("next/navigation", () => ({ usePathname: () => "/jogo/skills" }));

afterEach(() => vi.unstubAllGlobals());

const SKILLS = [
  {
    heroId: 14,
    heroKey: "pudge",
    heroName: "Pudge",
    key: "pudge_dismember",
    name: "Desmembrar",
    ultimate: true,
    damageType: "magical",
    piercesImmunity: true,
    dispellable: "strong",
  },
  {
    heroId: 26,
    heroKey: "lion",
    heroName: "Lion",
    key: "lion_voodoo",
    name: "Hex",
    ultimate: false,
    damageType: "magical",
    piercesImmunity: false,
    dispellable: "yes",
  },
  {
    heroId: 2,
    heroKey: "axe",
    heroName: "Axe",
    key: "axe_berserkers_call",
    name: "Chamado do Berserker",
    ultimate: false,
    damageType: "pure",
    piercesImmunity: true,
    dispellable: "no",
  },
];

const SEM = { bkb: null, dispel: null, dano: null, ultimates: false, busca: "" };

describe("Jogo: skills e BKB", () => {
  it("filtra e conta os cruzamentos", () => {
    expect(filtrar(SKILLS, { ...SEM, bkb: "sim" }).map((s) => s.key)).toEqual([
      "pudge_dismember",
      "axe_berserkers_call",
    ]);
    expect(filtrar(SKILLS, { ...SEM, busca: "chamádo" })).toHaveLength(1);
    expect(filtrar(SKILLS, { ...SEM, busca: "lion" })).toHaveLength(1);
    expect(filtrar(SKILLS, { ...SEM, ultimates: true })).toHaveLength(1);
    expect(matriz(SKILLS).get("sim:strong")).toBe(1);
    expect(matriz(SKILLS).get("nao:yes")).toBe(1);
  });

  it("mostra o andamento enquanto a tabela é montada", async () => {
    stubApi({
      "GET /api/v1/me": { body: { steamId64: "1", accountId: 34839344, position: "MID" } },
      "GET /api/v1/jogo/skills": { body: { ready: false, loaded: 40, total: 127, skills: [] } },
    });
    renderWithClient(<TabelaSkills />);

    expect(await screen.findByRole("progressbar", { name: "Heróis lidos" })).toHaveAttribute("aria-valuenow", "40");
    expect(screen.getByText(/40 de 127/)).toBeInTheDocument();
  });

  it("mostra a matriz e filtra a lista pelo quadrado escolhido", async () => {
    stubApi({
      "GET /api/v1/me": { body: { steamId64: "1", accountId: 34839344, position: "MID" } },
      "GET /api/v1/jogo/skills": { body: { ready: true, loaded: 3, total: 3, skills: SKILLS } },
    });
    renderWithClient(<TabelaSkills />);

    const quadrado = await screen.findByRole("button", { name: "Atravessa BKB, Não dissipa: 1 skills" });
    expect(screen.getByRole("link", { name: /Skills/ })).toHaveAttribute("aria-current", "page");
    const lista = screen.getByRole("list", { name: "Skills" });
    expect(within(lista).getAllByRole("listitem")).toHaveLength(3);

    fireEvent.click(quadrado);
    expect(quadrado).toHaveAttribute("aria-pressed", "true");
    expect(within(lista).getAllByRole("listitem")).toHaveLength(1);
    expect(within(lista).getByText("Chamado do Berserker")).toBeInTheDocument();
    expect(within(lista).getByText("Não dissipa")).toBeInTheDocument();

    fireEvent.click(quadrado);
    fireEvent.click(screen.getByRole("button", { name: "Só ultimates" }));
    expect(within(lista).getAllByRole("listitem")).toHaveLength(1);
    expect(within(lista).getByRole("link", { name: /Pudge/ })).toHaveAttribute("href", "/jogo/herois/14");
  });
});
