# Séance 3 — Consignes traduites en checklist technique

Écran de gestion des réservations, côté frontend, branché sur le backend du projet.

Ce fichier transforme la consigne officielle en exigences **vérifiables une par une**
sur le projet réel : Angular 22 (NgModule, template-driven, Bootstrap 5) côté client,
Spring Boot 3 / PostgreSQL côté serveur.

Toutes les valeurs citées ici (URL, codes HTTP, noms de champs JSON, messages) ont été
**relevées sur l'instance en service** (`http://localhost:8090`, pile Docker) ou lues
dans le code. Aucune n'est supposée.

---

## 1. Objectif

Livrer **un écran unique**, accessible depuis la navigation, qui réunit :

1. la liste des réservations ;
2. un formulaire de création ;
3. une action d'annulation par ligne, visible seulement quand elle est autorisée.

- [ ] L'écran est atteignable par un lien de la barre de navigation, sans saisie d'URL manuelle.
- [ ] L'écran a sa propre route déclarée dans `app-routing.module.ts`.
- [ ] Liste, formulaire et annulation cohabitent sur **cette seule page** (pas de page séparée pour la création).

---

## 2. Fonctionnalités obligatoires

### 2.1 Liste

Colonnes exigées, dans cet ordre :

- [ ] titre du livre — source : `ReservationResponse.livreNom`
- [ ] nom de l'adhérent — source : `ReservationResponse.adherentNom`
- [ ] statut — source : `ReservationResponse.statut`
- [ ] date de réservation — source : `ReservationResponse.dateReservation` (ISO 8601)
- [ ] date d'expiration — source : `ReservationResponse.dateExpiration` (ISO 8601)
- [ ] action

- [ ] Les dates sont affichées lisiblement (pas la chaîne ISO brute) — `DatePipe`, format `dd/MM/yyyy HH:mm`.
- [ ] Le statut est visuellement distinct (badge Bootstrap), pas seulement du texte.

### 2.2 Filtre par statut

- [ ] Un contrôle de filtre propose exactement : `Tous`, `EN_ATTENTE`, `DISPONIBLE`, `ANNULEE`, `EXPIREE`, `HONOREE`.
- [ ] Les cinq valeurs proviennent d'un type TypeScript aligné sur l'énumération backend `ReservationStatut` (aucune chaîne recopiée à la main dans le template).
- [ ] Changer le filtre met la liste à jour sans rechargement de page.
- [ ] `Tous` n'envoie pas de paramètre `statut`.

> Nota vérifié : `HONOREE` n'est écrit par **aucun** chemin de code backend
> (`grep setStatut` sur `src/main/` : seuls `EN_ATTENTE`, `ANNULEE`, `EXPIREE`,
> `DISPONIBLE` sont écrits). Le filtre `HONOREE` renverra donc toujours une liste
> vide. C'est conforme à la consigne — et c'est le moyen le plus fiable de
> démontrer l'état « liste vide ».

### 2.3 Formulaire de création

- [ ] Deux champs seulement : **livre** et **adhérent**.
- [ ] Les deux sont des listes déroulantes (`<select>`), jamais des saisies d'identifiant.
- [ ] La liste des livres vient de `GET /admin/books`.
- [ ] La liste des adhérents vient de `GET /admin/users`.
- [ ] Aucune option n'est écrite en dur dans le template.
- [ ] Le bouton de création est désactivé tant que le livre **ou** l'adhérent n'est pas sélectionné.
- [ ] Le bouton est également désactivé pendant l'envoi (pas de double soumission).

### 2.4 Après création réussie

- [ ] La réservation est créée (HTTP 201).
- [ ] La liste est rafraîchie automatiquement.
- [ ] La nouvelle réservation apparaît dans le tableau.
- [ ] Aucun `window.location.reload()`, aucun rechargement complet de page.
- [ ] Le formulaire est remis à zéro et le message d'erreur précédent effacé.

---

## 3. Exigences frontend

- [ ] Framework : Angular **22.1.2** (version installée, vérifiée dans `node_modules/@angular/core`).
- [ ] Les composants sont déclarés dans `AppModule` avec `standalone: false`, comme tous les composants existants du projet.
- [ ] Formulaire en **template-driven** (`FormsModule` + `[(ngModel)]`), convention déjà en place (`create-book`, `login`).
- [ ] Style Bootstrap 5, classes déjà employées dans le projet (`table`, `btn`, `form-control`, `alert`).
- [ ] Aucune dépendance npm ajoutée.
- [ ] Un modèle TypeScript dédié dans `src/app/_model/`, comme `books.ts` / `users.ts` / `borrow.ts`.

---

## 4. Exigences backend

Aucune modification backend n'est nécessaire pour satisfaire la Séance 3 — le
contrat est déjà en place. Les points ci-dessous sont donc des **vérifications**,
pas des développements.

| Besoin | Route réelle | Vérifié |
|---|---|---|
| Lister les réservations | `GET /api/reservations` | ✅ 200, tableau JSON |
| Filtrer par statut | `GET /api/reservations?statut=EN_ATTENTE` | ✅ 200 |
| Créer | `POST /api/reservations` corps `{livreId, adherentId}` | ✅ 201 |
| Annuler | `PATCH /api/reservations/{id}/annuler` | ✅ 200 |
| Lister les livres | `GET /admin/books` | ✅ 200, jeton simple suffit |
| Lister les adhérents | `GET /admin/users` | ✅ 200 **rôle Admin exigé** |

- [ ] Le jeton JWT est envoyé sur chaque appel — assuré par `AuthInterceptor` existant, rien à faire.
- [ ] Le préflight CORS `PATCH` passe depuis `http://localhost:4200` — **vérifié** :
      `Access-Control-Allow-Methods: GET,POST,PUT,DELETE,PATCH`.
- [ ] En Docker, aucun CORS n'entre en jeu : nginx relaie `/api/` vers le backend (même origine).

---

## 5. Exigences d'architecture

- [ ] **Aucun** `HttpClient`, `fetch` ou `axios` appelé depuis un composant.
- [ ] Tous les appels réservation passent par **un service Angular dédié** placé dans `src/app/_service/`, comme `books.service.ts` et `users.service.ts`.
- [ ] Le service construit ses URL à partir de `environment.apiUrl` (jamais d'URL en dur).
- [ ] Le filtre statut est passé en `HttpParams`, pas par concaténation de chaîne.
- [ ] Découpage en **trois composants** :
  - [ ] **conteneur** — détient l'état de l'écran, appelle le service, gère chargement / erreurs / rafraîchissement, coordonne liste et formulaire ;
  - [ ] **liste** — affichage pur : tableau, filtre, badge de statut, bouton d'annulation ; reçoit ses données par `@Input()`, remonte les intentions par `@Output()` ;
  - [ ] **formulaire** — sélection livre + adhérent, validation, soumission, affichage de l'erreur métier de création.
- [ ] Les composants liste et formulaire **n'injectent aucun service HTTP**.

---

## 6. Gestion des erreurs métier

Le backend renvoie une enveloppe **uniforme** pour 400 / 404 / 409, relevée réellement :

```json
{"message": "RG-01 : le livre \"L2\" est disponible, il ne peut pas être réservé.", "status": "409"}
```

Le champ à afficher est **`message`**.

⚠️ Les erreurs **401 et 403** utilisent une enveloppe **différente**, sans `message` :

```json
{"timestamp": "2026-08-28T08:55:52.121Z", "status": 403, "error": "Forbidden", "path": "/admin/users"}
```

- [ ] Un utilitaire unique extrait le message affichable et couvre **les deux enveloppes** plus le cas non-JSON.

Situations exigées par l'épreuve :

| Situation | HTTP | Message serveur réellement observé | Attendu à l'écran |
|---|---:|---|---|
| Livre disponible (RG-01) | 409 | `RG-01 : le livre "L2" est disponible, il ne peut pas être réservé.` | message serveur, à côté du formulaire |
| Réservation déjà existante (RG-02) | 409 | `RG-02 : cet adhérent a déjà une réservation active sur ce livre.` | message serveur, à côté du formulaire |
| Quota de 3 atteint (RG-03) | 409 | `RG-03 : cet adhérent a déjà 3 réservations actives, la limite est atteinte.` | message serveur, à côté du formulaire |
| Champ manquant | 400 | `Le champ livreId est obligatoire.` / `Le champ adherentId est obligatoire.` | message de validation du serveur |
| Livre inexistant | 404 | `Livre avec l'id 999999 introuvable.` | message adapté |
| Adhérent inexistant | 404 | `Utilisateur avec l'id 999999 introuvable.` | message adapté |
| Annulation d'une réservation terminée (RG-06) | 409 | `RG-06 : une réservation ANNULEE ne peut plus changer d'état.` | message serveur |
| Réservation inexistante | 404 | `Réservation avec l'id 999999 introuvable.` | message adapté |

Interdictions à vérifier :

- [ ] Aucun `alert()` dans le code livré.
- [ ] Aucun message générique du type « Une erreur est survenue » **quand le serveur en fournit un**.
- [ ] Aucun `console.log` seul en guise de traitement d'erreur (défaut présent dans `create-book.component.ts:26` et `login.component.ts:39` — ne pas reproduire).
- [ ] Aucun échec silencieux : toute branche `error` alimente un message visible.
- [ ] Le bouton ne « ne fait rien » jamais : il est soit désactivé, soit en cours, soit suivi d'un message.

---

## 7. États UI

Les quatre états sont **mutuellement exclusifs** dans le rendu.

### Chargement
- [ ] Un indicateur visible est affiché pendant l'appel API (spinner Bootstrap ou texte « Chargement… »).
- [ ] Il apparaît au premier chargement **et** à chaque changement de filtre.
- [ ] Il disparaît systématiquement, y compris en cas d'erreur.

### Données
- [ ] Le tableau s'affiche avec au moins une ligne.

### Liste vide
- [ ] Le texte **« Aucune réservation »** est affiché explicitement.
- [ ] Le tableau vide seul, sans explication, ne suffit pas.
- [ ] L'état vide est distinct de l'état erreur.

### Erreur
- [ ] Backend arrêté puis page rechargée ⇒ un message compréhensible explique que le serveur est inaccessible.
- [ ] L'écran ne reste **jamais** bloqué sur l'indicateur de chargement.
- [ ] Un bouton « Réessayer » relance l'appel sans recharger la page.
- [ ] Les deux formes de panne sont couvertes :
  - [ ] `status === 0` (accès direct au backend en `ng serve`, connexion refusée) ;
  - [ ] `status 502 / 503 / 504` avec corps HTML non-JSON (accès via nginx en Docker, backend arrêté).

---

## 8. Annulation

- [ ] Le bouton d'annulation est visible **uniquement** pour les statuts `EN_ATTENTE` et `DISPONIBLE`.
- [ ] Il est absent (pas seulement désactivé) pour `ANNULEE`, `EXPIREE`, `HONOREE`.
- [ ] Une confirmation est demandée avant l'appel.
- [ ] L'appel émis est bien `PATCH /api/reservations/{id}/annuler`.
- [ ] Après succès, le statut passe à `ANNULEE` dans la liste, sans rechargement complet.
- [ ] Après succès, le bouton disparaît de cette ligne.
- [ ] En cas de 409, le message du serveur est affiché.
- [ ] En cas de 404, un message adapté est affiché.
- [ ] Pendant l'appel, la ligne concernée signale l'opération en cours et le bouton est désactivé.

---

## 9. Exigences de navigation

- [ ] Un lien « Réservations » est ajouté dans `header.component.html`.
- [ ] La route est protégée par `AuthGuard`, comme toutes les routes métier existantes.
- [ ] **Rôle exigé : `Admin`.** Justification vérifiée : `GET /admin/users` est annoté
      `@PreAuthorize("hasRole('Admin')")` et répond **403** à un adhérent (relevé réel).
      Sans le rôle Admin, la liste déroulante des adhérents est impossible à alimenter.
- [ ] Le lien de navigation est masqué pour les non-Admin (`*ngIf="userService.roleMatch(['Admin'])"`), comme les liens existants.

---

## 10. Exigences de démonstration (8 minutes)

Scénarios à pouvoir provoquer **en direct** :

- [ ] 1. chargement visible
- [ ] 2. liste remplie
- [ ] 3. liste vide
- [ ] 4. erreur serveur (backend arrêté)
- [ ] 5. création réussie
- [ ] 6. erreur 409
- [ ] 7. erreur 400
- [ ] 8. erreur 404
- [ ] 9. annulation réussie
- [ ] 10. erreur 409 à l'annulation

Environnement à préparer :

- [ ] Backend démarré (`docker compose up -d`, santé `healthy`).
- [ ] Au moins un livre **disponible** (`noOfCopies > 0`) pour provoquer le 409 RG-01 — présent : `L1..L5`.
- [ ] Au moins un livre **épuisé** (`noOfCopies = 0`) pour réserver — présents : `102`, `302`, `103`.
- [ ] **Un quatrième livre épuisé** à créer : il n'y en a que trois, il en faut quatre pour atteindre puis dépasser le quota RG-03.
- [ ] Une réservation `ANNULEE` préparée, pour montrer l'absence du bouton et le 409 RG-06.
- [ ] Vérifier l'échéance des réservations existantes : les deux en base expirent le **2026-08-28 à 11:04 UTC** ; le balayage automatique (toutes les 15 min) les passera en `EXPIREE`. Recréer un jeu frais juste avant la démonstration.

---

## 11. Exigences Git / Pull Request

- [ ] Branche nommée `feature/reservation-ui-clement-kengne` (la branche courante `feature/reservation-clement-kengne` porte le travail backend de la séance précédente).
- [ ] Commits atomiques et lisibles.
- [ ] Pull Request ouverte et **décrite**.
- [ ] PR relue par un pair.
- [ ] La description contient les **quatre captures** obligatoires :
  - [ ] état de chargement
  - [ ] liste remplie
  - [ ] liste vide
  - [ ] refus 409 affiché
- [ ] Aucun fichier de build, `node_modules`, `target/` ou `.env` ajouté (le `.gitignore` racine les couvre déjà).

---

## 12. Barème

| Critère | Points |
|---|---:|
| Liste fonctionnelle avec colonnes + filtre | 8 |
| Quatre états correctement gérés | 6 |
| Formulaire + listes déroulantes alimentées par l'API | 6 |
| Affichage lisible des erreurs métier 409 / 400 / 404 | 8 |
| Annulation + confirmation + mise à jour | 5 |
| Architecture : service isolé + composants découpés | 5 |
| **Total** | **38** |

Poste le plus lourd : **les erreurs métier (8 points)**. C'est là que l'effort doit porter en priorité.

---

## 13. Checklist finale de conformité

À passer intégralement avant d'ouvrir la Pull Request.

**Liste (8 pts)**
- [ ] Les 6 colonnes exigées sont présentes et alimentées.
- [ ] Le filtre propose les 6 entrées et fonctionne pour chacune.
- [ ] Les dates sont formatées lisiblement.

**États (6 pts)**
- [ ] Chargement visible, y compris au changement de filtre.
- [ ] Données affichées.
- [ ] « Aucune réservation » affiché sur liste vide.
- [ ] Backend arrêté ⇒ message d'inaccessibilité + bouton Réessayer, jamais bloqué sur le chargement.

**Formulaire (6 pts)**
- [ ] Deux listes déroulantes alimentées par l'API.
- [ ] Aucun identifiant saisi à la main.
- [ ] Bouton désactivé tant que les deux sélections ne sont pas faites.
- [ ] Création ⇒ liste rafraîchie sans rechargement.

**Erreurs (8 pts)**
- [ ] 409 RG-01 affiché avec le message du serveur.
- [ ] 409 RG-02 affiché avec le message du serveur.
- [ ] 409 RG-03 affiché avec le message du serveur.
- [ ] 400 champ manquant affiché.
- [ ] 404 livre inexistant affiché.
- [ ] 404 adhérent inexistant affiché.
- [ ] Aucun `alert()`, aucun message générique masquant un message serveur.

**Annulation (5 pts)**
- [ ] Bouton visible uniquement pour `EN_ATTENTE` et `DISPONIBLE`.
- [ ] Confirmation demandée.
- [ ] `PATCH /api/reservations/{id}/annuler` réellement émis.
- [ ] Statut mis à jour sans rechargement.
- [ ] 409 RG-06 affiché avec le message du serveur.

**Architecture (5 pts)**
- [ ] Un seul service porte tous les appels HTTP réservation.
- [ ] Aucun `HttpClient` dans un composant.
- [ ] Conteneur / liste / formulaire séparés, communication `@Input` / `@Output`.
- [ ] Modèle TypeScript dédié, statuts typés.

**Livrable**
- [ ] Branche, PR, description, 4 captures, relecture par un pair.
- [ ] `ng build` passe sans erreur.
