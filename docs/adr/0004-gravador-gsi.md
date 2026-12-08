# ADR 0004: Gravador do Game State Integration (GSI)

- **Data:** 08/12/2026
- **Status:** aceita

## Contexto

A análise de partida depende do replay analisado pela OpenDota. O replay some depois de umas duas semanas, a
análise às vezes demora ou falha, e ele não traz tudo o que o jogador viu (ouro guardado, vida e mana, buyback
disponível, posição a cada segundo). O Dota tem o Game State Integration (GSI), recurso oficial da Valve: o
cliente do jogo manda por HTTP, para um endereço configurado, o estado do jogador durante a partida.

## Decisão

1. **Só gravar.** O gravador recebe as mensagens e grava em disco. Nada é calculado, mostrado ou sugerido
   durante a partida, nem no draft. Toda análise acontece depois do jogo, como no resto do produto (ver ADR 0002,
   item 8 dos termos da Steam).
2. **Roda no computador do jogador.** O GSI só manda para um endereço que o próprio cliente do Dota alcança. Na
   fase 0, o gravador é o próprio back-end com o perfil `gsi`, ouvindo só em `127.0.0.1:4000`. No produto, vira
   um aplicativo leve que acompanha o cliente.
3. **Autenticado por token.** O arquivo de configuração do GSI manda um token em toda mensagem. O gravador
   compara com `GSI_TOKEN` do `.env` (comparação em tempo constante) e recusa o resto com 401. O token nunca é
   gravado.
4. **Só as partidas do jogador.** Mensagens do menu, de partidas assistidas e de outras contas são ignoradas.
5. **Formato.** Uma partida por arquivo, `gsi/<match_id>.jsonl.gz` na raiz do repositório (fora do Git): um
   JSON por linha, na ordem de chegada, com a hora de recebimento. Os campos `previously` e `added` (diferenças
   para a mensagem anterior) ficam de fora. O arquivo é fechado no fim da partida, ao começar outra ou depois de
   10 minutos sem mensagens; reabrir a mesma partida acrescenta outro bloco gzip, e a leitura junta os blocos.
6. **Dados pedidos.** provider, map, player, hero, abilities, items, draft, buildings e events, no máximo duas
   mensagens por segundo (`throttle` 0,5). Com compressão, uma partida de 45 minutos deve ficar em poucos MB.

## Próximos passos

1. Ler a gravação e montar a linha do tempo da partida (ouro, last hits, vida, mortes, itens, posição).
2. Usar a linha do tempo na análise de partida, ao lado do que vem da OpenDota.

## Consequências

- A gravação depende de o jogador deixar o gravador aberto e de a opção `-gamestateintegration` estar nas opções
  de inicialização do Dota.
- As gravações são dados pessoais do jogador: entram na política de privacidade e na tela "seus dados" (Sprint 7)
  quando forem enviadas para o servidor.
