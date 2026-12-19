#!/usr/bin/env bash
# Démarre l'architecture complète (sans Docker) : annuaire, services métier, passerelle.
# Prérequis : mvn clean package ; MySQL initialisé avec database/init.sql (ou SPRING_PROFILES_ACTIVE=h2 pour s'en passer)
cd "$(dirname "$0")/.."
mkdir -p logs
JAVA_OPTS="${JAVA_OPTS:--Xmx256m -XX:+UseSerialGC}"
attendre() { # nom url
  for i in $(seq 1 90); do curl -s -o /dev/null -f "$2" && { echo "  ✔ $1 prêt"; return 0; }; sleep 2; done
  echo "  ✘ $1 ne répond pas (voir logs/$1.log)"; return 1
}
lancer() { # module port
  nohup java $JAVA_OPTS -jar "$1/target/$1.jar" > "logs/$1.log" 2>&1 &
  echo $! > "logs/$1.pid"; echo "→ $1 (pid $!, port $2)"
}
lancer discovery-service 8761; attendre discovery-service http://localhost:8761/actuator/health
for s in catalogue-service:8081 client-service:8082 commande-service:8083; do lancer "${s%%:*}" "${s##*:}"; done
for s in catalogue-service:8081 client-service:8082 commande-service:8083; do attendre "${s%%:*}" "http://localhost:${s##*:}/actuator/health"; done
lancer api-gateway 8888; attendre api-gateway http://localhost:8888/actuator/health
echo "Attente de l'enregistrement dans Eureka..."
for i in $(seq 1 30); do
  n=$(curl -s -H 'Accept: application/json' http://localhost:8761/eureka/apps | grep -o '"status":"UP"' | wc -l)
  [ "$n" -ge 4 ] && break; sleep 2
done
echo "Services enregistrés (UP) : $n"
echo "Passerelle : http://localhost:8888   ·   Eureka : http://localhost:8761"
