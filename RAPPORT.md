RAPPORTS D'ÉVALUATION

ÉPREUVE SÉANCE 1

Réponses aux Questions

1. Combien d'applications ? Sur quels ports ?                                                                                                                                                                             
   2 applications : le backend Spring Boot sur le port 8080 ( server.port=8080  dans  application.properties ) 
   et le frontend Angular sur le port 4200 ( ng serve , par défaut Angular). À cela s'ajoute la base             
   PostgreSQL sur le port 5436 (docker-compose).

2. Point d'entrée du backend ? Et du frontend ?
- Backend :  bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/BibliothequeApplication.java  
  (classe avec  main , annotée  @SpringBootApplication ).
- Frontend :  bibliotheque-frontend/src/main.ts  (bootstrap d' AppModule  via  platformBrowserDynamic ).

3. Quel fichier contient l'adresse de la base de données ?                                                                                                                                                                
   bibliotheque-backend/src/main/resources/application.properties  
   →  spring.datasource.url=jdbc:postgresql://localhost:5436/bibliotheque_db . (La définition du conteneur db est dans  bibliotheque-backend/docker-        
   compose.yml .)

4. Quel fichier décide qu'une URL est accessible sans être connecté ?                                                                                                                                                     
   bibliotheque-backend/src/main/java/com/ibizabroker/bibliotheque/configuration/WebSecurityConfiguration.java  
   → les chemins listés dans  .antMatchers(...).permitAll()  (ex.  /authenticate ,  /borrow/** ), le reste     
   est  authenticated() .

5. Dans le frontend, où sont écrits les appels réseau ?                                                                                                                                                                   
   Dans les services Angular du dossier  bibliotheque-frontend/src/app/_service/  
   ( books.service.ts ,  users.service.ts ,  borrow.service.ts ,  user-auth.service.ts ), qui utilisent  HttpClient  avec pour base  http:/   
   /localhost:8080 .     

6. Quels dossiers ne sont pas versionnés, et pourquoi ?                                                                                                                                                                   
node_modules/  (dépendances npm, régénérables avec  npm install ),  target/  (classes Java compilées par Maven),  dist/  (build de sortie),  .idea/  et  .angular/  (config/cache de l'IDE et d'Angular CLI),  .         
vscode/ . Ils sont exclus via les fichiers  .gitignore  car ce sont des artefacts générés ou des réglages locaux, pas du code source. 


ÉPREUVE SÉANCE 2 : Vendredi, 21 aout 2026

# Rapport — Module Réservation

## Objectif

Ajouter au projet de gestion de bibliothèque un système de réservation : un adhérent peut réserver un livre qui n'est pas disponible, et sera prévenu quand un exemplaire revient.

## Fichiers créés

| Fichier                                 | Rôle                                                                                             |
|-----------------------------------------|--------------------------------------------------------------------------------------------------|
| `entity/Reservation.java`               | La table en base de données. Contient le livre réservé, l'adhérent, les dates, et le statut.     |
| `entity/StatutReservation.java`         | La liste des statuts possibles : EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE.              |
| `dao/ReservationRepository.java`        | Les requêtes vers la base de données (chercher, compter, filtrer les réservations).              |
| `dto/ReservationRequestDTO.java`        | Ce que le client envoie pour créer une réservation : juste l'ID du livre et l'ID de l'adhérent.  |
| `dto/ReservationResponseDTO.java`       | Ce que l'API renvoie au client : les infos de la réservation, sans exposer directement l'entité. |
| `exceptions/BadRequestException.java`   | Erreur renvoyée quand une donnée obligatoire manque (code 400).                                  |
| `exceptions/ConflictException.java`     | Erreur renvoyée quand une règle de gestion est violée (code 409).                                |
| `service/ReservationService.java`       | Toute la logique métier : c'est ici que les règles de gestion (RG-01 à RG-06) sont vérifiées.    |
| `controller/ReservationController.java` | Les 5 endpoints de l'API. Ne fait que recevoir la requête et appeler le service.                 |

## Fichier modifié

| Fichier                                       | Modification                                                                                           |
|-----------------------------------------------|--------------------------------------------------------------------------------------------------------|
| `configuration/WebSecurityConfiguration.java` | Ajout de `/api/reservations/**` dans les routes accessibles sans authentification, comme `/borrow/**`. |

## Les 5 endpoints

| Méthode   | Chemin                           | Ce qu'il fait                                                 |
|-----------|----------------------------------|---------------------------------------------------------------|
| POST      | `/api/reservations`              | Crée une nouvelle réservation                                 |
| GET       | `/api/reservations`              | Liste les réservations (filtrable par statut et par adhérent) |
| GET       | `/api/reservations/{id}`         | Affiche une réservation précise                               |
| PATCH     | `/api/reservations/{id}/annuler` | Annule une réservation                                        |
| DELETE    | `/api/reservations/{id}`         | Supprime une réservation                                      |

## Où sont implémentées les règles de gestion

- **RG-01** (on ne réserve qu'un livre indisponible) — vérifié dans `ReservationService.creerReservation()`, avant de créer la réservation : si le livre a encore des copies disponibles, la création est refusée.

- **RG-02** (une seule réservation active par adhérent sur un même livre) — vérifié dans `ReservationService.creerReservation()`, en cherchant si une réservation active existe déjà pour ce couple livre/adhérent.

- **RG-03** (maximum 3 réservations actives par adhérent) — vérifié dans `ReservationService.creerReservation()`, en comptant les réservations actives de l'adhérent avant d'en autoriser une nouvelle.

- **RG-04** (date d'expiration = date de réservation + 7 jours, calculée par le serveur) — calculé automatiquement dans `ReservationService.calculerDateExpiration()`. Le client ne peut pas fournir cette date lui-même, car elle n'existe pas dans le DTO d'entrée.

- **RG-05** (une réservation ne peut être annulée que si elle est EN_ATTENTE ou DISPONIBLE) — vérifié dans `ReservationService.annulerReservation()`, avant de changer le statut.

- **RG-06** (une réservation ANNULEE, EXPIREE ou HONOREE ne peut plus changer d'état) — garanti automatiquement par la vérification de RG-05 : seules les réservations EN_ATTENTE/DISPONIBLE passent par cette méthode, donc un statut final ne peut jamais être modifié à nouveau.

## Choix techniques

- **Architecture en couches** : entité → repository → service → contrôleur, comme demandé. Le contrôleur ne contient aucune logique métier, il délègue tout au service.
- **DTO en entrée et en sortie** : l'entité `Reservation` n'est jamais renvoyée directement au client, ni reçue directement du client. Cela évite que le client puisse manipuler des champs qu'il ne devrait pas contrôler (comme les dates ou le statut).
- **Relations JPA réelles** : contrairement à l'entité `Borrow` existante qui stocke de simples ID, `Reservation` utilise de vraies relations `@ManyToOne` vers `Books` et `Users`, comme demandé dans l'énoncé.
- **Gestion des erreurs** : chaque erreur métier renvoie un code HTTP précis avec un message qui nomme la règle violée (ex : "RG-01 : le livre ... est disponible, il ne peut pas être réservé"), plutôt qu'un message générique.
- **Documentation Swagger** : chaque endpoint est annoté avec ses codes de retour possibles (200, 201, 204, 400, 404, 409), visibles automatiquement dans `/swagger-ui.html`.

## Ce qui n'a pas été implémenté (bonus optionnels)

- Test unitaire sur RG-03
- Endpoint listant les réservations expirées
- Passage automatique en EXPIREE des réservations dont la date est dépassée


ÉPREUVE SÉANCE 3 : Vendredi, 28 août 2026

# Rapport — Écran de gestion des réservations (Frontend Angular)

## Objectif

Consommer l'API de réservation (créée en séance 2) depuis le frontend Angular pour fournir un écran unique permettant de lister, créer et annuler des réservations.

## Fichiers créés

| Fichier                                                                 | Rôle                                                                                                                           |
|-------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------|
| `_model/reservation.ts`                                                 | Modèle TypeScript correspondant au `ReservationResponseDTO` (reservationId, bookId, bookName, userId, userName, dates, statut) |
| `_model/reservation-request.ts`                                         | Modèle TypeScript correspondant au `ReservationRequestDTO` (bookId, userId)                                                    |
| `_service/reservation.service.ts`                                       | Service dédié aux appels API : 5 méthodes pour les 5 endpoints REST (CRUD + annulation)                                        |
| `reservations/reservations.component.ts/html/css`                       | **Conteneur principal** — orchestre l'état (chargement, données, erreur, liste vide) et les appels API                         |
| `reservation-list/reservation-list.component.ts/html/css`               | **Composant liste** — tableau avec colonnes, badges colorés par statut, bouton Annuler conditionnel                            |
| `reservation-create-form/reservation-create-form.component.ts/html/css` | **Composant formulaire** — deux dropdowns (livres/adhérents) alimentés par l'API, validation, gestion des erreurs métier       |

## Fichiers modifiés

| Fichier                 | Modification                                                                                                                  |
|-------------------------|-------------------------------------------------------------------------------------------------------------------------------|
| `app-routing.module.ts` | Ajout de la route `/reservations` avec guard `AuthGuard` (rôle `User`)                                                        |
| `app.module.ts`         | Déclaration des 3 nouveaux composants (`ReservationsComponent`, `ReservationListComponent`, `ReservationCreateFormComponent`) |
| `header.component.html` | Ajout du lien de navigation "Réservations" dans la navbar (visible pour le rôle `User`)                                       |

## Architecture frontend

L'écran est découpé en 3 composants selon le pattern conteneur/présentation :

```
reservations/ (conteneur)
├── reservation-create-form/ (formulaire)
└── reservation-list/ (liste)
```

- **Le conteneur** (`ReservationsComponent`) gère tout l'état : chargement, données, erreurs, filtre. Il transmet les données aux enfants via `@Input` et reçoit les événements via `@Output`.
- **Le service** (`ReservationService`) est le seul à effectuer des appels HTTP. Aucun `HttpClient` n'est utilisé directement dans un composant.
- **Aucune donnée codée en dur** : livres, adhérents et réservations proviennent entièrement de l'API.

## Les 4 états de l'écran

| État           | Ce que l'utilisateur voit                                                                        |
|----------------|--------------------------------------------------------------------------------------------------|
| **Chargement** | Un spinner Bootstrap avec le message "Chargement des réservations en cours..."                   |
| **Données**    | Le tableau rempli avec les réservations, badges de statut colorés, bouton Annuler par ligne      |
| **Liste vide** | Un message explicite "Aucune réservation trouvée" (pas un tableau vide sans en-tête)             |
| **Erreur**     | Un message d'erreur compréhensible (ex: "Le serveur est injoignable") avec un bouton "Réessayer" |

## Liste des réservations

**Colonnes affichées :** titre du livre, nom de l'adhérent, statut (badge coloré), date de réservation, date d'expiration, action.

**Filtre par statut :** un sélecteur avec les options TOUS, EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE. Le changement de filtre recharge automatiquement la liste depuis l'API.

**Badges de couleur par statut :**
- EN_ATTENTE → jaune (warning)
- DISPONIBLE → vert (success)
- ANNULEE → gris (secondary)
- EXPIREE → rouge (danger)
- HONOREE → bleu (info)

## Formulaire de création

- **Deux champs** : livre et adhérent, présentés en listes déroulantes alimentées par les endpoints existants (`GET /admin/books` et `GET /admin/users`).
- **Validation avant envoi** : le bouton "Réserver" reste inactif tant que les deux champs ne sont pas renseignés (`[disabled]="!formulaireValide"`).
- **Après succès** : la liste se rafraîchit automatiquement et la nouvelle réservation apparaît, sans rechargement de la page.

## Traitement des erreurs métier

L'API renvoie des erreurs HTTP significatives, et l'écran les affiche de manière lisible :

| Situation                               | Code reçu   | Affichage côté frontend                                                       |
|-----------------------------------------|-------------|-------------------------------------------------------------------------------|
| Livre disponible (RG-01)                | 409         | Le message du serveur s'affiche dans une alerte rouge au-dessus du formulaire |
| Réservation déjà existante (RG-02)      | 409         | Idem                                                                          |
| Quota de 3 réservations atteint (RG-03) | 409         | Idem                                                                          |
| Champ manquant                          | 400         | Le message de validation du serveur s'affiche                                 |
| Livre ou adhérent inexistant            | 404         | "Livre ou adhérent introuvable"                                               |
| Serveur injoignable                     | 0           | "Le serveur est injoignable. Vérifiez que le backend est démarré."            |

Aucun `alert()` générique ni échec silencieux n'est utilisé pour les erreurs de création.

## Annulation

- Un bouton "Annuler" par ligne, qui appelle `PATCH /api/reservations/{id}/annuler`.
- Le bouton n'apparaît **que si le statut est EN_ATTENTE ou DISPONIBLE** (`*ngIf="peutAnnuler(r.statut)"`).
- Une **confirmation** est demandée via `confirm()` avant d'envoyer l'appel.
- En cas de succès, la liste est rechargée et le statut se met à jour.
- En cas d'erreur 409, le message du serveur s'affiche dans un `alert()`.

## Design responsive

L'interface s'adapte aux petits écrans :

- Le formulaire passe en **colonnes empilées** sur mobile (`col-12 col-md-5` / `col-12 col-md-2`).
- Le tableau est enveloppé dans un conteneur `table-responsive-custom` avec défilement horizontal.
- Les textes et boutons du tableau sont réduits en taille sur mobile (`font-size: 0.8rem`).
- Le filtre par statut passe en pleine largeur sur mobile.

## Branche et livrable

- **Branche :** `feature/reservation-ui-prenom-nom`

## Barème

| Élément                                                         | Points   |
|-----------------------------------------------------------------|----------|
| Liste fonctionnelle avec colonnes et filtre par statut          | 8        |
| Les quatre états correctement gérés                             | 6        |
| Formulaire fonctionnel, listes déroulantes alimentées par l'API | 6        |
| Affichage lisible des erreurs métier (409, 400, 404)            | 8        |
| Annulation avec confirmation et mise à jour de la liste         | 5        |
| Architecture : service isolé, composants découpés               | 5        |
| **Total**                                                       | **38**   |

## Bonuses optionnels implémentés

- Badge de couleur par statut dans la liste des réservations
- Design responsive pour les petits écrans