#!/bin/sh
set -eu
java -jar /app/app.jar --server.port=8081 &
app_pid=$!
trap 'kill "$app_pid" 2>/dev/null || true' EXIT
caddy run --config /app/Caddyfile --adapter caddyfile
