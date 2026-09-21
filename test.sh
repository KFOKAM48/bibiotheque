#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# test.sh — lance LES TESTS du projet en une seule commande.
#
# Principe : deux conteneurs Docker jetables exécutent les suites de tests
#   [1/2] Backend  : JUnit 5 + Mockito + H2 (profil de test)   -> ./mvnw test
#   [2/2] Frontend : Angular 14 + Karma + Jasmine (Chromium)   -> npm test
#
# Utilisation :
#   ./test.sh            # lance les deux suites
#   ./test.sh backend    # seulement le backend
#   ./test.sh frontend   # seulement le frontend
#
# Prérequis : Docker + Docker Compose (Plugin v2) installés.
# ---------------------------------------------------------------------------
set -euo pipefail

cd "$(dirname "$0")"

COMPOSE_TEST="docker compose -f docker-compose.test.yml"

run_backend() {
  echo "=== [1/2] Tests BACKEND (Maven/JUnit + H2) ==="
  $COMPOSE_TEST run --rm backend-test
  echo "=> Backend : OK"
}

run_frontend() {
  echo "=== [2/2] Tests FRONTEND (Angular/Karma + Chromium headless) ==="
  $COMPOSE_TEST run --rm frontend-test
  echo "=> Frontend : OK"
}

case "${1:-}" in
  backend)  run_backend ;;
  frontend) run_frontend ;;
  *)
    run_backend
    run_frontend
    echo
    echo "Tous les tests (backend + frontend) ont réussi ✅"
    ;;
esac