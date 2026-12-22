import Link from "next/link";
import { Card } from "@/components/ui/Card";
import { EMAIL_CONTATO } from "@/lib/contato";

/** Versão dos termos; a mesma do backend (TermosService.VERSAO). Mudou o texto, sobe as duas. */
export const TERMOS_VERSAO = "2027-01";

// Texto a ser revisado pelo advogado antes da cobrança abrir.

/** Termos de uso do Dota 2 Coach. */
export function Termos() {
  return (
    <article className="mx-auto max-w-3xl space-y-4">
      <div>
        <h1 className="text-2xl font-semibold">Termos de uso</h1>
        <p className="text-sm text-muted">Versão {TERMOS_VERSAO}, vigente desde janeiro de 2027.</p>
      </div>

      <Card title="O que é o Dota 2 Coach">
        <p className="text-sm">
          Um app que lê suas partidas públicas de Dota 2 e mostra onde você pode melhorar: Raio-X, análise de partidas,
          metas e comentários escritos por um coach de inteligência artificial. É uma ferramenta de estudo: não promete
          subir sua medalha nem seu MMR. O app não é afiliado à Valve e não mostra nada durante a partida.
        </p>
      </Card>

      <Card title="Conta e idade">
        <ul className="list-disc space-y-1.5 pl-5 text-sm">
          <li>Você entra com a sua conta Steam. Ela é sua e você responde pelo que fizer com ela no app.</li>
          <li>Para usar o plano Grátis, vale a idade mínima da Steam.</li>
          <li>
            <strong>Para assinar um plano pago, você precisa ter 18 anos ou mais.</strong> O app pede essa confirmação
            antes do pagamento.
          </li>
        </ul>
      </Card>

      <Card title="Planos, pagamento e renovação">
        <ul className="list-disc space-y-1.5 pl-5 text-sm">
          <li>
            O plano Grátis não tem custo. O Pro custa R$ 19,90 por mês ou R$ 199 por ano. O que cada plano libera está
            em{" "}
            <Link href="/assinatura" className="text-gold hover:underline">
              Minha assinatura
            </Link>
            .
          </li>
          <li>O pagamento é feito pela Stripe. O app não vê nem guarda os dados do seu cartão.</li>
          <li>
            <strong>A assinatura renova sozinha</strong> no fim de cada período, pelo mesmo valor, até você cancelar. A
            Stripe avisa por e-mail antes da renovação do plano anual.
          </li>
          <li>
            Você pode cancelar a renovação quando quiser, em &quot;Gerenciar assinatura&quot;. O plano continua até o
            fim do período já pago e depois a conta volta para o Grátis. Fora do prazo de arrependimento abaixo, não há
            devolução proporcional do período em curso.
          </li>
          <li>
            Se o preço mudar, avisamos com pelo menos 30 dias de antecedência e o valor novo só vale a partir da
            renovação seguinte. Você pode cancelar antes.
          </li>
        </ul>
      </Card>

      <Card title="Direito de arrependimento (7 dias)">
        <p className="text-sm">
          Nos 7 dias depois do primeiro pagamento de uma assinatura, você pode desistir e receber todo o valor de volta,
          sem precisar explicar o motivo (Código de Defesa do Consumidor, art. 49). O botão fica em Minha assinatura. A
          assinatura é cancelada na hora e a conta volta para o Grátis.
        </p>
        <p className="mt-2 text-sm">
          Nesses mesmos 7 dias, o coach de IA faz até 1 diagnóstico e 4 comentários de partida. Depois disso valem os
          limites normais do plano.
        </p>
      </Card>

      <Card title="Uso justo">
        <ul className="list-disc space-y-1.5 pl-5 text-sm">
          <li>Os limites de cada plano (por dia e por mês) valem por conta.</li>
          <li>
            Não é permitido automatizar pedidos, revender o conteúdo, tentar burlar os limites ou atacar o serviço.
            Nesses casos a conta pode ser suspensa.
          </li>
        </ul>
      </Card>

      <Card title="O coach de IA">
        <p className="text-sm">
          Os diagnósticos e comentários são escritos por inteligência artificial a partir dos números das suas partidas.
          Eles podem errar ou deixar coisas de fora: use como ponto de partida para estudar, não como verdade absoluta.
        </p>
      </Card>

      <Card title="Disponibilidade">
        <p className="text-sm">
          O app depende de serviços de terceiros, como a Steam, a OpenDota e a Anthropic. Fazemos o possível para ele
          ficar no ar, mas pode haver instabilidade ou mudanças nas funções. Se uma função paga ficar fora do ar por
          muito tempo, avisamos e combinamos uma compensação.
        </p>
      </Card>

      <Card title="Privacidade, mudanças e contato">
        <ul className="list-disc space-y-1.5 pl-5 text-sm">
          <li>
            O que guardamos e como apagar está em{" "}
            <Link href="/privacidade" className="text-gold hover:underline">
              Privacidade
            </Link>
            .
          </li>
          <li>
            Se estes termos mudarem, avisamos no app e pedimos um aceite novo antes da próxima assinatura ou renovação
            com mudança.
          </li>
          <li>
            Vale a lei brasileira. Você pode procurar o Procon ou a Justiça da sua cidade.
            {EMAIL_CONTATO ? (
              <>
                {" "}
                Fale com a gente pelo e-mail{" "}
                <a href={`mailto:${EMAIL_CONTATO}`} className="text-gold hover:underline">
                  {EMAIL_CONTATO}
                </a>
                .
              </>
            ) : null}
          </li>
        </ul>
      </Card>
    </article>
  );
}
