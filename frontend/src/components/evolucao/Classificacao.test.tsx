import { fireEvent, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { rankStep } from "@/lib/assets";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { Classificacao, monthTicks, serieEstimada } from "./Classificacao";

afterEach(() => vi.unstubAllGlobals());

describe("Classificação", () => {
  it("põe as medalhas numa escala contínua", () => {
    expect(rankStep(11)).toBe(1);
    expect(rankStep(15)).toBe(5);
    expect(rankStep(21)).toBe(6);
    expect(rankStep(53)).toBe(23);
    expect(rankStep(80)).toBe(36);
  });

  it("marca o eixo no primeiro dia de cada mês", () => {
    const ticks = monthTicks(new Date(2026, 0, 15).getTime(), new Date(2026, 3, 2).getTime());
    expect(ticks.map((t) => new Date(t).getMonth())).toEqual([1, 2, 3]);
    expect(ticks.every((t) => new Date(t).getDate() === 1)).toBe(true);
  });

  it("começa em 1 ano e deixa trocar o período", async () => {
    stubApi({
      "GET /api/v1/me/classificacao": { body: { changes: [{ at: "2026-11-01T20:00:00Z", rankTier: 53 }], mmr: [] } },
    });
    renderWithClient(<Classificacao />);
    expect(await screen.findByRole("button", { name: "1 ano" })).toHaveAttribute("aria-pressed", "true");
    fireEvent.click(screen.getByRole("button", { name: "Tudo" }));
    expect(screen.getByRole("button", { name: "Tudo" })).toHaveAttribute("aria-pressed", "true");
  });

  it("lista as trocas da mais recente para a mais antiga, com subiu e desceu", async () => {
    stubApi({
      "GET /api/v1/me/classificacao": {
        body: {
          changes: [
            { at: "2026-11-01T20:00:00Z", rankTier: 53 },
            { at: "2026-12-05T20:00:00Z", rankTier: 54 },
            { at: "2026-12-13T20:00:00Z", rankTier: 53 },
          ],
          mmr: [],
        },
      },
    });
    renderWithClient(<Classificacao />);

    expect(await screen.findByText("Lenda 4")).toBeInTheDocument();
    const items = screen.getAllByRole("listitem").map((li) => li.textContent);
    expect(items[0]).toMatch(/Lenda 3.*desceu/);
    expect(items[1]).toMatch(/Lenda 4.*subiu/);
    expect(items[2]).toMatch(/Lenda 3.*primeira registrada/);
    expect(screen.queryByText("MMR antigo")).not.toBeInTheDocument();
  });

  it("monta a estimativa em degraus mensais dentro do período", () => {
    const estimated = [
      { month: "2025-01-01T00:00:00Z", rankTier: 44, matches: 10 },
      { month: "2025-03-01T00:00:00Z", rankTier: 52, matches: 8 },
      { month: "2025-04-01T00:00:00Z", rankTier: 53, matches: 3 },
    ];
    const start = Date.parse("2025-02-15T00:00:00Z");
    const end = Date.parse("2025-12-01T00:00:00Z");
    const serie = serieEstimada(estimated, start, end);
    expect(serie.map((p) => p.tier)).toEqual([44, 52, 53, 53]);
    expect(serie[0].t).toBe(start);
    expect(serie.at(-1)!.t).toBe(Date.parse("2025-05-01T00:00:00Z"));
    expect(serieEstimada([], start, end)).toEqual([]);
  });

  it("só com a estimativa ainda mostra o gráfico e explica de onde ela vem", async () => {
    stubApi({
      "GET /api/v1/me/classificacao": {
        body: { changes: [], mmr: [], estimated: [{ month: "2026-06-01T00:00:00Z", rankTier: 45, matches: 20 }] },
      },
    });
    renderWithClient(<Classificacao />);
    expect(await screen.findByText(/A linha tracejada é uma estimativa/)).toBeInTheDocument();
    expect(screen.queryByText(/A Valve não mostra o histórico de medalhas/)).not.toBeInTheDocument();
  });

  it("sem histórico explica que ele começa agora", async () => {
    stubApi({ "GET /api/v1/me/classificacao": { body: { changes: [], mmr: [] } } });
    renderWithClient(<Classificacao />);
    expect(await screen.findByText(/A Valve não mostra o histórico de medalhas/)).toBeInTheDocument();
  });
});
