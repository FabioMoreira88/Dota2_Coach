import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { formatCode } from "@/lib/api/gravacao";
import {
  AvisoFechado,
  DOTA_CFG_DIR,
  gravadorFechado,
  passosFeitos,
  recorderCommand,
  Situacao,
} from "./GravacaoPartida";

const base = {
  configured: false,
  recorderOnline: false,
  recordingNow: false,
  recordedMatches: 0,
  paired: true,
  appOnline: true,
  dotaConnected: false,
  dotaEverConnected: false,
};

describe("Gravação da partida", () => {
  it("mostra o gravador aberto esperando o Dota", () => {
    render(<Situacao status={base} />);
    expect(screen.getByText("Aberto neste momento.")).toBeInTheDocument();
    expect(screen.getByText("Fechado ou sem a integração ligada.")).toBeInTheDocument();
  });

  it("mostra a partida sendo gravada", () => {
    render(<Situacao status={{ ...base, dotaConnected: true, recordingNow: true }} />);
    expect(screen.getByText("Mandando dados para o gravador.")).toBeInTheDocument();
    expect(screen.getByText("Gravando uma partida sua.")).toBeInTheDocument();
  });

  it("avisa quando o gravador não está conectado", () => {
    render(<Situacao status={{ ...base, paired: false, appOnline: false }} />);
    expect(screen.getByText("Ainda não conectado à sua conta.")).toBeInTheDocument();
  });

  it("marca os passos pelo que o servidor sabe", () => {
    expect(passosFeitos(base)).toEqual({ instalar: true, conectar: true, integrar: false });
    expect(passosFeitos({ ...base, dotaConnected: true }).integrar).toBe(true);
    expect(passosFeitos({ ...base, appOnline: false, dotaEverConnected: true }).integrar).toBe(true);
    expect(passosFeitos({ ...base, recordedMatches: 3 }).integrar).toBe(false);
  });

  it("desconectado, tudo volta ao começo", () => {
    expect(passosFeitos({ ...base, paired: false, dotaEverConnected: true, recordedMatches: 3 })).toEqual({
      instalar: false,
      conectar: false,
      integrar: false,
    });
  });

  it("avisa quando o gravador conectado está fechado", () => {
    expect(gravadorFechado({ ...base, appOnline: false })).toBe(true);
    expect(gravadorFechado(base)).toBe(false);
    expect(gravadorFechado({ ...base, paired: false, appOnline: false })).toBe(false);
    render(<AvisoFechado />);
    expect(screen.getByRole("alert")).toHaveTextContent("O gravador está fechado");
  });

  it("formata o código como o app mostra", () => {
    expect(formatCode("k7m")).toBe("K7M");
    expect(formatCode("k7m2qx")).toBe("K7M-2QX");
    expect(formatCode(" k7m - 2qx9 ")).toBe("K7M-2QX");
  });

  it("monta o comando do modo desenvolvedor com a conta", () => {
    expect(recorderCommand(34839344)).toContain("--dota2coach.gsi.account-id=34839344");
    expect(DOTA_CFG_DIR).toMatch(/cfg\\gamestate_integration$/);
  });
});
