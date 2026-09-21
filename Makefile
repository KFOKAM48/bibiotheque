# ---------------------------------------------------------------------------
# Raccourcis du projet (bibliothèque)
#
#   make test           -> tests BACKEND directement sur l'hôte, sans Docker
#                          (équivaut à : cd bibliotheque-backend && ./mvnw test)
#   make backend        -> alias de `make test`
#   make test-docker    -> suite complète (backend + frontend) via ./test.sh
#                          (conteneurs Docker jetables)
# ---------------------------------------------------------------------------

.PHONY: help test backend test-docker

help:
	@echo "Cibles disponibles :"
	@echo "  make test        : tests backend sur l'hôte (mvn test)."
	@echo "  make backend     : alias de make test."
	@echo "  make test-docker : suite complète backend+frontend via ./test.sh."

# Maven cherche un pom.xml dans le dossier courant ; il est dans bibliotheque-backend/.
# ./mvnw garantit un Wrapper Maven disponible même sans Maven global installé.
test backend:
	cd bibliotheque-backend && ./mvnw test

# Raccourci vers le script Docker existant.
test-docker:
	./test.sh