import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { DOTA_CFG_DIR, recorderCommand, Situacao } from "./GravacaoPartida";

const base = {
  configured: true,
  recorderOnline: true,
  recordingNow: false,
  recordedMatches: 2,
  lastMatchId: 8100000002,
  lastRecordedAt: "2026-12-14T21:50:00Z",
};

describe("Gravação da partida", () => {
  it("mostra gravador aberto e esperando partida", () => {
    render(<Situacao status={base} />);
    expect(screen.getByText("Aberto e esperando o Dota.")).toBeInTheDocument();
    expect(screen.getByText("Nenhuma partida em andamento.")).toBeInTheDocument();
  });

  it("mostra a partida sendo gravada", () => {
    render(<Situacao status={{ ...base, recordingNow: true }} />);
    expect(screen.getByText("Gravando uma partida sua.")).toBeInTheDocument();
  });

  it("avisa quando falta o token e o gravador está fechado", () => {
    render(<Situacao status={{ ...base, configured: false, recorderOnline: false }} />);
    expect(screen.getByText("Falta o GSI_TOKEN no .env.")).toBeInTheDocument();
    expect(screen.getByText("Fechado. Abra antes de jogar (passo 4).")).toBeInTheDocument();
  });

  it("monta o comando do gravador com a conta", () => {
    expect(recorderCommand(34839344)).toContain("--dota2coach.gsi.account-id=34839344");
    expect(recorderCommand(34839344)).toContain("profiles=gsi");
    expect(DOTA_CFG_DIR).toMatch(/cfg\\gamestate_integration$/);
  });
});
