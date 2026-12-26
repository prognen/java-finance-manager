#!/usr/bin/env bash
set -euo pipefail
umask 077
cd "$(dirname "$0")"
: "${DEPLOY_HOST:?}" "${DEPLOY_USER:?}" "${DEPLOY_KEY:?}" "${DEPLOY_KNOWN_HOSTS:?}"
work=$(mktemp -d)
trap 'rm -f "$work/key" "$work/hosts" "$work/first" "$work/repeat"; rmdir "$work"' EXIT
printf '%s\n' "$DEPLOY_KEY" | tr -d '\r' > "$work/key"
printf '%s\n' "$DEPLOY_KNOWN_HOSTS" > "$work/hosts"
unset DEPLOY_KEY DEPLOY_KNOWN_HOSTS
export ANSIBLE_HOST_KEY_CHECKING=True ANSIBLE_NOCOLOR=True ANSIBLE_SSH_USETTY=false
export ANSIBLE_SSH_ARGS="-o BatchMode=yes -o IdentitiesOnly=yes -o StrictHostKeyChecking=yes -o UserKnownHostsFile=$work/hosts"
for pass in first repeat; do
  echo "Ansible: $pass"
  ansible-playbook -i inventory.yml --private-key "$work/key" playbook.yml | tee "$work/$pass"
  grep -E '^finance +: ok=' "$work/$pass" >> "${GITHUB_STEP_SUMMARY:-/dev/null}"
done
grep -Eq '^finance +: ok=[1-9][0-9]* +changed=0 +unreachable=0 +failed=0' "$work/repeat"
echo 'PASS: second deployment made no changes'
