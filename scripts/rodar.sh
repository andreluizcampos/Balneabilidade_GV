#!/usr/bin/env bash
# Compila e roda um programa do pacote publicacao. Uso: scripts/rodar.sh Classe [argumentos]
set -euo pipefail
cd "$(dirname "$0")/.."
./mvnw -q -B compile dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
classe=$1; shift
exec java -cp "target/classes:$(cat target/classpath.txt)" \
    "io.github.andreluizcampos.balneabilidade.publicacao.$classe" "$@"
