import { screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { Painel } from "./Painel";

const replace = vi.fn();
vi.mock("next/navigation", () => ({ useRouter: () => ({ replace, push: vi.fn() }) }));

afterEach(() => {
  vi.unstubAllGlobals();
  replace.mockReset();
});

const ME = { steamId64: "1", accountId: 34839344, profile: { personaName: "Fabio" }, position: "MID" };

describe("Painel", () => {
  it("sem sessão oferece o login da Steam", async () => {
    stubApi({ "GET /api/v1/me": { status: 401, body: { code: "UNAUTHORIZED" } } });
    renderWithClient(<Painel />);
    expect(await screen.findByText("Entrar com a Steam")).toHaveAttribute("href", "/api/v1/auth/steam/login");
  });

  it("sem posição informada manda para o primeiro acesso", async () => {
    stubApi({ "GET /api/v1/me": { body: { ...ME, position: undefined } } });
    renderWithClient(<Painel />);
    await waitFor(() => expect(replace).toHaveBeenCalledWith("/primeiro-acesso"));
  });

  it("mostra focos com as palavras do relatório, notas e partidas", async () => {
    stubApi({
      "GET /api/v1/me": { body: ME },
      "GET /api/v1/me/painel": {
        body: {
          position: "MID",
          diagnosedAt: "2026-12-10T20:00:00Z",
          latestXRay: {
            id: 7,
            collectedAt: "2026-12-11T20:00:00Z",
            position: "MID",
            recentWindow: 20,
            diagnosed: true,
          },
          goals: [
            {
              ordinal: 1,
              title: "Morrer menos no início",
              metric: "DEATHS_0_10",
              baseline: 1.8,
              target: 1.2,
              current: 1.1,
              status: "REACHED",
            },
            {
              ordinal: 2,
              title: "Farm",
              metric: "WIN_RATE",
              baseline: 0.45,
              target: 0.5,
              current: 0.48,
              status: "ADVANCED",
            },
          ],
          areaTrends: [{ area: "LANE", matches: 3, recentAverage: 6.5, lastScores: [7, 6] }],
          recentReviews: [
            { matchId: 9129262678, heroName: "Ogre Magi", position: "MID", won: true, replayParsed: true },
          ],
        },
      },
    });
    renderWithClient(<Painel />);
    expect(await screen.findByText("Morrer menos no início")).toBeInTheDocument();
    expect(screen.getByText("atingiu a meta")).toBeInTheDocument();
    expect(screen.getByText("avançou, ainda sem a meta")).toBeInTheDocument();
    expect(screen.getByRole("img", { name: "antes 45%, agora 48%, meta pelo menos 50%" })).toBeInTheDocument();
    expect(screen.getAllByRole("img", { name: /Caminho até a meta/ }).map((e) => e.getAttribute("aria-label"))).toEqual(
      ["Caminho até a meta: 100%", "Caminho até a meta: 60%"],
    );
    expect(screen.getByRole("img", { name: "Últimas notas: 7, 6" })).toBeInTheDocument();
    expect(screen.getByText("Rota")).toBeInTheDocument();
    expect(screen.getByText("Ogre Magi")).toBeInTheDocument();
    expect(screen.getByText("vitória")).toBeInTheDocument();
    expect(screen.getByText("Olá, Fabio")).toBeInTheDocument();
  });

  it("painel vazio explica o que falta", async () => {
    stubApi({
      "GET /api/v1/me": { body: ME },
      "GET /api/v1/me/painel": { body: { position: "MID", goals: [], areaTrends: [], recentReviews: [] } },
    });
    renderWithClient(<Painel />);
    expect(await screen.findByText(/Ainda não há diagnóstico do coach/)).toBeInTheDocument();
    expect(screen.getByText(/Você ainda não tem Raio-X/)).toBeInTheDocument();
    expect(screen.getByText("Nenhuma partida analisada ainda.")).toBeInTheDocument();
  });
});
