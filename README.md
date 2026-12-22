# Raio-X Coach

Coach pessoal de Dota 2: analisa o histórico público do jogador (heróis, roles, itens, aderência ao meta), indica até 3 focos de melhoria e acompanha a evolução a cada ciclo de treino.

> Projeto não afiliado à Valve. Dota 2 é marca registrada da Valve Corporation.

## Estrutura

```
backend/    Java 21 + Spring Boot 3.5, Maven multi-módulo (core, collector, analysis, coach-ai, api)
frontend/   Next.js + TypeScript (instruções em frontend/README.md)
infra/      docker-compose para desenvolvimento local
docs/adr/   decisões de arquitetura
docs/fase0/ relatórios da fase de validação
```

A organização dos pacotes e as regras de camadas estão em [docs/adr/0001-estrutura-backend.md](docs/adr/0001-estrutura-backend.md).

## Rodando localmente

Pré-requisitos: JDK 21, Docker Desktop, Node 22.

1. Copie `.env.example` para `.env` na raiz e preencha (o `.env` nunca vai para o Git).
2. Suba banco e Redis:
   ```
   docker compose --env-file .env -f infra/docker-compose.yml up -d
   ```
3. Rode a API:
   ```
   cd backend
   ./mvnw -pl api -am spring-boot:run
   ```
   No Windows use `mvnw.cmd`.
4. Teste: <http://localhost:8080/api/v1/ping> deve responder `{"status":"ok", ...}`.
5. Resumo público de um jogador pela OpenDota (account id de 32 bits, o "ID de amigo" do Dota):
   <http://localhost:8080/api/v1/players/34839344/summary>
6. Front-end: em outro terminal, `cd frontend`, `npm install` e `npm run dev` (precisa do Node 22 ou mais novo).
   Abra <http://localhost:3000> e clique em "Entrar com a Steam"; de volta, o painel mostra seu nome.

## API do jogador logado

Depois do login pela Steam (passo 6), no mesmo navegador:

- `GET /api/v1/me/painel`: focos atuais com as metas conferidas, notas por área, último Raio-X e últimas partidas analisadas.
- `GET /api/v1/me/raio-x` e `GET /api/v1/me/raio-x/{id}`: lista e detalhe (números, Markdown, diagnóstico e metas).
- `GET /api/v1/me/partidas/analises` e `GET /api/v1/me/partidas/{matchId}/analise`: partidas analisadas, com o comentário do coach e as notas.
- `PUT /api/v1/me/posicao` com `{"position":"MID"}`: posição principal (`CARRY`, `MID`, `OFFLANE`, `SOFT_SUPPORT`, `HARD_SUPPORT`). Precisa do cabeçalho `X-XSRF-TOKEN` com o valor do cookie `XSRF-TOKEN`.

Pelo navegador também dá para começar as tarefas longas, que rodam em segundo plano (uma por conta de cada vez):

- `POST /api/v1/me/raio-x` com `{"diagnose":true}`: gera um Raio-X com a posição informada e, com `diagnose`, o diagnóstico do coach.
- `POST /api/v1/me/partidas/{matchId}/analise` com `{"comment":true}` (e `"position"` opcional; sem ela vale a posição principal): analisa a partida.
- As duas respondem `202` com o job. `GET /api/v1/jobs/{id}` mostra o andamento (`QUEUED`, `RUNNING`, `DONE` ou `FAILED`), o passo atual, a mensagem final e o `resultId` (id do Raio-X ou da partida). `GET /api/v1/me/jobs` lista os últimos.
- `GET /api/v1/me/uso-ia`: quantas vezes o coach foi usado hoje. O limite diário por conta é `AI_DAILY_LIMIT` no `.env` (padrão 5); acima dele a API responde `429`. Sem a chave da IA, os pedidos com coach respondem `503` antes de gastar qualquer coisa.

Os comandos de linha de comando usam os mesmos serviços e não contam no limite.

O contrato OpenAPI fica em <http://localhost:8080/v3/api-docs>; o front gera os tipos a partir dele.

## Raio-X do perfil (linha de comando)

Gera um relatório em Markdown com heróis, funções, rotas, fundamentos, itens e aderência ao meta de uma conta,
usando só dados públicos da OpenDota. Cada Raio-X fica guardado no Postgres, que é a base do acompanhamento de
evolução; então suba o banco antes (passo 2 de "Rodando localmente"). Na pasta `backend`:

```
./mvnw -pl api -am spring-boot:run "-Dspring-boot.run.arguments=--spring.main.web-application-type=none --dota2coach.raio-x.account-id=34839344 --dota2coach.raio-x.position=mid"
```

O relatório sai em `docs/fase0/raio-x-34839344.md`. Opções extras, no mesmo `arguments`:

- `--dota2coach.raio-x.output=caminho.md`: outro arquivo de saída (relativo a `backend/api`).
- `--dota2coach.raio-x.position=...`: sua posição principal: `carry`, `mid`, `offlane`, `soft-support` (4) ou
  `hard-support` (5). O coach analisa tudo pelo que se espera dessa posição; sem ela, o relatório avisa que não foi informada.
- `--dota2coach.raio-x.diagnose=true`: logo depois do Raio-X, gera o diagnóstico do coach com o Claude
  (precisa de `ANTHROPIC_API_KEY` no `.env`; custa cerca de US$ 0,11). O texto sai em `docs/fase0/diagnostico-<id>.md`
  e também fica no banco, ligado ao Raio-X.
- `--dota2coach.raio-x.parse-limit=0`: não pedir análise de replays (padrão: até 20 partidas recentes).

A partir do segundo Raio-X da conta, o relatório abre com **Evolução desde o último Raio-X**: quantas partidas
novas entraram, e uma tabela de antes e agora com taxa de vitória, fundamentos das últimas 20, last hits e denies
aos 10 min, mortes por fase, tempo morto e as médias dos heróis mais jogados, cada linha marcada como melhorou,
igual (diferença dentro de 5%) ou piorou. Com `diagnose=true`, o diagnóstico anterior vai junto para o coach, que
abre com "Como foram seus focos", meta por meta, e diz quais focos manteve e quais trocou.

O diagnóstico também devolve cada foco com uma **meta numérica** (por exemplo, last hits aos 10 min com o
Sniper ≥ 45, ou mortes de 10 a 20 min ≤ 1,8). O app guarda essas metas (tabela `focus_goal`, migração V3) com o
valor de partida calculado no próprio Raio-X, e confere sozinho: o próximo Raio-X traz **Metas do último
diagnóstico** (atingiu, avançou, igual ou piorou) e cada análise de partida traz **Seus focos nesta partida**
(atingiu ou não; meta de outro herói não se aplica).

As **notas por área** (Rota, Lutas, Itens, Visão, Sobrevivência) de cada comentário de partida também ficam
guardadas (tabela `match_area_score`, migração V4). O Raio-X mostra **Notas por área das partidas revisadas** e a
análise de partida mostra **Suas notas por área nas partidas anteriores**: média das últimas 10 partidas, das 10
anteriores e as últimas notas. Rodar a mesma partida de novo não conta duas vezes: vale a nota mais recente.

O Raio-X também traz **Seus padrões**, calculados sobre as partidas recentes: contra quais heróis inimigos você
mais perde e mais vence (das suas últimas 100 partidas, só heróis com 5 ou mais partidas contra), e sua vitória e
mortes por duração da partida, por ordem na sessão (partidas com menos de 60 min de intervalo contam como a mesma
sessão), por horário de início (no fuso de `dota2coach.raio-x.zone`) e logo depois de vencer ou perder. A análise de
partida usa o último Raio-X para mostrar **Seu histórico contra estes adversários**. O coach cita o tamanho da
amostra e só transforma em foco um padrão bem sustentado.

A seção **Meta do patch** mostra o patch atual e, para a posição informada, os heróis com maior vitória na sua
faixa (com presença em 3% ou mais das partidas) e a vitória deles na rota (rota segura, meio ou difícil, de
`/scenarios/laneRoles`; nos suportes entram os heróis com a função oficial Support). Também mostra como estão no
patch os heróis do seu pool recente e sugere até 4 **heróis para treinar no seu pool**: heróis da sua posição que
você quase não jogou, que vencem 50% ou mais na sua faixa, com pontos extras por terem funções parecidas com um
herói em que você vai bem e por irem bem contra os 3 inimigos que mais vencem você. É preparação fora das
partidas, nunca sugestão de pick no draft.

Na primeira execução o comando pede à OpenDota a análise dos replays recentes ainda não analisados. Rode de novo
uns 15 minutos depois para que rotas e itens dessas partidas entrem no relatório.

## Análise de uma partida (linha de comando)

Analisa uma partida escolhida: fase de rotas contra o adversário da sua rota, mortes (quando e para quem), tempo
dos itens principais, wards e ouro do time, comparando com o seu padrão no último Raio-X salvo. A seção
"Contexto da partida" mostra os dois times: ordem dos picks (quando a OpenDota informa), dano físico, mágico e puro
que cada time causou, funções dos heróis, seu herói contra cada adversário e a força de cada time por duração. Com o replay analisado, o relatório
também traz a linha do tempo de objetivos (torres, barracks, Roshan, first blood) e as lutas que mais mexeram no
ouro, com quem morreu e se você estava nelas, e os itens principais dos dez jogadores, com os itens populares de
cada herói que ficaram de fora. O draft mostra a posição de cada jogador: a sua é a informada, e a dos outros
é estimada pela rota e pelo patrimônio. Os seus itens e os do adversário direto (o da posição que você
enfrenta) são comparados com o tempo em que o herói costuma terminá-los. Também saem de quem veio o dano que
você recebeu, o uso de itens e habilidades, de onde veio seu ouro e XP, visão e mapa (wards destruídas, runas,
stacks) e os momentos para rever no replay. Precisa do banco no ar. Na pasta `backend`:

```
./mvnw -pl api -am spring-boot:run "-Dspring-boot.run.arguments=--spring.main.web-application-type=none --dota2coach.partida.match-id=9083198111 --dota2coach.partida.account-id=34839344 --dota2coach.partida.position=mid"
```

A **Revisão do draft** (depois da partida, para aprender para os próximos drafts) compara a vitória média do seu
herói contra os 5 adversários, em partidas públicas recentes, com a de até 4 outros heróis do seu pool (3 ou mais
partidas no último Raio-X), também só contra os adversários já escolhidos quando você escolheu, e aponta o que
faltou em cada composição (iniciação, controle, linha de frente, dano concentrado num tipo).

O relatório sai em `docs/fase0/partida-<match-id>.md` (`--dota2coach.partida.output=...` muda o arquivo). O id
da partida aparece no histórico do cliente do Dota, no Dotabuff e na OpenDota. Se o replay ainda não foi
analisado, o comando pede a análise à OpenDota e o relatório sai só com o resumo: rode de novo uns 15 minutos
depois.

Cada análise fica guardada no Postgres. Com `--dota2coach.partida.comment=true`, o coach (Claude) comenta a
partida e diz se ela avançou nos focos do seu último diagnóstico. O comentário sai em
`docs/fase0/comentario-partida-<match-id>.md` e também fica no banco. Precisa de `ANTHROPIC_API_KEY` no `.env`, e
só roda com o replay analisado.

## Gravador do GSI (durante as partidas)

Grava o que o Dota manda pelo Game State Integration durante as suas partidas, para a análise depois do jogo.
Só grava: nada aparece nem é sugerido durante a partida (ver `docs/adr/0004-gravador-gsi.md`).

A página **Gravação** do site mostra o passo a passo, baixa o arquivo de configuração já com o token e mostra
se o gravador está aberto e gravando.

Uma vez só:

1. No `.env`, preencha `GSI_TOKEN` com um valor aleatório longo (no PowerShell: `[guid]::NewGuid()`).
2. Copie `infra/gsi/gamestate_integration_dota2coach.cfg.example` para
   `...\steamapps\common\dota 2 beta\game\dota\cfg\gamestate_integration\gamestate_integration_dota2coach.cfg`
   (crie a pasta `gamestate_integration` se não existir) e troque o texto do token pelo mesmo valor do `.env`.
3. Na Steam, em Dota 2 > Propriedades > Opções de inicialização, acrescente `-gamestateintegration`.

Antes de jogar, com o banco no ar, na pasta `backend`:

```
./mvnw -pl api -am spring-boot:run "-Dspring-boot.run.profiles=gsi" "-Dspring-boot.run.arguments=--dota2coach.gsi.account-id=34839344"
```

Deixe a janela aberta enquanto joga. Cada partida vira `gsi/<match-id>.jsonl.gz` na raiz do repositório (fora do
Git). O log mostra "GSI: gravando a partida ..." quando a partida começa e "... fechada" no fim.

Depois, a análise da partida (abaixo) acha a gravação sozinha e acrescenta a seção **Da sua gravação (GSI)**:
ouro na mão e last hits por minuto em cada fase, tempo com 2000 de ouro ou mais parado, minutos sem last hit,
cada morte com a região aproximada do mapa, ouro na mão e buyback, e o segundo em que cada item ficou pronto. Essa
seção sai mesmo sem o replay analisado. `--dota2coach.partida.gsi-dir=...` muda a pasta das gravações.

## App de gravação (para os jogadores)

O app `backend/recorder-app` fica perto do relógio do Windows, grava as partidas pelo GSI e envia cada uma ao
servidor quando termina (ver `docs/adr/0005-app-de-gravacao.md`). Nada aparece durante a partida. Ele acha a pasta
do Dota sozinho e grava o arquivo de configuração do GSI; o jogador só conecta a conta com um código e coloca
`-gamestateintegration` nas opções de inicialização.

Para testar sem instalador, com o back-end no ar (e sem o gravador do perfil `gsi` aberto, que usa a mesma porta):

```
java -jar recorder-app/target/dota2coach-gravador.jar
```

Para gerar o .exe (pasta pronta para zipar) ou o instalador .msi (precisa do WiX Toolset), na pasta `backend`:

```
.\recorder-app\empacotar.ps1
.\recorder-app\empacotar.ps1 -Msi
```

Para os jogadores, gere com os endereços de produção (sem eles, o app aponta para `localhost`):

```
.\recorder-app\empacotar.ps1 -Msi -Servidor https://api.SEU-DOMINIO -Site https://SEU-DOMINIO
```

A configuração e o log ficam em `%APPDATA%\Dota2Coach` (`gravador.json` e `gravador.log`). Para apontar para outro
servidor, mude `serverUrl` e `siteUrl` no `gravador.json`.

## Comparativo de IA (linha de comando)

Manda o Raio-X de uma conta para cada modelo configurado e salva os textos às cegas, para você dar notas antes
de saber qual modelo escreveu cada um. Precisa do Raio-X já gerado (seção acima).

1. No `.env` da raiz, preencha `ANTHROPIC_API_KEY` (<https://console.anthropic.com>) e `GROQ_API_KEY`
   (grátis em <https://console.groq.com/keys>). Modelo sem chave fica de fora do comparativo.
2. Na pasta `backend`:
   ```
   ./mvnw -pl api -am spring-boot:run "-Dspring-boot.run.arguments=--spring.main.web-application-type=none --dota2coach.coach.account-id=34839344"
   ```
3. Leia `docs/fase0/comparativo-ia-34839344.md`, preencha a tabela de notas e só depois abra
   `docs/fase0/gabarito-ia-34839344.md`, que mostra o modelo, o tempo, os tokens e o custo de cada texto.

Modelos padrão: Claude Opus 5.5 (cerca de US$ 0,05 a 0,10 por relatório) e gpt-oss-120b pela Groq (grátis; o Llama 3.3 70B foi desligado pela Groq em agosto de 2026).
Para incluir um modelo local no Ollama, acrescente `--dota2coach.coach.providers.qwen-7b-local.enabled=true`.

## Produção

O site, a API e o banco rodam num VPS com Docker, HTTPS automático e backup diário. O passo a passo
está em [docs/producao.md](docs/producao.md).

## Testes

```
cd backend
./mvnw verify
```

## Fluxo de trabalho

Uma branch por tarefa, pull request pequeno, CI verde e aprovação antes do merge na `main`.
