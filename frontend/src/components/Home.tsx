"use client";

import Link from "next/link";
import { STEAM_LOGIN_URL } from "@/lib/api/client";
import { useMe } from "@/lib/api/me";

const FEATURES = [
  "Raio-X do seu perfil com heróis, rotas, itens e o meta do patch.",
  "Até 3 focos de melhoria com metas medidas a cada novo Raio-X.",
  "Revisão de partidas depois do jogo, com notas por área e o que rever no replay.",
];

export function Home() {
  const me = useMe();
  return (
    <section className="space-y-6">
      <h1 className="text-3xl font-semibold">Seu coach de Dota 2, depois de cada partida</h1>
      <ul className="list-disc space-y-1 pl-5 text-muted">
        {FEATURES.map((f) => (
          <li key={f}>{f}</li>
        ))}
      </ul>
      <p className="text-sm text-muted">
        Usamos só dados públicos da sua conta. Para isso, deixe &quot;Expor dados públicos de partidas&quot; ligado nas
        opções do Dota 2. Nada é mostrado durante a partida nem durante o draft.
      </p>
      {me.data ? (
        <Link href="/painel" className="inline-block rounded bg-accent px-4 py-2 font-medium text-white">
          Ir para o painel
        </Link>
      ) : (
        <a href={STEAM_LOGIN_URL} className="inline-block rounded bg-accent px-4 py-2 font-medium text-white">
          Entrar com a Steam
        </a>
      )}
    </section>
  );
}
