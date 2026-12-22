import { fireEvent, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { AnalisePartida } from "./AnalisePartida";
import { PartidasLista } from "./PartidasLista";

let routeId = "9129262678";
const push = vi.fn();
vi.mock("next/navigation", () => ({ useParams: () => ({ matchId: routeId }), useRouter: () => ({ push }) }));

afterEach(() => {
  vi.unstubAllGlobals();
  routeId = "9129262678";
  push.mockReset();
});

function match(id: number) {
  return { matchId: id, heroName: `Herói ${id}`, won: true, replayParsed: true, analyzed: false };
}

const ME = { steamId64: "1", accountId: 34839344, position: "MID" };
const COMMON = {
  "GET /api/v1/me": { body: ME },
  "GET /api/v1/me/uso-ia": {
    body: {
      plan: "PRO",
      planName: "Pro",
      dailyLimit: 5,
      usedToday: 0,
      diagnosisMonthlyLimit: 4,
      diagnosesThisMonth: 0,
      diagnosisRemaining: 4,
      commentMonthlyLimit: 15,
      commentsThisMonth: 0,
      commentRemaining: 5,
      xrayMonthlyLimit: 60,
      xraysThisMonth: 0,
    },
  },
  "GET /api/v1/me/jobs": { body: [] },
  "GET /api/v1/constantes": {
    body: {
      heroes: [{ id: 84, key: "ogre_magi", name: "Ogre Magi" }],
      items: [
        { id: 1, key: "blink", name: "Blink Dagger" },
        { id: 116, key: "black_king_bar", name: "Black King Bar" },
        { id: 63, key: "power_treads", name: "Power Treads" },
      ],
    },
  },
};

describe("Partidas", () => {
  it("lista as partidas e abre o Analisar com a posição estimada, que o jogador pode trocar", async () => {
    stubApi({
      ...COMMON,
      "GET /api/v1/me/partidas": {
        body: [
          {
            matchId: 9129262678,
            heroId: 84,
            heroName: "Ogre Magi",
            items: [1, 116],
            won: true,
            kills: 7,
            deaths: 3,
            assists: 12,
            durationSeconds: 2465,
            replayParsed: true,
            analyzed: true,
            commented: true,
          },
          {
            matchId: 9128000000,
            heroName: "Puck",
            won: false,
            replayParsed: false,
            analyzed: false,
            estimatedPosition: "SOFT_SUPPORT",
            estimatedBasis: "rota difícil, farm de suporte",
          },
        ],
      },
    });
    renderWithClient(<PartidasLista />);

    expect(await screen.findByText("Ogre Magi")).toBeInTheDocument();
    expect(await screen.findByAltText("Blink Dagger")).toHaveAttribute(
      "src",
      expect.stringMatching(/items\/blink\.png$/),
    );
    expect(screen.getByAltText("Ogre Magi")).toHaveAttribute("src", expect.stringMatching(/heroes\/ogre_magi\.png$/));
    expect(screen.getByText("analisada com coach")).toBeInTheDocument();
    expect(screen.getByText("replay pendente")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Ver análise" })).toHaveAttribute("href", "/partidas/9129262678");
    expect(screen.getByRole("link", { name: "Puck" })).toHaveAttribute("href", "/partidas/9128000000");
    expect(screen.queryByRole("button", { name: "Carregar mais" })).not.toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Analisar de novo" }));
    expect(screen.getByLabelText("Sua posição nesta partida")).toHaveValue("MID");
    expect(screen.queryByText("estimada")).not.toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Analisar de novo" }));

    fireEvent.click(screen.getByRole("button", { name: "Analisar" }));
    const select = screen.getByLabelText("Sua posição nesta partida");
    expect(select).toHaveValue("SOFT_SUPPORT");
    expect(screen.getByText("estimada")).toBeInTheDocument();
    expect(screen.getByText(/rota difícil, farm de suporte/)).toBeInTheDocument();
    fireEvent.change(select, { target: { value: "HARD_SUPPORT" } });
    expect(screen.queryByText("estimada")).not.toBeInTheDocument();
  });

  it("carrega mais partidas em páginas de 20", async () => {
    const calls = stubApi({
      ...COMMON,
      "GET /api/v1/me/partidas?pagina=0": { body: Array.from({ length: 20 }, (_, i) => match(1000000 + i)) },
      "GET /api/v1/me/partidas?pagina=1": { body: [match(2000000)] },
    });
    renderWithClient(<PartidasLista />);

    expect(await screen.findByText("Herói 1000019")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Carregar mais" }));
    expect(await screen.findByText("Herói 2000000")).toBeInTheDocument();
    expect(screen.getByText("Herói 1000000")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Carregar mais" })).not.toBeInTheDocument();
    expect(calls.filter((r) => r.url.includes("/me/partidas")).map((r) => new URL(r.url).search)).toEqual([
      "?pagina=0",
      "?pagina=1",
    ]);
  });

  it("abre uma partida antiga pelo id", async () => {
    stubApi({ ...COMMON, "GET /api/v1/me/partidas": { body: [] } });
    renderWithClient(<PartidasLista />);

    const open = await screen.findByRole("button", { name: "Abrir" });
    fireEvent.change(screen.getByLabelText("Id da partida"), { target: { value: "abc" } });
    expect(open).toBeDisabled();
    fireEvent.change(screen.getByLabelText("Id da partida"), { target: { value: "8000000001" } });
    fireEvent.click(open);
    expect(push).toHaveBeenCalledWith("/partidas/8000000001");
  });

  it("análise mostra as notas, o comentário e o relatório", async () => {
    stubApi({
      ...COMMON,
      "GET /api/v1/constantes/herois/84/itens": {
        body: {
          heroId: 84,
          phases: [
            { phase: "EARLY", items: [{ itemId: 63, purchases: 700 }] },
            {
              phase: "MID",
              items: [
                { itemId: 116, purchases: 300 },
                { itemId: 1, purchases: 100 },
              ],
            },
          ],
        },
      },
      "GET /api/v1/me/partidas/9129262678/analise": {
        body: {
          summary: { matchId: 9129262678, heroName: "Ogre Magi", won: true, position: "MID", replayParsed: true },
          markdown: "## Rota\n\nGanhou a rota.",
          metrics: { items: [{ itemName: "Black King Bar", timeSeconds: 1500, usualMinute: 22 }] },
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
    expect(await screen.findByAltText("Black King Bar")).toBeInTheDocument();
    expect(screen.getByText("25:00")).toBeInTheDocument();
    expect(screen.getByText("costume 22 min")).toBeInTheDocument();

    expect(await screen.findByText("Build comum de Ogre Magi")).toBeInTheDocument();
    expect(screen.getByLabelText("você fez")).toBeInTheDocument();
    expect(
      screen.getByText("dos 2 itens mais comprados do meio e do fim de jogo", { exact: false }),
    ).toBeInTheDocument();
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
