import { connection, NextResponse } from "next/server";

function limpo(valor: string | undefined, max: number) {
  return (valor ?? "").trim().slice(0, max);
}

/**
 * Quem vende o serviço (nome, CPF ou CNPJ e e-mail), lido do ambiente do servidor a cada pedido. A lei do comércio
 * eletrônico (Decreto 7.962/2013, art. 2º) pede esses dados à vista no site; eles ficam no .env, fora do código.
 */
export async function GET() {
  await connection();
  return NextResponse.json(
    {
      nome: limpo(process.env.VENDEDOR_NOME, 120),
      documento: limpo(process.env.VENDEDOR_DOCUMENTO, 30),
      email: limpo(process.env.VENDEDOR_EMAIL, 120),
    },
    { headers: { "Cache-Control": "no-store" } },
  );
}
