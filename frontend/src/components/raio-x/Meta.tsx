"use client";

import { HeroiIcone, HeroiRetrato } from "@/components/jogo/Imagens";
import { Card } from "@/components/ui/Card";
import { formatDateTime } from "@/lib/labels";
import { formatar } from "@/lib/raio-x/formato";
import { LANE_LABELS, type MetaHero, taxa, type XRayMetrics } from "@/lib/raio-x/metricas";

/**
 * Aba Meta: os heróis mais fortes do patch na sua posição, como estão os seus heróis e heróis para treinar fora das
 * ranqueadas. Nada aqui é sugestão de pick durante o draft.
 */
export function Meta({ metrics }: { metrics: XRayMetrics }) {
  const pm = metrics.patchMeta;
  if (!pm) {
    return (
      <Card title="Meta do patch">
        <p className="text-sm text-muted">Este Raio-X foi gerado antes de o app ler o meta do patch.</p>
      </Card>
    );
  }
  return (
    <div className="space-y-6">
      <p className="text-sm text-muted">
        {pm.patch ? (
          <>
            Patch <strong className="text-foreground">{pm.patch}</strong>
            {pm.patchSince ? ` (desde ${formatDateTime(pm.patchSince).split(" ")[0].replace(",", "")})` : ""}
          </>
        ) : (
          "Patch atual"
        )}
        {pm.lane ? ` · rota ${LANE_LABELS[pm.lane].toLowerCase()}` : ""} · vitória na sua faixa de medalha.{" "}
        {metrics.shareOnWinningMetaHeroes != null &&
          `${formatar(metrics.shareOnWinningMetaHeroes, "PERCENT")} das suas partidas recentes foram com heróis que vencem mais de 50% na sua faixa.`}
      </p>

      <Card title="Mais fortes na sua posição">
        {(pm.topForPosition ?? []).length === 0 ? (
          <p className="text-sm text-muted">Sem dados do meta para a sua posição.</p>
        ) : (
          <ul className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-5">
            {(pm.topForPosition ?? []).slice(0, 10).map((h, i) => (
              <CartaoMeta key={h.heroId ?? h.name} heroi={h} posicao={i + 1} />
            ))}
          </ul>
        )}
      </Card>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card title="Seus heróis neste patch">
          {(pm.yourHeroes ?? []).length === 0 ? (
            <p className="text-sm text-muted">Sem heróis do seu pool com dados no patch.</p>
          ) : (
            <ul className="space-y-2">
              {(pm.yourHeroes ?? []).map((h) => {
                const forte = (h.bracketWinRate ?? 0) >= 0.5;
                const seu = taxa(h.yourRecent ?? undefined);
                return (
                  <li key={h.heroId ?? h.name} className="flex items-center gap-3">
                    <HeroiIcone hero={h.heroId ?? h.name} size={32} />
                    <span className="flex-1 font-medium">{h.name}</span>
                    <span className="text-right text-xs">
                      <span className={`font-semibold ${forte ? "text-good" : "text-bad"}`}>
                        {forte ? "forte" : "fraco"} · {formatar(h.bracketWinRate, "PERCENT")}
                      </span>
                      <br />
                      <span className="text-muted">
                        você: {formatar(seu, "PERCENT")} em {h.yourRecent?.games ?? 0}
                      </span>
                    </span>
                  </li>
                );
              })}
            </ul>
          )}
        </Card>
        <Card title="Para treinar fora das ranqueadas">
          {(pm.suggestions ?? []).length === 0 ? (
            <p className="text-sm text-muted">Sem sugestões (informe a posição principal para recebê-las).</p>
          ) : (
            <ul className="space-y-3">
              {(pm.suggestions ?? []).map((s) => (
                <li key={s.heroId ?? s.name} className="flex gap-3 rounded-md border border-border p-2">
                  <HeroiIcone hero={s.heroId ?? s.name} size={40} />
                  <div className="min-w-0 flex-1 text-sm">
                    <div className="flex justify-between">
                      <strong>{s.name}</strong>
                      <span className="text-good">{formatar(s.bracketWinRate, "PERCENT")}</span>
                    </div>
                    {s.similarTo && (
                      <p className="text-xs text-muted">Parecido com {s.similarTo}, que você já joga bem.</p>
                    )}
                    {(s.counters ?? []).length > 0 && (
                      <p className="text-xs text-muted">
                        Vai bem contra {(s.counters ?? []).map((c) => c.enemyName).join(", ")}, que costumam vencer
                        você.
                      </p>
                    )}
                  </div>
                </li>
              ))}
            </ul>
          )}
          <p className="mt-3 text-xs text-muted">
            Sugestões para treinar e ampliar o pool, não para escolher no draft.
          </p>
        </Card>
      </div>
    </div>
  );
}

function CartaoMeta({ heroi: h, posicao }: { heroi: MetaHero; posicao: number }) {
  const noPool = (h.yourRecent?.games ?? 0) > 0;
  return (
    <li className={`overflow-hidden rounded-lg border bg-card ${noPool ? "border-gold" : "border-border"}`}>
      <div className="relative">
        <HeroiRetrato hero={h.heroId ?? h.name} width={200} />
        <span className="absolute top-1 left-1 rounded bg-black/70 px-1.5 text-xs font-bold text-white">
          #{posicao}
        </span>
        {noPool && (
          <span className="absolute top-1 right-1 rounded bg-gold px-1.5 text-[10px] font-bold text-black">
            NO SEU POOL
          </span>
        )}
      </div>
      <div className="p-2 text-center">
        <p className="truncate text-sm font-semibold">{h.name}</p>
        <p className="text-xs">
          <span className="font-semibold text-good">{formatar(h.bracketWinRate, "PERCENT")}</span>{" "}
          <span className="text-muted">· escolhido em {formatar(h.bracketPickRate, "PERCENT")}</span>
        </p>
      </div>
    </li>
  );
}
