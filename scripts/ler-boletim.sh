#!/usr/bin/env bash
# Mostra os pontos de um HTML de Vitória já salvo; sem argumento, usa o mais recente.
set -euo pipefail
arquivo=$(realpath "${1:-$(dirname "$0")/../coletas/vitoria/$(ls "$(dirname "$0")/../coletas/vitoria" | grep '\.html$' | sort | tail -1)}")
cd "$(dirname "$0")/.."
./mvnw -q compile dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
exec java -cp "target/classes:$(cat target/classpath.txt)" \
    io.github.andreluizcampos.balneabilidade.parser.LerBoletim "$arquivo"
