# Conformité évaluation — Séances 1 à 4

| Séance | État | Preuve principale |
|---|---|---|
| 1 — Environnement | Conforme à revalider en démonstration | `docker compose up --build -d` |
| 2 — API Réservation | Conforme | RG-01 à RG-06 dans `ReservationService`, codes Swagger documentés |
| 3 — UI Réservation | Conforme techniquement | `Reservations` + `ReservationForm` + `ReservationList` |
| 4 — Sécurité | Conforme techniquement | RS-01 à RS-05 + tests d'intégration Spring Security |

## Correspondance des rôles existants

- `User` = `ADHERENT`
- `Admin` = `BIBLIOTHECAIRE`

## Règles de sécurité

- **RS-01** : tous les endpoints `/api/reservations/**` nécessitent un JWT.
- **RS-02** : les transitions administratives et `DELETE` exigent le rôle `Admin`.
- **RS-03** : un `User` ne consulte ou n'annule que ses réservations.
- **RS-04** : l'identité est vérifiée à partir du JWT ; un `adherentId` différent produit 403.
- **RS-05** : la liste d'un `User` est forcée sur son identifiant issu du JWT.

## Vérification automatisée

```bash
cd bibliotheque-backend && ./mvnw test
cd ../react-frontend && npm ci && npm run build && npm run lint
```

Résultat local du 11 septembre 2026 : **22 tests backend réussis, 0 échec et 1 ancien test ignoré**
(23 tests reconnus au total).
Les captures de démonstration et la revue par un pair restent des actions humaines à réaliser avant remise.

`APP_JWT_SECRET` peut fournir une clé stable d'au moins 64 caractères. Sans cette variable,
une clé forte temporaire est générée au démarrage et les anciens tokens sont invalidés au redémarrage.
