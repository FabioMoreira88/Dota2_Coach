"use client";

import { useState } from "react";
import { CaixaDeEntrada } from "@/components/admin/CaixaDeEntrada";
import { situacao, dataCurta } from "@/components/assinatura/MinhaAssinatura";
import { RequireMe } from "@/components/RequireMe";
import { Card } from "@/components/ui/Card";
import { type PlanoPago, useContaAdmin, useResumoAdmin } from "@/lib/api/admin";
import type { Assinatura } from "@/lib/api/assinatura";

/** Página da administração: números do lançamento, Fale conosco e plano dado à mão. */
export function Admin() {
  return (
    <article className="mx-auto max-w-3xl space-y-4">
      <h1 className="text-2xl font-semibold">Administração</h1>
      <RequireMe>{() => <Conteudo />}</RequireMe>
    </article>
  );
}

function Conteudo() {
  const resumo = useResumoAdmin();
  if (resumo.isPending) {
    return <p className="text-muted">Carregando…</p>;
  }
  if (!resumo.data) {
    return <p role="alert">{resumo.error?.message}</p>;
  }
  const r = resumo.data;
  return (
    <>
      <Card title="Assinaturas">
        <dl className="grid grid-cols-2 gap-3 text-sm sm:grid-cols-4">
          <Numero rotulo="Pro valendo" valor={r.pro} />
          <Numero rotulo="Fundador valendo" valor={r.fundador} />
          <Numero rotulo="Vagas de Fundador" valor={r.fundadorVagasRestantes} />
          <Numero rotulo="Reembolsos (30 dias)" valor={r.reembolsos30Dias} />
        </dl>
      </Card>
      <Card title="Assinaturas por origem">
        <p className="mb-2 text-sm text-muted">
          De qual link de indicação ou campanha vieram as assinaturas pagas valendo. Para criar um link, use{" "}
          <code>?ref=codigo</code> no fim do endereço (letras minúsculas, números, - e _).
        </p>
        <table className="w-full text-sm">
          <tbody>
            {Object.entries(r.porOrigem ?? {}).map(([origem, total]) => (
              <tr key={origem} className="border-t border-border">
                <td className="py-1">{origem}</td>
                <td className="py-1 text-right font-semibold">{total}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </Card>
      <CaixaDeEntrada />
      <PlanoManual />
    </>
  );
}

function Numero({ rotulo, valor }: { rotulo: string; valor: number | undefined }) {
  return (
    <div>
      <dt className="text-muted">{rotulo}</dt>
      <dd className="text-xl font-semibold">{valor ?? 0}</dd>
    </div>
  );
}

function PlanoManual() {
  const [conta, setConta] = useState("");
  const [plano, setPlano] = useState<PlanoPago>("PRO");
  const [dias, setDias] = useState(30);
  const [atual, setAtual] = useState<Assinatura | null>(null);
  const { buscar, conceder, revogar } = useContaAdmin();
  const accountId = Number(conta);
  const valido = Number.isInteger(accountId) && accountId > 0;
  const erro = buscar.error ?? conceder.error ?? revogar.error;
  const ocupado = buscar.isPending || conceder.isPending || revogar.isPending;
  const mostrar = { onSuccess: (a: Assinatura) => setAtual(a) };

  return (
    <Card title="Plano dado à mão">
      <p className="mb-3 text-sm text-muted">
        Para testes, parceiros e compensação. Não cobra e não renova; quem paga pela Stripe não pode ser alterado aqui.
      </p>
      <div className="flex flex-wrap items-end gap-2 text-sm">
        <label className="flex flex-col gap-1">
          Conta (account id da Steam)
          <input
            value={conta}
            onChange={(e) => setConta(e.target.value.trim())}
            inputMode="numeric"
            className="w-44 rounded border border-border bg-background px-2 py-1.5"
          />
        </label>
        <button
          type="button"
          disabled={!valido || ocupado}
          onClick={() => buscar.mutate(accountId, mostrar)}
          className="rounded border border-border px-3 py-1.5 disabled:opacity-60"
        >
          Ver plano
        </button>
      </div>
      {atual && (
        <p className="mt-3 text-sm">
          Plano atual: <strong>{atual.planName}</strong>
          {atual.status ? ` (${atual.status.toLowerCase()})` : ""}. {situacao(atual)}
          {atual.fimPeriodo && !situacao(atual) ? ` Até ${dataCurta(atual.fimPeriodo)}.` : ""}
        </p>
      )}
      <div className="mt-3 flex flex-wrap items-end gap-2 text-sm">
        <label className="flex flex-col gap-1">
          Plano
          <select
            value={plano}
            onChange={(e) => setPlano(e.target.value as PlanoPago)}
            className="rounded border border-border bg-background px-2 py-1.5"
          >
            <option value="PRO">Pro</option>
            <option value="FUNDADOR">Fundador</option>
          </select>
        </label>
        <label className="flex flex-col gap-1">
          Dias
          <input
            type="number"
            min={1}
            max={400}
            value={dias}
            onChange={(e) => setDias(Number(e.target.value))}
            className="w-24 rounded border border-border bg-background px-2 py-1.5"
          />
        </label>
        <button
          type="button"
          disabled={!valido || ocupado}
          onClick={() => conceder.mutate({ accountId, plano, dias }, mostrar)}
          className="rounded bg-accent px-3 py-1.5 font-medium text-white disabled:opacity-60"
        >
          Dar plano
        </button>
        <button
          type="button"
          disabled={!valido || ocupado}
          onClick={() => revogar.mutate(accountId, mostrar)}
          className="rounded border border-border px-3 py-1.5 disabled:opacity-60"
        >
          Tirar plano dado à mão
        </button>
      </div>
      {erro && (
        <p role="alert" className="mt-2 text-sm text-bad">
          {erro.message}
        </p>
      )}
    </Card>
  );
}
