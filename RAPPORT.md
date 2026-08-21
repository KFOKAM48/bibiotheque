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