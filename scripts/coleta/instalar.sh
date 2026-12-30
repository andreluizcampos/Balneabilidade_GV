#!/usr/bin/env bash
# Instala e liga o timer diário do systemd (do usuário, sem sudo).
set -euo pipefail
raiz=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
unidades=${XDG_CONFIG_HOME:-$HOME/.config}/systemd/user

grep -q '^CONTATO_COLETA=.' "$raiz/.env" || { echo "Defina CONTATO_COLETA no .env antes." >&2; exit 1; }

mkdir -p "$unidades"
cat > "$unidades/balneabilidade-coleta.service" <<FIM
[Unit]
Description=Balneabilidade GV: arquiva o boletim de Vitória

[Service]
Type=oneshot
ExecStart="$raiz/scripts/coleta/coletar-vitoria.sh"
FIM
cat > "$unidades/balneabilidade-coleta.timer" <<FIM
[Unit]
Description=Balneabilidade GV: verifica todo dia se o boletim venceu

[Timer]
OnCalendar=*-*-* 18:00:00 America/Sao_Paulo
# Computador desligado às 18h: roda quando ele voltar
Persistent=true
# Dá tempo de a rede subir depois do login
RandomizedDelaySec=5min

[Install]
WantedBy=timers.target
FIM
systemctl --user daemon-reload
systemctl --user enable --now balneabilidade-coleta.timer
systemctl --user list-timers balneabilidade-coleta.timer --no-pager
