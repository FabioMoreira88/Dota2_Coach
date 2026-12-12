"use client";

import { useRouter } from "next/navigation";
import { STEAM_LOGIN_URL } from "@/lib/api/client";
import { useMe } from "@/lib/api/me";
import { PositionPicker } from "./PositionPicker";

/** Pede a posição principal antes do painel; também serve para trocá-la depois. */
export function PrimeiroAcesso() {
  const router = useRouter();
  const me = useMe();

  if (me.isPending) {
    return <p className="text-muted">Carregando…</p>;
  }
  if (me.isError) {
    return <p role="alert">Não foi possível falar com o servidor. Confira se a API está rodando.</p>;
  }
  if (!me.data) {
    return (
      <p>
        Você precisa entrar primeiro.{" "}
        <a href={STEAM_LOGIN_URL} className="underline">
          Entrar com a Steam
        </a>
      </p>
    );
  }
  const current = me.data.position;
  return (
    <section className="max-w-md space-y-4">
      <h1 className="text-2xl font-semibold">
        {current ? "Trocar posição principal" : "Bem-vindo! Qual é a sua posição?"}
      </h1>
      <p className="text-sm text-muted">
        O Raio-X, os focos e a revisão das partidas usam a posição que você informar aqui. Dá para trocar quando quiser.
      </p>
      <PositionPicker current={current} onSaved={() => router.push("/painel")} />
    </section>
  );
}
