"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useState } from "react";
import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { Card } from "@/components/ui/Card";
import { Markdown } from "@/components/ui/Markdown";
import { useXRay } from "@/lib/api/raio-x";
import { lerMetricas } from "@/lib/raio-x/metricas";
import { Abas } from "./Abas";
import { Baixar } from "./Baixar";
import { Banner } from "./Banner";
import { Comparacao } from "./Comparacao";
import { Fases } from "./Fases";
import { FocosCoach } from "./FocosCoach";
import { Herois } from "./Herois";
import { Itens } from "./Itens";
import { Meta } from "./Meta";
import { Padroes } from "./Padroes";
import { Resumo } from "./Resumo";

const ABAS = [
  { id: "resumo", titulo: "Resumo" },
  { id: "focos", titulo: "Focos do coach" },
  { id: "herois", titulo: "Heróis" },
  { id: "fases", titulo: "Fases do jogo" },
  { id: "itens", titulo: "Itens" },
  { id: "comparacao", titulo: "Comparação" },
  { id: "meta", titulo: "Meta" },
  { id: "padroes", titulo: "Padrões" },
  { id: "relatorio", titulo: "Relatório completo" },
];

export function RaioXDetalhe() {
  const params = useParams<{ id: string }>();
  const id = Number(params.id);
  return <RequireMe>{() => <Detalhe id={id} />}</RequireMe>;
}

function Detalhe({ id }: { id: number }) {
  const valid = Number.isSafeInteger(id) && id > 0;
  const xRay = useXRay(id, valid);
  const [aba, setAba] = useState("resumo");

  if (!valid || xRay.data === null) {
    return (
      <p>
        Raio-X não encontrado.{" "}
        <Link href="/raio-x" className="underline">
          Ver todos
        </Link>
      </p>
    );
  }
  if (xRay.isPending) {
    return <p className="text-muted">Carregando…</p>;
  }
  if (xRay.isError) {
    return <p role="alert">{SERVER_ERROR}</p>;
  }
  const detail = xRay.data;
  const metrics = lerMetricas(detail.metrics);
  const summary = detail.summary;
  return (
    <div className="space-y-6">
      <Banner
        metrics={metrics}
        collectedAt={summary?.collectedAt}
        position={summary?.position}
        recentWindow={summary?.recentWindow}
        acoes={<Baixar id={id} detail={detail} />}
      />
      <Abas abas={ABAS} ativa={aba} onChange={setAba}>
        {aba === "resumo" && <Resumo detail={detail} metrics={metrics} irParaFocos={() => setAba("focos")} />}
        {aba === "focos" && <FocosCoach detail={detail} />}
        {aba === "herois" && <Herois metrics={metrics} />}
        {aba === "fases" && <Fases metrics={metrics} />}
        {aba === "itens" && <Itens metrics={metrics} />}
        {aba === "comparacao" && <Comparacao metrics={metrics} />}
        {aba === "meta" && <Meta metrics={metrics} />}
        {aba === "padroes" && <Padroes metrics={metrics} />}
        {aba === "relatorio" && <RelatorioCompleto markdown={detail.markdown} />}
      </Abas>
    </div>
  );
}

export function RelatorioCompleto({ markdown }: { markdown?: string }) {
  return (
    <Card title="Relatório completo">
      {markdown ? <Markdown>{markdown}</Markdown> : <p className="text-sm text-muted">Relatório vazio.</p>}
    </Card>
  );
}
