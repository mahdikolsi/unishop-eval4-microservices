# Évaluation 4 — Architecture microservices

**Auteur :** Kolsi Mahdi — DS Architecture logicielle, application UniShop

UniShop est décomposé en **3 microservices métier autonomes**, chacun avec **sa propre base MySQL**. Ils sont complétés
par un **annuaire Eureka** et une **passerelle API** (Spring Boot 3.5, Spring Cloud 2025.0).

![Architecture](docs/architecture.png)

## Décomposition (par sous-domaine métier)
| Service | Port | Responsabilité | Base | Pourquoi un service séparé |
|---|---|---|---|---|
| `catalogue-service` | 8081 | produits, prix, **stock** (réservation atomique / libération) | `catalogue_db` | le plus consulté : à faire monter en charge seul, cache possible |
| `client-service` | 8082 | identité des clients (e-mail unique, identification idempotente) | `client_db` | données personnelles isolées ; corrige les doublons du schéma initial |
| `commande-service` | 8083 | commandes, lignes, statuts, **saga** de passage de commande | `commande_db` | cœur transactionnel, cycle de vie propre |
| `api-gateway` | 8888 | point d'entrée unique, routage `lb://`, CORS, `X-Correlation-Id` | – | |
| `discovery-service` | 8761 | annuaire Eureka | – | |

## Communication
* Clients → passerelle → services : REST/JSON. Aucune URL en dur : les adresses sont résolues par Eureka.
* `commande-service` → `client-service` / `catalogue-service` : **OpenFeign** derrière des **disjoncteurs Resilience4j**.
* **Saga orchestrée** (`CommandeService.passer`) : ① identifier le client → ② réserver le stock de chaque ligne → ③ enregistrer.
  En cas d'échec en ② ou ③, une **compensation** libère les réservations déjà faites.
* Contrat d'erreur commun `{status, code, message, path, timestamp}` : les erreurs 4xx gardent leur code d'un service à l'autre
  (`STOCK_INSUFFISANT` remonte du catalogue au client), les pannes deviennent `503 SERVICE_INDISPONIBLE`.
* Données copiées (nom et prix du produit, nom du client) dans la commande : la consultation fonctionne même si le catalogue est arrêté.

## Lancer
```bash
mvn clean package                                    # 5 modules, 19 tests
mysql --default-character-set=utf8mb4 -u root -p < database/init.sql   # 3 bases + 3 utilisateurs
./scripts/start-all.sh                                # discovery → services → gateway ; ./scripts/stop-all.sh
./tests/e2e.sh                                        # 21 vérifications via la passerelle, dont l'arrêt réel du catalogue
```
Sans MySQL : `SPRING_PROFILES_ACTIVE=h2 ./scripts/start-all.sh`. Avec Docker : `docker compose up --build`
(fichiers fournis, cette variante n'a pas été exécutée dans l'environnement de réalisation).

| URL | |
|---|---|
| http://localhost:8888/api/produits · /api/clients · /api/commandes | API via la passerelle |
| http://localhost:8761 | tableau de bord Eureka |
| http://localhost:808{1,2,3}/swagger-ui/index.html | documentation OpenAPI de chaque service |

## Résultats
* Tests automatisés : catalogue 7 (dont 20 réservations concurrentes → 12 OK / 8 refus), clients 3, commandes 7 (saga, compensation, 503, idempotence), contextes 2.
* Bout en bout : **21/21**. Avec le catalogue arrêté, la commande répond **503 en ~60 ms** et le disjoncteur s'ouvre, tandis que clients et consultation des commandes restent disponibles. Reprise automatique après redémarrage.
* Preuves : `preuves/*.jpg` (captures prises sur mon PC Windows, machine MAHDI), `preuves/logs/`.
