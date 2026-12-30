#!/usr/bin/env bash
# Arquiva o HTML do boletim de Vitória. Pode ser chamado todo dia: só acessa o
# site quando o último boletim salvo já venceu, e no máximo uma vez por dia.
set -euo pipefail
export LC_ALL=C.UTF-8 TZ=America/Sao_Paulo

raiz=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
url=${COLETA_URL:-https://www.vitoria.es.gov.br/balneabilidade.php}
destino=${COLETA_DIR:-$raiz/coletas/vitoria}
hoje=${COLETA_HOJE:-$(date +%F)}
pontos_esperados=27
registro=$destino/registro.csv

falhar() {
    echo "ERRO: $1" >&2
    notify-send -u critical "Balneabilidade GV: coleta falhou" "$1" 2>/dev/null || true
    exit 1
}

# registrar <situação> <validade> <pontos> <arquivo>
registrar() { echo "$hoje,$(date -u +%FT%TZ),$1,$2,$3,$4" >> "$registro"; }

contato=${CONTATO_COLETA:-$(sed -n 's/^CONTATO_COLETA=//p' "$raiz/.env" 2>/dev/null | tail -1)}
[ -n "$contato" ] || falhar "defina CONTATO_COLETA no .env (e-mail que vai no User-Agent)"

mkdir -p "$destino"
exec 9> "$destino/.trava"
flock -n 9 || falhar "outra coleta em andamento"
[ -f "$registro" ] || echo "dia,capturado_em_utc,situacao,valido_ate,pontos,arquivo" > "$registro"

if grep -q "^$hoje," "$registro"; then
    echo "Já houve tentativa em $hoje; nada a fazer."
    exit 0
fi
validade=$(awk -F, '$3 == "ok" { v = $4 } END { print v }' "$registro")
if [ -n "$validade" ] && [[ ! $hoje > $validade ]]; then
    echo "Último boletim vale até $validade; nada a fazer."
    exit 0
fi

tmp=$(mktemp "$destino/.baixando.XXXXXX")
trap 'rm -f "$tmp"' EXIT
# --retry 2 = 3 tentativas no total, com espera crescente
if ! curl --fail --silent --show-error --location --compressed \
        --connect-timeout 10 --max-time 30 --retry 2 --retry-connrefused \
        --user-agent "BalneabilidadeGV/0.1 (agregador independente; contato: $contato)" \
        --output "$tmp" "$url"; then
    registrar falha-rede "" "" ""
    falhar "não consegui baixar $url"
fi

# Guarda o original antes de interpretar; nunca sobrescreve.
arquivo=$hoje.html
[ ! -e "$destino/$arquivo" ] || falhar "$arquivo já existe; não vou sobrescrever"
chmod 644 "$tmp"
mv -n "$tmp" "$destino/$arquivo"

pontos=$(grep -c "<li id='P[0-9]" "$destino/$arquivo" || true)
br=$(grep -oP -m1 'Resultados válidos até \K\d{2}/\d{2}/\d{4}' "$destino/$arquivo" || true)
validade=""
[ -z "$br" ] || validade=${br:6:4}-${br:3:2}-${br:0:2}

if [ -z "$validade" ] || [ "$pontos" -lt "$pontos_esperados" ]; then
    registrar suspeito "$validade" "$pontos" "$arquivo"
    falhar "página inesperada em $arquivo: $pontos pontos, validade '${br:-ausente}'"
fi
if [[ $hoje > $validade ]]; then
    registrar vencido "$validade" "$pontos" "$arquivo"
    echo "O site ainda mostra o boletim vencido em $validade; tento de novo amanhã."
    exit 0
fi
registrar ok "$validade" "$pontos" "$arquivo"
echo "Salvo $arquivo: $pontos pontos, válido até $validade."
