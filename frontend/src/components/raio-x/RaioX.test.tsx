import { screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { RaioXDetalhe } from "./RaioXDetalhe";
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
          { id: 7, collectedAt: "2026-12-11T20:00:00Z", position: "MID", recentWindow: 20, diagnosed: true },
          { id: 5, collectedAt: "2026-12-01T20:00:00Z", position: "MID", recentWindow: 20, diagnosed: false },
        ],
      },
    });
    renderWithClient(<RaioXLista />);
    const links = await screen.findAllByRole("link");
    expect(links.map((a) => a.getAttribute("href"))).toEqual(["/raio-x/7", "/raio-x/5"]);
    expect(screen.getAllByText("com diagnóstico")).toHaveLength(1);
  });

  it("detalhe mostra metas, diagnóstico e o relatório em Markdown com tabela", async () => {
    stubApi({
      "GET /api/v1/me": { body: ME },
      "GET /api/v1/me/raio-x/7": {
        body: {
          summary: { id: 7, collectedAt: "2026-12-11T20:00:00Z", position: "MID", recentWindow: 20, diagnosed: true },
          markdown: "## Heróis\n\n| Herói | Partidas |\n|---|---:|\n| Ogre Magi | 6 |\n",
          diagnosis: {
            generatedAt: "2026-12-11T20:05:00Z",
            text: "## Focos\n\n1. **Morrer menos** no início.",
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
        },
      },
    });
    renderWithClient(<RaioXDetalhe />);
    expect(await screen.findByRole("cell", { name: "Ogre Magi" })).toBeInTheDocument();
    expect(screen.getByText(/Mortes de 0 a 10 min: de 1,8 para ≤ 1,2/)).toBeInTheDocument();
    expect(screen.getByText("Morrer menos", { selector: "strong" })).toBeInTheDocument();
  });

  it("id de outra conta ou inexistente mostra não encontrado", async () => {
    routeId = "99";
    stubApi({ "GET /api/v1/me": { body: ME }, "GET /api/v1/me/raio-x/99": { status: 404, body: {} } });
    renderWithClient(<RaioXDetalhe />);
    expect(await screen.findByText(/Raio-X não encontrado/)).toBeInTheDocument();
  });
});
