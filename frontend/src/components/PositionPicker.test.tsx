import { fireEvent, screen, waitFor } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { PositionPicker } from "./PositionPicker";

afterEach(() => {
  vi.unstubAllGlobals();
  document.cookie = "XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT";
});

describe("PositionPicker", () => {
  it("salva a posição escolhida com o token CSRF", async () => {
    document.cookie = "XSRF-TOKEN=abc";
    const calls = stubApi({ "PUT /api/v1/me/posicao": { status: 200 } });
    const onSaved = vi.fn();
    renderWithClient(<PositionPicker onSaved={onSaved} />);

    const save = screen.getByRole("button", { name: "Salvar posição" });
    expect(save).toBeDisabled();
    fireEvent.click(screen.getByLabelText("Suporte (posição 4)"));
    fireEvent.click(save);

    await waitFor(() => expect(onSaved).toHaveBeenCalledWith("SOFT_SUPPORT"));
    const put = calls.find((r) => r.method === "PUT")!;
    expect(put.headers.get("X-XSRF-TOKEN")).toBe("abc");
    expect(await put.clone().json()).toEqual({ position: "SOFT_SUPPORT" });
  });

  it("avisa quando não consegue salvar", async () => {
    stubApi({ "PUT /api/v1/me/posicao": { status: 503, body: { code: "UNAVAILABLE" } } });
    renderWithClient(<PositionPicker current="MID" />);
    fireEvent.click(screen.getByLabelText("Carry (posição 1)"));
    fireEvent.click(screen.getByRole("button", { name: "Salvar posição" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("Não foi possível salvar a posição");
  });
});
