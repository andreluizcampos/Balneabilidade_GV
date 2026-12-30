#!/usr/bin/env bash
# Coleta o boletim de Vitória, no máximo uma vez por dia. Lê CONTATO_COLETA do ambiente ou do .env.
set -euo pipefail
raiz=$(cd "$(dirname "$0")/.." && pwd)
if [ -z "${CONTATO_COLETA:-}" ] && [ -f "$raiz/.env" ]; then
    CONTATO_COLETA=$(sed -n 's/^CONTATO_COLETA=//p' "$raiz/.env" | tail -1)
fi
export CONTATO_COLETA=${CONTATO_COLETA:-}
exec "$raiz/scripts/rodar.sh" Coletar coletas/vitoria
