"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect } from "react";
import { STEAM_LOGIN_URL } from "@/lib/api/client";
import { POSITION_LABELS, useMe, usePainel } from "@/lib/api/me";
import { AnalisarPartida } from "./jobs/AnalisarPartida";
import { GerarRaioX } from "./jobs/GerarRaioX";
import { Focos } from "./painel/Focos";
import { NotasPorArea } from "./painel/NotasPorArea";
import { UltimasPartidas } from "./painel/UltimasPartidas";
import { UltimoRaioX } from "./painel/UltimoRaioX";

const SERVER_ERROR = "Não foi possível falar com o servidor. Confira se a API está rodando.";

export function Painel() {
  const router = useRouter();
  const me = useMe();
  const position = me.data?.position;
  const painel = usePainel(!!position);
  const needsPosition = me.isSuccess && !!me.data && !position;

  useEffect(() => {
    if (needsPosition) {
      router.replace("/primeiro-acesso");
    }
  }, [needsPosition, router]);

  if (me.isPending || needsPosition) {
    return <p className="text-muted">Carregando…</p>;
  }
  if (me.isError) {
    return <p role="alert">{SERVER_ERROR}</p>;
  }
  if (!me.data) {
    return (
      <p>
        Você precisa entrar para ver o painel.{" "}
        <a href={STEAM_LOGIN_URL} className="underline">
          Entrar com a Steam
        </a>
      </p>
    );
  }
  return (
    <div className="space-y-6">
      <header className="space-y-1">
        <h1 className="text-2xl font-semibold">Olá, {me.data.profile?.personaName ?? `conta ${me.data.accountId}`}</h1>
        <p className="text-sm text-muted">
          Posição principal: {position ? POSITION_LABELS[position] : "ainda não informada"} ·{" "}
          <Link href="/primeiro-acesso" className="underline">
            trocar
          </Link>
        </p>
      </header>
      {painel.isPending ? (
        <p className="text-muted">Carregando o painel…</p>
      ) : painel.isError ? (
        <p role="alert">{SERVER_ERROR}</p>
      ) : (
        <>
          <div className="grid gap-6 lg:grid-cols-2">
            <GerarRaioX first={!painel.data.latestXRay} />
            <AnalisarPartida position={position} />
          </div>
          <Focos painel={painel.data} />
          <NotasPorArea painel={painel.data} />
          <div className="grid gap-6 lg:grid-cols-[1fr_2fr]">
            <UltimoRaioX painel={painel.data} />
            <UltimasPartidas painel={painel.data} />
          </div>
        </>
      )}
    </div>
  );
}
