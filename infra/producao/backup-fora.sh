#!/bin/sh
# Cópia do backup do banco fora do VPS: roda dentro do contêiner "backup-fora" do docker compose de produção.
# A cada 6 horas manda os arquivos novos de /backups para um armazenamento compatível com S3 (Cloudflare R2 ou
# Backblaze B2), criptografados pelo rclone com a BACKUP_FORA_SENHA, e apaga lá os com mais de BACKUP_FORA_DIAS dias.
# Sem BACKUP_FORA_BUCKET no .env, fica parado sem fazer nada.
set -eu

if [ -z "${BACKUP_FORA_BUCKET:-}" ]; then
    echo "backup fora do VPS desligado: preencha BACKUP_FORA_* no .env para ligar"
    exec sleep infinity
fi
for v in BACKUP_FORA_ENDPOINT BACKUP_FORA_CHAVE_ID BACKUP_FORA_CHAVE_SECRETA BACKUP_FORA_SENHA; do
    eval "valor=\${$v:-}"
    if [ -z "$valor" ]; then
        echo "backup fora do VPS: falta $v no .env" >&2
        exec sleep infinity
    fi
done

# Os dois "remotes" do rclone vêm das variáveis de ambiente, sem arquivo de configuração:
# "nuvem" é o armazenamento S3 e "cofre" criptografa nomes e conteúdo antes de mandar para a nuvem.
export RCLONE_CONFIG_NUVEM_TYPE=s3
export RCLONE_CONFIG_NUVEM_PROVIDER=Other
export RCLONE_CONFIG_NUVEM_ENDPOINT="$BACKUP_FORA_ENDPOINT"
export RCLONE_CONFIG_NUVEM_ACCESS_KEY_ID="$BACKUP_FORA_CHAVE_ID"
export RCLONE_CONFIG_NUVEM_SECRET_ACCESS_KEY="$BACKUP_FORA_CHAVE_SECRETA"
export RCLONE_CONFIG_NUVEM_REGION=auto
export RCLONE_CONFIG_NUVEM_NO_CHECK_BUCKET=true
export RCLONE_CONFIG_COFRE_TYPE=crypt
export RCLONE_CONFIG_COFRE_REMOTE="nuvem:$BACKUP_FORA_BUCKET/dota2coach"
RCLONE_CONFIG_COFRE_PASSWORD="$(rclone obscure "$BACKUP_FORA_SENHA")"
export RCLONE_CONFIG_COFRE_PASSWORD

while true; do
    if rclone copy /backups cofre: --include 'dota2coach-*.sql.gz' --max-age 72h; then
        echo "backup fora do VPS ok"
        rclone delete cofre: --min-age "${BACKUP_FORA_DIAS:-30}d" || echo "limpeza das cópias antigas falhou" >&2
    else
        echo "backup fora do VPS falhou" >&2
    fi
    sleep 21600
done
