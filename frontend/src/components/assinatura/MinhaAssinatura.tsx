"use client";

import { useSearchParams } from "next/navigation";
import { useEffect, useState } from "react";
import { RequireMe } from "@/components/RequireMe";
import { Card } from "@/components/ui/Card";
import {
  type Assinatura,
  type Oferta,
  useAssinar,
  useAssinatura,
  useGerenciarAssinatura,
  useReembolso,
  useTermos,
} from "@/lib/api/assinatura";
import { TERMOS_VERSAO } from "@/components/termos/Termos";
import Link from "next/link";

/** O que cada plano traz, igual aos limites do backend (dota2coach.planos). */
const PLANOS = [
  {
    nome: "Grátis",
    itens: ["5 Raio-X por mês", "1 diagnóstico do coach por mês", "Painel, partidas, heróis, evolução e meta"],
  },
  {
    nome: "Pro",
    itens: [
      "60 Raio-X por mês",
      "4 diagnósticos do coach por mês",
      "15 comentários do coach sobre partidas por mês",
      "Gravação das partidas pelo app",
      "Na primeira semana, enquanto vale o reembolso: até 1 diagnóstico e 4 comentários",
    ],
  },
];

const OFERTAS: { oferta: Oferta; rotulo: string; detalhe: string }[] = [
  { oferta: "PRO_MENSAL", rotulo: "Assinar o Pro mensal", detalhe: "R$ 19,90 por mês" },
  { oferta: "PRO_ANUAL", rotulo: "Assinar o Pro anual", detalhe: "R$ 199 por ano (2 meses grátis)" },
];

/** As ofertas à venda: o Fundador entra na frente enquanto houver vaga. */
export function ofertas(a: Assinatura) {
  const vagas = a.fundadorVagasRestantes ?? 0;
  if (vagas <= 0) {
    return OFERTAS;
  }
  return [
    {
      oferta: "FUNDADOR" as Oferta,
      rotulo: "Assinar como Fundador",
      detalhe: `R$ 14,90 por mês enquanto ficar assinado (restam ${vagas} vagas)`,
    },
    ...OFERTAS,
  ];
}

export function dataCurta(iso: string | undefined) {
  if (!iso) {
    return "";
  }
  return new Date(iso).toLocaleDateString("pt-BR", { day: "2-digit", month: "2-digit", year: "numeric" });
}

/** Uma frase sobre a cobrança: quando renova, até quando vale ou o que falta fazer. */
export function situacao(a: Assinatura): string {
  const fim = dataCurta(a.fimPeriodo);
  switch (a.status) {
    case "ATIVA":
      return a.renovacaoAutomatica && fim ? `Renova sozinha em ${fim}.` : `Vale até ${fim}.`;
    case "CANCELADA":
      return `Renovação cancelada. O ${a.planName} continua até ${fim} e depois a conta volta para o Grátis.`;
    case "PAGAMENTO_PENDENTE":
      return "O último pagamento não passou. Atualize o cartão para não perder o plano.";
    default:
      return "";
  }
}

/** Página "Minha assinatura": plano atual, renovação, e os botões para assinar ou gerenciar na Stripe. */
export function MinhaAssinatura() {
  return (
    <article className="mx-auto max-w-3xl space-y-4">
      <div>
        <h1 className="text-2xl font-semibold">Minha assinatura</h1>
        <p className="text-sm text-muted">Seu plano, a renovação e o que cada plano traz.</p>
      </div>
      <RequireMe>{() => <Conteudo />}</RequireMe>
    </article>
  );
}

function Conteudo() {
  // A Stripe devolve o jogador para /assinatura?pagamento=ok depois de pagar.
  const voltouDoPagamento = useSearchParams()?.get("pagamento") === "ok";

  const assinatura = useAssinatura();
  const a = assinatura.data;
  // A Stripe avisa o backend alguns segundos depois do pagamento: até o plano mudar, confere de novo.
  const esperando = voltouDoPagamento && a?.plan === "GRATIS";
  const { refetch } = assinatura;
  useEffect(() => {
    if (!esperando) {
      return;
    }
    const id = window.setInterval(() => void refetch(), 3000);
    return () => window.clearInterval(id);
  }, [esperando, refetch]);

  if (assinatura.isPending) {
    return <p className="text-muted">Carregando…</p>;
  }
  if (!a) {
    return <p role="alert">Não foi possível carregar a sua assinatura.</p>;
  }
  return (
    <>
      {voltouDoPagamento && (
        <p role="status" className="rounded border border-border bg-card p-3 text-sm">
          {esperando
            ? "Pagamento recebido. Estamos confirmando com a Stripe, leva só alguns segundos…"
            : `Pronto, o ${a.planName} está ativo. Bons jogos!`}
        </p>
      )}
      <Card title={`Plano atual: ${a.planName ?? "Grátis"}`}>
        {situacao(a) && <p className="text-sm">{situacao(a)}</p>}
        {a.periodicidade && (
          <p className="text-sm text-muted">Cobrança {a.periodicidade === "ANUAL" ? "anual" : "mensal"}.</p>
        )}
        {a.reembolsada && a.plan === "GRATIS" && (
          <p className="text-sm text-muted">
            Sua última assinatura foi cancelada com reembolso. O valor volta para o cartão em até 10 dias úteis (no Pix,
            na hora).
          </p>
        )}
        <Acoes assinatura={a} />
      </Card>
      {a.reembolsoAte && <Desistir ate={a.reembolsoAte} />}
      <div className="grid gap-4 sm:grid-cols-2">
        {PLANOS.map((p) => (
          <Card key={p.nome} title={p.nome}>
            <ul className="list-disc space-y-1 pl-5 text-sm">
              {p.itens.map((i) => (
                <li key={i}>{i}</li>
              ))}
            </ul>
          </Card>
        ))}
      </div>
      <p className="text-xs text-muted">
        O pagamento é feito na Stripe: o Raio-X Coach não vê nem guarda os dados do seu cartão. A assinatura renova
        sozinha e você pode cancelar a renovação quando quiser em &quot;Gerenciar assinatura&quot;. Nos 7 primeiros dias
        da assinatura, você pode desistir e receber todo o valor de volta.
      </p>
    </>
  );
}

function Acoes({ assinatura: a }: { assinatura: Assinatura }) {
  const termos = useTermos(a.plan === "GRATIS" && !!a.cobrancaLigada);
  const [aceito, setAceito] = useState(false);
  const precisaAceitar = termos.data?.aceitouAtual === false;
  const assinar = useAssinar();
  const gerenciar = useGerenciarAssinatura();
  const erro = assinar.error ?? gerenciar.error;
  const ocupado = assinar.isPending || gerenciar.isPending;

  if (!a.cobrancaLigada) {
    return <p className="mt-3 text-sm text-muted">A assinatura do Pro ainda não está aberta. Volte em breve!</p>;
  }
  return (
    <div className="mt-3 space-y-2">
      {a.plan === "GRATIS" && precisaAceitar && (
        <label className="flex items-start gap-2 text-sm">
          <input
            type="checkbox"
            checked={aceito}
            onChange={(e) => setAceito(e.target.checked)}
            className="mt-1 accent-(--accent)"
          />
          <span>
            Tenho 18 anos ou mais e li e aceito os{" "}
            <Link href="/termos" className="text-gold underline">
              Termos de uso
            </Link>
            , incluindo a renovação automática.
          </span>
        </label>
      )}
      {a.plan === "GRATIS" && (
        <div className="flex flex-wrap gap-2">
          {ofertas(a).map((o) => (
            <button
              key={o.oferta}
              type="button"
              onClick={() =>
                assinar.mutate({ oferta: o.oferta, aceitarTermos: precisaAceitar ? TERMOS_VERSAO : undefined })
              }
              disabled={ocupado || termos.isPending || (precisaAceitar && !aceito)}
              className="rounded bg-accent px-3 py-1.5 text-left text-sm font-medium text-white disabled:opacity-60"
            >
              {o.rotulo}
              <span className="block text-xs font-normal opacity-90">{o.detalhe}</span>
            </button>
          ))}
        </div>
      )}
      {a.gerenciavel && (
        <button
          type="button"
          onClick={() => gerenciar.mutate()}
          disabled={ocupado}
          className="rounded border border-border px-3 py-1.5 text-sm hover:bg-background disabled:opacity-60"
        >
          {a.plan === "GRATIS" ? "Ver faturas antigas" : "Gerenciar assinatura"}
        </button>
      )}
      {a.gerenciavel && a.plan !== "GRATIS" && (
        <p className="text-xs text-muted">Trocar o cartão, ver as faturas e cancelar a renovação.</p>
      )}
      {erro && <p role="alert">{erro.message}</p>}
    </div>
  );
}

/** Direito de arrependimento: nos 7 primeiros dias, cancelar com o dinheiro de volta, com uma confirmação. */
function Desistir({ ate }: { ate: string }) {
  const [confirmando, setConfirmando] = useState(false);
  const reembolso = useReembolso();
  return (
    <section className="space-y-2 rounded-lg border border-border p-4">
      <h2 className="text-lg font-semibold">Desistir com reembolso</h2>
      <p className="text-sm">
        Até {dataCurta(ate)} você pode desistir e receber todo o valor de volta. A assinatura é cancelada na hora e a
        conta volta para o Grátis.
      </p>
      {confirmando ? (
        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={() => reembolso.mutate()}
            disabled={reembolso.isPending}
            className="rounded bg-bad px-3 py-1.5 text-sm font-medium text-white disabled:opacity-60"
          >
            {reembolso.isPending ? "Cancelando…" : "Sim, cancelar e devolver"}
          </button>
          <button
            type="button"
            onClick={() => setConfirmando(false)}
            disabled={reembolso.isPending}
            className="rounded border border-border px-3 py-1.5 text-sm"
          >
            Continuar com o Pro
          </button>
        </div>
      ) : (
        <button
          type="button"
          onClick={() => setConfirmando(true)}
          className="rounded border border-border px-3 py-1.5 text-sm hover:bg-background"
        >
          Desistir e receber o valor de volta
        </button>
      )}
      {reembolso.isError && <p role="alert">{reembolso.error.message}</p>}
    </section>
  );
}
