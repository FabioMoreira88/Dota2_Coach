import type { ReactNode } from "react";
import { IconeMetrica } from "@/components/raio-x/Icones";
import { Emblema } from "@/components/ui/Emblema";

/*
 * Ilustrações da página de gravação: telas simuladas, desenhadas aqui (sem logos nem capturas de outros
 * programas), que mostram onde cada coisa fica. São só um guia: a tela da pessoa pode ser um pouco diferente.
 */

/** Monitor com um "play": o jogo aberto. */
export function IconeJogo({ size = 28 }: { size?: number }) {
  return (
    <svg
      aria-hidden
      viewBox="0 0 24 24"
      width={size}
      height={size}
      fill="none"
      stroke="currentColor"
      strokeWidth={1.6}
      strokeLinecap="round"
      strokeLinejoin="round"
    >
      <rect x="3" y="4" width="18" height="12.5" rx="1.8" fill="currentColor" fillOpacity="0.18" />
      <path d="M10.2 7.8v5l4.2-2.5z" fill="currentColor" />
      <path d="M9 20h6M12 16.5V20" />
    </svg>
  );
}

/** Nuvem: onde a partida fica guardada. */
export function IconeNuvem({ size = 28 }: { size?: number }) {
  return (
    <svg
      aria-hidden
      viewBox="0 0 24 24"
      width={size}
      height={size}
      fill="none"
      stroke="currentColor"
      strokeWidth={1.6}
      strokeLinecap="round"
      strokeLinejoin="round"
    >
      <path
        d="M7 18.5h10.2a4 4 0 0 0 .6-7.95A5.5 5.5 0 0 0 7.3 9.2 4.7 4.7 0 0 0 7 18.5z"
        fill="currentColor"
        fillOpacity="0.18"
      />
      <path d="M12 16v-5M9.8 13l2.2-2.2 2.2 2.2" />
    </svg>
  );
}

/** Ponto vermelho de "gravando". */
export function IconeGravando({ size = 28 }: { size?: number }) {
  return (
    <svg aria-hidden viewBox="0 0 24 24" width={size} height={size}>
      <circle cx="12" cy="12" r="9" fill="none" stroke="currentColor" strokeWidth="1.6" />
      <circle cx="12" cy="12" r="5" fill="currentColor" />
    </svg>
  );
}

/** Ponta de seta do mouse. */
function Cursor({ className = "" }: { className?: string }) {
  return (
    <svg aria-hidden viewBox="0 0 16 20" width="16" height="20" className={className}>
      <path d="M1 1v15l4-3.6 2.6 6 2.4-1-2.6-5.9H13z" fill="#fff" stroke="#111" strokeWidth="1.2" />
    </svg>
  );
}

/** Texto que se digita sozinho, com o cursor piscando no fim. */
function Digitando({ texto, atraso = 600 }: { texto: string; atraso?: number }) {
  return (
    <span className="inline-flex items-center font-mono">
      <span
        className="digitar"
        style={{ width: `${texto.length}ch`, animationDelay: `${atraso}ms`, ["--passos" as string]: texto.length }}
      >
        {texto}
      </span>
      <span className="cursor-piscar ml-px inline-block h-[1.1em] w-[2px] bg-foreground" />
    </span>
  );
}

/** Janela genérica de programa: barra de título e o conteúdo. */
function Janela({
  titulo,
  icone,
  children,
  className = "",
}: {
  titulo: string;
  icone?: ReactNode;
  children: ReactNode;
  className?: string;
}) {
  return (
    <div className={`overflow-hidden rounded-md border border-border bg-background shadow-lg ${className}`}>
      <div className="flex items-center gap-2 border-b border-border bg-card px-2.5 py-1.5 text-[11px] text-muted">
        {icone}
        <span className="min-w-0 flex-1 truncate">{titulo}</span>
        <span aria-hidden className="tracking-[0.4em]">
          — ▢ ✕
        </span>
      </div>
      <div className="p-3">{children}</div>
    </div>
  );
}

/** Moldura da ilustração, com o aviso de que é uma simulação. */
export function Moldura({ legenda, children }: { legenda: string; children: ReactNode }) {
  return (
    <figure className="surge space-y-2">
      <div
        className="relative overflow-hidden rounded-lg border border-border p-3 sm:p-4"
        style={{
          background:
            "radial-gradient(120% 90% at 100% 0%, color-mix(in srgb, var(--accent) 14%, transparent), transparent 60%), var(--card)",
        }}
      >
        {children}
      </div>
      <figcaption className="text-xs text-muted">
        {legenda} <span className="opacity-75">(ilustração: a sua tela pode ser um pouco diferente)</span>
      </figcaption>
    </figure>
  );
}

const ETAPAS: { titulo: string; texto: string; icone: ReactNode; cor: string }[] = [
  {
    titulo: "Dota 2",
    texto: "Manda o estado do seu herói, até 2 vezes por segundo.",
    icone: <IconeJogo />,
    cor: "var(--bad)",
  },
  {
    titulo: "Gravador no seu PC",
    texto: "Guarda tudo enquanto você joga. Nada aparece na tela.",
    icone: <Emblema size={28} />,
    cor: "var(--gold)",
  },
  {
    titulo: "Nuvem do Coach",
    texto: "Recebe a partida uma vez, quando ela termina.",
    icone: <IconeNuvem />,
    cor: "#4fb3c9",
  },
  {
    titulo: "Sua análise",
    texto: "Raio-X e coach com ouro, last hits e mortes segundo a segundo.",
    icone: <IconeMetrica tipo="raiox" size={28} />,
    cor: "var(--good)",
  },
];

/** Linha entre duas etapas, com pacotes de dados andando por ela. */
function Trilha({ ligada = true, vertical = false }: { ligada?: boolean; vertical?: boolean }) {
  if (vertical) {
    return (
      <span aria-hidden className="ml-7 block h-5 w-px bg-border sm:hidden">
        <span className="sr-only">depois</span>
      </span>
    );
  }
  return (
    <span aria-hidden className="relative hidden h-[3px] min-w-6 flex-1 self-center rounded bg-border sm:block">
      {ligada &&
        [0, 1, 2].map((i) => (
          <span
            key={i}
            className="fluxo-pacote absolute top-1/2 h-2 w-2 -translate-y-1/2 rounded-full bg-gold"
            style={{ animationDelay: `${i * 0.8}s` }}
          />
        ))}
    </span>
  );
}

/** Como a gravação funciona, do jogo até a análise. */
export function Fluxo() {
  return (
    <ol aria-label="Como a gravação funciona" className="flex flex-col sm:flex-row sm:items-start">
      {ETAPAS.map((e, i) => (
        <li key={e.titulo} className="contents">
          {i > 0 && (
            <>
              <Trilha vertical />
              <Trilha />
            </>
          )}
          <div
            className="surge flex items-center gap-3 sm:w-36 sm:flex-col sm:text-center lg:w-44"
            style={{ animationDelay: `${i * 120}ms` }}
          >
            <span
              className="flex h-14 w-14 shrink-0 items-center justify-center rounded-full"
              style={{
                color: e.cor,
                background: `color-mix(in srgb, ${e.cor} 15%, transparent)`,
                boxShadow: `inset 0 0 0 1.5px color-mix(in srgb, ${e.cor} 50%, transparent)`,
              }}
            >
              {e.icone}
            </span>
            <div>
              <p className="font-medium">{e.titulo}</p>
              <p className="text-xs text-muted">{e.texto}</p>
            </div>
          </div>
        </li>
      ))}
    </ol>
  );
}

/** Passo 1: o instalador e, depois, o gravador perto do relógio. */
export function IlustraInstalar() {
  return (
    <Moldura legenda="O instalador termina sozinho e o gravador passa a morar perto do relógio do Windows.">
      <div className="space-y-14">
        <Janela titulo="Instalar Dota 2 Coach Gravador" icone={<Emblema size={14} />} className="mx-auto max-w-xs">
          <div className="flex items-center gap-3">
            <Emblema size={36} />
            <div className="min-w-0 flex-1 space-y-1.5">
              <p className="text-xs font-medium">Instalando…</p>
              <div className="h-2 overflow-hidden rounded bg-border">
                <div className="progresso-encher h-full rounded bg-accent" />
              </div>
              <p className="text-[10px] text-muted">Abre junto com o computador</p>
            </div>
          </div>
        </Janela>
        <div className="relative">
          <div className="absolute -top-11 right-14 z-10 rounded border border-border bg-background px-2 py-1 text-[11px] shadow-lg sm:right-16">
            Dota 2 Coach Gravador · <span className="text-good">aberto</span>
            <span className="absolute -bottom-1 right-4 h-2 w-2 rotate-45 border-b border-r border-border bg-background" />
          </div>
          <div className="flex items-center gap-2 rounded-md bg-[#1b1d22] px-2 py-1.5 text-[11px] text-white/80">
            {[0, 1, 2, 3].map((i) => (
              <span key={i} className="h-5 w-5 rounded-sm bg-white/10" />
            ))}
            <span className="flex-1" />
            <span className="relative flex h-6 w-6 items-center justify-center rounded-sm bg-white/10 ring-2 ring-gold">
              <span className="pulsar absolute inset-0 rounded-sm" />
              <Emblema size={16} />
            </span>
            <span className="h-3 w-3 rounded-full border border-white/50" />
            <span className="h-3 w-4 rounded-sm border border-white/50" />
            <span className="text-right leading-tight">
              21:37
              <br />
              <span className="text-[9px] text-white/60">21/12</span>
            </span>
          </div>
        </div>
      </div>
    </Moldura>
  );
}

/** Passo 2: o código que o gravador mostra vai para o campo do site. */
export function IlustraCodigo() {
  return (
    <Moldura legenda="Na primeira vez, o gravador mostra um código. Ele vale por alguns minutos.">
      <div className="flex flex-col items-center gap-3 sm:flex-row sm:justify-center">
        <Janela titulo="Dota 2 Coach Gravador" icone={<Emblema size={14} />} className="w-56 shrink-0">
          <div className="space-y-2 text-center">
            <Emblema size={30} />
            <p className="text-xs text-muted">Digite este código no site</p>
            <p className="flex justify-center gap-1 font-mono text-lg font-semibold text-gold">
              {"K7P-4QX".split("").map((c, i) => (
                <span
                  key={i}
                  className={c === "-" ? "px-0.5 text-muted" : "rounded border border-gold/50 bg-card px-1"}
                >
                  {c}
                </span>
              ))}
            </p>
          </div>
        </Janela>
        <svg aria-hidden viewBox="0 0 60 24" className="h-6 w-14 rotate-90 text-gold sm:rotate-0">
          <path d="M2 12h50" stroke="currentColor" strokeWidth="2" strokeDasharray="4 4" className="fluxo-tracejado" />
          <path d="M48 5l9 7-9 7" fill="none" stroke="currentColor" strokeWidth="2" />
        </svg>
        <div className="w-48 shrink-0 space-y-2 rounded-md border border-border bg-background p-3">
          <p className="text-[11px] text-muted">Aqui, no passo 2</p>
          <div className="rounded border border-accent bg-card px-2 py-1 text-center text-base tracking-widest">
            <Digitando texto="K7P-4QX" atraso={900} />
          </div>
          <div className="rounded bg-accent py-1 text-center text-xs font-medium text-white">Conectar</div>
        </div>
      </div>
    </Moldura>
  );
}

/** Passo 3: biblioteca da Steam, botão direito no Dota 2, Propriedades, opções de inicialização. */
export function IlustraSteam() {
  return (
    <Moldura legenda="Na biblioteca da Steam: botão direito em Dota 2, Propriedades, e o campo Opções de inicialização.">
      <div className="mx-auto flex max-w-md flex-col items-stretch gap-2">
        <div className="relative h-36 rounded-md border border-border bg-background p-2 text-xs">
          <p className="mb-1.5 text-[10px] uppercase tracking-wider text-muted">Biblioteca</p>
          <ul className="w-28 space-y-1">
            {["", "Dota 2", "", ""].map((g, i) => (
              <li
                key={i}
                className={`flex items-center gap-2 rounded px-1.5 py-1 ${g ? "bg-accent/20 font-medium" : ""}`}
              >
                <span className={`h-3.5 w-3.5 rounded-sm ${g ? "bg-bad" : "bg-border"}`} />
                {g || <span className="h-2 w-14 rounded bg-border" />}
              </li>
            ))}
          </ul>
          <div className="absolute left-28 top-8 z-10 w-40 rounded border border-border bg-card py-1 text-[11px] shadow-xl">
            {["Jogar", "Adicionar à coleção", "Gerenciar ›"].map((m) => (
              <p key={m} className="px-2 py-0.5 text-muted">
                {m}
              </p>
            ))}
            <hr className="my-1 border-border" />
            <p className="clique relative mx-1 rounded bg-accent px-1 py-0.5 font-medium text-white">
              Propriedades…
              <Cursor className="absolute -bottom-3 right-3" />
            </p>
          </div>
        </div>
        <svg aria-hidden viewBox="0 0 24 24" className="mx-auto h-6 w-6 rotate-90 text-gold">
          <path d="M4 12h14M13 6l6 6-6 6" fill="none" stroke="currentColor" strokeWidth="2" />
        </svg>
        <Janela titulo="Dota 2 · Propriedades">
          <div className="grid grid-cols-[auto_1fr] gap-3 text-[11px]">
            <ul className="space-y-1 border-r border-border pr-2 text-muted">
              <li className="rounded bg-accent/20 px-1.5 py-0.5 font-medium text-foreground">Geral</li>
              <li className="px-1.5">Atualizações</li>
              <li className="px-1.5">Arquivos</li>
            </ul>
            <div className="min-w-0 space-y-1.5">
              <p className="text-muted">Idioma, nuvem…</p>
              <p className="font-medium text-foreground">Opções de inicialização</p>
              <div className="overflow-hidden rounded border-2 border-gold bg-card px-1.5 py-1 text-[11px]">
                <Digitando texto="-gamestateintegration" atraso={1200} />
              </div>
            </div>
          </div>
        </Janela>
      </div>
    </Moldura>
  );
}
