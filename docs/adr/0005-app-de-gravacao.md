# ADR 0005: App de gravação no computador do jogador

- **Data:** 15/12/2026
- **Status:** aceita

## Contexto

O GSI só manda dados para um endereço que o cliente do Dota alcança, ou seja, o próprio computador do jogador
(ADR 0004). Na fase 0, o gravador era o back-end rodando com o perfil `gsi`, o que só serve para o desenvolvedor.
Para os clientes, é preciso um app leve que grave no computador e envie para o servidor.

## Decisão

1. **App em Java 21**, a mesma linguagem do back-end, reaproveitando o `GsiRecorder`. Fica perto do relógio do
   Windows, abre com o Windows e é distribuído com instalador (jpackage).
2. **Pareamento por código.** O app pede um código (`POST /api/v1/gravador/pareamento`), o jogador digita no site
   logado (`POST /api/v1/gravacao/parear`) e o app busca o token uma única vez pelo id do pedido, que só ele
   conhece. O código vale 10 minutos e não usa letras e números que se confundem.
3. **Token do app.** 32 bytes aleatórios, enviados como `Authorization: Bearer`. O banco guarda só o SHA-256. O
   jogador vê e desconecta os aparelhos no site.
4. **Envio depois da partida.** O app manda a gravação inteira quando a partida termina
   (`PUT /api/v1/gravador/partidas/{id}`, gzip, até 30 MB). O servidor só aceita se alguma mensagem for daquela
   partida e daquela conta. As gravações ficam em `<pasta das gravações>/<conta>/<partida>.jsonl.gz`.
5. **Sinal de vida** a cada 30 s (`POST /api/v1/gravador/sinal`), com "Dota conectado" e a partida que está sendo
   gravada, para a página mostrar a situação e o botão Testar. Nada disso é mostrado durante a partida dentro
   do jogo.
6. **Modo desenvolvedor.** O gravador local (perfil `gsi`) continua funcionando; a análise usa primeiro a gravação
   enviada pelo app e, sem ela, a da pasta local.

## Consequências

- As gravações passam a ser dados pessoais guardados no servidor: entram na política de privacidade e na tela
  "seus dados", com opção de apagar.
- O instalador precisa de assinatura de código antes do lançamento pago, para o Windows não alertar.
