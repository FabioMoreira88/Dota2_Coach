import { fireEvent, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { Evolucao } from "./Evolucao";

afterEach(() => vi.unstubAllGlobals());

const ME = { steamId64: "1", accountId: 34839344, position: "MID" };

describe("Evolucao", () => {
  it("mostra a tabela dos Raio-X e o histórico das metas com a data atingida", async () => {
    stubApi({
      "GET /api/v1/me": { body: ME },
      "GET /api/v1/me/evolucao": {
        body: {
          xRays: [
            { id: 1, collectedAt: "2026-12-01T12:00:00Z", winRate: 0.45, goldPerMin: 480, secondsDead: 210 },
            { id: 2, collectedAt: "2026-12-08T12:00:00Z", winRate: 0.55, goldPerMin: 512, secondsDead: 150 },
          ],
          matchScores: [
            { matchId: 9, scoredAt: "2026-12-02T12:00:00Z", heroName: "Pudge", won: false, lane: 4, fights: 6 },
            {
              matchId: 10,
              scoredAt: "2026-12-03T12:00:00Z",
              heroName: "Sniper",
              won: true,
              lane: 8,
              fights: 6,
              reasons: { LANE: "Ganhou a rota com 60 last hits aos 10 min." },
            },
          ],
          goals: [
            {
              diagnosedAt: "2026-12-01T12:01:00Z",
              ordinal: 1,
              title: "Vencer mais",
              metric: "WIN_RATE",
              baseline: 0.45,
              target: 0.5,
              reachedAt: "2026-12-08T12:00:00Z",
              current: 0.55,
              status: "REACHED",
            },
          ],
        },
      },
    });
    renderWithClient(<Evolucao />);

    expect(await screen.findByText("Sua evolução")).toBeInTheDocument();
    // Raio-X mais recente em cima: ouro subiu (verde) e tempo morto caiu (também verde, menos é melhor).
    const ouro = screen.getAllByText("512")[0].closest("span[title]")!;
    expect(ouro).toHaveClass("text-good");
    expect(ouro).toHaveTextContent("+32");
    const morto = screen.getAllByText("2:30")[0].closest("span[title]")!;
    expect(morto).toHaveClass("text-good");
    expect(morto).toHaveTextContent("−1:00");
    expect(screen.getByText("Vencer mais")).toBeInTheDocument();

    // Notas do coach: a partida mais recente em cima, com herói, resultado e cor pela faixa da nota.
    const rows = screen.getAllByRole("button", { name: /Sniper|Pudge/ });
    expect(rows[0]).toHaveTextContent("Sniper");
    expect(rows[0]).toHaveTextContent("vitória");
    expect(screen.getByText("Média das 2 partidas")).toBeInTheDocument();
    expect(screen.getByText("8")).toHaveClass("text-good");
    expect(screen.getByText("4")).toHaveClass("text-bad");
    fireEvent.click(rows[0]);
    expect(screen.getByText("Ganhou a rota com 60 last hits aos 10 min.")).toBeInTheDocument();
    expect(screen.getByText("atingida em 08/12/2026")).toBeInTheDocument();
    expect(screen.getByText("atingiu a meta")).toBeInTheDocument();
    expect(screen.getByText(/era 45%, meta ≥ 50%, agora 55%/)).toBeInTheDocument();
  });

  it("sem histórico explica o que falta", async () => {
    stubApi({
      "GET /api/v1/me": { body: ME },
      "GET /api/v1/me/evolucao": { body: { xRays: [], matchScores: [], goals: [] } },
    });
    renderWithClient(<Evolucao />);
    expect(await screen.findByText(/Gere um Raio-X no painel/)).toBeInTheDocument();
    expect(screen.getByText(/primeira partida analisada com o coach/)).toBeInTheDocument();
    expect(screen.getByText(/primeiro Raio-X com diagnóstico/)).toBeInTheDocument();
  });
});
