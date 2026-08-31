# Commandes cURL de recette — API Bibliotheque

Toutes les commandes ci-dessous ont ete jouees contre l'instance Docker
`http://localhost:8090` ; les codes annonces sont ceux **reellement observes**,
pas ceux annonces par la documentation OpenAPI (les ecarts sont signales).

Le parcours automatise equivalent est `qa/smoke-test.sh`, qui cree ses propres
comptes et les supprime en sortie.

```bash
export API=http://localhost:8090
```

## 0. Jetons

```bash
# Jeton administrateur — role Admin, ouvre /admin/**
export TOKEN_ADMIN=$(curl -s -X POST $API/authenticate \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123"}' | python3 -c 'import sys,json;print(json.load(sys.stdin)["jwtToken"])')

# Jeton adherent — role User, doit se heurter aux 403
export TOKEN_A1=$(curl -s -X POST $API/authenticate \
  -H 'Content-Type: application/json' \
  -d '{"username":"A1","password":"a1123"}' | python3 -c 'import sys,json;print(json.load(sys.stdin)["jwtToken"])')
```

Les identifiants sont ceux de la migration `V2__seed_utilisateurs.sql`
(`admin/admin123`, `A1/a1123`, `A2/a2123`, `A3/a3123`) et sont **sensibles a la
casse**.

---

## 1. Authentification — `POST /authenticate`

```bash
# 200 — nominal. Renvoie {user, jwtToken}.
# `user` est un DTO : plus d'empreinte BCrypt dans la reponse (corrige).
curl -s -X POST $API/authenticate \
  -H 'Content-Type: application/json' \
  -d '{"username":"A1","password":"a1123"}'

# 401 — mot de passe incorrect.
# CORRIGE : le corps porte {"status":"401","message":"INVALID_CREDENTIALS"},
# conformement a l'OpenAPI. Le service levait auparavant une Exception generique
# que la chaine de filtres traduisait en 401 sans corps exploitable.
curl -i -X POST $API/authenticate \
  -H 'Content-Type: application/json' \
  -d '{"username":"A1","password":"mauvais"}'

# 401 — compte inexistant (indistinguable du cas precedent, ce qui est correct).
curl -i -X POST $API/authenticate \
  -H 'Content-Type: application/json' \
  -d '{"username":"compte-qui-nexiste-pas","password":"x"}'

# 401 — l'identifiant est sensible a la casse : « a1 » n'est pas « A1 ».
curl -i -X POST $API/authenticate \
  -H 'Content-Type: application/json' \
  -d '{"username":"a1","password":"a1123"}'

# 400 — JSON malforme.
curl -i -X POST $API/authenticate \
  -H 'Content-Type: application/json' -d '{"username":'

# 415 — Content-Type absent ou non JSON.
curl -i -X POST $API/authenticate -d '{"username":"A1","password":"a1123"}'
```

### Validite du jeton

```bash
# 401 — aucun en-tete Authorization.
curl -i $API/admin/books

# 401 — jeton illisible.
curl -i $API/admin/books -H 'Authorization: Bearer pas.un.jeton'

# 401 — schema autre que Bearer.
curl -i $API/admin/books -H "Authorization: Basic $TOKEN_A1"

# 200 — jeton valide.
curl -i $API/admin/books -H "Authorization: Bearer $TOKEN_A1"
```

---

## 2. Catalogue — `/admin/books`

Matrice d'autorisation : les deux routes de **lecture** sont ouvertes a tout
compte authentifie ; les trois routes d'ecriture exigent le role Admin.

```bash
# 401 — sans jeton.
curl -i $API/admin/books

# 200 — la liste accepte un simple adherent.
curl -i $API/admin/books -H "Authorization: Bearer $TOKEN_A1"

# 200 — le detail aussi. Il exigeait le role Admin alors qu'il ne renvoie pas un
# champ de plus que la liste : les deux routes sont desormais alignees.
curl -i $API/admin/books/1 -H "Authorization: Bearer $TOKEN_A1"

# 200 — le meme appel sous jeton admin.
curl -i $API/admin/books/1 -H "Authorization: Bearer $TOKEN_ADMIN"

# 201 — creation. L'identifiant est genere, le corps le renvoie.
# bookName, bookAuthor et noOfCopies sont obligatoires ; bookGenre est facultatif.
curl -s -X POST $API/admin/books \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"bookName":"QA - Les Soleils des independances","bookAuthor":"Ahmadou Kourouma","bookGenre":"Roman","noOfCopies":0}'

# 403 — creation refusee a l'adherent. Le corps doit etre valide : Bean
# Validation s'applique a la liaison des arguments, donc avant @PreAuthorize, et
# un corps incomplet ressortirait en 400 au lieu du 403 attendu.
curl -i -X POST $API/admin/books \
  -H "Authorization: Bearer $TOKEN_A1" -H 'Content-Type: application/json' \
  -d '{"bookName":"QA - refuse","bookAuthor":"QA","noOfCopies":1}'

# 404 — identifiant inexistant (GET, PUT et DELETE se comportent pareil).
curl -i $API/admin/books/999999 -H "Authorization: Bearer $TOKEN_ADMIN"

# 400 — identifiant non numerique.
# Le message expose l'exception interne : « For input string: "abc" ».
curl -i $API/admin/books/abc -H "Authorization: Bearer $TOKEN_ADMIN"

# 200 — suppression. Repond {"deleted": true}, et non 204.
curl -s -X DELETE $API/admin/books/<ID> -H "Authorization: Bearer $TOKEN_ADMIN"
```

### Validation du corps

```bash
# 400 — CORRIGE : un stock negatif est refuse, et le message nomme le champ.
# RG-01 lit « noOfCopies > 0 » : un livre a -5 passait pour indisponible, donc
# reservable, et l'incoherence se propageait jusqu'au module Reservation.
curl -i -X POST $API/admin/books \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"bookName":"QA - Stock negatif","bookAuthor":"QA","bookGenre":"Test","noOfCopies":-5}'

# 400 — CORRIGE : un livre entierement vide est refuse.
curl -i -X POST $API/admin/books \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' -d '{}'

# 201 — zero exemplaire reste accepte : c'est un livre indisponible, pas une erreur.
curl -s -X POST $API/admin/books \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"bookName":"QA - Tous sortis","bookAuthor":"QA","noOfCopies":0}'

# 409 — CORRIGE : un livre encore reserve (EN_ATTENTE ou DISPONIBLE) n'est plus
# supprimable, et le message nomme ce qui bloque. Auparavant : 500 sur violation
# de cle etrangere.
curl -i -X DELETE $API/admin/books/<ID_AVEC_RESERVATION> -H "Authorization: Bearer $TOKEN_ADMIN"

# 409 — meme refus si un adherent detient encore un exemplaire.
curl -i -X DELETE $API/admin/books/<ID_AVEC_EMPRUNT_EN_COURS> -H "Authorization: Bearer $TOKEN_ADMIN"

# 200 — en revanche un emprunt DEJA RENDU ne bloque pas : bloquer sur
# l'historique rendrait indelebile tout livre ayant un jour ete emprunte. La
# ligne d'historique part avec le livre — depuis la migration V4 elle le
# reference par cle etrangere, la laisser en place rendrait la suppression
# impossible (constat 10, corrige).
curl -s -X DELETE $API/admin/books/<ID_SANS_EMPRUNT_EN_COURS> -H "Authorization: Bearer $TOKEN_ADMIN"
```

---

## 3. Reservations — `/api/reservations`

> **Jeton obligatoire.** Le groupe entier etait en `permitAll` : n'importe qui
> pouvait reserver, annuler ou supprimer, au nom de n'importe quel adherent.
> Desormais un adherent n'agit que sur ses propres reservations, un
> administrateur sur celles de tous. Les exemples ci-dessous utilisent
> `$TOKEN_ADMIN` ; avec `$TOKEN_A1`, `adherentId` doit valoir 151.

```bash
# 401 — sans jeton, sur chacune des cinq routes.
curl -i $API/api/reservations

# 403 — un adherent qui reserve au nom d'un autre.
curl -i -X POST $API/api/reservations \
  -H "Authorization: Bearer $TOKEN_A1" -H 'Content-Type: application/json' \
  -d '{"livreId":102,"adherentId":1}'

# 403 — consulter, annuler ou supprimer la reservation d'autrui.
curl -i $API/api/reservations/<ID_D_UN_AUTRE> -H "Authorization: Bearer $TOKEN_A1"

# 200 — sans filtre, un adherent ne voit que les siennes.
curl -s $API/api/reservations -H "Authorization: Bearer $TOKEN_A1"

# 403 — et reclamer explicitement celles d'un autre est refuse.
curl -i "$API/api/reservations?adherentId=1" -H "Authorization: Bearer $TOKEN_A1"
```

### Creation

```bash
# 201 — nominal. Le livre doit etre INDISPONIBLE (noOfCopies = 0).
# Le serveur impose statut, dateReservation et dateExpiration ; le client ne
# fournit que les deux identifiants.
curl -s -X POST $API/api/reservations \
  -H 'Content-Type: application/json' \
  -d '{"livreId":102,"adherentId":151}'

# 201 — un « statut » injecte dans le corps est ignore : la reponse reste EN_ATTENTE.
curl -s -X POST $API/api/reservations \
  -H 'Content-Type: application/json' \
  -d '{"livreId":102,"adherentId":151,"statut":"HONOREE"}'
```

### Requetes invalides

```bash
# 400 — livreId manquant. {"status":"400","message":"Le champ livreId est obligatoire."}
curl -i -X POST $API/api/reservations \
  -H 'Content-Type: application/json' -d '{"adherentId":151}'

# 400 — adherentId manquant.
curl -i -X POST $API/api/reservations \
  -H 'Content-Type: application/json' -d '{"livreId":102}'

# 400 — corps vide : livreId est signale en premier.
curl -i -X POST $API/api/reservations -H 'Content-Type: application/json' -d '{}'

# 400 — JSON malforme.
curl -i -X POST $API/api/reservations -H 'Content-Type: application/json' -d '{"livreId":'

# 415 — Content-Type absent.
curl -i -X POST $API/api/reservations -d '{"livreId":102,"adherentId":151}'

# 404 — livre inexistant. L'identifiant est repris dans le message.
curl -i -X POST $API/api/reservations \
  -H 'Content-Type: application/json' -d '{"livreId":999999,"adherentId":151}'

# 404 — adherent inexistant.
curl -i -X POST $API/api/reservations \
  -H 'Content-Type: application/json' -d '{"livreId":102,"adherentId":999999}'
```

### Regles de gestion — toutes en 409

```bash
# 409 RG-01 — le livre est en stock, il n'a pas a etre reserve.
curl -i -X POST $API/api/reservations \
  -H 'Content-Type: application/json' -d '{"livreId":<LIVRE_EN_STOCK>,"adherentId":151}'

# 409 RG-02 — rejouer exactement la meme creation une seconde fois.
curl -i -X POST $API/api/reservations \
  -H 'Content-Type: application/json' -d '{"livreId":102,"adherentId":151}'

# 409 RG-03 — quatrieme reservation active du meme adherent.
# Prerequis : trois reservations actives sur trois livres indisponibles distincts.
curl -i -X POST $API/api/reservations \
  -H 'Content-Type: application/json' -d '{"livreId":<QUATRIEME>,"adherentId":151}'

# RG-04 — se lit sur la reponse du 201 : dateExpiration = dateReservation + 7 jours.
curl -s -X POST $API/api/reservations \
  -H 'Content-Type: application/json' -d '{"livreId":102,"adherentId":151}' \
  | python3 -c 'import sys,json;d=json.load(sys.stdin);print(d["dateReservation"],"->",d["dateExpiration"])'
```

### Consultation

```bash
# 200 — liste complete.
curl -s $API/api/reservations

# 200 — filtre par statut.
curl -s "$API/api/reservations?statut=EN_ATTENTE"

# 200 — filtre par adherent.
curl -s "$API/api/reservations?adherentId=151"

# 200 — les deux filtres se combinent.
curl -s "$API/api/reservations?statut=EN_ATTENTE&adherentId=151"

# 400 — valeur hors enumeration.
# Le message expose le nom de classe interne :
# « No enum constant com.ibizabroker.bibliotheque.entity.ReservationStatut.NIMPORTEQUOI »
curl -i "$API/api/reservations?statut=NIMPORTEQUOI"

# 200 — consultation par identifiant.
curl -s $API/api/reservations/1

# 404 — identifiant inexistant.
curl -i $API/api/reservations/999999

# 400 — identifiant non numerique (message « For input string: "abc" »).
curl -i $API/api/reservations/abc
```

### RG-04 : expiration et mise a disposition

```bash
# Le cycle complet, jouable a la main sur un livre indisponible :
#
#   1. reserver le livre        -> 201, statut EN_ATTENTE
#   2. rendre un exemplaire     -> la reservation passe DISPONIBLE
#   3. annuler                  -> 200 (RG-05 accepte DISPONIBLE)
#
# Avant correction, le statut DISPONIBLE n'etait ecrit nulle part : la
# reservation restait EN_ATTENTE meme une fois le livre revenu en rayon, et la
# branche DISPONIBLE de RG-05 etait inatteignable.
curl -s -X POST $API/api/reservations \
  -H 'Content-Type: application/json' -d '{"livreId":<LIVRE_EPUISE>,"adherentId":151}'

curl -s -X PUT $API/borrow -H 'Content-Type: application/json' -d '{"borrowId":<EMPRUNT_EN_COURS>}'

# statut attendu : DISPONIBLE
curl -s $API/api/reservations/<ID> | python3 -c 'import sys,json;print(json.load(sys.stdin)["statut"])'

# Seul le PREMIER reservataire est servi : les suivants restent EN_ATTENTE.
curl -s "$API/api/reservations?statut=DISPONIBLE"

# Les reservations echues passent en EXPIREE, ce qui libere leur place du quota
# RG-03. Deux declencheurs :
#   - le balayage periodique (app.reservation.expiration.intervalle-ms, 15 min) ;
#   - la creation d'une reservation, qui solde d'abord les echues de l'adherent.
curl -s "$API/api/reservations?statut=EXPIREE"

# Une reservation EXPIREE est un etat terminal : 409 RG-06 a l'annulation.
curl -i -X PATCH $API/api/reservations/<ID_EXPIREE>/annuler
```

L'echeance n'est pas repoussee au passage en `DISPONIBLE` : RG-04 fixe la
validite a sept jours a compter de la **reservation**, pas de la mise a
disposition.

### Annulation et suppression

```bash
# 200 — annulation depuis EN_ATTENTE ou DISPONIBLE, le statut passe a ANNULEE.
curl -s -X PATCH $API/api/reservations/<ID>/annuler

# 409 RG-06 — rejouer l'annulation : une reservation terminee ne change plus d'etat.
curl -i -X PATCH $API/api/reservations/<ID>/annuler

# 404 — reservation inexistante.
curl -i -X PATCH $API/api/reservations/999999/annuler

# 204 — suppression definitive, sans corps.
curl -i -X DELETE $API/api/reservations/<ID>

# 404 — rejouer la suppression.
curl -i -X DELETE $API/api/reservations/<ID>
```

---

## 4. Emprunts — `/borrow`

> **Jeton obligatoire**, avec la meme regle que les reservations : un adherent
> n'emprunte et ne rend que pour lui-meme. Deux routes exposent l'activite de
> tous et sont reservees aux administrateurs — `GET /borrow`, qui nomme qui
> detient quoi, et `GET /borrow/book/{id}`, qui liste les emprunteurs
> successifs d'un livre.

```bash
# 401 — sans jeton.
curl -i $API/borrow

# 403 — emprunter au nom d'un autre.
curl -i -X POST $API/borrow -H "Authorization: Bearer $TOKEN_A1" \
  -H 'Content-Type: application/json' -d '{"userId":1,"bookId":2}'

# 403 — rendre l'emprunt d'un autre, lister tous les emprunts, ou lire
# l'historique d'un livre, sous un jeton d'adherent.
curl -i $API/borrow -H "Authorization: Bearer $TOKEN_A1"
curl -i $API/borrow/book/2 -H "Authorization: Bearer $TOKEN_A1"
curl -i $API/borrow/user/1 -H "Authorization: Bearer $TOKEN_A1"

# 200 — ses propres emprunts restent accessibles.
curl -s $API/borrow/user/151 -H "Authorization: Bearer $TOKEN_A1"
```

```bash
# 201 — CORRIGE : emprunt reussi, l'emprunt cree est renvoye en JSON.
# Auparavant : 200 et une phrase en texte brut, que le frontend Angular
# n'arrivait meme pas a lire — HttpClient parse en JSON par defaut, la reponse
# partait donc systematiquement dans son callback d'erreur.
curl -s -X POST $API/borrow \
  -H 'Content-Type: application/json' -d '{"userId":151,"bookId":<LIVRE_EN_STOCK>}'

# 409 — CORRIGE : rupture de stock. Auparavant un 200 accompagne du message
# « is out of stock! », alors qu'aucun emprunt n'etait enregistre.
curl -i -X POST $API/borrow \
  -H 'Content-Type: application/json' -d '{"userId":151,"bookId":<LIVRE_A_ZERO>}'

# 404 — CORRIGE : identifiant inconnu, sur userId comme sur bookId.
# Auparavant 500 : le controleur faisait Optional.get() sans verification.
curl -i -X POST $API/borrow \
  -H 'Content-Type: application/json' -d '{"userId":999999,"bookId":2}'
curl -i -X POST $API/borrow \
  -H 'Content-Type: application/json' -d '{"userId":151,"bookId":999999}'

# 400 — champ obligatoire manquant.
curl -i -X POST $API/borrow -H 'Content-Type: application/json' -d '{"bookId":2}'

# 200 — liste des emprunts. Dates au format dd-MM-yyyy.
curl -s $API/borrow

# 200 — retour d'un livre : seul borrowId est lu dans le corps.
# Si des adherents attendent ce livre, le premier de la file passe DISPONIBLE.
curl -s -X PUT $API/borrow -H 'Content-Type: application/json' -d '{"borrowId":<ID>}'

# 409 — CORRIGE (constat 08) : rejouer le retour est refuse. Il incrementait le
# stock une seconde fois, et le catalogue finissait par annoncer plus
# d'exemplaires que la bibliotheque n'en possede — un rechargement de page
# suffisait a le provoquer.
curl -i -X PUT $API/borrow -H "Authorization: Bearer $TOKEN_ADMIN" \
  -H 'Content-Type: application/json' -d '{"borrowId":<ID_DEJA_RENDU>}'

# 404 — CORRIGE : emprunt inconnu. Auparavant 500.
curl -i -X PUT $API/borrow -H 'Content-Type: application/json' -d '{"borrowId":999999}'

# 400 — borrowId manquant.
curl -i -X PUT $API/borrow -H 'Content-Type: application/json' -d '{}'

# 200 — listes vides plutot que 404 sur identifiant inconnu.
curl -s $API/borrow/user/999999
curl -s $API/borrow/book/999999
```

### RG-07 et HONOREE : l'exemplaire promis, puis servi

```bash
# Contexte : le livre a ete rendu, et sa file d'attente a bascule le premier
# reservataire en DISPONIBLE. Un exemplaire lui est donc mis de cote.

# 409 — RG-07 : un tiers ne peut pas prendre cet exemplaire.
curl -i -X POST $API/borrow -H "Authorization: Bearer $TOKEN_ADMIN" \
  -H 'Content-Type: application/json' -d '{"userId":<AUTRE_ADHERENT>,"bookId":<LIVRE>}'

# 201 — le reservataire, lui, emprunte sans difficulte...
curl -s -X POST $API/borrow -H "Authorization: Bearer $TOKEN_ADMIN" \
  -H 'Content-Type: application/json' -d '{"userId":<RESERVATAIRE>,"bookId":<LIVRE>}'

# ... et sa reservation passe HONOREE, ce qui libere sa place du quota RG-03.
curl -s $API/api/reservations/<ID> -H "Authorization: Bearer $TOKEN_ADMIN"
```

> **Changements de contrat.** `POST /borrow` renvoie 201 et du JSON, la ou il
> renvoyait 200 et une phrase en anglais. La reponse porte desormais aussi
> `bookName`, `userName` et `enRetard`, pour eviter au client une requete par
> ligne affichee.

---

## 5. Comptes — `/admin/users`

```bash
# 401 — sans jeton.
curl -i $API/admin/users

# 403 — liste refusee a l'adherent.
curl -i $API/admin/users -H "Authorization: Bearer $TOKEN_A1"

# 200 — sous jeton admin.
# CORRIGE : la reponse est un DTO, elle n'expose plus aucune empreinte BCrypt.
curl -s $API/admin/users -H "Authorization: Bearer $TOKEN_ADMIN"

# 404 — compte inexistant.
curl -i $API/admin/users/999999 -H "Authorization: Bearer $TOKEN_ADMIN"

# 200 — modification. Le mot de passe n'est pas modifiable par cette route :
# il a la sienne, PUT /admin/users/{id}/password.
curl -s -X PUT $API/admin/users/151 \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"username":"A1","name":"Adherent A1 renomme","role":[{"roleId":2,"roleName":"User"}]}'
```

### Routes ajoutees

```bash
# 200 — le compte du porteur du jeton. Sans elle, un client qui a perdu la
# reponse de connexion — un rechargement de page suffit — n'a aucun moyen de
# retrouver son userId, que reclament presque toutes les routes metier.
curl -s $API/me -H "Authorization: Bearer $TOKEN_A1"

# 200 — les roles existants, avec leur identifiant. C'est la source des listes
# deroulantes de role ; sans elle le client saisit un nom a la main, et la
# moindre faute de frappe est refusee en 400 a la creation du compte.
curl -s $API/admin/roles -H "Authorization: Bearer $TOKEN_A1"

# 204 — un administrateur change le mot de passe de n'importe quel compte, sans
# avoir a connaitre l'ancien.
curl -i -X PUT $API/admin/users/151/password \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"nouveauMotDePasse":"nouveau-secret"}'

# 204 — un adherent change le sien, et doit alors fournir l'ancien : un jeton
# vole ne doit pas suffire a verrouiller le compte de son proprietaire.
curl -i -X PUT $API/admin/users/151/password \
  -H "Authorization: Bearer $TOKEN_A1" -H 'Content-Type: application/json' \
  -d '{"motDePasseActuel":"a1123","nouveauMotDePasse":"nouveau-secret"}'

# 409 — ancien mot de passe faux. 403 sur le compte d'un autre.
# 400 — nouveau mot de passe absent ou de moins de 4 caracteres.

# 204 — suppression d'un compte. Emporte son historique d'emprunts clos et ses
# reservations soldees.
curl -i -X DELETE $API/admin/users/<ID> -H "Authorization: Bearer $TOKEN_ADMIN"

# 409 — refusee tant que le compte detient un livre ou porte une reservation
# active, et lorsqu'un administrateur tente de se supprimer lui-meme.
curl -i -X DELETE $API/admin/users/<ID_AVEC_EMPRUNT> -H "Authorization: Bearer $TOKEN_ADMIN"
```

### Non-regression des deux failles critiques

Ces commandes verifiaient deux failles ; elles verifient desormais leur
correction. Elles sont sans danger pour la base : aucune ne cree quoi que ce
soit lorsqu'elle se comporte comme attendu.

```bash
# 403 — CORRIGE : @PreAuthorize a ete retabli sur POST /admin/users.
# Un adherent ne peut plus creer de compte, et donc plus s'octroyer le role Admin.
curl -i -X POST $API/admin/users \
  -H "Authorization: Bearer $TOKEN_A1" -H 'Content-Type: application/json' \
  -d '{"username":"escalade","name":"Escalade","password":"secret","role":[{"roleName":"Admin"}]}'

# 201 — la creation reste evidemment possible sous jeton administrateur.
curl -s -X POST $API/admin/users \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"username":"qa-legitime","name":"QA","password":"secret","role":[{"roleName":"User"}]}'

# 409 — CORRIGE : username est desormais unique (contrainte uk_users_username,
# migration V3) et le controleur renvoie un conflit explicite.
curl -i -X POST $API/admin/users \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"username":"admin","name":"Doublon","password":"autre-secret","role":[{"roleName":"User"}]}'

# 200 — et le compte vise reste connectable, ce qui n'etait plus le cas avant.
curl -s -X POST $API/authenticate -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123"}'

# 409 — le renommage etait le second vecteur du meme defaut : PUT posait
# l'identifiant sans aucun controle.
curl -i -X PUT $API/admin/users/151 \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"username":"admin","name":"Vol d identite","role":[{"roleId":2,"roleName":"User"}]}'

# 400 — un compte sans identifiant de connexion est refuse.
# Necessaire : PostgreSQL ne considere pas deux NULL comme egaux, la contrainte
# UNIQUE seule laisserait passer autant de comptes sans username que voulu.
curl -i -X POST $API/admin/users \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"name":"QA","password":"secret","role":[{"roleName":"User"}]}'

# 400 — CORRIGE : un mot de passe vide est refuse. passwordEncoder.encode("") ne
# leve pas : la chaine vide etait chiffree et stockee comme un mot de passe
# ordinaire, et le compte paraissait normal.
curl -i -X POST $API/admin/users \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"username":"qa-vide","name":"QA","password":"","role":[{"roleName":"User"}]}'

# 400 — CORRIGE : un compte sans role est refuse. Il s'authentifiait mais ne
# portait aucune autorite : toutes les routes lui repondaient 403.
curl -i -X POST $API/admin/users \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"username":"qa-sans-role","name":"QA","password":"secret"}'
```

### Resolution des roles

```bash
# 201 — CORRIGE : recopier un role avec son roleId, tel que renvoye par
# GET /admin/users, fonctionne desormais. Le CascadeType.ALL sur Users.role a
# ete retire : le role n'est plus presente a persist(), seule la ligne de
# USER_ROLE est ecrite.
curl -s -X POST $API/admin/users \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"username":"qa-role-id","name":"QA","password":"secret","role":[{"roleId":1,"roleName":"Admin"}]}'

# 201 — un role decrit par son seul nom pointe sur la ligne existante, au lieu
# d'en inserer une nouvelle a chaque appel. A verifier apres coup :
#   SELECT role_id, role_name FROM role;   -- doit rester a 2 lignes
curl -s -X POST $API/admin/users \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"username":"qa-role-nom","name":"QA","password":"secret","role":[{"roleName":"Admin"}]}'

# 400 — un role inconnu est refuse, pas cree : cette route n'a pas a laisser le
# client inventer ses propres habilitations.
curl -i -X POST $API/admin/users \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"username":"qa-role-x","name":"QA","password":"secret","role":[{"roleName":"Superviseur"}]}'
```

### Menage apres les commandes qui creent un compte

L'API expose desormais une route de suppression : le detour par psql n'est plus
necessaire.

```bash
for id in $(curl -s $API/admin/users -H "Authorization: Bearer $TOKEN_ADMIN" \
    | python3 -c "import sys,json;print(' '.join(str(u['userId']) for u in json.load(sys.stdin) if u['username'].startswith('qa-')))"); do
  curl -s -o /dev/null -X DELETE $API/admin/users/$id -H "Authorization: Bearer $TOKEN_ADMIN"
done
```
