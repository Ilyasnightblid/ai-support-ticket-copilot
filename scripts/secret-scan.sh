#!/usr/bin/env bash
# Looks for key-like strings in the tracked files and in every commit. Exits 1 on a finding.
set -euo pipefail
cd "$(dirname "$0")/.."

patterns=(
  'AKIA[0-9A-Z]{16}'
  'sk-(ant-|proj-)?[A-Za-z0-9_-]{20,}'
  'gh[pousr]_[A-Za-z0-9]{30,}'
  'github_pat_[A-Za-z0-9_]{30,}'
  'AIza[0-9A-Za-z_-]{35}'
  'xox[baprs]-[0-9A-Za-z-]{10,}'
  'gsk_[A-Za-z0-9]{30,}'
  'eyJ[A-Za-z0-9_-]{10,}\.eyJ[A-Za-z0-9_-]{10,}\.'
  '-----BEGIN [A-Z ]*PRIVATE KEY-----'
  "(secret|api[_-]?key|token|passwd|password)[\"']?[[:space:]]*[:=][[:space:]]*[\"'][A-Za-z0-9+/_=-]{24,}[\"']"
)
expression=$(IFS='|'; echo "${patterns[*]}")

found=0
if git grep -nIiE -e "$expression" -- . ':!scripts/secret-scan.sh'; then
  found=1
fi
if git log --all -p --no-color -- . ':!scripts/secret-scan.sh' | grep -iE -e "^\+.*($expression)"; then
  found=1
fi

if [ "$found" -ne 0 ]; then
  echo "Possible secret found." >&2
  exit 1
fi
echo "No key-like string in $(git ls-files | wc -l | tr -d ' ') tracked files or $(git rev-list --all --count) commits."
