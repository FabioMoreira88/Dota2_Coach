"use client";

import Link from "next/link";
import type { ReactNode } from "react";
import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { Card } from "@/components/ui/Card";
import { CONFIG_DOWNLOAD_URL, type RecordingStatus, useRecordingStatus } from "@/lib/api/gravacao";
import { formatDateTime } from "@/lib/labels";

/** Pasta do Dota onde o arquivo de configuração vai. */
export const DOTA_CFG_DIR = String.raw`...\steamapps\common\dota 2 beta\game\dota\cfg\gamestate_integration`;

/** Comando que abre o gravador para a conta, na pasta backend. */
export function recorderCommand(accountId: number) {
  return (
    `.\\mvnw.cmd -pl api -am spring-boot:run "-Dspring-boot.run.profiles=gsi" ` +
    `"-Dspring-boot.run.arguments=--dota2coach.gsi.account-id=${accountId}"`
  );
}

type Tone = "good" | "warn" | "off";

const DOT: Record<Tone, string> = {
  good: "bg-good",
  warn: "bg-gold",
  off: "bg-border",
};

function Indicador({ tone, title, children }: { tone: Tone; title: string; children: ReactNode }) {
  return (
    <li className="flex items-start gap-3 rounded border border-border p-3">
      <span
        aria-hidden
        className={`mt-1.5 h-2.5 w-2.5 shrink-0 rounded-full ${DOT[tone]} ${tone === "good" ? "pulsar" : ""}`}
      />
      <div>
        <p className="font-medium">{title}</p>
        <p className="text-sm text-muted">{children}</p>
      </div>
    </li>
  );
}

/** Os três sinais da situação: arquivo configurado, gravador aberto e partida sendo gravada. */
export function Situacao({ status }: { status: RecordingStatus }) {
  return (
    <ul className="grid gap-3 sm:grid-cols-3">
      <Indicador tone={status.configured ? "good" : "warn"} title="Configuração">
        {status.configured
          ? "GSI_TOKEN definido. O arquivo para o Dota já pode ser baixado."
          : "Falta o GSI_TOKEN no .env."}
      </Indicador>
      <Indicador tone={status.recorderOnline ? "good" : "off"} title="Gravador">
        {status.recorderOnline ? "Aberto e esperando o Dota." : "Fechado. Abra antes de jogar (passo 4)."}
      </Indicador>
      <Indicador tone={status.recordingNow ? "good" : "off"} title="Agora">
        {status.recordingNow
          ? "Gravando uma partida sua."
          : status.recorderOnline
            ? "Nenhuma partida em andamento."
            : "Nada sendo gravado."}
      </Indicador>
    </ul>
  );
}

function Passo({ n, title, children }: { n: number; title: string; children: ReactNode }) {
  return (
    <li className="flex gap-3">
      <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full border border-gold text-sm font-semibold text-gold">
        {n}
      </span>
      <div className="min-w-0 space-y-1.5">
        <p className="font-medium">{title}</p>
        <div className="space-y-1.5 text-sm text-muted">{children}</div>
      </div>
    </li>
  );
}

function Codigo({ children }: { children: string }) {
  return (
    <code className="block overflow-x-auto rounded border border-border bg-background px-2 py-1.5 font-mono text-xs text-foreground">
      {children}
    </code>
  );
}

const GANHOS = [
  "Ouro na mão e last hits por minuto em cada fase do jogo.",
  "Quanto tempo você ficou com 2000 de ouro ou mais sem gastar.",
  "Minutos sem nenhum last hit.",
  "Cada morte com a região do mapa, o ouro que estava na mão e se havia buyback.",
  "O segundo em que cada item ficou pronto.",
  "Funciona mesmo quando a OpenDota não analisou o replay, e não expira depois de duas semanas.",
];

const PERGUNTAS: { q: string; a: string }[] = [
  {
    q: "Posso ser banido por usar isso?",
    a: "Não. O Game State Integration é um recurso oficial da Valve, o mesmo usado por overlays de transmissão e por ferramentas de torneio. O Dota 2 Coach só grava: nada aparece na tela, nada é sugerido e nada é calculado durante a partida.",
  },
  {
    q: "O que exatamente é gravado?",
    a: "Só as suas partidas: herói, ouro, last hits, vida e mana, itens, habilidades, posição no mapa e eventos como Roshan e torres. O chat dos outros jogadores não é gravado, e partidas que você só assiste são ignoradas.",
  },
  {
    q: "Pesa no computador ou na internet?",
    a: "Quase nada. O Dota manda no máximo duas mensagens por segundo para o próprio computador, e cada partida ocupa poucos MB na pasta gsi.",
  },
  {
    q: "Preciso configurar toda vez?",
    a: "Não. Os passos 1 a 3 são feitos uma vez só. Depois, basta abrir o gravador antes de jogar.",
  },
  {
    q: "E se eu esquecer de abrir o gravador?",
    a: "A análise da partida funciona do mesmo jeito, só sem a parte da gravação. Ela usa o replay da OpenDota quando ele está disponível.",
  },
];

function Conteudo({ accountId }: { accountId: number }) {
  const status = useRecordingStatus();
  const configured = status.data?.configured ?? false;

  return (
    <section className="space-y-4">
      <div>
        <h1 className="text-2xl font-semibold">Gravação da partida</h1>
        <p className="max-w-3xl text-sm text-muted">
          Com o gravador aberto enquanto você joga, o Dota manda para ele o estado do seu herói a cada meio segundo.
          Depois da partida, a análise usa essa gravação e fica bem mais completa. Nada aparece na tela durante o jogo.
        </p>
      </div>

      <Card title="Situação">
        {status.isPending ? (
          <p className="text-muted">Carregando…</p>
        ) : status.isError || !status.data ? (
          <p role="alert">{SERVER_ERROR}</p>
        ) : (
          <div className="space-y-3">
            <Situacao status={status.data} />
            <p className="text-sm text-muted">
              {status.data.recordedMatches === 0 ? (
                "Nenhuma partida gravada ainda."
              ) : (
                <>
                  {status.data.recordedMatches === 1
                    ? "1 partida gravada."
                    : `${status.data.recordedMatches} partidas gravadas.`}{" "}
                  {status.data.lastMatchId && (
                    <>
                      A mais recente é a{" "}
                      <Link href={`/partidas/${status.data.lastMatchId}`} className="underline">
                        {status.data.lastMatchId}
                      </Link>
                      {status.data.lastRecordedAt ? `, de ${formatDateTime(status.data.lastRecordedAt)}` : ""}.
                    </>
                  )}{" "}
                  Na lista de{" "}
                  <Link href="/partidas" className="underline">
                    partidas
                  </Link>
                  , elas aparecem com o selo &quot;gravada&quot;.
                </>
              )}
            </p>
          </div>
        )}
      </Card>

      <div className="grid gap-4 lg:grid-cols-[3fr_2fr]">
        <Card title="Como configurar">
          <ol className="space-y-5">
            <Passo n={1} title="Baixe o arquivo de configuração">
              {configured ? (
                <a
                  href={CONFIG_DOWNLOAD_URL}
                  download
                  className="inline-block rounded bg-accent px-3 py-1.5 font-medium text-white"
                >
                  Baixar arquivo do Dota 2 Coach
                </a>
              ) : (
                <p>
                  Antes, defina o <code className="font-mono text-foreground">GSI_TOKEN</code> no arquivo .env com um
                  valor aleatório longo (no PowerShell:{" "}
                  <code className="font-mono text-foreground">[guid]::NewGuid()</code>) e reinicie o back-end. O botão
                  de download aparece aqui.
                </p>
              )}
              <p>O arquivo já vem com o seu token. Não compartilhe com ninguém.</p>
            </Passo>
            <Passo n={2} title="Coloque o arquivo na pasta do Dota">
              <Codigo>{DOTA_CFG_DIR}</Codigo>
              <p>
                Para achar a pasta: na Steam, clique com o botão direito em Dota 2, depois em Gerenciar e em Explorar
                arquivos locais. Se a pasta gamestate_integration não existir, crie.
              </p>
            </Passo>
            <Passo n={3} title="Ligue a integração no Dota">
              <p>Na Steam, em Dota 2, Propriedades, Geral, Opções de inicialização, acrescente:</p>
              <Codigo>-gamestateintegration</Codigo>
            </Passo>
            <Passo n={4} title="Antes de jogar, abra o gravador">
              <p>Com o banco no ar, na pasta backend, rode e deixe a janela aberta enquanto joga:</p>
              <Codigo>{recorderCommand(accountId)}</Codigo>
              <p>
                Em alguns segundos a Situação acima mostra o gravador aberto. Quando a partida começa, ela passa a
                mostrar &quot;Gravando uma partida sua&quot;.
              </p>
            </Passo>
            <Passo n={5} title="Depois do jogo, analise a partida">
              <p>
                Em{" "}
                <Link href="/partidas" className="underline">
                  Partidas
                </Link>
                , as partidas gravadas têm o selo &quot;gravada&quot;. A análise acrescenta a seção &quot;Da sua
                gravação&quot;.
              </p>
            </Passo>
          </ol>
        </Card>

        <div className="space-y-4">
          <Card title="O que a gravação acrescenta">
            <ul className="list-disc space-y-1.5 pl-5 text-sm">
              {GANHOS.map((g) => (
                <li key={g}>{g}</li>
              ))}
            </ul>
          </Card>
          <Card title="Perguntas comuns">
            <div className="divide-y divide-border">
              {PERGUNTAS.map((p) => (
                <details key={p.q} className="group py-2">
                  <summary className="cursor-pointer list-none font-medium marker:hidden">
                    <span className="mr-2 inline-block text-gold text-xs transition-transform group-open:rotate-90">
                      ▶
                    </span>
                    {p.q}
                  </summary>
                  <p className="mt-1.5 pl-5 text-sm text-muted">{p.a}</p>
                </details>
              ))}
            </div>
          </Card>
        </div>
      </div>
    </section>
  );
}

/** Página que explica e acompanha a gravação das partidas pelo GSI. */
export function GravacaoPartida() {
  return <RequireMe>{(me) => <Conteudo accountId={me.accountId ?? 0} />}</RequireMe>;
}
