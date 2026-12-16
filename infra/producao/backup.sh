#!/bin/sh
# Backup diário do banco: roda dentro do contêiner "backup" do docker compose de produção.
set -eu
while true; do
    arquivo="/backups/dota2coach-$(date +%Y-%m-%d_%H%M).sql.gz"
    if pg_dump --no-owner --clean --if-exists | gzip > "$arquivo.tmp"; then
        mv "$arquivo.tmp" "$arquivo"
        echo "backup ok: $arquivo"
    else
        rm -f "$arquivo.tmp"
        echo "backup falhou" >&2
    fi
    find /backups -name 'dota2coach-*.sql.gz' -mtime +"${DIAS_GUARDADOS:-14}" -delete
    sleep 86400
done
