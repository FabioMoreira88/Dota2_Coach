import { fireEvent, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { navegar } from "@/lib/api/assinatura";
import { stubApi } from "@/test/fetchStub";
import { renderWithClient } from "@/test/render";
import { MinhaAssinatura, ofertas, situacao } from "./MinhaAssinatura";

let busca = new URLSearchParams();
vi.mock("next/navigation", () => ({ useSearchParams: () => busca }));

const ME = {
  "GET /api/v1/me": { body: { steamId64: "1", accountId: 34839344, position: "MID" } },
  "GET /api/v1/me/termos": { body: { versaoAtual: "2027-01", aceitouAtual: true } },
};

afterEach(() => {
  busca = new URLSearchParams();
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
});

describe("MinhaAssinatura", () => {
  it("no Grátis oferece o Pro mensal e o anual e vai para o pagamento da Stripe", async () => {
    const para = vi.spyOn(navegar, "para").mockImplementation(() => {});
    const calls = stubApi({
      ...ME,
      "GET /api/v1/me/assinatura": {
        body: { plan: "GRATIS", planName: "Grátis", gerenciavel: false, cobrancaLigada: true },
      },
      "POST /api/v1/me/assinatura/checkout": { body: { url: "https://checkout.stripe.com/cs_1" } },
    });
    renderWithClient(<MinhaAssinatura />);

    expect(await screen.findByRole("heading", { name: "Plano atual: Grátis" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Gerenciar/ })).not.toBeInTheDocument();
    const anual = screen.getByRole("button", { name: /Assinar o Pro anual/ });
    // Já aceitou os termos: sem a caixa dos 18 anos, o botão libera assim que o aceite carrega.
    await vi.waitFor(() => expect(anual).toBeEnabled());
    expect(screen.queryByRole("checkbox")).not.toBeInTheDocument();
    fireEvent.click(anual);

    await vi.waitFor(() => expect(para).toHaveBeenCalledWith("https://checkout.stripe.com/cs_1"));
    const post = calls.find((c) => c.method === "POST");
    expect(await post?.json()).toEqual({ oferta: "PRO_ANUAL" });
  });

  it("sem aceite pede os 18 anos e os termos antes de abrir o pagamento", async () => {
    const para = vi.spyOn(navegar, "para").mockImplementation(() => {});
    const calls = stubApi({
      ...ME,
      "GET /api/v1/me/termos": { body: { versaoAtual: "2027-01", aceitouAtual: false } },
      "POST /api/v1/me/termos": { body: { versaoAtual: "2027-01", aceitouAtual: true } },
      "GET /api/v1/me/assinatura": {
        body: { plan: "GRATIS", planName: "Grátis", gerenciavel: false, cobrancaLigada: true },
      },
      "POST /api/v1/me/assinatura/checkout": { body: { url: "https://checkout.stripe.com/cs_2" } },
    });
    renderWithClient(<MinhaAssinatura />);

    const caixa = await screen.findByRole("checkbox", { name: /18 anos ou mais/ });
    const botao = screen.getByRole("button", { name: /Assinar o Pro mensal/ });
    expect(botao).toBeDisabled();
    fireEvent.click(caixa);
    expect(botao).toBeEnabled();
    fireEvent.click(botao);

    await vi.waitFor(() => expect(para).toHaveBeenCalledWith("https://checkout.stripe.com/cs_2"));
    const posts = calls.filter((c) => c.method === "POST").map((c) => new URL(c.url).pathname);
    expect(posts).toEqual(["/api/v1/me/termos", "/api/v1/me/assinatura/checkout"]);
    expect(await calls.find((c) => c.url.endsWith("/termos") && c.method === "POST")?.json()).toEqual({
      versao: "2027-01",
      maiorIdade: true,
    });
  });

  it("no Pro mostra a renovação e abre o portal", async () => {
    const para = vi.spyOn(navegar, "para").mockImplementation(() => {});
    stubApi({
      ...ME,
      "GET /api/v1/me/assinatura": {
        body: {
          plan: "PRO",
          planName: "Pro",
          status: "ATIVA",
          periodicidade: "MENSAL",
          fimPeriodo: "2027-01-22T12:00:00Z",
          renovacaoAutomatica: true,
          gerenciavel: true,
          cobrancaLigada: true,
        },
      },
      "POST /api/v1/me/assinatura/portal": { body: { url: "https://billing.stripe.com/p/1" } },
    });
    renderWithClient(<MinhaAssinatura />);

    expect(await screen.findByText("Renova sozinha em 22/01/2027.")).toBeInTheDocument();
    expect(screen.getByText("Cobrança mensal.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Assinar/ })).not.toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Gerenciar assinatura" }));
    await vi.waitFor(() => expect(para).toHaveBeenCalledWith("https://billing.stripe.com/p/1"));
  });

  it("com a cobrança desligada não mostra os botões e mostra o erro do servidor", async () => {
    stubApi({
      ...ME,
      "GET /api/v1/me/assinatura": {
        body: { plan: "GRATIS", planName: "Grátis", gerenciavel: false, cobrancaLigada: false },
      },
    });
    renderWithClient(<MinhaAssinatura />);

    expect(await screen.findByText(/ainda não está aberta/)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /Assinar/ })).not.toBeInTheDocument();
  });

  it("erro ao abrir o pagamento aparece para o jogador", async () => {
    stubApi({
      ...ME,
      "GET /api/v1/me/assinatura": {
        body: { plan: "GRATIS", planName: "Grátis", gerenciavel: false, cobrancaLigada: true },
      },
      "POST /api/v1/me/assinatura/checkout": {
        status: 503,
        body: { code: "PROVIDER_ERROR", message: "A Stripe não respondeu. Tente de novo em alguns minutos." },
      },
    });
    renderWithClient(<MinhaAssinatura />);

    const mensal = await screen.findByRole("button", { name: /Assinar o Pro mensal/ });
    await vi.waitFor(() => expect(mensal).toBeEnabled());
    fireEvent.click(mensal);
    expect(await screen.findByRole("alert")).toHaveTextContent("A Stripe não respondeu");
  });

  it("na volta do pagamento confere até o Pro aparecer", async () => {
    busca = new URLSearchParams("pagamento=ok");
    stubApi({
      ...ME,
      "GET /api/v1/me/assinatura": {
        body: { plan: "PRO", planName: "Pro", status: "ATIVA", gerenciavel: true, cobrancaLigada: true },
      },
    });
    renderWithClient(<MinhaAssinatura />);

    expect(await screen.findByRole("status")).toHaveTextContent("Pronto, o Pro está ativo.");
  });

  it("nos 7 primeiros dias deixa desistir com reembolso depois de confirmar", async () => {
    const calls = stubApi({
      ...ME,
      "GET /api/v1/me/assinatura": {
        body: {
          plan: "PRO",
          planName: "Pro",
          status: "ATIVA",
          gerenciavel: true,
          cobrancaLigada: true,
          reembolsoAte: "2026-12-29T12:00:00Z",
        },
      },
      "POST /api/v1/me/assinatura/reembolso": {
        body: { plan: "GRATIS", planName: "Grátis", status: "ENCERRADA", cobrancaLigada: true, reembolsada: true },
      },
    });
    renderWithClient(<MinhaAssinatura />);

    expect(await screen.findByText(/Até 29\/12\/2026 você pode desistir/)).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Desistir e receber o valor de volta" }));
    expect(calls.some((c) => c.method === "POST")).toBe(false);
    fireEvent.click(screen.getByRole("button", { name: "Sim, cancelar e devolver" }));

    expect(await screen.findByText(/cancelada com reembolso/)).toBeInTheDocument();
    expect(screen.getByRole("heading", { name: "Plano atual: Grátis" })).toBeInTheDocument();
    expect(screen.queryByRole("heading", { name: "Desistir com reembolso" })).not.toBeInTheDocument();
  });

  it("oferece o Fundador só enquanto houver vaga", () => {
    expect(ofertas({ fundadorVagasRestantes: 3 }).map((o) => o.oferta)).toEqual([
      "FUNDADOR",
      "PRO_MENSAL",
      "PRO_ANUAL",
    ]);
    expect(ofertas({ fundadorVagasRestantes: 3 })[0].detalhe).toContain("restam 3 vagas");
    expect(ofertas({ fundadorVagasRestantes: 0 }).map((o) => o.oferta)).toEqual(["PRO_MENSAL", "PRO_ANUAL"]);
  });

  it("descreve cancelamento e pagamento pendente", () => {
    expect(situacao({ status: "CANCELADA", planName: "Pro", fimPeriodo: "2027-01-22T12:00:00Z" })).toBe(
      "Renovação cancelada. O Pro continua até 22/01/2027 e depois a conta volta para o Grátis.",
    );
    expect(situacao({ status: "PAGAMENTO_PENDENTE" })).toMatch(/Atualize o cartão/);
  });
});
