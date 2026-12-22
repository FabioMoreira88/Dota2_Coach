# Produção num VPS

Tudo roda num único servidor com Docker:

| Serviço    | O que faz                                                                  |
|------------|----------------------------------------------------------------------------|
| `caddy`    | HTTPS automático (Let's Encrypt), recebe tudo nas portas 80 e 443          |
| `web`      | o site (Next.js)                                                           |
| `api`      | a API (Spring Boot); recebe `/api/*` do site, do login da Steam e do gravador |
| `postgres` | o banco                                                                    |
| `backup`   | um `pg_dump` por dia em `/opt/dota2coach/backups` (guarda 14 dias)         |

O instalador do app de gravação fica em `https://<domínio>/downloads/Dota2CoachGravador.msi`.

Os arquivos estão em [`infra/producao`](../infra/producao). As imagens são geradas pelo GitHub Actions
e o servidor só baixa e sobe: ele não compila nada.

> Nenhuma senha ou chave vai para o Git ou para o chat. Elas ficam só no `.env` do servidor e nos
> *secrets* do GitHub.

## 1. Contratar o servidor e o domínio

- **VPS**: Ubuntu 24.04, 2 vCPU, **4 GB de RAM**, 40 GB de disco ou mais.
- **Domínio**: registre no [registro.br](https://registro.br) (ou outro). No painel de DNS, crie dois
  registros **A** apontando para o IP do VPS: `@` (o domínio puro) e `www`.

## 2. Preparar o servidor (uma vez)

Entre no servidor pelo PowerShell (`ssh root@IP_DO_VPS`) e rode:

```bash
# Docker
curl -fsSL https://get.docker.com | sh

# Usuário só para o deploy, sem senha (entra só com a chave SSH)
adduser --disabled-password --gecos "" deploy
usermod -aG docker deploy
mkdir -p /opt/dota2coach/downloads /opt/dota2coach/backups
chown -R deploy:deploy /opt/dota2coach

# Firewall: só SSH e o site
ufw allow OpenSSH && ufw allow 80 && ufw allow 443 && ufw --force enable
```

## 3. Criar o `.env` de produção (no servidor)

Copie o conteúdo de [`infra/producao/.env.producao.example`](../infra/producao/.env.producao.example)
para `/opt/dota2coach/.env` e preencha **lá no servidor**:

```bash
nano /opt/dota2coach/.env        # cole, preencha e salve (Ctrl+O, Enter, Ctrl+X)
chown deploy:deploy /opt/dota2coach/.env && chmod 600 /opt/dota2coach/.env
```

- `DOMINIO`: o domínio sem `https://`, ex.: `dota2coach.com.br`.
- `POSTGRES_PASSWORD`: gere com `openssl rand -base64 32`.
- `STEAM_API_KEY`: crie uma chave em <https://steamcommunity.com/dev/apikey> informando o domínio de produção.

## 4. Chave SSH do deploy (no seu PC)

No PowerShell:

```powershell
ssh-keygen -t ed25519 -f $HOME\.ssh\dota2coach_deploy -N '""'
Get-Content $HOME\.ssh\dota2coach_deploy.pub      # chave pública: vai para o servidor
```

No servidor, cole a chave **pública** para o usuário `deploy`:

```bash
mkdir -p /home/deploy/.ssh
nano /home/deploy/.ssh/authorized_keys           # cole a linha que começa com ssh-ed25519
chown -R deploy:deploy /home/deploy/.ssh && chmod 700 /home/deploy/.ssh && chmod 600 /home/deploy/.ssh/authorized_keys
```

## 5. Configurar o GitHub (uma vez)

Em **Settings > Secrets and variables > Actions** do repositório:

| Tipo     | Nome            | Valor                                                                 |
|----------|-----------------|-----------------------------------------------------------------------|
| Secret   | `VPS_HOST`      | o IP do VPS                                                           |
| Secret   | `VPS_USUARIO`   | `deploy`                                                              |
| Secret   | `VPS_CHAVE_SSH` | o conteúdo de `$HOME\.ssh\dota2coach_deploy` (a chave **privada**)    |
| Variable | `DOMINIO`       | o domínio, ex.: `dota2coach.com.br`                                   |

Para assinar o instalador (depois de comprar o certificado): secrets `CERTIFICADO_PFX`
(o `.pfx` em base64: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("cert.pfx"))`) e
`CERTIFICADO_SENHA`. Sem eles, o instalador sai sem assinatura e o Windows mostra o aviso do SmartScreen.

## 6. Publicar

Na aba **Actions** do GitHub:

1. **Deploy produção > Run workflow**: gera as imagens do site e da API e sobe no servidor.
   Na primeira vez o Caddy pede o certificado HTTPS; em um ou dois minutos `https://<domínio>` abre.
2. **Instalador do gravador > Run workflow**: gera o `.msi` já apontando para o domínio de produção,
   assina (se houver certificado) e publica em `https://<domínio>/downloads/Dota2CoachGravador.msi`.

Para cada versão nova, mescle os PRs e rode o **Deploy produção** de novo. O instalador só precisa ser
gerado de novo quando o app de gravação mudar.

## 7. Endurecer o servidor (antes de abrir aos usuários)

Faça isso **depois** de conseguir entrar no servidor com uma chave SSH, senão você pode ficar trancado
para fora. A ideia é: ninguém entra como `root` e ninguém entra com senha, só com chave.

**No seu PC (PowerShell)**, crie a sua chave pessoal de administrador (diferente da chave do deploy):

```powershell
ssh-keygen -t ed25519 -f $HOME\.ssh\dota2coach_admin
Get-Content $HOME\.ssh\dota2coach_admin.pub      # chave pública: vai para o servidor
```

**No servidor, ainda como `root`**, crie o seu usuário administrador e cole a chave pública:

```bash
adduser --gecos "" admin                          # escolha uma senha forte: ela vale só para o sudo
usermod -aG sudo admin
mkdir -p /home/admin/.ssh
nano /home/admin/.ssh/authorized_keys             # cole a linha que começa com ssh-ed25519
chown -R admin:admin /home/admin/.ssh && chmod 700 /home/admin/.ssh && chmod 600 /home/admin/.ssh/authorized_keys
```

**Abra um segundo PowerShell** e confira que entra com a chave, sem fechar o primeiro:

```powershell
ssh -i $HOME\.ssh\dota2coach_admin admin@IP_DO_VPS
sudo whoami                                       # deve responder root
```

Só depois disso, **no servidor**, desligue o login de `root` e o login por senha, e ligue as atualizações
de segurança automáticas e o bloqueio de quem erra a senha muitas vezes:

```bash
sudo tee /etc/ssh/sshd_config.d/99-dota2coach.conf > /dev/null <<'CONF'
PermitRootLogin no
PasswordAuthentication no
KbdInteractiveAuthentication no
CONF
sudo sshd -t && sudo systemctl restart ssh        # o sshd -t confere o arquivo antes de reiniciar

sudo apt update && sudo apt install -y unattended-upgrades fail2ban
sudo dpkg-reconfigure -plow unattended-upgrades    # responda "Yes"
sudo systemctl enable --now fail2ban               # já vem protegendo o SSH
```

Confira de novo, num terceiro PowerShell, que `ssh -i $HOME\.ssh\dota2coach_admin admin@IP_DO_VPS` ainda entra
e que `ssh root@IP_DO_VPS` é recusado.

Também vale:

- **Limite de gasto da IA**: no console da Anthropic, em *Billing*, defina um limite mensal. O app já tem o
  limite por conta (`AI_DAILY_LIMIT`) e o teto do app inteiro por dia (`AI_GLOBAL_DAILY_LIMIT`), mas o limite no
  console é a última barreira.
- **Portas**: o Docker abre portas por fora do `ufw`. Por isso, no `docker-compose.yml` de produção, só o Caddy
  publica portas (80 e 443). Não acrescente `ports:` no banco nem na API.
- **Backup fora do servidor**: o backup diário fica em `/opt/dota2coach/backups`, no mesmo VPS. Se o servidor
  se perder, o backup vai junto. Copie de tempos em tempos para outro lugar (veja "Dia a dia no servidor").

## Dia a dia no servidor

```bash
cd /opt/dota2coach
docker compose --env-file .env ps                 # o que está rodando
docker compose --env-file .env logs -f api        # logs da API (Ctrl+C sai)
docker compose --env-file .env restart api        # reinicia a API (ex.: depois de mudar o .env)
ls -lh backups                                    # backups do banco
```

### Restaurar um backup

```bash
cd /opt/dota2coach
docker compose --env-file .env stop api
gunzip -c backups/dota2coach-AAAA-MM-DD_HHMM.sql.gz | \
  docker compose --env-file .env exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
docker compose --env-file .env start api
```

Os backups ficam no próprio VPS e, com o passo abaixo, também numa cópia criptografada fora dele. As gravações
das partidas ficam no volume Docker `gravacoes` e não entram no `pg_dump`; o snapshot do provedor do VPS cobre
as duas coisas.

### Backup fora do servidor

O contêiner `backup-fora` manda, a cada 6 horas, os backups novos para um armazenamento compatível com S3, e lá
apaga os com mais de 30 dias. Antes de sair do servidor, nomes e conteúdo são criptografados com a
`BACKUP_FORA_SENHA`. Ele fica parado até você preencher o `.env`.

**Cloudflare R2** (10 GB grátis, sem custo para baixar):

1. Em <https://dash.cloudflare.com>, abra **R2 Object Storage** e crie um bucket, ex.: `dota2coach-backup`.
2. Em **R2 > Manage API tokens**, crie um token com permissão **Object Read & Write** só para esse bucket.
3. A Cloudflare mostra o *Access Key ID*, o *Secret Access Key* e o endpoint
   (`https://<id da conta>.r2.cloudflarestorage.com`). Copie direto para o `.env` do servidor, não para o chat.

**Backblaze B2**: crie um bucket privado e uma *Application Key* só para ele. O endpoint é o *S3 Endpoint* do
bucket, com `https://` na frente.

No servidor:

```bash
openssl rand -base64 32                           # gera a BACKUP_FORA_SENHA
nano /opt/dota2coach/.env                         # preencha BACKUP_FORA_ENDPOINT, _BUCKET, _CHAVE_ID,
                                                  # _CHAVE_SECRETA e _SENHA
cd /opt/dota2coach
docker compose --env-file .env up -d backup-fora
docker compose --env-file .env logs -f backup-fora  # deve aparecer "backup fora do VPS ok"
```

**Guarde a `BACKUP_FORA_SENHA` também fora do servidor**, por exemplo num gerenciador de senhas. Sem ela, as
cópias não abrem.

Para restaurar uma cópia de fora, num servidor novo com o `.env` preenchido:

```bash
cd /opt/dota2coach
docker compose --env-file .env run --rm --entrypoint sh -v "$PWD/backups:/restaurar" backup-fora -c \
  'export RCLONE_CONFIG_NUVEM_TYPE=s3 RCLONE_CONFIG_NUVEM_PROVIDER=Other RCLONE_CONFIG_NUVEM_REGION=auto \
     RCLONE_CONFIG_NUVEM_ENDPOINT="$BACKUP_FORA_ENDPOINT" RCLONE_CONFIG_NUVEM_ACCESS_KEY_ID="$BACKUP_FORA_CHAVE_ID" \
     RCLONE_CONFIG_NUVEM_SECRET_ACCESS_KEY="$BACKUP_FORA_CHAVE_SECRETA" RCLONE_CONFIG_COFRE_TYPE=crypt \
     RCLONE_CONFIG_COFRE_REMOTE="nuvem:$BACKUP_FORA_BUCKET/dota2coach" \
     RCLONE_CONFIG_COFRE_PASSWORD="$(rclone obscure "$BACKUP_FORA_SENHA")"; rclone ls cofre: && rclone copy cofre: /restaurar'
```

Depois siga "Restaurar um backup" acima com o arquivo que chegou em `backups`.

## Contagem de visitas (Umami)

Conta visitas, páginas e de onde vieram (links `?ref=` e `?utm_source=`), sem cookies e sem identificar ninguém.
Roda no próprio servidor, no mesmo Postgres. É opcional: sem `UMAMI_SITE_ID` nada é carregado.

1. No `.env` do servidor, gere o segredo: `UMAMI_APP_SECRET=` com `openssl rand -base64 32`.
2. Crie o banco e suba o Umami:

   ```bash
   cd /opt/dota2coach
   docker compose exec postgres createdb -U dota2coach umami
   docker compose --profile estatisticas up -d umami
   ```

3. No seu PC, abra um túnel e entre no painel (usuário `admin`, senha `umami`; **troque a senha na hora**):

   ```bash
   ssh -L 3001:127.0.0.1:3001 deploy@SEU_SERVIDOR
   # e abra http://localhost:3001
   ```

4. Em *Settings > Websites > Add website*, cadastre o domínio, copie o *Website ID* para `UMAMI_SITE_ID` no
   `.env` e reinicie o site: `docker compose up -d web`.

Links de divulgação: termine o endereço com `?ref=codigo` (letras minúsculas, números, `-` e `_`), por exemplo
`https://SEU_DOMINIO/?ref=twitch-fulano`. O Umami mostra as visitas por código e a página `/admin` mostra as
assinaturas pagas por código. O backup diário cobre só o banco do app; o do Umami não é copiado (são só
contagens).

