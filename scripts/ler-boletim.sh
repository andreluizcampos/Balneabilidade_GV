#!/usr/bin/env bash
# Mostra os pontos de uma coleta já salva; sem argumento, a mais recente de Vitória.
set -euo pipefail
raiz=$(cd "$(dirname "$0")/.." && pwd)
arquivo=${1:-$(ls "$raiz"/coletas/vitoria/20*.* | sort | tail -1)}
exec "$raiz/scripts/rodar.sh" LerBoletim "$(realpath "$arquivo")"
