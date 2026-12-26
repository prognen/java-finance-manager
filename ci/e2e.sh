#!/usr/bin/env bash
set -euo pipefail
image=${1:?Pass the image tag}
work=$(mktemp -d)
volume=$(docker volume create)
server=""
trap 'if [[ -n "$server" ]]; then docker rm -f "$server" >/dev/null; fi; docker volume rm "$volume" >/dev/null; rm -f "$work/first" "$work/second"; rmdir "$work"' EXIT

password=$(openssl rand -hex 16)
run_cli() {
  docker run --rm --network none -i -v "$volume:/app/data" "$image"
}
printf 'register audituser %s\nincome Salary 1000\nexpense Food 200\nstats\nexit\n' "$password" |
  run_cli > "$work/first"
grep -Fq 'Текущий баланс кошелька: 800.00' "$work/first"
printf 'login audituser %s\nstats\nexit\n' "$password" | run_cli > "$work/second"
grep -Fq 'Баланс: 800.00, операций: 2' "$work/second"
grep -Fq 'Текущий баланс кошелька: 800.00' "$work/second"
echo 'PASS: CLI saved two transactions and restored balance 800.00'

server=$(docker run -d -p 127.0.0.1::8080 "$image" --serve)
url=http://$(docker port "$server" 8080/tcp)
curl -fsS --retry 8 --retry-all-errors --retry-delay 1 "$url/health" | grep -Fx '{"status":"ok"}'
curl -fsS "$url/balance?income=100.50&expense=20.25" | grep -Fx '{"balance":80.25}'
echo 'PASS: HTTP health and decimal balance 80.25'
