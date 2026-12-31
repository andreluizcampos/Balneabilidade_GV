#!/usr/bin/env bash
# Põe a versão no endereço dos arquivos do site, para o navegador nunca misturar página antiga com
# código novo. Altera a pasta indicada; é usado só na publicação. Uso: versionar-site.sh pasta versão
set -euo pipefail
sed -i -E "s#(estilo\.css|app\.js|leaflet/leaflet\.(css|js))\"#\1?v=$2\"#" "$1/index.html"
sed -i -E "s#'\./(config|regras)\.js'#'./\1.js?v=$2'#" "$1/app.js"
[ "$(grep -c "?v=$2" "$1/index.html")" = 4 ] && [ "$(grep -c "?v=$2" "$1/app.js")" = 2 ] ||
    { echo "ERRO: nem todos os arquivos receberam a versão" >&2; exit 1; }
