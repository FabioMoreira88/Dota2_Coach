import { screen } from "@testing-library/react";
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
          matchScores: [{ matchId: 10, scoredAt: "2026-12-03T12:00:00Z", lane: 8 }],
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
    expect(screen.getByRole("cell", { name: "512" })).toBeInTheDocument();
    expect(screen.getByRole("cell", { name: "2:30" })).toBeInTheDocument();
    expect(screen.getByText("Vencer mais")).toBeInTheDocument();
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
