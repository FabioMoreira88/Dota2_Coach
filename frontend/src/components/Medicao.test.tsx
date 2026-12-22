import { render } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { lerOrigem } from "@/lib/origem";
import { Medicao } from "./Medicao";

afterEach(() => {
  vi.unstubAllGlobals();
  document.getElementById("umami")?.remove();
  window.localStorage.clear();
  window.history.replaceState(null, "", "/");
});

function stubMedicao(siteId: string) {
  vi.stubGlobal(
    "fetch",
    vi.fn(async () => new Response(JSON.stringify({ siteId }), { status: 200 })),
  );
}

describe("Medicao", () => {
  it("com o Umami configurado põe o script no mesmo domínio e guarda o link de indicação", async () => {
    window.history.replaceState(null, "", "/?ref=canal-x");
    stubMedicao("3f2504e0-4f89-41d3-9a0c-0305e82c3301");
    render(<Medicao />);

    await vi.waitFor(() => expect(document.getElementById("umami")).not.toBeNull());
    const script = document.getElementById("umami") as HTMLScriptElement;
    expect(script.getAttribute("src")).toBe("/estatisticas/script.js");
    expect(script.dataset.websiteId).toBe("3f2504e0-4f89-41d3-9a0c-0305e82c3301");
    expect(lerOrigem()).toBe("canal-x");
  });

  it("sem o Umami não põe nada", async () => {
    stubMedicao("");
    render(<Medicao />);
    await new Promise((r) => setTimeout(r, 0));
    expect(document.getElementById("umami")).toBeNull();
  });
});
