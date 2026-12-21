import { fireEvent, screen, waitFor, within } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { RaioXDetalhe } from "./RaioXDetalhe";
import { RaioXImpressao } from "./RaioXImpressao";
import { RaioXLista } from "./RaioXLista";

let routeId = "7";
vi.mock("next/navigation", () => ({ useParams: () => ({ id: routeId }) }));

afterEach(() => {
  vi.unstubAllGlobals();
  routeId = "7";
});

const ME = { steamId64: "1", accountId: 34839344, position: "MID" };

describe("Raio-X", () => {
  it("lista os Raio-X com link para o detalhe", async () => {
    stubApi({
      "GET /api/v1/me": { body: ME },
      "GET /api/v1/me/raio-x": {
        body: [
          {
            id: 7,
            collectedAt: "2026-12-11T20:00:00Z",
            position: "MID",
            recentWindow: 20,
            diagnosed: true,
            highlights: { rankTier: 45, games: 20, wins: 11, kda: 3.4, goldPerMin: 512, topHeroIds: [74] },
          },
          {
            id: 5,
            collectedAt: "2026-12-01T20:00:00Z",
            position: "MID",
            recentWindow: 20,
            diagnosed: false,
            highlights: { games: 20, wins: 9 },
          },
        ],
      },
    });
    renderWithClient(<RaioXLista />);
    const links = await screen.findAllByRole("link");
    expect(links.map((a) => a.getAttribute("href"))).toEqual(["/raio-x/7", "/raio-x/5"]);
    expect(screen.getAllByText("com diagnóstico")).toHaveLength(1);
    expect(screen.getByText("Mais recente")).toBeInTheDocument();
    expect(
      screen.getAllByRole("img", { name: /Vitórias no recorte/ }).map((e) => e.getAttribute("aria-label")),
    ).toEqual(["Vitórias no recorte: 55%", "Vitórias no recorte: 45%"]);
    expect(screen.getByText("▲ 10 p.p. de vitória")).toBeInTheDocument();
    expect(screen.getByText("3,4")).toBeInTheDocument();
  });

  const DETALHE = {
    summary: { id: 7, collectedAt: "2026-12-11T20:00:00Z", position: "MID", recentWindow: 20, diagnosed: true },
    metrics: {
      playerName: "Heisenberg",
      rankTier: 45,
      overview: { recent: { games: 20, wins: 11 } },
      fundamentals: { latest: { matches: 20, kda: 3.4, goldPerMin: 512 } },
      details: {
        analyzedMatches: 6,
        lastHitsAt10: 36.4,
        laningByHero: [{ heroName: "Invoker", matches: 5, lastHitsAt10: 41 }],
        deathsByPhase: [
          { label: "0 a 10 min", deathsPerMatch: 1.1, share: 0.2 },
          { label: "10 a 20 min", deathsPerMatch: 2.1, share: 0.38 },
        ],
        secondsDeadPerMatch: 171,
        itemTimings: [{ heroName: "Invoker", itemName: "Blink Dagger", matches: 5, medianMinute: 17.5 }],
      },
      heroes: [
        { heroId: 74, name: "Invoker", recent: { games: 8, wins: 5 }, kda: 3.9, goldPerMin: 540, bracketWinRate: 0.47 },
      ],
      heroPoolSize: 4,
      lanes: [{ lane: "MID_LANE", result: { games: 10, wins: 6 } }],
      laneCoverage: 0.41,
      benchmarks: [
        {
          heroId: 74,
          name: "Invoker",
          games: 8,
          metrics: {
            GOLD_PER_MIN: { playerValue: 540, percentile: 0.8 },
            DEATHS_PER_MIN: { playerValue: 0.2, percentile: 0.9 },
          },
        },
      ],
      patchMeta: {
        patch: "7.40",
        topForPosition: [
          {
            heroId: 74,
            name: "Invoker",
            bracketWinRate: 0.53,
            bracketPickRate: 0.1,
            yourRecent: { games: 8, wins: 5 },
          },
        ],
        yourHeroes: [{ heroId: 74, name: "Invoker", bracketWinRate: 0.53, yourRecent: { games: 8, wins: 5 } }],
        suggestions: [{ heroId: 13, name: "Puck", bracketWinRate: 0.54, similarTo: "Invoker", counters: [] }],
      },
      patterns: {
        matches: 20,
        afterWin: { games: 10, wins: 7 },
        afterLoss: { games: 9, wins: 3 },
        bySessionGame: [
          { label: "1ª partida da sessão", result: { games: 12, wins: 8 }, deathsPerMatch: 5 },
          { label: "4ª partida ou mais", result: { games: 4, wins: 1 }, deathsPerMatch: 8 },
        ],
        versus: [
          { heroId: 14, heroName: "Pudge", games: 6, wins: 1 },
          { heroId: 25, heroName: "Lina", games: 4, wins: 3 },
        ],
      },
      items: [
        {
          heroId: 74,
          heroName: "Invoker",
          matchesWithItems: 8,
          playerTop: [{ itemId: 1, name: "Blink Dagger", matches: 6, meta: true }],
          metaTop: ["Blink Dagger", "Black King Bar"],
          adherence: 0.5,
          missingMeta: ["Black King Bar"],
        },
      ],
    },
    markdown: "## Heróis\n\n| Herói | Partidas |\n|---|---:|\n| Ogre Magi | 6 |\n",
    evolution: {
      previousAt: "2026-12-01T20:00:00Z",
      newMatches: 25,
      recentWindow: 20,
      sinceDiagnosis: true,
      changes: [
        {
          group: "Últimas 20 partidas",
          label: "Taxa de vitória",
          before: 0.4,
          after: 0.55,
          format: "PERCENT",
          trend: "IMPROVED",
        },
        {
          group: "Fundamentos (últimas 20 partidas)",
          label: "KDA",
          before: 3.6,
          after: 3.4,
          format: "DECIMAL",
          trend: "SAME",
        },
        {
          group: "Fundamentos (últimas 20 partidas)",
          label: "Ouro por minuto",
          before: 560,
          after: 512,
          format: "DECIMAL",
          trend: "WORSE",
        },
      ],
    },
    previousGoals: [
      {
        ordinal: 1,
        title: "Farm depois da rota",
        metric: "GOLD_PER_MIN",
        baseline: 449,
        target: 500,
        current: 512,
        status: "REACHED",
      },
    ],
    diagnosis: {
      generatedAt: "2026-12-11T20:05:00Z",
      text: "# Diagnóstico\n\n## Como foram seus focos\n\nBateu a meta de farm.\n\n## 1. Morrer menos\n\n**O que os números mostram:** 1,8 mortes.\n\n**Exercício:** volte à base aos 9 minutos.\n\n## Ponto forte\n\nSeu KDA é bom.",
      goals: [
        {
          ordinal: 1,
          title: "Morrer menos",
          metric: "DEATHS_0_10",
          metricLabel: "Mortes de 0 a 10 min",
          baseline: 1.8,
          target: 1.2,
          higherIsBetter: false,
        },
      ],
    },
  };

  it("detalhe abre no Resumo, com os números e o que mudou desde o último diagnóstico", async () => {
    stubApi({ "GET /api/v1/me": { body: ME }, "GET /api/v1/me/raio-x/7": { body: DETALHE } });
    renderWithClient(<RaioXDetalhe />);
    expect(await screen.findByRole("heading", { name: "Heisenberg" })).toBeInTheDocument();
    expect(screen.getByRole("tab", { name: "Resumo" })).toHaveAttribute("aria-selected", "true");
    // O número conta até o valor quando a animação está ligada.
    await waitFor(() =>
      expect(screen.getByRole("heading", { name: "Ouro por minuto" }).closest("section")).toHaveTextContent("512"),
    );
    expect(screen.getByText("Desde o último diagnóstico")).toBeInTheDocument();
    expect(screen.getAllByText(/\+15 p\.p\./)).toHaveLength(2);
    expect(screen.getByText("melhoraram").parentElement).toHaveTextContent("1 melhoraram");
    expect(screen.getByText("Invoker")).toBeInTheDocument();
  });

  it("aba Focos mostra as metas anteriores, a régua do foco novo, o exercício e o ponto forte", async () => {
    stubApi({ "GET /api/v1/me": { body: ME }, "GET /api/v1/me/raio-x/7": { body: DETALHE } });
    renderWithClient(<RaioXDetalhe />);
    fireEvent.click(await screen.findByRole("tab", { name: "Focos do coach" }));
    expect(screen.getByText("Como foram seus focos")).toBeInTheDocument();
    expect(screen.getByText("atingiu a meta")).toBeInTheDocument();
    expect(screen.getByRole("img", { name: /antes 449, agora 512, meta pelo menos 500/ })).toBeInTheDocument();
    expect(screen.getByRole("region", { name: "Foco 1" })).toHaveTextContent("Morrer menos");
    expect(screen.getByText("Exercício para as próximas partidas")).toBeInTheDocument();
    expect(screen.getByText("Volte à base aos 9 minutos.")).toBeInTheDocument();
    expect(screen.getByText("Ponto forte")).toBeInTheDocument();
  });

  it("foco com lista de heróis e tabela da IA vira barras com o rosto do herói e comparativo", async () => {
    const texto =
      "## 1. Last hits\n\n**O que os números mostram:** abaixo da média.\n\n- Invoker: 48,5 (6 partidas)\n- Sniper: 49,7 (5 partidas)\n\n" +
      "**Por que custa partidas:** menos ouro.\n\n| Métrica | Últimas 20 | 80 anteriores |\n|---|---:|---:|\n| GPM | 449 | 455 |\n| Mortes | 5,1 | 6,3 |";
    stubApi({
      "GET /api/v1/me": { body: ME },
      "GET /api/v1/me/raio-x/7": { body: { ...DETALHE, diagnosis: { ...DETALHE.diagnosis, text: texto } } },
      "GET /api/v1/constantes": {
        body: {
          heroes: [
            { id: 74, key: "invoker", name: "Invoker" },
            { id: 35, key: "sniper", name: "Sniper" },
          ],
          items: [],
        },
      },
    });
    renderWithClient(<RaioXDetalhe />);
    fireEvent.click(await screen.findByRole("tab", { name: "Focos do coach" }));
    const numeros = await screen.findByRole("region", { name: "O que os números mostram" });
    expect(await within(numeros).findByAltText("Sniper")).toBeInTheDocument();
    expect(within(numeros).getByText("49,7")).toBeInTheDocument();
    expect(within(numeros).getByText("5 partidas")).toBeInTheDocument();
    const custo = screen.getByRole("region", { name: "Por que custa partidas" });
    expect(within(custo).getByRole("rowheader", { name: "GPM" }).closest("li")).toHaveTextContent("● igual");
    expect(within(custo).getByRole("rowheader", { name: "Mortes" }).closest("li")).toHaveTextContent("▼ 19%");
  });

  it("fim do diagnóstico vira cartões: padrões com anéis, antes e agora e régua de percentil", async () => {
    const texto =
      "## 1. Morrer menos\n\nTexto.\n\n## Padrões para observar\n\n" +
      "- **Depois de uma vitória** você vence só 23,1% (13 partidas). Depois de uma derrota, 51,6% (31). Vale testar uma pausa.\n" +
      "- **À noite** são 36,4% de vitória (55 partidas), contra 45,9% à tarde (37 partidas).\n\n" +
      "## Ponto forte\n\n- Mortes de 0 a 10 min caíram de 1,0 para **0,6**.\n- O tempo morto por partida caiu de 5:59 para **5:10**.\n\n" +
      "| Métrica | Valor | Percentil |\n|---|---:|---:|\n| Mortes/min | 0,17 | p24 |";
    stubApi({
      "GET /api/v1/me": { body: ME },
      "GET /api/v1/me/raio-x/7": { body: { ...DETALHE, diagnosis: { ...DETALHE.diagnosis, text: texto } } },
    });
    renderWithClient(<RaioXDetalhe />);
    fireEvent.click(await screen.findByRole("tab", { name: "Focos do coach" }));
    const padroes = screen.getByRole("region", { name: "Padrões para observar" });
    expect(within(padroes).getByRole("img", { name: "Após derrota: 52%" })).toBeInTheDocument();
    expect(within(padroes).getByRole("img", { name: "Tarde: 46%" })).toBeInTheDocument();
    expect(within(padroes).getByText("Vale testar uma pausa.")).toBeInTheDocument();
    const forte = screen.getByRole("region", { name: "Ponto forte" });
    expect(within(forte).getByLabelText("Tempo morto por partida: antes 5:59, agora 5:10")).toHaveTextContent("−0:49");
    expect(within(forte).getByText("Ouro · p24")).toBeInTheDocument();
  });

  it("abas Heróis, Fases do jogo e Itens desenham o pool, as mortes por fase e os itens", async () => {
    stubApi({ "GET /api/v1/me": { body: ME }, "GET /api/v1/me/raio-x/7": { body: DETALHE } });
    renderWithClient(<RaioXDetalhe />);

    fireEvent.click(await screen.findByRole("tab", { name: "Heróis" }));
    expect(screen.getByRole("img", { name: "Vitória com Invoker: 63%" })).toBeInTheDocument();
    expect(screen.getByText("Contra quem você mais perde").closest("section")).toHaveTextContent("Pudge");
    expect(screen.getByText("Contra quem você mais ganha").closest("section")).toHaveTextContent("Lina");

    fireEvent.click(screen.getByRole("tab", { name: "Fases do jogo" }));
    expect(screen.getByText("Fase em que você mais morre").closest("li")).toHaveTextContent("10 a 20 min");
    expect(screen.getByText("2:51")).toBeInTheDocument();
    expect(screen.getByText("Meio")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("tab", { name: "Itens" }));
    expect(screen.getByRole("img", { name: "Aderência ao meta com Invoker: 50%" })).toBeInTheDocument();
    expect(screen.getByText("17,5 min")).toBeInTheDocument();
  });

  it("abas Comparação, Meta e Padrões", async () => {
    stubApi({ "GET /api/v1/me": { body: ME }, "GET /api/v1/me/raio-x/7": { body: DETALHE } });
    renderWithClient(<RaioXDetalhe />);

    fireEvent.click(await screen.findByRole("tab", { name: "Comparação" }));
    expect(screen.getByText("Ouro · p80")).toBeInTheDocument();
    expect(screen.getByText("Abaixo · p90")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("tab", { name: "Meta" }));
    expect(screen.getByText("NO SEU POOL")).toBeInTheDocument();
    expect(screen.getByText("Parecido com Invoker, que você já joga bem.")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("tab", { name: "Padrões" }));
    expect(screen.getByRole("img", { name: "Depois de uma derrota: 33%" })).toBeInTheDocument();
    expect(screen.getByText(/depois de perder/)).toBeInTheDocument();
    expect(screen.getByTitle(/^4ª partida ou mais:/)).toHaveTextContent("4ª+");
  });

  it("aba Relatório completo mostra o Markdown com tabela", async () => {
    stubApi({ "GET /api/v1/me": { body: ME }, "GET /api/v1/me/raio-x/7": { body: DETALHE } });
    renderWithClient(<RaioXDetalhe />);
    fireEvent.click(await screen.findByRole("tab", { name: "Relatório completo" }));
    expect(await screen.findByRole("cell", { name: "Ogre Magi" })).toBeInTheDocument();
  });

  it("Raio-X antigo, sem diagnóstico nem comparação, não quebra", async () => {
    stubApi({
      "GET /api/v1/me": { body: ME },
      "GET /api/v1/me/raio-x/7": {
        body: { summary: { id: 7, collectedAt: "2026-12-11T20:00:00Z", recentWindow: 20 }, metrics: {}, markdown: "" },
      },
    });
    renderWithClient(<RaioXDetalhe />);
    expect(await screen.findByText(/primeiro Raio-X da conta/)).toBeInTheDocument();
    fireEvent.click(screen.getByRole("tab", { name: "Focos do coach" }));
    expect(screen.getByText(/gerado sem diagnóstico/)).toBeInTheDocument();
  });

  it("versão para imprimir mostra todas as partes em sequência", async () => {
    stubApi({ "GET /api/v1/me": { body: ME }, "GET /api/v1/me/raio-x/7": { body: DETALHE } });
    renderWithClient(<RaioXImpressao />);
    expect(await screen.findByRole("button", { name: "Imprimir ou salvar PDF" })).toBeInTheDocument();
    expect(screen.getByText("Como foram seus focos")).toBeInTheDocument();
    expect(screen.getByRole("cell", { name: "Ogre Magi" })).toBeInTheDocument();
    expect(screen.queryByRole("tablist")).not.toBeInTheDocument();
  });

  it("id de outra conta ou inexistente mostra não encontrado", async () => {
    routeId = "99";
    stubApi({ "GET /api/v1/me": { body: ME }, "GET /api/v1/me/raio-x/99": { status: 404, body: {} } });
    renderWithClient(<RaioXDetalhe />);
    expect(await screen.findByText(/Raio-X não encontrado/)).toBeInTheDocument();
  });
});
