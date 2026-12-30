#!/bin/bash
# Start Ollama, backend and frontend first, then run: bash e2e.sh
B=http://localhost:5173/api; R=$RANDOM; J='Content-Type: application/json'; FAIL=0
code(){ curl -s -o /dev/null -w '%{http_code}' -H "$J" "$@"; }
login(){ echo "Authorization: Bearer $(curl -s -H "$J" -d "{\"username\":\"$1\",\"password\":\"$2\"}" $B/login)"; }
check(){ if [ "$2" = "$3" ]; then echo "PASS  $1"; else echo "FAIL  $1 (expected $2, got $3)"; FAIL=1; fi; }
check "sign up" 201 $(code -d "{\"username\":\"u$R\",\"password\":\"secret1\"}" $B/register)
check "wrong password" 401 $(code -d "{\"username\":\"u$R\",\"password\":\"wrong12\"}" $B/login)
U=$(login u$R secret1); AD=$(login admin "$ADMIN_PASSWORD")
check "admin adds agent" 200 $(code -H "$AD" -d "{\"username\":\"g$R\",\"password\":\"secret1\"}" $B/agents)
check "user cannot add agent" 403 $(code -H "$U" -d '{"username":"zzz","password":"secret1"}' $B/agents)
G=$(login g$R secret1)
check "create ticket" 200 $(code -H "$U" -d '{"title":"Wifi","description":"Laptop cannot connect to Wi-Fi"}' $B/tickets)
T=$(curl -s -H "$U" $B/tickets); ID=$(echo "$T" | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2)
check "user comments" 200 $(code -H "$U" -d '{"text":"still broken"}' $B/tickets/$ID/comments)
sleep 45   # give the background AI time
D=$(curl -s -H "$G" $B/tickets | grep -o "\"id\":$ID,[^}]*")
echo "$D" | grep -q '"draft":""' && X=no || X=yes
check "AI wrote a draft" yes $X
check "user cannot resolve" 403 $(code -X PUT -H "$U" -d '{"reply":"x"}' $B/tickets/$ID)
check "agent resolves" 200 $(code -X PUT -H "$G" -d '{"reply":"Restart the router"}' $B/tickets/$ID)
[ $FAIL = 0 ] && echo "ALL TESTS PASSED" || echo "SOME TESTS FAILED"
