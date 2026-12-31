#!/usr/bin/env bash
# Gera site/dados.json a partir da última coleta boa de cada cidade. Para ver: python3 -m http.server -d site
set -euo pipefail
exec "$(dirname "$0")/rodar.sh" GerarSite coletas site/dados.json
