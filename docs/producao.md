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

Os backups ficam no próprio VPS. Para não perder tudo se o servidor sumir, copie a pasta `backups` de
vez em quando para fora (ou ative o backup/snapshot do provedor do VPS). As gravações das partidas
ficam no volume Docker `gravacoes` e não entram no `pg_dump`; o snapshot do provedor cobre as duas coisas.
