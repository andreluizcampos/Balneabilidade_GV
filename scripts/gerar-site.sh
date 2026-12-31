#!/usr/bin/env bash
# Gera site/dados.json a partir da última coleta boa. Para ver: python3 -m http.server -d site
set -euo pipefail
exec "$(dirname "$0")/rodar.sh" GerarSite coletas/vitoria site/dados.json
