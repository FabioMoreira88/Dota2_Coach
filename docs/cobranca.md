# Cobrança do Pro (Stripe)

O app vende o Pro por assinatura com renovação automática. Quem cobra, guarda o cartão, manda recibos e
lembretes e deixa o jogador cancelar é a **Stripe**. O app só abre as páginas da Stripe e recebe os avisos
(webhook) para saber o plano de cada conta.

Enquanto `STRIPE_SECRET_KEY`, `STRIPE_WEBHOOK_SECRET` e `STRIPE_PRECO_PRO_MENSAL` estiverem vazios, a
cobrança fica desligada: a página **Minha assinatura** avisa que o Pro ainda não abriu e ninguém é cobrado.

## Como funciona

1. Em `/assinatura`, o jogador confirma que tem 18 anos ou mais e aceita os [Termos de uso](/termos) (uma vez
   por versão; fica gravado em `aceite_termos` com a data) e escolhe Pro mensal ou anual. O backend cria uma sessão de pagamento na Stripe
   (`POST /api/v1/me/assinatura/checkout`) e o navegador vai para a página da Stripe.
2. Depois de pagar, a Stripe devolve o jogador para `/assinatura?pagamento=ok` e avisa o backend em
   `POST /api/v1/stripe/webhook`. A página confere a cada 3 segundos até o Pro aparecer.
3. Cada aviso é conferido pela assinatura `Stripe-Signature` (HMAC-SHA256 com o segredo do webhook, até
   5 minutos de atraso). O backend não confia no conteúdo do aviso: busca a assinatura na Stripe e grava o
   estado atual. Avisos repetidos ou fora de ordem não estragam nada.
4. "Gerenciar assinatura" abre o portal da Stripe (`POST /api/v1/me/assinatura/portal`): trocar o cartão,
   ver as faturas e cancelar a renovação.
5. Excluir a conta em Privacidade cancela a assinatura na Stripe na hora, antes de apagar os dados.
6. **Direito de arrependimento (7 dias):** até 7 dias depois do primeiro pagamento, a página mostra "Desistir
   e receber o valor de volta" (`POST /api/v1/me/assinatura/reembolso`). O backend cancela a assinatura na
   hora e devolve a última cobrança inteira (`/v1/refunds`). A taxa da Stripe não volta.
7. **Primeira semana:** nesses mesmos 7 dias o coach libera até 1 diagnóstico e 4 comentários, contados desde
   o pagamento (o que foi usado no Grátis antes não entra). Depois vale o limite do mês. Ajuste em
   `dota2coach.planos.primeira-semana`. O Pro dado à mão não tem primeira semana.

| Situação na Stripe | No app | Plano que vale |
| --- | --- | --- |
| `active`, `trialing` | ATIVA | Pro (ou Fundador) até o fim do período, e renova |
| `active` com renovação cancelada | CANCELADA | Pro até o fim do período, depois Grátis |
| `past_due`, `unpaid` | PAGAMENTO_PENDENTE | Pro até 3 dias depois do fim do período (`carencia-dias`) |
| `canceled`, `incomplete_expired` | ENCERRADA | Grátis |
| `incomplete` (primeiro pagamento não terminou) | nada muda | Grátis |

## Configurar a Stripe (uma vez, primeiro no modo de teste)

Faça tudo no **modo de teste** e repita no modo real no lançamento. As chaves nunca vão para o chat nem para o
Git: ficam só no `.env` do seu PC (teste) e no `.env` do servidor (real).

1. **Conta:** crie em <https://dashboard.stripe.com/register>, com o CNPJ ou CPF, e ative Cartão e Pix em
   *Settings > Payment methods*.
2. **Produto e preços:** em *Product catalog > Add product*, crie "Raio-X Coach Pro" com três preços
   recorrentes em BRL:
   - R$ 19,90 por mês → copie o id (`price_...`) para `STRIPE_PRECO_PRO_MENSAL`;
   - R$ 199 por ano → `STRIPE_PRECO_PRO_ANUAL`;
   - Fundador R$ 14,90 por mês → `STRIPE_PRECO_FUNDADOR`. Aparece em Minha assinatura enquanto houver vaga
     (`FUNDADOR_VAGAS`, padrão 100). Cada assinatura de Fundador que não acabou ocupa uma vaga; quem sai libera.
3. **Chave secreta:** em *Developers > API keys*, crie uma *restricted key* com escrita em Checkout Sessions,
   Customer portal, Subscriptions e Refunds, e leitura em Charges e Prices. Vai em `STRIPE_SECRET_KEY`.
4. **Webhook:** em *Developers > Webhooks > Add endpoint*:
   - URL: `https://SEU_DOMINIO/api/v1/stripe/webhook`;
   - eventos: `checkout.session.completed`, `customer.subscription.created`,
     `customer.subscription.updated`, `customer.subscription.deleted`;
   - copie o *Signing secret* (`whsec_...`) para `STRIPE_WEBHOOK_SECRET`.
5. **Portal do cliente:** em *Settings > Billing > Customer portal*, ligue: atualizar forma de pagamento, ver
   faturas, cancelar assinatura (**no fim do período**). Deixe desligado trocar de plano por enquanto.
6. **E-mails da Stripe** (*Settings > Customer emails*): ligue recibos de pagamento, aviso de cartão
   recusado e lembrete antes da renovação (7 dias para o anual). Isso cobre a lei: o jogador sabe antes de
   ser cobrado de novo.
7. **Recuperar pagamentos** (*Settings > Billing > Subscriptions and emails*): tentativas automáticas por até
   2 semanas e, no fim, cancelar a assinatura. O app dá 3 dias de Pro durante as tentativas.

## Administração (/admin)

Coloque o seu account id da Steam em `ADMIN_ACCOUNT_IDS` (vários separados por vírgula). Na página `/admin`:

- números do lançamento: Pro e Fundador valendo, vagas de Fundador livres e reembolsos dos últimos 30 dias;
- **plano dado à mão**: Pro ou Fundador por 1 a 400 dias, para testes, parceiros e compensação. Não cobra, não
  renova e não tem primeira semana limitada. Quem paga pela Stripe não muda por aqui: para compensar, use um
  cupom da Stripe (*Product catalog > Coupons*; o pagamento já aceita códigos promocionais).

Quem não está na lista recebe 403 em todas as rotas `/api/v1/admin`.

A página também tem a caixa de entrada do **Fale conosco**: mensagens novas primeiro, com o prazo de 5 dias
para responder (Decreto 7.962/2013) à vista.

## Avisos no Telegram

O servidor manda uma mensagem para o seu Telegram quando alguém assina, cancela a renovação, tem o pagamento
recusado, desiste nos 7 dias ou escreve no Fale conosco. A mensagem só traz o account id da conta, sem nome
nem e-mail.

1. No Telegram, abra uma conversa com **@BotFather**, mande `/newbot` e escolha um nome (por exemplo
   "Raio-X Avisos"). Ele responde com o **token** do robô.
2. Abra a conversa com o seu robô novo e mande qualquer mensagem (um "oi").
3. No navegador, abra `https://api.telegram.org/bot<TOKEN>/getUpdates` trocando `<TOKEN>` pelo token. Procure
   `"chat":{"id":` na resposta: esse número é o **chat id**.
4. No `.env` do servidor, preencha `TELEGRAM_BOT_TOKEN` e `TELEGRAM_CHAT_ID` e reinicie a API
   (`docker compose up -d api`).

O token fica só no `.env` do servidor: não mande para ninguém. Sem os dois valores, nada é enviado. Se o
Telegram estiver fora do ar, o aviso se perde (fica só no log), mas a assinatura e a mensagem são salvas
normalmente.

## Testar no PC

Com as chaves de teste no `.env` da raiz:

```powershell
# Terminal 1: repassa os avisos da Stripe para o backend local e mostra o whsec_ deste teste
stripe listen --forward-to localhost:8080/api/v1/stripe/webhook
```

Abra `http://localhost:3000/assinatura`, assine com o cartão de teste `4242 4242 4242 4242` (qualquer data
futura e CVC) e veja o plano virar Pro. Cartão recusado: `4000 0000 0000 0341`. Para ver a renovação e a
falha de pagamento sem esperar um mês, use os *Test clocks* do painel da Stripe.

## Produção

No `.env` do servidor, preencha as cinco variáveis `STRIPE_*` com os valores do **modo real** e publique de
novo (Actions > Deploy). Confira em *Developers > Webhooks* que o endpoint recebe os avisos com resposta 200.

Antes de cobrar de verdade: termos de uso (`frontend/src/components/termos/Termos.tsx`) e direito de
arrependimento revisados pelo advogado, e quem vende preenchido no `.env` do servidor (`VENDEDOR_NOME`, `VENDEDOR_DOCUMENTO` e `VENDEDOR_EMAIL`). Esses
dados aparecem no rodapé, nos termos e na privacidade, como pede o Decreto 7.962/2013.
Mudou o texto dos termos, suba a versão nos dois lugares (`TERMOS_VERSAO` no site e `TermosService.VERSAO` no
backend): todo mundo aceita de novo antes de assinar.
