#!/usr/bin/env bash
# End-to-end check of a running stack: create, analyse, approve, and verify requester isolation.
set -euo pipefail
BASE=${BASE_URL:-http://127.0.0.1:4200}
PASSWORD=${DEMO_PASSWORD:-demo-pass-2026}

field() { python3 -c "import json,sys; v=json.load(sys.stdin)$1; print('null' if v is None else v)"; }
login() {
  curl -sSf "$BASE/api/auth/login" -H 'Content-Type: application/json' \
    -d "{\"email\":\"$1\",\"password\":\"$PASSWORD\"}" | field "['token']"
}
api() { # token method path [json]
  curl -sS -X "$2" "$BASE$3" -H "Authorization: Bearer $1" -H 'Content-Type: application/json' ${4:+-d "$4"}
}
code() { # token method path [json]: prints only the HTTP status
  curl -sS -o /dev/null -w '%{http_code}' -X "$2" "$BASE$3" -H "Authorization: Bearer $1" \
    -H 'Content-Type: application/json' ${4:+-d "$4"}
}
expect() { [ "$2" = "$3" ] && echo "ok   $1" || { echo "FAIL $1: expected $3, got $2" >&2; exit 1; }; }

requester=$(login requester@demo.local)
other=$(login requester2@demo.local)
agent=$(login agent@demo.local)

id=$(api "$requester" POST /api/tickets \
  '{"title":"VPN disconnects all the time","description":"The VPN drops every few minutes, I cannot work."}' \
  | field "['id']")
echo "created ticket #$id"

status=NEW
for _ in $(seq 1 40); do
  status=$(api "$agent" GET "/api/tickets/$id" | field "['status']")
  [ "$status" = ANALYSED ] && break
  sleep 0.5
done
expect "analysed in the background" "$status" ANALYSED
expect "category" "$(api "$agent" GET "/api/tickets/$id" | field "['analysis']['category']")" NETWORK

expect "requester sees no analysis" "$(api "$requester" GET "/api/tickets/$id" | field "['analysis']")" null
expect "requester sees no draft" "$(api "$requester" GET "/api/tickets/$id" | field "['reply']")" null
expect "another requester gets 404" "$(code "$other" GET "/api/tickets/$id")" 404
expect "requester cannot approve" "$(code "$requester" POST "/api/tickets/$id/approve" '{"content":"x"}')" 403
expect "agent cannot read metrics" "$(code "$agent" GET /api/metrics)" 403

expect "agent approves" "$(code "$agent" POST "/api/tickets/$id/approve" '{"content":"Please restart the VPN client."}')" 200
expect "requester sees the approved reply" \
  "$(api "$requester" GET "/api/tickets/$id" | field "['reply']['content']")" "Please restart the VPN client."
expect "agent resolves" "$(api "$agent" POST "/api/tickets/$id/resolve" | field "['status']")" RESOLVED
