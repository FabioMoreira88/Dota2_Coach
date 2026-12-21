"use client";

import { useState } from "react";
import { IconeMetrica } from "@/components/raio-x/Icones";
import { Imagem } from "@/components/ui/Imagem";
import type { HeroAbility } from "@/lib/api/jogo";
import { abilityImage, abilityVideo } from "@/lib/assets";
import { DANO } from "@/lib/guia/rotulos";

function numero(v: number) {
  return Number.isInteger(v) ? String(v) : v.toFixed(2).replace(/\.?0+$/, "");
}

/** Valores por nível como "9 / 8 / 7", ou um só quando todos são iguais. */
export function porNivel(valores: number[] | undefined) {
  if (!valores || valores.length === 0) {
    return "";
  }
  return new Set(valores).size === 1 ? numero(valores[0]) : valores.map(numero).join(" / ");
}

/** Ícone da skill; sem a imagem, a primeira letra do nome. */
function IconeSkill({ skill, size = 56 }: { skill: HeroAbility; size?: number }) {
  return (
    <Imagem
      sources={abilityImage(skill.key ?? "")}
      alt=""
      width={size}
      height={size}
      className="rounded-md object-cover"
      fallback={
        <span
          aria-hidden
          className="flex items-center justify-center rounded-md bg-border font-semibold"
          style={{ width: size, height: size }}
        >
          {(skill.name ?? "?").charAt(0)}
        </span>
      }
    />
  );
}

/** Vídeo curto da skill em loop, mudo; se não carregar, o ícone grande. */
function VideoSkill({ heroKey, skill }: { heroKey: string; skill: HeroAbility }) {
  const [falhou, setFalhou] = useState<string | null>(null);
  const video = abilityVideo(heroKey, skill.key ?? "");
  if (falhou === skill.key) {
    return (
      <div className="flex aspect-video items-center justify-center rounded-lg bg-background">
        <IconeSkill skill={skill} size={96} />
      </div>
    );
  }
  return (
    <video
      key={skill.key}
      className="aspect-video w-full rounded-lg bg-background object-cover"
      autoPlay
      muted
      loop
      playsInline
      preload="metadata"
      poster={abilityImage(skill.key ?? "")[0]}
      aria-label={`Vídeo da skill ${skill.name}`}
      onError={() => setFalhou(skill.key ?? "")}
    >
      <source src={video.webm} type="video/webm" />
      <source src={video.mp4} type="video/mp4" onError={() => setFalhou(skill.key ?? "")} />
    </video>
  );
}

function Selo({ cor, children, titulo }: { cor: string; children: React.ReactNode; titulo?: string }) {
  return (
    <span
      title={titulo}
      className="inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-xs font-medium"
      style={{ color: cor, background: `color-mix(in srgb, ${cor} 16%, transparent)` }}
    >
      {children}
    </span>
  );
}

/** Uma linha da tabela como colunas por nível, crescendo da base. */
function ColunasPorNivel({
  rotulo,
  valores,
  cor,
  sufixo = "",
}: {
  rotulo: string;
  valores: number[];
  cor: string;
  sufixo?: string;
}) {
  const max = Math.max(...valores.map(Math.abs), 0.0001);
  const iguais = new Set(valores).size === 1;
  return (
    <div className="space-y-1" role="group" aria-label={`${rotulo}: ${porNivel(valores)}${sufixo}`}>
      <p className="text-xs text-muted">{rotulo}</p>
      {iguais ? (
        <p className="text-lg font-semibold tabular-nums">
          {numero(valores[0])}
          {sufixo}
        </p>
      ) : (
        <div aria-hidden className="flex h-16 gap-1">
          {valores.map((v, i) => (
            <div key={i} className="flex h-full flex-1 flex-col items-center gap-0.5">
              <span className="text-[10px] tabular-nums text-muted">
                {numero(v)}
                {sufixo}
              </span>
              <span className="relative w-full flex-1">
                <span
                  className="coluna-cresce absolute inset-x-0 bottom-0 rounded-t"
                  style={{
                    height: `${Math.max(8, (Math.abs(v) / max) * 100)}%`,
                    background: cor,
                    opacity: 0.45 + (0.55 * (i + 1)) / valores.length,
                    animationDelay: `${i * 70}ms`,
                  }}
                />
              </span>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

/** Skills do herói: uma fileira de ícones e o cartão da skill escolhida, com vídeo, selos e números. */
export function Skills({ heroKey, skills }: { heroKey: string; skills: HeroAbility[] }) {
  const [ativa, setAtiva] = useState(0);
  const skill = skills[Math.min(ativa, skills.length - 1)];
  if (!skill) {
    return <p className="text-muted">Sem skills para mostrar.</p>;
  }
  const dano = skill.damageType ? DANO[skill.damageType] : null;
  return (
    <div className="space-y-4">
      <div role="tablist" aria-label="Skills" className="flex flex-wrap gap-2">
        {skills.map((s, i) => (
          <button
            key={s.key}
            type="button"
            role="tab"
            aria-selected={i === ativa}
            aria-label={s.name}
            title={s.name}
            onClick={() => setAtiva(i)}
            className={`relative rounded-lg p-0.5 transition ${
              i === ativa ? "scale-105 ring-2 ring-gold" : "opacity-70 hover:opacity-100"
            }`}
          >
            <IconeSkill skill={s} size={56} />
            {s.ultimate && (
              <span className="absolute -right-1 -top-1 rounded-full bg-gold px-1 text-[9px] font-bold text-black">
                ULT
              </span>
            )}
          </button>
        ))}
      </div>

      <div key={skill.key} role="tabpanel" className="surge grid gap-4 lg:grid-cols-[1.1fr_1fr]">
        <div className="space-y-3">
          <VideoSkill heroKey={heroKey} skill={skill} />
          {skill.lore && <p className="text-xs italic text-muted">“{skill.lore}”</p>}
        </div>
        <div className="space-y-3">
          <div className="flex items-center gap-3">
            <IconeSkill skill={skill} size={44} />
            <div>
              <h3 className="text-lg font-semibold">{skill.name}</h3>
              <div className="flex flex-wrap gap-1.5">
                {skill.ultimate && <Selo cor="var(--gold)">Ultimate</Selo>}
                {skill.innate && <Selo cor="#b07be0">Inata</Selo>}
                {skill.passive && <Selo cor="var(--muted)">Passiva</Selo>}
                {dano && <Selo cor={dano.cor}>Dano {dano.nome.toLowerCase()}</Selo>}
                {skill.piercesImmunity === true && <Selo cor="var(--good)">Atravessa imunidade</Selo>}
                {skill.piercesImmunity === false && <Selo cor="var(--muted)">Não atravessa imunidade</Selo>}
                {skill.dispellable === "no" && <Selo cor="var(--muted)">Não dissipável</Selo>}
                {skill.dispellable === "strong" && <Selo cor="var(--muted)">Só dissipação forte</Selo>}
              </div>
            </div>
          </div>
          {skill.selfDamage && (
            <p
              role="note"
              className="flex items-center gap-2 rounded border border-bad/60 bg-bad/10 px-2.5 py-1.5 text-sm"
            >
              <IconeMetrica tipo="vida" size={18} />
              Essa skill custa vida ou machuca o próprio herói.
            </p>
          )}
          <p className="whitespace-pre-line text-sm">{skill.description}</p>

          <div className="grid grid-cols-2 gap-3">
            {(skill.cooldowns ?? []).length > 0 && (
              <ColunasPorNivel rotulo="Recarga" valores={skill.cooldowns ?? []} cor="var(--muted)" sufixo="s" />
            )}
            {(skill.manaCosts ?? []).length > 0 && (
              <ColunasPorNivel rotulo="Mana" valores={skill.manaCosts ?? []} cor="#3f9be0" />
            )}
            {(skill.healthCosts ?? []).length > 0 && (
              <ColunasPorNivel rotulo="Custo de vida" valores={skill.healthCosts ?? []} cor="var(--bad)" />
            )}
            {(skill.values ?? []).map((v) => (
              <ColunasPorNivel
                key={v.name}
                rotulo={v.label ?? v.name ?? ""}
                valores={v.values ?? []}
                cor="var(--gold)"
                sufixo={v.percent ? "%" : ""}
              />
            ))}
          </div>

          {(skill.scepter || skill.shard) && (
            <div className="grid gap-2 sm:grid-cols-2">
              {skill.scepter && (
                <div className="rounded-lg border border-[#3f9be0]/50 bg-[#3f9be0]/10 p-2.5 text-sm">
                  <p className="mb-1 flex items-center gap-1.5 text-xs font-semibold text-[#6fb6ee]">
                    <span aria-hidden>◆</span> Cetro de Aghanim
                  </p>
                  {skill.scepter}
                </div>
              )}
              {skill.shard && (
                <div className="rounded-lg border border-[#3f9be0]/50 bg-[#3f9be0]/10 p-2.5 text-sm">
                  <p className="mb-1 flex items-center gap-1.5 text-xs font-semibold text-[#6fb6ee]">
                    <span aria-hidden>◇</span> Fragmento de Aghanim
                  </p>
                  {skill.shard}
                </div>
              )}
            </div>
          )}

          {(skill.notes ?? []).length > 0 && (
            <details className="group text-sm">
              <summary className="cursor-pointer list-none text-muted marker:hidden">
                <span className="mr-1 inline-block text-xs text-gold transition-transform group-open:rotate-90">▶</span>
                Detalhes ({skill.notes?.length})
              </summary>
              <ul className="mt-1.5 list-disc space-y-1 pl-5 text-muted">
                {skill.notes?.map((n) => (
                  <li key={n}>{n}</li>
                ))}
              </ul>
            </details>
          )}
        </div>
      </div>
    </div>
  );
}
