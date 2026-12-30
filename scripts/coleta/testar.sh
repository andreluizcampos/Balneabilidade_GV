#!/usr/bin/env bash
# Testa o coletor contra um servidor local; nunca acessa a prefeitura.
set -euo pipefail
raiz=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
fixture=$raiz/src/test/resources/fixtures/vitoria-2026-12-29.html # válida até 30/12/2026
tmp=$(mktemp -d); srv=
trap '[ -z "$srv" ] || kill "$srv"; rm -rf "$tmp"' EXIT
mkdir "$tmp/www" "$tmp/bin"
printf '#!/bin/sh\n' > "$tmp/bin/notify-send"; chmod +x "$tmp/bin/notify-send" # sem pop-up no teste
cp "$fixture" "$tmp/www/boa.html"
echo '<html>manutenção</html>' > "$tmp/www/ruim.html"
python3 -u -m http.server 0 --bind 127.0.0.1 --directory "$tmp/www" > "$tmp/porta" 2> "$tmp/acessos" & srv=$!
for _ in {1..50}; do porta=$(grep -oP 'port \K\d+' "$tmp/porta" || true); [ -z "$porta" ] || break; sleep 0.1; done

# caso <nome> <dir> <dia> <página> <saída esperada> <situação esperada> <acessos esperados>
caso() {
    local antes depois rc=0 sit
    antes=$(grep -c GET "$tmp/acessos" || true)
    PATH="$tmp/bin:$PATH" CONTATO_COLETA=teste@example.com COLETA_DIR="$tmp/$2" COLETA_HOJE=$3 \
        COLETA_URL="http://127.0.0.1:$porta/$4" "$raiz/scripts/coleta/coletar-vitoria.sh" > "$tmp/saida" 2>&1 || rc=$?
    depois=$(grep -c GET "$tmp/acessos" || true)
    sit=$(tail -1 "$tmp/$2/registro.csv" | cut -d, -f3)
    if [ "$rc,$sit,$((depois - antes))" = "$5,$6,$7" ]; then echo "ok    $1"
    else echo "FALHA $1: veio $rc,$sit,$((depois - antes)); esperado $5,$6,$7"; cat "$tmp/saida"; exit 1; fi
}
caso "baixa e registra"                a 2026-12-29 boa.html   0 ok         1
cmp "$fixture" "$tmp/a/2026-12-29.html"
caso "não repete no mesmo dia"         a 2026-12-29 boa.html   0 ok         0
caso "não acessa no último dia válido" a 2026-12-30 boa.html   0 ok         0
caso "vencido: busca, site atrasado"   a 2026-12-31 boa.html   0 vencido    1
caso "tenta de novo no dia seguinte"   a 2027-01-01 boa.html   0 vencido    1
caso "página estranha é suspeita"      a 2027-01-02 ruim.html  1 suspeito   1
caso "404 é falha de rede"             a 2027-01-03 nada.html  1 falha-rede 1
[ -s "$tmp/a/2026-12-29.html" ] && [ -s "$tmp/a/2027-01-02.html" ] && [ ! -e "$tmp/a/2027-01-03.html" ]
echo "Todos os casos passaram."
