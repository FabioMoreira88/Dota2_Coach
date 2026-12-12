import { fireEvent, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { AnalisePartida } from "./AnalisePartida";
import { PartidasLista } from "./PartidasLista";

let routeId = "9129262678";
vi.mock("next/navigation", () => ({ useParams: () => ({ matchId: routeId }) }));

afterEach(() => {
  vi.unstubAllGlobals();
  routeId = "9129262678";
});

const ME = { steamId64: "1", accountId: 34839344, position: "MID" };
const COMMON = {
  "GET /api/v1/me": { body: ME },
  "GET /api/v1/me/uso-ia": { body: { dailyLimit: 5, usedToday: 0, remaining: 5 } },
  "GET /api/v1/me/jobs": { body: [] },
};

describe("Partidas", () => {
  it("lista as partidas marcando as analisadas e abre o Analisar com a posição informada", async () => {
    stubApi({
      ...COMMON,
      "GET /api/v1/me/partidas": {
        body: [
          {
            matchId: 9129262678,
            heroName: "Ogre Magi",
            won: true,
            kills: 7,
            deaths: 3,
            assists: 12,
            durationSeconds: 2465,
            replayParsed: true,
            analyzed: true,
            commented: true,
          },
          { matchId: 9128000000, heroName: "Puck", won: false, replayParsed: false, analyzed: false },
        ],
      },
    });
    renderWithClient(<PartidasLista />);

    expect(await screen.findByText("Ogre Magi")).toBeInTheDocument();
    expect(screen.getByText("analisada com coach")).toBeInTheDocument();
    expect(screen.getByText("replay pendente")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Ver análise" })).toHaveAttribute("href", "/partidas/9129262678");

    fireEvent.click(screen.getByRole("button", { name: "Analisar" }));
    expect(screen.getByLabelText("Sua posição nesta partida")).toHaveValue("MID");
    expect(screen.queryByLabelText("Id da partida")).not.toBeInTheDocument();
  });

  it("análise mostra as notas, o comentário e o relatório", async () => {
    stubApi({
      ...COMMON,
      "GET /api/v1/me/partidas/9129262678/analise": {
        body: {
          summary: { matchId: 9129262678, heroName: "Ogre Magi", won: true, position: "MID", replayParsed: true },
          markdown: "## Rota\n\nGanhou a rota.",
          comment: {
            text: "## O que foi bem\n\nBoa rota.",
            scores: [{ area: "LANE", score: 8, reason: "12 last hits a mais" }],
          },
        },
      },
    });
    renderWithClient(<AnalisePartida />);

    expect(await screen.findByText("Ogre Magi · partida 9129262678")).toBeInTheDocument();
    expect(screen.getByText("12 last hits a mais")).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "O que foi bem" })).toBeInTheDocument();
    expect(screen.getByText("Ganhou a rota.")).toBeInTheDocument();
    expect(screen.queryByText("Replay ainda não analisado")).not.toBeInTheDocument();
  });

  it("sem replay avisa e oferece analisar de novo; sem análise oferece analisar", async () => {
    stubApi({
      ...COMMON,
      "GET /api/v1/me/partidas/9129262678/analise": {
        body: { summary: { matchId: 9129262678, replayParsed: false, position: "MID" }, markdown: "# Resumo" },
      },
      "GET /api/v1/me/partidas/1/analise": { status: 404, body: { code: "NOT_FOUND" } },
    });
    const { unmount } = renderWithClient(<AnalisePartida />);
    expect(await screen.findByText("Replay ainda não analisado")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Analisar" })).toBeInTheDocument();
    unmount();

    routeId = "1";
    renderWithClient(<AnalisePartida />);
    expect(await screen.findByText("Esta partida ainda não foi analisada")).toBeInTheDocument();
  });
});
