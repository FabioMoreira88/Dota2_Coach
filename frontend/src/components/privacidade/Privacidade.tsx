"use client";

import { useState } from "react";
import { Card } from "@/components/ui/Card";
import { useDeleteAccount, useMe } from "@/lib/api/me";
import { EMAIL_CONTATO } from "@/lib/contato";

/** Palavra que o jogador digita para confirmar a exclusão. */
export const CONFIRMACAO = "EXCLUIR";

/** Política de privacidade e o botão de excluir a conta. */
export function Privacidade() {
  return (
    <article className="mx-auto max-w-3xl space-y-4">
      <div>
        <h1 className="text-2xl font-semibold">Privacidade</h1>
        <p className="text-sm text-muted">O que o Raio-X Coach guarda, para quê, com quem compartilha e como apagar.</p>
      </div>

      <Card title="O que guardamos">
        <ul className="list-disc space-y-1.5 pl-5 text-sm">
          <li>
            <strong>Sua conta Steam:</strong> só o número da conta (Steam ID). O login acontece no site da Steam: nunca
            vemos sua senha nem o Steam Guard.
          </li>
          <li>
            <strong>O que você informa:</strong> a posição principal que você escolhe.
          </li>
          <li>
            <strong>O que o app calcula:</strong> seus Raio-X, diagnósticos e comentários do coach, metas, notas por
            área das partidas analisadas e o histórico da sua medalha.
          </li>
          <li>
            <strong>Gravação das partidas</strong>, se você instalar o app de gravação: os dados do jogo enviados pelo
            próprio Dota 2 durante as suas partidas. O chat dos outros jogadores não é gravado.
          </li>
        </ul>
        <p className="mt-2 text-sm text-muted">
          Nome, avatar, medalha e partidas vêm dos dados públicos da Steam e da OpenDota e são lidos na hora, não
          guardados como cadastro.
        </p>
      </Card>

      <Card title="Com quem compartilhamos">
        <ul className="list-disc space-y-1.5 pl-5 text-sm">
          <li>
            <strong>Steam (Valve):</strong> para o login.
          </li>
          <li>
            <strong>OpenDota e STRATZ:</strong> o app consulta seu histórico público de partidas pelo número da conta.
          </li>
          <li>
            <strong>Anthropic (IA do coach):</strong> quando você pede um diagnóstico ou um comentário de partida, os
            números das suas partidas e do Raio-X vão para a IA escrever o texto. Só nesses pedidos.
          </li>
          <li>
            <strong>Stripe (pagamento):</strong> se você assinar o Pro, o pagamento é feito na Stripe. Ela guarda o
            e-mail e os dados do cartão ou do Pix; o app recebe só a situação da assinatura e a data da renovação.
          </li>
        </ul>
        <p className="mt-2 text-sm text-muted">
          Não vendemos dados, não mostramos anúncios e não usamos rastreadores de terceiros. Contamos as visitas com o
          Umami, que roda no nosso próprio servidor, não usa cookies e não identifica você: só soma páginas vistas e de
          onde vieram. Se você abrir o site por um link de indicação, o código do link fica guardado no seu navegador
          por 60 dias e vai junto se você assinar. Os únicos cookies são o da sua sessão e o de proteção contra ataques
          (CSRF).
        </p>
      </Card>

      <Card title="Por quanto tempo e seus direitos">
        <p className="text-sm">
          Guardamos os dados enquanto sua conta existir. Você pode excluir tudo quando quiser, aqui embaixo. Depois de
          excluir, os dados ainda ficam nas cópias de segurança por até 30 dias, até elas serem substituídas.
        </p>
        <p className="mt-2 text-sm">
          Pela LGPD, você também pode pedir acesso ou correção dos seus dados
          {EMAIL_CONTATO ? (
            <>
              {" "}
              pelo e-mail{" "}
              <a href={`mailto:${EMAIL_CONTATO}`} className="text-gold hover:underline">
                {EMAIL_CONTATO}
              </a>
            </>
          ) : null}
          .
        </p>
      </Card>

      <ExcluirConta />
    </article>
  );
}

function ExcluirConta() {
  const me = useMe();
  const excluir = useDeleteAccount();
  const [texto, setTexto] = useState("");

  if (excluir.isSuccess) {
    return (
      <Card title="Conta excluída">
        <p role="status" className="text-sm">
          Pronto: apagamos todos os seus dados do app e encerramos a sessão. Se entrar de novo com a Steam, você começa
          do zero.
        </p>
      </Card>
    );
  }
  if (!me.data) {
    return null;
  }
  const liberado = texto.trim().toUpperCase() === CONFIRMACAO;
  return (
    <section className="space-y-3 rounded-lg border border-bad/50 bg-bad/5 p-4">
      <h2 className="text-lg font-semibold text-bad">Excluir minha conta e meus dados</h2>
      <p className="text-sm">
        Apaga para sempre seus Raio-X, diagnósticos, metas, análises de partida, notas, histórico de medalha, aparelhos
        do gravador e gravações. Se você assina o Pro, a assinatura é cancelada na hora e não há novas cobranças. Não dá
        para desfazer. Sua conta na Steam não é afetada.
      </p>
      <label className="flex flex-col gap-1 text-sm">
        Para confirmar, digite {CONFIRMACAO}
        <input
          value={texto}
          onChange={(e) => setTexto(e.target.value)}
          autoComplete="off"
          className="w-48 rounded border border-border bg-background px-2 py-1.5"
        />
      </label>
      <button
        type="button"
        disabled={!liberado || excluir.isPending}
        onClick={() => excluir.mutate()}
        className="rounded bg-bad px-3 py-1.5 text-sm font-medium text-white disabled:opacity-40"
      >
        {excluir.isPending ? "Excluindo…" : "Excluir tudo"}
      </button>
      {excluir.isError && (
        <p role="alert" className="text-sm text-bad">
          Não deu para excluir agora. Tente de novo em instantes.
        </p>
      )}
    </section>
  );
}
