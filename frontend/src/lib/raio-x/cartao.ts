import type { XRayDetail } from "@/lib/api/raio-x";
import { formatDateTime, POSITION_LABELS } from "@/lib/labels";
import { diferenca, formatar } from "./formato";
import { heroisMaisJogados, mudanca, taxa, type XRayMetrics } from "./metricas";

/** O que vai no card para compartilhar, já em texto. */
export type DadosCartao = {
  jogador: string;
  subtitulo: string;
  numeros: { titulo: string; valor: string; variacao: string | null; bom: boolean | null }[];
  herois: string[];
  focos: string[];
};

export function dadosCartao(detail: XRayDetail, metrics: XRayMetrics): DadosCartao {
  const s = detail.summary;
  const latest = metrics.fundamentals?.latest;
  const n = latest?.matches ?? 0;
  const ev = detail.evolution;
  const numero = (titulo: string, valor: string, label: string) => {
    const c = mudanca(ev, label);
    const bom = !c || c.trend === "NO_DATA" || c.trend === "SAME" ? null : c.trend === "IMPROVED";
    return { titulo, valor, variacao: c && c.trend !== "NO_DATA" ? diferenca(c) : null, bom };
  };
  return {
    jogador: metrics.playerName ?? "Jogador",
    subtitulo: [
      formatDateTime(s?.collectedAt).split(" ")[0].replace(",", ""),
      s?.position ? POSITION_LABELS[s.position] : null,
      `${s?.recentWindow ?? metrics.recentWindow ?? "—"} partidas`,
    ]
      .filter(Boolean)
      .join(" · "),
    numeros: [
      numero("Vitórias", formatar(taxa(metrics.overview?.recent), "PERCENT"), "Taxa de vitória"),
      numero("KDA", formatar(n ? latest?.kda : null, "DECIMAL"), "KDA"),
      numero("Ouro/min", formatar(n ? latest?.goldPerMin : null, "DECIMAL"), "Ouro por minuto"),
      numero("Last hits aos 10", formatar(metrics.details?.lastHitsAt10, "DECIMAL"), "Last hits aos 10 min"),
    ],
    herois: heroisMaisJogados(metrics, 3).map((h) => h.name ?? ""),
    focos: (detail.diagnosis?.goals ?? []).map((g) => g.title ?? "").filter(Boolean),
  };
}

const W = 1200;
const H = 630;

/** Desenha o card (1200×630, o tamanho das prévias de redes sociais) e devolve o PNG. */
export async function gerarCartao(dados: DadosCartao, fonteTitulo: string): Promise<Blob | null> {
  const canvas = document.createElement("canvas");
  canvas.width = W;
  canvas.height = H;
  const c = canvas.getContext("2d");
  if (!c) return null;
  const corpo = "system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif";

  const fundo = c.createLinearGradient(0, 0, W, H);
  fundo.addColorStop(0, "#0c0e12");
  fundo.addColorStop(1, "#1d1113");
  c.fillStyle = fundo;
  c.fillRect(0, 0, W, H);
  const brilho = c.createRadialGradient(W * 0.85, 0, 10, W * 0.85, 0, 620);
  brilho.addColorStop(0, "rgba(200,55,45,0.45)");
  brilho.addColorStop(1, "rgba(200,55,45,0)");
  c.fillStyle = brilho;
  c.fillRect(0, 0, W, H);
  c.strokeStyle = "rgba(255,255,255,0.025)";
  for (let x = -H; x < W; x += 12) {
    c.beginPath();
    c.moveTo(x, H);
    c.lineTo(x + H, 0);
    c.stroke();
  }
  const faixa = c.createLinearGradient(0, 0, W, 0);
  faixa.addColorStop(0, "#c8372d");
  faixa.addColorStop(0.6, "#c9a45c");
  faixa.addColorStop(1, "rgba(201,164,92,0)");
  c.fillStyle = faixa;
  c.fillRect(0, H - 8, W, 8);

  escudo(c, 64, 52, 2.2);
  c.fillStyle = "#e9e4da";
  c.font = `700 30px ${fonteTitulo}`;
  c.fillText("DOTA 2", 150, 98);
  c.fillStyle = "#c9a45c";
  c.fillText("COACH", 150 + c.measureText("DOTA 2 ").width, 98);

  c.fillStyle = "#c9a45c";
  c.font = `600 18px ${corpo}`;
  c.fillText("RAIO-X DO PERFIL", 64, 190);
  c.fillStyle = "#ffffff";
  c.font = `700 56px ${fonteTitulo}`;
  c.fillText(cortar(c, dados.jogador, W - 128), 64, 250);
  c.fillStyle = "#9c968c";
  c.font = `400 22px ${corpo}`;
  c.fillText(dados.subtitulo, 64, 288);

  const larg = (W - 128 - 3 * 20) / 4;
  dados.numeros.forEach((n, i) => {
    const x = 64 + i * (larg + 20);
    const y = 326;
    c.fillStyle = "rgba(21,24,30,0.9)";
    arredondado(c, x, y, larg, 132, 12);
    c.fill();
    c.strokeStyle = "rgba(201,164,92,0.35)";
    c.stroke();
    c.fillStyle = "#9c968c";
    c.font = `600 15px ${corpo}`;
    c.fillText(n.titulo.toUpperCase(), x + 18, y + 32);
    c.fillStyle = "#ffffff";
    c.font = `700 44px ${fonteTitulo}`;
    c.fillText(n.valor, x + 18, y + 84);
    if (n.variacao) {
      c.fillStyle = n.bom == null ? "#9c968c" : n.bom ? "#4caf6e" : "#e0574b";
      c.font = `600 18px ${corpo}`;
      c.fillText(n.variacao, x + 18, y + 114);
    }
  });

  c.font = `600 15px ${corpo}`;
  c.fillStyle = "#c9a45c";
  c.fillText("HERÓIS MAIS JOGADOS", 64, 500);
  c.fillText("FOCOS DO COACH", 620, 500);
  c.font = `400 21px ${corpo}`;
  c.fillStyle = "#e9e4da";
  c.fillText(cortar(c, dados.herois.join(" · ") || "—", 520), 64, 532);
  dados.focos.slice(0, 3).forEach((f, i) => {
    c.fillStyle = "#c8372d";
    c.beginPath();
    c.arc(632, 526 + i * 30, 11, 0, Math.PI * 2);
    c.fill();
    c.fillStyle = "#ffffff";
    c.font = `700 14px ${corpo}`;
    c.fillText(String(i + 1), 627, 531 + i * 30);
    c.fillStyle = "#e9e4da";
    c.font = `400 19px ${corpo}`;
    c.fillText(cortar(c, f, 500), 654, 532 + i * 30);
  });
  if (dados.focos.length === 0) {
    c.fillStyle = "#9c968c";
    c.font = `400 19px ${corpo}`;
    c.fillText("Sem diagnóstico neste Raio-X", 620, 532);
  }

  c.fillStyle = "rgba(156,150,140,0.8)";
  c.font = `400 13px ${corpo}`;
  c.fillText("Projeto não afiliado à Valve. Dota 2 é marca registrada da Valve Corporation.", 64, H - 24);

  return new Promise((resolve) => canvas.toBlob((b) => resolve(b), "image/png"));
}

/** O mesmo escudo do cabeçalho do app (components/ui/Emblema), desenhado no canvas. */
function escudo(c: CanvasRenderingContext2D, x: number, y: number, k: number) {
  c.save();
  c.translate(x, y);
  c.scale(k, k);
  c.fillStyle = "#c8372d";
  c.fill(new Path2D("M16 2 28 7v8c0 7.5-5.2 12.6-12 15C9.2 27.6 4 22.5 4 15V7z"));
  c.strokeStyle = "#c9a45c";
  c.lineWidth = 1.2;
  c.stroke(new Path2D("M16 5.2 25.2 9v6c0 5.9-3.9 10-9.2 12.1C10.7 25 6.8 20.9 6.8 15V9z"));
  c.fillStyle = "#c9a45c";
  c.fill(new Path2D("M16 8.5 18 19h-1.2v4h-1.6v-4H14z"));
  c.fill(new Path2D("M12 19h8v1.4h-8z"));
  c.restore();
}

function arredondado(c: CanvasRenderingContext2D, x: number, y: number, w: number, h: number, r: number) {
  c.beginPath();
  c.roundRect(x, y, w, h, r);
}

function cortar(c: CanvasRenderingContext2D, texto: string, max: number): string {
  if (c.measureText(texto).width <= max) return texto;
  let t = texto;
  while (t.length > 1 && c.measureText(`${t}…`).width > max) t = t.slice(0, -1);
  return `${t}…`;
}
