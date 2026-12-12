import { fireEvent, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { AnalisarPartida } from "./AnalisarPartida";
import { GerarRaioX } from "./GerarRaioX";

afterEach(() => vi.unstubAllGlobals());

const USO = { dailyLimit: 5, usedToday: 1, remaining: 4 };

describe("GerarRaioX", () => {
  it("começa com diagnóstico, acompanha e leva ao Raio-X pronto", async () => {
    const calls = stubApi({
      "GET /api/v1/me/uso-ia": { body: USO },
      "GET /api/v1/me/jobs": { body: [] },
      "POST /api/v1/me/raio-x": { status: 202, body: { id: 5, type: "RAIO_X", status: "QUEUED" } },
      "GET /api/v1/jobs/5": {
        body: { id: 5, type: "RAIO_X", status: "DONE", resultId: 42, message: "Raio-X e diagnóstico prontos." },
      },
    });
    renderWithClient(<GerarRaioX first={false} />);

    expect(await screen.findByText("(usa 1 dos 4 usos de hoje)")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Gerar Raio-X" }));

    expect(await screen.findByText("Raio-X e diagnóstico prontos.")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Abrir o resultado" })).toHaveAttribute("href", "/raio-x/42");
    const post = calls.find((r) => r.method === "POST")!;
    expect(await post.clone().json()).toEqual({ diagnose: true });
  });

  it("mostra a mensagem da API quando recusa", async () => {
    stubApi({
      "GET /api/v1/me/uso-ia": { body: USO },
      "GET /api/v1/me/jobs": { body: [] },
      "POST /api/v1/me/raio-x": {
        status: 409,
        body: { code: "ALREADY_RUNNING", message: "Já tem uma tarefa sua em andamento. Espere ela terminar." },
      },
    });
    renderWithClient(<GerarRaioX first />);
    fireEvent.click(screen.getByRole("button", { name: "Gerar Raio-X" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("Já tem uma tarefa sua em andamento");
  });

  it("sem usos da IA hoje gera sem diagnóstico", async () => {
    const calls = stubApi({
      "GET /api/v1/me/uso-ia": { body: { dailyLimit: 5, usedToday: 5, remaining: 0 } },
      "GET /api/v1/me/jobs": { body: [] },
      "POST /api/v1/me/raio-x": { status: 202, body: { id: 6, type: "RAIO_X", status: "QUEUED" } },
      "GET /api/v1/jobs/6": { body: { id: 6, type: "RAIO_X", status: "RUNNING", step: "Calculando o Raio-X" } },
    });
    renderWithClient(<GerarRaioX first={false} />);
    expect(await screen.findByText("(limite de hoje atingido)")).toBeInTheDocument();
    expect(screen.getByRole("checkbox")).toBeDisabled();
    fireEvent.click(screen.getByRole("button", { name: "Gerar Raio-X" }));
    expect(await screen.findByText(/Calculando o Raio-X/)).toBeInTheDocument();
    expect(
      await calls
        .find((r) => r.method === "POST")!
        .clone()
        .json(),
    ).toEqual({ diagnose: false });
  });

  it("depois de recarregar retoma o job que ainda roda e trava o botão", async () => {
    stubApi({
      "GET /api/v1/me/uso-ia": { body: USO },
      "GET /api/v1/me/jobs": { body: [{ id: 9, type: "RAIO_X", status: "RUNNING" }] },
      "GET /api/v1/jobs/9": {
        body: { id: 9, type: "RAIO_X", status: "RUNNING", step: "Coletando suas partidas na OpenDota" },
      },
    });
    renderWithClient(<GerarRaioX first={false} />);
    expect(await screen.findByText(/Coletando suas partidas na OpenDota/)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Gerar Raio-X" })).toBeDisabled();
  });
});

describe("AnalisarPartida", () => {
  it("manda o id, a posição escolhida e o comentário", async () => {
    const calls = stubApi({
      "GET /api/v1/me/uso-ia": { body: USO },
      "GET /api/v1/me/jobs": { body: [] },
      "POST /api/v1/me/partidas/9129262678/analise": {
        status: 202,
        body: { id: 7, type: "PARTIDA", status: "QUEUED" },
      },
      "GET /api/v1/jobs/7": { body: { id: 7, type: "PARTIDA", status: "FAILED", message: "A conta não aparece." } },
    });
    renderWithClient(<AnalisarPartida position="MID" />);

    const analyze = screen.getByRole("button", { name: "Analisar" });
    fireEvent.change(screen.getByLabelText("Id da partida"), { target: { value: "abc" } });
    expect(analyze).toBeDisabled();
    fireEvent.change(screen.getByLabelText("Id da partida"), { target: { value: "9129262678" } });
    fireEvent.change(screen.getByLabelText("Sua posição nesta partida"), { target: { value: "SOFT_SUPPORT" } });
    await waitFor(() => expect(analyze).toBeEnabled());
    fireEvent.click(analyze);

    expect(await screen.findByText("A conta não aparece.")).toBeInTheDocument();
    expect(
      await calls
        .find((r) => r.method === "POST")!
        .clone()
        .json(),
    ).toEqual({
      position: "SOFT_SUPPORT",
      comment: true,
    });
  });
});
