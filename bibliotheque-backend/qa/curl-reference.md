# Commandes cURL de recette — API Bibliotheque

Toutes les commandes ci-dessous ont ete jouees contre l'instance Docker
`http://localhost:8090` ; les codes annonces sont ceux **reellement observes**,
pas ceux annonces par la documentation OpenAPI (les ecarts sont signales).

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
# DEFAUT : la reponse embarque l'empreinte BCrypt du mot de passe (user.password).
curl -s -X POST $API/authenticate \
  -H 'Content-Type: application/json' \
  -d '{"username":"A1","password":"a1123"}'

# 401 — mot de passe incorrect.
# ECART DOC : le corps est l'erreur Spring generique, il ne contient PAS
# le libelle « INVALID_CREDENTIALS » annonce par l'OpenAPI.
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

Matrice d'autorisation : seule la **liste** est ouverte a tout compte
authentifie ; les quatre autres operations exigent le role Admin.

```bash
# 401 — sans jeton.
curl -i $API/admin/books

# 200 — la liste accepte un simple adherent (seule route du groupe sans @PreAuthorize).
curl -i $API/admin/books -H "Authorization: Bearer $TOKEN_A1"

# 403 — le detail, lui, est reserve a l'admin.
curl -i $API/admin/books/1 -H "Authorization: Bearer $TOKEN_A1"

# 200 — le meme appel sous jeton admin.
curl -i $API/admin/books/1 -H "Authorization: Bearer $TOKEN_ADMIN"

# 200 — creation. L'identifiant est genere, le corps le renvoie.
curl -s -X POST $API/admin/books \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"bookName":"QA - Les Soleils des independances","bookAuthor":"Ahmadou Kourouma","bookGenre":"Roman","noOfCopies":0}'

# 403 — creation refusee a l'adherent.
curl -i -X POST $API/admin/books \
  -H "Authorization: Bearer $TOKEN_A1" -H 'Content-Type: application/json' \
  -d '{"bookName":"QA - refuse"}'

# 404 — identifiant inexistant (GET, PUT et DELETE se comportent pareil).
curl -i $API/admin/books/999999 -H "Authorization: Bearer $TOKEN_ADMIN"

# 400 — identifiant non numerique.
# Le message expose l'exception interne : « For input string: "abc" ».
curl -i $API/admin/books/abc -H "Authorization: Bearer $TOKEN_ADMIN"

# 200 — suppression. Repond {"deleted": true}, et non 204.
curl -s -X DELETE $API/admin/books/<ID> -H "Authorization: Bearer $TOKEN_ADMIN"
```

### Absence de validation du corps

```bash
# 200 — DEFAUT : un stock negatif est accepte tel quel.
# Consequence : RG-01 lit « noOfCopies > 0 », donc un livre a -5 est reservable.
curl -s -X POST $API/admin/books \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"bookName":"QA - Stock negatif","bookAuthor":"QA","bookGenre":"Test","noOfCopies":-5}'

# 200 — DEFAUT : un livre entierement vide est accepte.
curl -s -X POST $API/admin/books \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' -d '{}'

# 409 — CORRIGE : un livre encore reserve n'est plus supprimable, et le message
# nomme ce qui bloque. Auparavant : 500 sur violation de cle etrangere.
curl -i -X DELETE $API/admin/books/<ID_AVEC_RESERVATION> -H "Authorization: Bearer $TOKEN_ADMIN"

# 409 — meme refus si un adherent detient encore un exemplaire.
curl -i -X DELETE $API/admin/books/<ID_AVEC_EMPRUNT_EN_COURS> -H "Authorization: Bearer $TOKEN_ADMIN"

# 200 — en revanche un emprunt DEJA RENDU ne bloque pas : aucune route ne
# supprime un emprunt, bloquer sur l'historique rendrait indelebile tout livre
# ayant un jour ete emprunte. La ligne d'historique reste alors orpheline,
# `borrow` ne portant aucune cle etrangere (constat 10).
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

# 200 — DEFAUT ENCORE OUVERT (constat 08) : rejouer le retour incremente le
# stock une seconde fois, et le catalogue annonce plus d'exemplaires qu'il n'en
# existe.
curl -s -X PUT $API/borrow -H 'Content-Type: application/json' -d '{"borrowId":<ID>}'

# 404 — CORRIGE : emprunt inconnu. Auparavant 500.
curl -i -X PUT $API/borrow -H 'Content-Type: application/json' -d '{"borrowId":999999}'

# 400 — borrowId manquant.
curl -i -X PUT $API/borrow -H 'Content-Type: application/json' -d '{}'

# 200 — listes vides plutot que 404 sur identifiant inconnu.
curl -s $API/borrow/user/999999
curl -s $API/borrow/book/999999
```

> **Changement de contrat.** `POST /borrow` renvoie desormais 201 et du JSON, la
> ou il renvoyait 200 et une phrase en anglais. Tout client qui lisait cette
> phrase doit etre adapte ; le frontend Angular du depot, lui, s'en trouve
> repare, puisqu'il attendait deja du JSON.

---

## 5. Comptes — `/admin/users`

```bash
# 401 — sans jeton.
curl -i $API/admin/users

# 403 — liste refusee a l'adherent.
curl -i $API/admin/users -H "Authorization: Bearer $TOKEN_A1"

# 200 — sous jeton admin.
# DEFAUT : la reponse expose l'empreinte BCrypt de TOUS les comptes.
curl -s $API/admin/users -H "Authorization: Bearer $TOKEN_ADMIN"

# 404 — compte inexistant.
curl -i $API/admin/users/999999 -H "Authorization: Bearer $TOKEN_ADMIN"

# 200 — modification. Le mot de passe n'est pas modifiable par cette route.
curl -s -X PUT $API/admin/users/151 \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"username":"A1","name":"Adherent A1 renomme","role":[{"roleId":2,"roleName":"User"}]}'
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

# 200 — la creation reste evidemment possible sous jeton administrateur.
curl -s -X POST $API/admin/users \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"username":"qa-legitime","name":"QA","password":"secret","role":[{"roleName":"User"}]}'

# 409 — CORRIGE : username est desormais unique (contrainte uk_users_username,
# migration V3) et le controleur renvoie un conflit explicite.
curl -i -X POST $API/admin/users \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"username":"admin","name":"Doublon","password":"autre"}'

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
  -d '{"name":"QA","password":"secret"}'
```

### Resolution des roles

```bash
# 200 — CORRIGE : recopier un role avec son roleId, tel que renvoye par
# GET /admin/users, fonctionne desormais. Le CascadeType.ALL sur Users.role a
# ete retire : le role n'est plus presente a persist(), seule la ligne de
# USER_ROLE est ecrite.
curl -s -X POST $API/admin/users \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"username":"qa-role-id","name":"QA","password":"x","role":[{"roleId":1,"roleName":"Admin"}]}'

# 200 — un role decrit par son seul nom pointe sur la ligne existante, au lieu
# d'en inserer une nouvelle a chaque appel. A verifier apres coup :
#   SELECT role_id, role_name FROM role;   -- doit rester a 2 lignes
curl -s -X POST $API/admin/users \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"username":"qa-role-nom","name":"QA","password":"x","role":[{"roleName":"Admin"}]}'

# 400 — un role inconnu est refuse, pas cree : cette route n'a pas a laisser le
# client inventer ses propres habilitations.
curl -i -X POST $API/admin/users \
  -H "Authorization: Bearer $TOKEN_ADMIN" -H 'Content-Type: application/json' \
  -d '{"username":"qa-role-x","name":"QA","password":"x","role":[{"roleName":"Superviseur"}]}'
```

### Menage apres les commandes qui creent un compte

```bash
docker exec bibliotheque-db psql -U bibliotheque -d bibliotheque \
  -c "DELETE FROM user_role WHERE user_id IN (SELECT user_id FROM users WHERE username LIKE 'qa-%');" \
  -c "DELETE FROM users WHERE username LIKE 'qa-%';"
```
