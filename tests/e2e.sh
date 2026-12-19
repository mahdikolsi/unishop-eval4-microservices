#!/usr/bin/env bash
# ============================================================
# Tests de bout en bout de l'architecture microservices, uniquement via la passerelle (port 8888).
# Inclut un test de résilience : arrêt réel du microservice Catalogue puis redémarrage.
# ============================================================
GW="${GW:-http://localhost:8888}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
J='Content-Type: application/json'
PASS=0; FAIL=0
ok() { PASS=$((PASS+1)); echo -e "  \033[32m[OK]\033[0m $*"; }
ko() { FAIL=$((FAIL+1)); echo -e "  \033[31m[KO]\033[0m $*"; }
req() { # méthode chemin [corps] -> "code|corps"
  if [ -n "${3:-}" ]; then curl -s -w '|%{http_code}' -X "$1" -H "$J" -d "$3" "$GW$2"; else curl -s -w '|%{http_code}' -X "$1" "$GW$2"; fi
}
code() { echo "${1##*|}"; }
body() { echo "${1%|*}"; }
jq_() { python3 -c "import sys,json; d=json.load(sys.stdin); print(eval('d'+sys.argv[1]))" "$1"; }
stock() { body "$(req GET /api/produits/$1)" | jq_ "['stock']"; }
expect() { # libellé codeAttendu réponse
  [ "$(code "$3")" = "$2" ] && ok "$1 -> HTTP $2" || ko "$1 -> HTTP $(code "$3") (attendu $2) $(body "$3" | head -c 200)"
}

echo "Passerelle : $GW"
echo; echo "1. Découverte et routage"
n=$(curl -s -H 'Accept: application/json' http://localhost:8761/eureka/apps | python3 -c "import sys,json; print(','.join(sorted(a['name'] for a in json.load(sys.stdin)['applications']['application'])))")
echo "  Eureka : $n"
[ "$n" = "API-GATEWAY,CATALOGUE-SERVICE,CLIENT-SERVICE,COMMANDE-SERVICE" ] && ok "4 services enregistrés" || ko "annuaire incomplet"
R=$(req GET /api/produits); expect "GET /api/produits (→ catalogue-service)" 200 "$R"
cid=$(curl -s -D - -o /dev/null "$GW/api/produits" | grep -i x-correlation-id | tr -d '\r' | cut -d' ' -f2)
[ -n "$cid" ] && ok "en-tête X-Correlation-Id ajouté par la passerelle ($cid)" || ko "pas de corrélation"
expect "GET /api/produits/1/disponibilite?quantite=3" 200 "$(req GET '/api/produits/1/disponibilite?quantite=3')"
expect "GET /api/produits/999 (erreur JSON uniforme)" 404 "$(req GET /api/produits/999)"

echo; echo "2. Saga « passer commande » nominale (client-service → catalogue-service ×2 → commande-service)"
s2=$(stock 2); s3=$(stock 3)
R=$(req POST /api/commandes '{"client":{"nom":"Amira Ben Salah","email":"amira@insat.tn"},"lignes":[{"produitId":2,"quantite":2},{"produitId":3,"quantite":1}]}')
expect "POST /api/commandes" 201 "$R"
CMD=$(body "$R" | jq_ "['id']"); CLI=$(body "$R" | jq_ "['client']['id']")
echo "  commande #$CMD, client #$CLI, total $(body "$R" | jq_ "['montantTotal']") TND"
[ "$(stock 2)" = "$((s2-2))" ] && [ "$(stock 3)" = "$((s3-1))" ] && ok "stocks décrémentés dans catalogue_db ($s2→$(stock 2), $s3→$(stock 3))" || ko "stocks"
[ "$(body "$(req GET /api/clients/$CLI)" | jq_ "['email']")" = "amira@insat.tn" ] && ok "client #$CLI enregistré dans client_db" || ko "client"
R=$(req POST /api/commandes '{"client":{"nom":"Amira","email":"AMIRA@insat.tn"},"lignes":[{"produitId":4,"quantite":1}]}')
[ "$(body "$R" | jq_ "['client']['id']")" = "$CLI" ] && ok "2e commande : client réutilisé (identification idempotente par e-mail)" || ko "doublon client"

echo; echo "3. Saga en échec : stock insuffisant sur la 2e ligne ⇒ compensation de la 1re"
s2=$(stock 2)
R=$(req POST /api/commandes '{"client":{"nom":"Test","email":"test@insat.tn"},"lignes":[{"produitId":2,"quantite":3},{"produitId":1,"quantite":500}]}')
expect "POST /api/commandes (500 ordinateurs)" 409 "$R"
echo "  message : $(body "$R" | jq_ "['message']")"
[ "$(stock 2)" = "$s2" ] && ok "réservation de la ligne 1 compensée (stock souris inchangé : $s2)" || ko "compensation (stock $(stock 2))"

echo; echo "4. Cycle de vie et annulation (libération du stock dans un autre service)"
s2=$(stock 2)
expect "PUT statut VALIDEE" 200 "$(req PUT /api/commandes/$CMD/statut '{"statut":"VALIDEE"}')"
expect "PUT statut ANNULEE" 200 "$(req PUT /api/commandes/$CMD/statut '{"statut":"ANNULEE"}')"
[ "$(stock 2)" = "$((s2+2))" ] && ok "stock libéré dans catalogue-service ($s2→$(stock 2))" || ko "libération"
expect "PUT statut EXPEDIEE après annulation" 409 "$(req PUT /api/commandes/$CMD/statut '{"statut":"EXPEDIEE"}')"
expect "Validation : e-mail invalide" 400 "$(req POST /api/commandes '{"client":{"nom":"X","email":"invalide"},"lignes":[{"produitId":1,"quantite":1}]}')"

echo; echo "5. Concurrence : 15 commandes simultanées d'1 casque (stock ramené à 10)"
curl -s -X PUT -H "$J" "$GW/api/produits/4" -d '{"nom":"Casque audio","description":"Casque audio filaire avec microphone.","prix":119.50,"categorie":"Audio","stock":10}' >/dev/null
for i in $(seq 1 15); do
  curl -s -o /dev/null -w '%{http_code}\n' -X POST -H "$J" "$GW/api/commandes" -d "{\"client\":{\"nom\":\"C$i\",\"email\":\"c$i@insat.tn\"},\"lignes\":[{\"produitId\":4,\"quantite\":1}]}" &
done > /tmp/conc4.txt; wait
a=$(grep -c 201 /tmp/conc4.txt); r=$(grep -c 409 /tmp/conc4.txt)
[ "$a" = 10 ] && [ "$r" = 5 ] && [ "$(stock 4)" = 0 ] && ok "10 acceptées, 5 refusées, stock final 0 (aucune survente)" || ko "acceptées=$a refusées=$r stock=$(stock 4)"

echo; echo "6. Résilience : arrêt du microservice Catalogue"
kill "$(cat "$ROOT/logs/catalogue-service.pid")"; sleep 4
t0=$(date +%s%N)
R=$(req POST /api/commandes '{"client":{"nom":"Panne","email":"panne@insat.tn"},"lignes":[{"produitId":2,"quantite":1}]}')
ms=$(( ($(date +%s%N) - t0) / 1000000 ))
expect "POST /api/commandes pendant la panne" 503 "$R"
echo "  réponse en $ms ms : $(body "$R" | jq_ "['message']")"
expect "GET /api/clients (client-service non impacté)" 200 "$(req GET /api/clients)"
expect "GET /api/commandes/$CMD (consultation toujours possible : données dénormalisées)" 200 "$(req GET /api/commandes/$CMD)"
echo "  redémarrage de catalogue-service..."
(cd "$ROOT" && nohup java ${JAVA_OPTS:--Xmx256m -XX:+UseSerialGC} -jar catalogue-service/target/catalogue-service.jar > logs/catalogue-service.log 2>&1 & echo $! > logs/catalogue-service.pid)
for i in $(seq 1 60); do [ "$(code "$(req POST /api/commandes '{"client":{"nom":"Reprise","email":"reprise@insat.tn"},"lignes":[{"produitId":2,"quantite":1}]}')")" = 201 ] && break; sleep 3; done
[ "$i" -lt 60 ] && ok "service rétabli : commande acceptée après ~$((i*3)) s (réenregistrement Eureka + fermeture du disjoncteur)" || ko "pas de reprise"

echo; echo "Résultat : $PASS réussis, $FAIL échoués"
[ "$FAIL" -eq 0 ]
