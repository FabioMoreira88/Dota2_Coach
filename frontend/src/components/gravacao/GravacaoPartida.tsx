"use client";

import Link from "next/link";
import { type FormEvent, type ReactNode, useRef, useState } from "react";
import { RequireMe, SERVER_ERROR } from "@/components/RequireMe";
import { Contagem } from "@/components/raio-x/Animados";
import { IconeMetrica, Medalhao } from "@/components/raio-x/Icones";
import { Card } from "@/components/ui/Card";
import { Emblema } from "@/components/ui/Emblema";
import {
  CONFIG_DOWNLOAD_URL,
  formatCode,
  RECORDER_DOWNLOAD_URL,
  type RecordingStatus,
  usePairRecorder,
  useRecorderDevices,
  useRecordingStatus,
  useRevokeRecorder,
} from "@/lib/api/gravacao";
import { formatDateTime } from "@/lib/labels";
import type { TipoIcone } from "@/lib/raio-x/visual";
import { Fluxo, IconeGravando, IconeJogo, IlustraCodigo, IlustraInstalar, IlustraSteam } from "./Ilustracoes";

/** Opção que liga o GSI no Dota. */
export const LAUNCH_OPTION = "-gamestateintegration";
/** Quanto tempo o teste espera o Dota mandar dados. */
export const TEST_TIMEOUT_MS = 120_000;

/** Pasta do Dota onde o arquivo de configuração vai (modo desenvolvedor). */
export const DOTA_CFG_DIR = String.raw`...\steamapps\common\dota 2 beta\game\dota\cfg\gamestate_integration`;

/** Comando que abre o gravador local para a conta, na pasta backend (modo desenvolvedor). */
export function recorderCommand(accountId: number) {
  return (
    `.\\mvnw.cmd -pl api -am spring-boot:run "-Dspring-boot.run.profiles=gsi" ` +
    `"-Dspring-boot.run.arguments=--dota2coach.gsi.account-id=${accountId}"`
  );
}

/**
 * Quais dos 3 passos já estão feitos, pelo que o servidor sabe. Sem gravador conectado, tudo volta ao começo; a
 * integração conta como feita quando o Dota já mandou dados para o gravador conectado.
 */
export function passosFeitos(status: RecordingStatus) {
  const paired = status.paired ?? false;
  return {
    instalar: paired,
    conectar: paired,
    integrar: paired && ((status.dotaConnected ?? false) || (status.dotaEverConnected ?? false)),
  };
}

/** Gravador conectado à conta, mas fechado: as partidas não estão sendo gravadas. */
export function gravadorFechado(status: RecordingStatus) {
  return (status.paired ?? false) && !(status.appOnline ?? false);
}

/** Aviso de que o gravador está fechado, com o jeito de abrir. */
export function AvisoFechado() {
  return (
    <div role="alert" className="flex items-start gap-3 rounded border border-bad p-3 text-sm">
      <span aria-hidden className="mt-1 h-2.5 w-2.5 shrink-0 rounded-full bg-bad" />
      <div>
        <p className="font-medium">O gravador está fechado. Suas partidas não estão sendo gravadas.</p>
        <p className="text-muted">
          Abra o <strong>Dota 2 Coach Gravador</strong> pelo menu Iniciar do Windows. Ele fica perto do relógio e esta
          página atualiza sozinha.
        </p>
      </div>
    </div>
  );
}

type Tone = "good" | "warn" | "off";

const COR_TOM: Record<Tone, string> = {
  good: "var(--good)",
  warn: "var(--gold)",
  off: "var(--muted)",
};

const ROTULO_TOM: Record<Tone, string> = {
  good: "ligado",
  warn: "falta conectar",
  off: "desligado",
};

function Indicador({
  tone,
  title,
  icone,
  children,
}: {
  tone: Tone;
  title: string;
  icone: ReactNode;
  children: ReactNode;
}) {
  const cor = COR_TOM[tone];
  return (
    <li
      className="surge flex items-center gap-3 rounded-lg border p-3 sm:flex-col sm:p-4 sm:text-center"
      style={{
        borderColor: `color-mix(in srgb, ${cor} ${tone === "off" ? 25 : 55}%, transparent)`,
        background: `color-mix(in srgb, ${cor} ${tone === "off" ? 4 : 10}%, transparent)`,
      }}
    >
      <span
        className={`relative flex h-14 w-14 shrink-0 items-center justify-center rounded-full ${tone === "good" ? "pulsar" : ""}`}
        style={{
          color: cor,
          opacity: tone === "off" ? 0.6 : 1,
          boxShadow: `inset 0 0 0 2px color-mix(in srgb, ${cor} 60%, transparent)`,
        }}
      >
        {icone}
      </span>
      <div className="min-w-0">
        <p className="flex flex-wrap items-center gap-2 font-medium sm:justify-center">
          {title}
          <span
            className="rounded-full px-2 py-0.5 text-[11px] font-normal"
            style={{ color: cor, background: `color-mix(in srgb, ${cor} 15%, transparent)` }}
          >
            {ROTULO_TOM[tone]}
          </span>
        </p>
        <p className="text-sm text-muted">{children}</p>
      </div>
    </li>
  );
}

/** Ligação entre dois sinais: pacotes andam por ela quando os dois lados estão ligados. */
function Ligacao({ ligada }: { ligada: boolean }) {
  return (
    <li aria-hidden className="relative hidden h-[3px] self-center rounded bg-border sm:block">
      {ligada &&
        [0, 1, 2].map((i) => (
          <span
            key={i}
            className="fluxo-pacote absolute top-1/2 h-2 w-2 -translate-y-1/2 rounded-full bg-good"
            style={{ animationDelay: `${i * 0.8}s` }}
          />
        ))}
    </li>
  );
}

/** Os três sinais: o app aberto, o Dota mandando dados e a partida sendo gravada. */
export function Situacao({ status }: { status: RecordingStatus }) {
  const paired = status.paired ?? false;
  const app: Tone = !paired ? "warn" : status.appOnline ? "good" : "off";
  const dota: Tone = status.dotaConnected ? "good" : "off";
  const agora: Tone = status.recordingNow ? "good" : "off";
  return (
    <ul className="grid gap-3 sm:grid-cols-[1fr_2.5rem_1fr_2.5rem_1fr] sm:gap-0">
      <Indicador tone={app} title="Gravador" icone={<Emblema size={30} />}>
        {!paired
          ? "Ainda não conectado à sua conta."
          : status.appOnline
            ? "Aberto neste momento."
            : "Fechado. Abra pelo menu Iniciar."}
      </Indicador>
      <Ligacao ligada={app === "good" && dota === "good"} />
      <Indicador tone={dota} title="Dota 2" icone={<IconeJogo size={30} />}>
        {status.dotaConnected ? "Mandando dados para o gravador." : "Fechado ou sem a integração ligada."}
      </Indicador>
      <Ligacao ligada={dota === "good" && agora === "good"} />
      <Indicador
        tone={agora}
        title="Agora"
        icone={
          <span style={{ color: status.recordingNow ? "var(--bad)" : undefined }}>
            <IconeGravando size={30} />
          </span>
        }
      >
        {status.recordingNow ? "Gravando uma partida sua." : "Nenhuma partida em andamento."}
      </Indicador>
    </ul>
  );
}

function Passo({
  n,
  done,
  title,
  ilustracao,
  children,
}: {
  n: number;
  done: boolean;
  title: string;
  ilustracao: ReactNode;
  children: ReactNode;
}) {
  return (
    <li
      className={`card-edge grid gap-4 rounded-lg border bg-card p-4 lg:grid-cols-[1fr_1.15fr] ${
        done ? "border-good/70" : "border-border"
      }`}
    >
      <div className="flex gap-3">
        <span
          aria-label={done ? "feito" : `passo ${n}`}
          className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-full border-2 text-lg font-semibold ${
            done ? "border-good bg-good text-white" : "border-gold text-gold"
          }`}
        >
          {done ? "✓" : n}
        </span>
        <div className="min-w-0 flex-1 space-y-2">
          <p className="pt-1.5 text-lg font-medium">
            {title}
            {done && <span className="ml-2 text-sm font-normal text-good">feito</span>}
          </p>
          <div className="space-y-2 text-sm text-muted">{children}</div>
        </div>
      </div>
      <div className={done ? "opacity-70" : ""}>{ilustracao}</div>
    </li>
  );
}

/** Os três passos como uma trilha: quantos já estão feitos. */
function Trilha({ feitos }: { feitos: boolean[] }) {
  const total = feitos.filter(Boolean).length;
  const nomes = ["Instalar", "Conectar", "Ativar no Dota"];
  return (
    <div className="space-y-2">
      <p className="text-sm text-muted">
        <strong className="text-foreground">
          {total} de {feitos.length}
        </strong>{" "}
        {total === 1 ? "passo feito" : "passos feitos"}
      </p>
      <ol className="flex items-center" aria-label="Andamento dos passos">
        {nomes.map((nome, i) => (
          <li key={nome} className={`flex items-center ${i > 0 ? "flex-1" : ""}`}>
            {i > 0 && (
              <span className="mx-2 h-1 flex-1 overflow-hidden rounded bg-border">
                <span
                  className={`barra-cresce block h-full rounded ${feitos[i - 1] ? "bg-good" : ""}`}
                  style={{ width: feitos[i - 1] ? "100%" : "0%" }}
                />
              </span>
            )}
            <span className="flex items-center gap-2 whitespace-nowrap text-xs sm:text-sm">
              <span
                className={`flex h-6 w-6 items-center justify-center rounded-full text-xs font-semibold ${
                  feitos[i] ? "bg-good text-white" : "border border-gold text-gold"
                }`}
              >
                {feitos[i] ? "✓" : i + 1}
              </span>
              <span className={feitos[i] ? "text-foreground" : "text-muted"}>{nome}</span>
            </span>
          </li>
        ))}
      </ol>
    </div>
  );
}

function Codigo({ children }: { children: string }) {
  return (
    <code className="block overflow-x-auto rounded border border-border bg-background px-2 py-1.5 font-mono text-xs text-foreground">
      {children}
    </code>
  );
}

/** Texto com botão de copiar ao lado. */
function Copiar({ text }: { text: string }) {
  const [copied, setCopied] = useState(false);
  return (
    <div className="flex items-center gap-2">
      <code className="rounded border border-border bg-background px-2 py-1.5 font-mono text-sm text-foreground">
        {text}
      </code>
      <button
        type="button"
        onClick={() => {
          void navigator.clipboard?.writeText(text).then(() => {
            setCopied(true);
            setTimeout(() => setCopied(false), 2000);
          });
        }}
        className="rounded border border-border px-2 py-1 text-foreground hover:bg-card"
      >
        {copied ? "Copiado!" : "Copiar"}
      </button>
    </div>
  );
}

function Instalar() {
  return RECORDER_DOWNLOAD_URL ? (
    <>
      <a href={RECORDER_DOWNLOAD_URL} className="inline-block rounded bg-accent px-3 py-1.5 font-medium text-white">
        Baixar o gravador para Windows
      </a>
      <p>
        Abra o arquivo baixado e siga o instalador. O gravador fica perto do relógio do Windows, acha o Dota sozinho e
        abre junto com o computador.
      </p>
    </>
  ) : (
    <p>
      O instalador ainda não foi publicado. Enquanto isso, use o <strong>modo desenvolvedor</strong> no fim da página.
    </p>
  );
}

function Conectar({ paired }: { paired: boolean }) {
  const [code, setCode] = useState("");
  const pair = usePairRecorder();
  const devices = useRecorderDevices();
  const revoke = useRevokeRecorder();

  const submit = (e: FormEvent) => {
    e.preventDefault();
    pair.mutate(code, { onSuccess: () => setCode("") });
  };

  return (
    <>
      <p>Quando o gravador abre pela primeira vez, ele mostra um código. Digite aqui:</p>
      <form onSubmit={submit} className="flex flex-wrap items-center gap-2">
        <label htmlFor="codigo-gravador" className="sr-only">
          Código do gravador
        </label>
        <input
          id="codigo-gravador"
          value={code}
          onChange={(e) => setCode(formatCode(e.target.value))}
          placeholder="ABC-123"
          autoComplete="off"
          inputMode="text"
          className="w-32 rounded border border-border bg-background px-2 py-1.5 text-center font-mono text-lg tracking-widest text-foreground"
        />
        <button
          type="submit"
          disabled={code.length < 7 || pair.isPending}
          className="rounded bg-accent px-3 py-1.5 font-medium text-white disabled:opacity-50"
        >
          {pair.isPending ? "Conectando…" : "Conectar"}
        </button>
      </form>
      {pair.isError && <p role="alert">{pair.error.message}</p>}
      {pair.isSuccess && <p className="text-good">Conectado! O gravador já pode gravar suas partidas.</p>}
      {paired && (devices.data?.length ?? 0) > 0 && (
        <ul className="space-y-1">
          {devices.data?.map((d) => (
            <li key={d.id} className="flex flex-wrap items-center gap-2">
              <span className="text-foreground">{d.name}</span>
              <span>
                {d.lastSeenAt ? `· visto por último em ${formatDateTime(d.lastSeenAt)}` : "· ainda sem sinal"}
              </span>
              <button
                type="button"
                onClick={() => d.id !== undefined && revoke.mutate(d.id)}
                className="text-xs underline"
              >
                desconectar
              </button>
            </li>
          ))}
        </ul>
      )}
    </>
  );
}

function Integrar({ status, onTest, testing }: { status: RecordingStatus; onTest: () => void; testing: Teste }) {
  return (
    <>
      <p>
        Na Steam, clique com o botão direito em Dota 2, depois em <strong>Propriedades</strong>. Em{" "}
        <strong>Opções de inicialização</strong>, cole:
      </p>
      <Copiar text={LAUNCH_OPTION} />
      <p>Depois teste: com o gravador aberto, abra o Dota e espere o menu carregar.</p>
      <div className="flex flex-wrap items-center gap-3">
        <button
          type="button"
          onClick={onTest}
          disabled={testing === "esperando"}
          className="rounded border border-gold px-3 py-1.5 font-medium text-gold disabled:opacity-50"
        >
          {testing === "esperando" ? "Testando…" : "Testar agora"}
        </button>
        {testing === "esperando" && !status.dotaConnected && (
          <span>Esperando o Dota mandar dados (até 2 minutos)…</span>
        )}
        {testing !== "parado" && status.dotaConnected && (
          <span className="text-good">Funcionou! O Dota está mandando dados para o gravador.</span>
        )}
      </div>
      {testing === "falhou" && !status.dotaConnected && (
        <div role="alert" className="rounded border border-bad p-2 text-foreground">
          Nada chegou ainda. Confira: o gravador está aberto (ícone perto do relógio)? A opção {LAUNCH_OPTION} foi
          colada? Se o Dota já estava aberto quando você colou a opção, feche e abra de novo.
        </div>
      )}
    </>
  );
}

type Teste = "parado" | "esperando" | "falhou";

const GANHOS: { tipo: TipoIcone; titulo: string; texto: string }[] = [
  { tipo: "ouro", titulo: "Ouro e last hits", texto: "Por minuto, em cada fase do jogo." },
  { tipo: "item", titulo: "Ouro parado", texto: "Quanto tempo você ficou com 2000 ou mais sem gastar." },
  { tipo: "lasthit", titulo: "Minutos vazios", texto: "Os minutos sem nenhum last hit." },
  { tipo: "morte", titulo: "Cada morte", texto: "A região do mapa, o ouro na mão e se havia buyback." },
  { tipo: "tempo", titulo: "Itens no segundo", texto: "O momento exato em que cada item ficou pronto." },
  {
    tipo: "raiox",
    titulo: "Sem depender do replay",
    texto: "Funciona mesmo quando a OpenDota não analisou, e não expira em duas semanas.",
  },
];

const PERGUNTAS: { tipo: TipoIcone; q: string; a: string }[] = [
  {
    tipo: "alvo",
    q: "Posso ser banido por usar isso?",
    a: "Não. O Game State Integration é um recurso oficial da Valve, o mesmo usado por overlays de transmissão e por ferramentas de torneio. O gravador só grava: nada aparece na tela, nada é sugerido e nada é calculado durante a partida.",
  },
  {
    tipo: "visao",
    q: "O que exatamente é gravado?",
    a: "Só as suas partidas: herói, ouro, last hits, vida e mana, itens, habilidades, posição no mapa e eventos como Roshan e torres. O chat dos outros jogadores não é gravado, e partidas que você só assiste são ignoradas.",
  },
  {
    tipo: "grafico",
    q: "Pesa no computador ou na internet?",
    a: "Quase nada. O Dota manda no máximo duas mensagens por segundo para o gravador, e cada partida ocupa poucos MB. O envio acontece uma vez, depois que a partida termina.",
  },
  {
    tipo: "tempo",
    q: "Preciso abrir o gravador toda vez?",
    a: "Não. Ele abre sozinho com o Windows e fica perto do relógio. Os 3 passos são feitos uma vez só.",
  },
  {
    tipo: "alerta",
    q: "E se eu jogar sem internet ou com o gravador fechado?",
    a: "Sem internet, a partida fica guardada e é enviada quando a conexão voltar. Com o gravador fechado, a análise funciona do mesmo jeito, só sem a parte da gravação.",
  },
];

function ModoDesenvolvedor({ accountId, configured }: { accountId: number; configured: boolean }) {
  return (
    <details className="group rounded-lg border border-border bg-card p-4">
      <summary className="cursor-pointer list-none font-medium marker:hidden">
        <span className="mr-2 inline-block text-xs text-gold transition-transform group-open:rotate-90">▶</span>
        Modo desenvolvedor (gravador local, sem o app)
      </summary>
      <ol className="mt-3 list-decimal space-y-3 pl-5 text-sm text-muted">
        <li>
          {configured ? (
            <a href={CONFIG_DOWNLOAD_URL} download className="underline">
              Baixe o arquivo de configuração
            </a>
          ) : (
            <>Defina GSI_TOKEN no .env e reinicie o back-end para baixar o arquivo de configuração</>
          )}{" "}
          e coloque em:
          <Codigo>{DOTA_CFG_DIR}</Codigo>
        </li>
        <li>
          Coloque <code className="font-mono text-foreground">{LAUNCH_OPTION}</code> nas opções de inicialização.
        </li>
        <li>
          Antes de jogar, na pasta backend, rode:
          <Codigo>{recorderCommand(accountId)}</Codigo>
        </li>
      </ol>
    </details>
  );
}

function Conteudo({ accountId }: { accountId: number }) {
  const [teste, setTeste] = useState<Teste>("parado");
  const timer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const status = useRecordingStatus(teste === "esperando");

  const testar = () => {
    setTeste("esperando");
    if (timer.current) {
      clearTimeout(timer.current);
    }
    timer.current = setTimeout(() => setTeste("falhou"), TEST_TIMEOUT_MS);
  };

  const data = status.data;
  const feitos = data ? passosFeitos(data) : { instalar: false, conectar: false, integrar: false };

  const gravadas = data?.recordedMatches ?? 0;
  const tudoPronto = feitos.instalar && feitos.conectar && feitos.integrar && (data?.appOnline ?? false);

  return (
    <section className="space-y-4">
      <header className="banner-raiox card-edge relative overflow-hidden rounded-lg border border-border bg-card">
        <div className="relative flex flex-wrap items-center gap-4 p-4 sm:p-5">
          <span className="surge">
            <Emblema size={60} />
          </span>
          <div className="min-w-0 flex-1 basis-72">
            <h1 className="text-2xl font-semibold">Gravação da partida</h1>
            <p className="max-w-2xl text-sm text-muted">
              Com o gravador aberto, o Dota manda para ele o estado do seu herói enquanto você joga. Depois da partida,
              a análise usa essa gravação e fica bem mais completa. Nada aparece na tela durante o jogo.
            </p>
          </div>
          {data && (
            <div className="surge flex items-center gap-3 rounded-lg border border-border bg-background/60 px-4 py-3">
              <span className="text-bad">
                <IconeGravando size={30} />
              </span>
              <div>
                <p className="text-3xl font-semibold leading-none tabular-nums">
                  <Contagem valor={gravadas} formatar={(v) => String(Math.round(v ?? 0))} />
                </p>
                <p className="text-xs text-muted">{gravadas === 1 ? "partida gravada" : "partidas gravadas"}</p>
              </div>
            </div>
          )}
        </div>
      </header>

      <Card title="Situação">
        {status.isPending ? (
          <p className="text-muted">Carregando…</p>
        ) : status.isError || !data ? (
          <p role="alert">{SERVER_ERROR}</p>
        ) : (
          <div className="space-y-3">
            {gravadorFechado(data) && <AvisoFechado />}
            <Situacao status={data} />
            <p className="text-sm text-muted">
              {gravadas === 0 ? (
                "Nenhuma partida gravada ainda."
              ) : (
                <>
                  {gravadas === 1 ? "1 partida gravada." : `${gravadas} partidas gravadas.`}{" "}
                  {data.lastMatchId && (
                    <>
                      A mais recente é a{" "}
                      <Link href={`/partidas/${data.lastMatchId}`} className="underline">
                        {data.lastMatchId}
                      </Link>
                      {data.lastRecordedAt ? `, de ${formatDateTime(data.lastRecordedAt)}` : ""}.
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

      <Card title="Como funciona">
        <Fluxo />
      </Card>

      <section aria-labelledby="como-comecar" className="space-y-3">
        <div className="flex flex-wrap items-end justify-between gap-3">
          <h2 id="como-comecar" className="text-lg font-semibold">
            Como começar (3 passos, uma vez só)
          </h2>
          <div className="w-full max-w-md">
            <Trilha feitos={[feitos.instalar, feitos.conectar, feitos.integrar]} />
          </div>
        </div>
        <ol className="space-y-3">
          <Passo n={1} done={feitos.instalar} title="Instale o gravador" ilustracao={<IlustraInstalar />}>
            <Instalar />
          </Passo>
          <Passo n={2} done={feitos.conectar} title="Conecte a sua conta" ilustracao={<IlustraCodigo />}>
            <Conectar paired={data?.paired ?? false} />
          </Passo>
          <Passo n={3} done={feitos.integrar} title="Ative a integração no Dota" ilustracao={<IlustraSteam />}>
            {data && <Integrar status={data} onTest={testar} testing={teste} />}
          </Passo>
        </ol>
        {tudoPronto && (
          <p className="surge flex items-center gap-3 rounded-lg border border-good bg-good/15 p-3 text-sm">
            <Medalhao tipo="vitoria" size={36} />
            <span>
              Tudo pronto. Jogue normalmente: cada partida é gravada e enviada sozinha quando termina. Depois, é só
              analisar em{" "}
              <Link href="/partidas" className="underline">
                Partidas
              </Link>
              .
            </span>
          </p>
        )}
      </section>

      <div className="grid gap-4 lg:grid-cols-[3fr_2fr]">
        <Card title="O que a gravação acrescenta">
          <ul className="grid gap-3 sm:grid-cols-2">
            {GANHOS.map((g, i) => (
              <li
                key={g.titulo}
                className="surge flex items-start gap-3 rounded-lg border border-border bg-background/40 p-3"
                style={{ animationDelay: `${i * 70}ms` }}
              >
                <Medalhao tipo={g.tipo} size={40} />
                <div>
                  <p className="font-medium">{g.titulo}</p>
                  <p className="text-sm text-muted">{g.texto}</p>
                </div>
              </li>
            ))}
          </ul>
        </Card>
        <Card title="Perguntas comuns">
          <div className="divide-y divide-border">
            {PERGUNTAS.map((p) => (
              <details key={p.q} className="group py-2">
                <summary className="flex cursor-pointer list-none items-center gap-2.5 font-medium marker:hidden">
                  <IconeMetrica tipo={p.tipo} size={20} />
                  <span className="flex-1">{p.q}</span>
                  <span className="text-xs text-gold transition-transform group-open:rotate-90">▶</span>
                </summary>
                <p className="mt-1.5 pl-[1.875rem] text-sm text-muted">{p.a}</p>
              </details>
            ))}
          </div>
        </Card>
      </div>

      <ModoDesenvolvedor accountId={accountId} configured={data?.configured ?? false} />
    </section>
  );
}

/** Página que explica e acompanha a gravação das partidas. */
export function GravacaoPartida() {
  return <RequireMe>{(me) => <Conteudo accountId={me.accountId ?? 0} />}</RequireMe>;
}
