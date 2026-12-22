import { connection, NextResponse } from "next/server";

/**
 * Configuração da contagem de visitas (Umami), lida do ambiente do servidor a cada pedido, para a mesma imagem
 * servir com ou sem Umami. Sem UMAMI_SITE_ID, a contagem fica desligada.
 */
export async function GET() {
  await connection();
  const siteId = process.env.UMAMI_SITE_ID ?? "";
  return NextResponse.json(
    { siteId: /^[0-9a-f-]{36}$/i.test(siteId) ? siteId : "" },
    { headers: { "Cache-Control": "no-store" } },
  );
}
