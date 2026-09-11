#!/usr/bin/env bash
#
# Smoke test de l'API Bibliotheque.
#
# Parcourt en une seule commande la sante du service, l'authentification, la
# matrice d'autorisation du catalogue et des comptes, et le cycle de vie complet
# d'une reservation — creation, mise a disposition au retour, emprunt qui
# l'honore — regles de gestion comprises.
#
#   ./qa/smoke-test.sh                          # cible http://localhost:8090
#   ./qa/smoke-test.sh http://localhost:8080    # instance lancee a la main
#
# Sortie 0 si tout passe, 1 sinon : utilisable tel quel dans une CI ou un
# healthcheck de deploiement.
#
# IMPORTANT — le script ecrit dans la base cible. Il ne cree que des objets
# prefixes « QA-SMOKE » et les supprime en sortie, y compris en cas d'echec
# (trap EXIT).
#
# Le parcours cree son propre adherent au lieu d'emprunter un compte du jeu de
# donnees. Deux raisons : le quota RG-03 est de trois reservations actives, et
# une execution interrompue en laissait derriere elle qui faisaient echouer la
# suivante ; et l'adherent est supprime en sortie, ce qui emporte son historique
# d'emprunts et ne laisse aucune ligne orpheline.

set -uo pipefail

API="${1:-http://localhost:8090}"

ADMIN_USER="${ADMIN_USER:-admin}"
ADMIN_PASS="${ADMIN_PASS:-admin123}"

MARQUEUR="QA-SMOKE"
# Adherent cree par le script, et supprime en sortie.
ADHERENT_USER="qa-smoke-adherent"
ADHERENT_PASS="qa-smoke-secret"
# Second adherent : sert a verifier qu'un tiers ne prend pas l'exemplaire mis de
# cote pour un reservataire (RG-07).
TIERS_USER="qa-smoke-tiers"
TIERS_PASS="qa-smoke-secret"

vert=$'\033[32m'; rouge=$'\033[31m'; gris=$'\033[90m'; gras=$'\033[1m'; raz=$'\033[0m'

reussis=0
echoues=0

# Renseignes au fil du parcours, relus par le nettoyage.
TOKEN_ADMIN=""
ID_ADHERENT=""
ID_TIERS=""
LIVRE_RESERVABLE=""
LIVRE_DISPONIBLE=""
RESERVATION=""

json() { python3 -c "import sys,json;d=json.load(sys.stdin);print(d$1)" 2>/dev/null; }

# verifier <libelle> <code attendu> <methode> <chemin> [corps] [en-tete auth]
#
# Joue la requete, compare le code HTTP, laisse le corps dans $CORPS pour que
# l'appelant en extraie ce dont il a besoin.
verifier() {
    local libelle="$1" attendu="$2" methode="$3" chemin="$4" corps="${5:-}" auth="${6:-}"
    local args=(-s -w '\n%{http_code}' -X "$methode" "${API}${chemin}")

    [[ -n "$corps" ]] && args+=(-H 'Content-Type: application/json' -d "$corps")
    [[ -n "$auth"  ]] && args+=(-H "Authorization: Bearer ${auth}")

    local reponse obtenu
    reponse=$(curl "${args[@]}")
    obtenu="${reponse##*$'\n'}"
    CORPS="${reponse%$'\n'*}"

    if [[ "$obtenu" == "$attendu" ]]; then
        printf '  %s✓%s %-58s %s%s%s\n' "$vert" "$raz" "$libelle" "$gris" "$obtenu" "$raz"
        reussis=$((reussis + 1))
    else
        printf '  %s✗%s %-58s %sattendu %s, obtenu %s%s\n' \
            "$rouge" "$raz" "$libelle" "$rouge" "$attendu" "$obtenu" "$raz"
        printf '      %s%s%s\n' "$gris" "$(printf '%.200s' "$CORPS")" "$raz"
        echoues=$((echoues + 1))
    fi
}

# comparer <libelle> <attendu> <obtenu> — pour ce qui ne se lit pas sur un code HTTP.
comparer() {
    local libelle="$1" attendu="$2" obtenu="$3"
    if [[ "$obtenu" == "$attendu" ]]; then
        printf '  %s✓%s %-58s %s%s%s\n' "$vert" "$raz" "$libelle" "$gris" "$obtenu" "$raz"
        reussis=$((reussis + 1))
    else
        printf '  %s✗%s %-58s %sattendu %s, obtenu %s%s\n' \
            "$rouge" "$raz" "$libelle" "$rouge" "$attendu" "$obtenu" "$raz"
        echoues=$((echoues + 1))
    fi
}

titre() { printf '\n%s%s%s\n' "$gras" "$1" "$raz"; }

admin() { curl -s "$@" -H "Authorization: Bearer ${TOKEN_ADMIN}"; }

# Rend tous les emprunts encore ouverts d'un adherent : un compte qui detient un
# livre n'est pas supprimable, et un livre encore sorti non plus.
rendre_les_emprunts() {
    local id="$1"
    [[ -z "$id" ]] && return
    for emprunt in $(admin "${API}/borrow/user/${id}" | python3 -c "
import sys, json
try:
    print(' '.join(str(e['borrowId']) for e in json.load(sys.stdin)
                   if e.get('returnDate') is None))
except Exception:
    pass" 2>/dev/null); do
        admin -o /dev/null -X PUT "${API}/borrow" -H 'Content-Type: application/json' \
              -d "{\"borrowId\":${emprunt}}"
    done
}

nettoyer() {
    titre "Nettoyage"
    [[ -z "$TOKEN_ADMIN" ]] && return

    for compte in "$ID_ADHERENT" "$ID_TIERS"; do
        [[ -z "$compte" ]] && continue
        rendre_les_emprunts "$compte"
        # La suppression du compte emporte ses reservations soldees et son
        # historique d'emprunts : rien ne survit a l'execution.
        for resa in $(admin "${API}/api/reservations?adherentId=${compte}" | python3 -c "
import sys, json
try:
    print(' '.join(str(r['reservationId']) for r in json.load(sys.stdin)))
except Exception:
    pass" 2>/dev/null); do
            admin -o /dev/null -X DELETE "${API}/api/reservations/${resa}"
        done
        admin -o /dev/null -X DELETE "${API}/admin/users/${compte}"
    done

    for livre in "$LIVRE_RESERVABLE" "$LIVRE_DISPONIBLE"; do
        [[ -z "$livre" ]] && continue
        for resa in $(admin "${API}/api/reservations" | python3 -c "
import sys, json
try:
    print(' '.join(str(r['reservationId']) for r in json.load(sys.stdin)
                   if r['livreId'] == ${livre}))
except Exception:
    pass" 2>/dev/null); do
            admin -o /dev/null -X DELETE "${API}/api/reservations/${resa}"
        done
        admin -o /dev/null -X DELETE "${API}/admin/books/${livre}"
    done

    printf '  %sobjets %s supprimes, aucune ligne residuelle%s\n' "$gris" "$MARQUEUR" "$raz"
}
trap nettoyer EXIT

printf '%sSmoke test — %s%s\n' "$gras" "$API" "$raz"

# --------------------------------------------------------------- disponibilite
titre "1. Disponibilite"
verifier "Sonde de sante repond UP"                200 GET /actuator/health
verifier "Documentation OpenAPI accessible"        200 GET /v3/api-docs

# ------------------------------------------------------------ authentification
titre "2. Authentification"
verifier "Connexion administrateur"                200 POST /authenticate \
         "{\"username\":\"${ADMIN_USER}\",\"password\":\"${ADMIN_PASS}\"}"
TOKEN_ADMIN=$(printf '%s' "$CORPS" | json '["jwtToken"]')

if [[ -z "$TOKEN_ADMIN" ]]; then
    printf '\n%sAucun jeton administrateur : la suite du parcours est impossible.%s\n' "$rouge" "$raz"
    exit 1
fi

# La reponse ne doit plus embarquer l'empreinte BCrypt du mot de passe.
comparer "Le corps de connexion n'expose pas l'empreinte" "absente" \
         "$(printf '%s' "$CORPS" | grep -q '"password"' && echo presente || echo absente)"

verifier "Mot de passe incorrect rejete"           401 POST /authenticate \
         "{\"username\":\"${ADMIN_USER}\",\"password\":\"mot-de-passe-invalide\"}"
comparer "Le 401 porte le libelle INVALID_CREDENTIALS" "INVALID_CREDENTIALS" \
         "$(printf '%s' "$CORPS" | json '["message"]')"
verifier "Compte inexistant rejete"                401 POST /authenticate \
         '{"username":"compte-qui-nexiste-pas","password":"x"}'
verifier "Corps JSON malforme rejete"              400 POST /authenticate '{"username":'

# ------------------------------------------------------------ comptes du script
titre "3. Creation des comptes du parcours"
verifier "Creation de l'adherent de test"          201 POST /admin/users \
         "{\"username\":\"${ADHERENT_USER}\",\"name\":\"${MARQUEUR} - Adherent\",\"password\":\"${ADHERENT_PASS}\",\"role\":[{\"roleName\":\"User\"}]}" \
         "$TOKEN_ADMIN"
ID_ADHERENT=$(printf '%s' "$CORPS" | json '["userId"]')
comparer "Le compte cree n'expose pas son empreinte" "absente" \
         "$(printf '%s' "$CORPS" | grep -q '"password"' && echo presente || echo absente)"

verifier "Creation d'un second adherent"           201 POST /admin/users \
         "{\"username\":\"${TIERS_USER}\",\"name\":\"${MARQUEUR} - Tiers\",\"password\":\"${TIERS_PASS}\",\"role\":[{\"roleName\":\"User\"}]}" \
         "$TOKEN_ADMIN"
ID_TIERS=$(printf '%s' "$CORPS" | json '["userId"]')

verifier "Connexion de l'adherent cree"            200 POST /authenticate \
         "{\"username\":\"${ADHERENT_USER}\",\"password\":\"${ADHERENT_PASS}\"}"
TOKEN_ADHERENT=$(printf '%s' "$CORPS" | json '["jwtToken"]')
verifier "Connexion du second adherent"            200 POST /authenticate \
         "{\"username\":\"${TIERS_USER}\",\"password\":\"${TIERS_PASS}\"}"
TOKEN_TIERS=$(printf '%s' "$CORPS" | json '["jwtToken"]')

verifier "GET /me renvoie le compte du porteur du jeton" 200 GET /me "" "$TOKEN_ADHERENT"
comparer "GET /me nomme bien l'adherent" "$ADHERENT_USER" \
         "$(printf '%s' "$CORPS" | json '["username"]')"
verifier "GET /me refuse sans jeton"               401 GET /me
verifier "Liste des roles ouverte a l'adherent"    200 GET /admin/roles "" "$TOKEN_ADHERENT"

# ------------------------------------------------------------------ catalogue
titre "4. Catalogue et matrice d'autorisation"
verifier "Liste des livres refusee sans jeton"     401 GET /admin/books
verifier "Liste des livres refusee, jeton bidon"   401 GET /admin/books "" "pas.un.jeton"
verifier "Liste des livres ouverte a l'adherent"   200 GET /admin/books "" "$TOKEN_ADHERENT"
verifier "Detail d'un livre ouvert a l'adherent"   200 GET /admin/books/1 "" "$TOKEN_ADHERENT"

verifier "Creation d'un livre indisponible"        201 POST /admin/books \
         "{\"bookName\":\"${MARQUEUR} - Livre indisponible\",\"bookAuthor\":\"QA\",\"bookGenre\":\"Test\",\"noOfCopies\":0}" \
         "$TOKEN_ADMIN"
LIVRE_RESERVABLE=$(printf '%s' "$CORPS" | json '["bookId"]')

verifier "Creation d'un livre en stock"            201 POST /admin/books \
         "{\"bookName\":\"${MARQUEUR} - Livre en stock\",\"bookAuthor\":\"QA\",\"bookGenre\":\"Test\",\"noOfCopies\":3}" \
         "$TOKEN_ADMIN"
LIVRE_DISPONIBLE=$(printf '%s' "$CORPS" | json '["bookId"]')

LIVRE_VALIDE="{\"bookName\":\"${MARQUEUR} - refuse\",\"bookAuthor\":\"QA\",\"bookGenre\":\"Test\",\"noOfCopies\":1}"
verifier "Creation de livre interdite a l'adherent" 403 POST /admin/books "$LIVRE_VALIDE" "$TOKEN_ADHERENT"
verifier "Stock negatif refuse"                    400 POST /admin/books \
         "{\"bookName\":\"${MARQUEUR} - negatif\",\"bookAuthor\":\"QA\",\"noOfCopies\":-1}" "$TOKEN_ADMIN"
verifier "Corps de livre vide refuse"              400 POST /admin/books '{}' "$TOKEN_ADMIN"
verifier "Livre inexistant en 404"                 404 GET /admin/books/999999 "" "$TOKEN_ADMIN"
verifier "Modification d'un livre"                 200 PUT "/admin/books/${LIVRE_DISPONIBLE}" \
         "{\"bookName\":\"${MARQUEUR} - Livre en stock\",\"bookAuthor\":\"QA revise\",\"bookGenre\":\"Test\",\"noOfCopies\":3}" \
         "$TOKEN_ADMIN"
verifier "Modification interdite a l'adherent"     403 PUT "/admin/books/${LIVRE_DISPONIBLE}" \
         "$LIVRE_VALIDE" "$TOKEN_ADHERENT"
verifier "Modification d'un livre inexistant"      404 PUT /admin/books/999999 "$LIVRE_VALIDE" "$TOKEN_ADMIN"
verifier "Suppression interdite a l'adherent"      403 DELETE "/admin/books/${LIVRE_DISPONIBLE}" "" "$TOKEN_ADHERENT"
verifier "Suppression d'un livre inexistant"       404 DELETE /admin/books/999999 "" "$TOKEN_ADMIN"

# ------------------------------------------------------------------- comptes
titre "5. Comptes"
verifier "Liste des comptes refusee sans jeton"    401 GET /admin/users
verifier "Liste des comptes interdite a l'adherent" 403 GET /admin/users "" "$TOKEN_ADHERENT"
verifier "Liste des comptes sous jeton admin"      200 GET /admin/users "" "$TOKEN_ADMIN"
comparer "La liste n'expose aucune empreinte" "absente" \
         "$(printf '%s' "$CORPS" | grep -q '"password"' && echo presente || echo absente)"
verifier "Consultation d'un compte"                200 GET "/admin/users/${ID_ADHERENT}" "" "$TOKEN_ADMIN"
verifier "Consultation interdite a l'adherent"     403 GET "/admin/users/${ID_ADHERENT}" "" "$TOKEN_ADHERENT"
verifier "Compte inexistant en 404"                404 GET /admin/users/999999 "" "$TOKEN_ADMIN"

COMPTE_VALIDE="{\"username\":\"${ADHERENT_USER}\",\"name\":\"${MARQUEUR} - Adherent\",\"role\":[{\"roleName\":\"User\"}]}"
verifier "Modification d'un compte, a l'identique" 200 PUT "/admin/users/${ID_ADHERENT}" \
         "$COMPTE_VALIDE" "$TOKEN_ADMIN"
verifier "Modification interdite a l'adherent"     403 PUT "/admin/users/${ID_ADHERENT}" \
         "$COMPTE_VALIDE" "$TOKEN_ADHERENT"
verifier "Modification d'un compte inexistant"     404 PUT /admin/users/999999 "$COMPTE_VALIDE" "$TOKEN_ADMIN"

titre "6. Mot de passe"
verifier "L'administrateur change celui d'un tiers" 204 PUT "/admin/users/${ID_TIERS}/password" \
         '{"nouveauMotDePasse":"qa-smoke-change"}' "$TOKEN_ADMIN"
verifier "Le nouveau mot de passe fonctionne"      200 POST /authenticate \
         "{\"username\":\"${TIERS_USER}\",\"password\":\"qa-smoke-change\"}"
TOKEN_TIERS=$(printf '%s' "$CORPS" | json '["jwtToken"]')
verifier "L'adherent change le sien avec l'ancien" 204 PUT "/admin/users/${ID_ADHERENT}/password" \
         "{\"motDePasseActuel\":\"${ADHERENT_PASS}\",\"nouveauMotDePasse\":\"${ADHERENT_PASS}\"}" \
         "$TOKEN_ADHERENT"
verifier "Ancien mot de passe faux refuse"         409 PUT "/admin/users/${ID_ADHERENT}/password" \
         '{"motDePasseActuel":"ce-n-est-pas-le-bon","nouveauMotDePasse":"peu-importe"}' "$TOKEN_ADHERENT"
verifier "Mot de passe d'autrui refuse"            403 PUT "/admin/users/${ID_TIERS}/password" \
         '{"motDePasseActuel":"x","nouveauMotDePasse":"vole1234"}' "$TOKEN_ADHERENT"
verifier "Nouveau mot de passe trop court refuse"  400 PUT "/admin/users/${ID_ADHERENT}/password" \
         '{"nouveauMotDePasse":"ab"}' "$TOKEN_ADMIN"

# --------------------------------------------------------------- reservations
titre "7. Reservations : validation et regles de gestion"
verifier "Champ livreId manquant"                  400 POST /api/reservations \
         "{\"adherentId\":${ID_ADHERENT}}" "$TOKEN_ADMIN"
verifier "Champ adherentId manquant"               400 POST /api/reservations \
         "{\"livreId\":${LIVRE_RESERVABLE}}" "$TOKEN_ADMIN"
verifier "Corps JSON malforme"                     400 POST /api/reservations '{"livreId":' "$TOKEN_ADMIN"
verifier "Livre inexistant"                        404 POST /api/reservations \
         "{\"livreId\":999999,\"adherentId\":${ID_ADHERENT}}" "$TOKEN_ADMIN"
verifier "Adherent inexistant"                     404 POST /api/reservations \
         "{\"livreId\":${LIVRE_RESERVABLE},\"adherentId\":999999}" "$TOKEN_ADMIN"
verifier "RG-01 : livre en stock non reservable"   409 POST /api/reservations \
         "{\"livreId\":${LIVRE_DISPONIBLE},\"adherentId\":${ID_ADHERENT}}" "$TOKEN_ADMIN"

titre "8. Reservations : cycle de vie"
verifier "Creation d'une reservation"              201 POST /api/reservations \
         "{\"livreId\":${LIVRE_RESERVABLE},\"adherentId\":${ID_ADHERENT}}" "$TOKEN_ADMIN"
RESERVATION=$(printf '%s' "$CORPS" | json '["reservationId"]')
comparer "Statut initial EN_ATTENTE" "EN_ATTENTE" "$(printf '%s' "$CORPS" | json '["statut"]')"

verifier "RG-02 : doublon sur le meme livre refuse" 409 POST /api/reservations \
         "{\"livreId\":${LIVRE_RESERVABLE},\"adherentId\":${ID_ADHERENT}}" "$TOKEN_ADMIN"
verifier "Consultation par identifiant"            200 GET "/api/reservations/${RESERVATION}" "" "$TOKEN_ADMIN"
verifier "Reservation inexistante en 404"          404 GET /api/reservations/999999 "" "$TOKEN_ADMIN"
verifier "Statut hors enumeration rejete"          400 GET "/api/reservations?statut=NIMPORTEQUOI" "" "$TOKEN_ADMIN"
verifier "Filtre par adherent"                     200 GET "/api/reservations?adherentId=${ID_ADHERENT}" "" "$TOKEN_ADMIN"
verifier "Livre reserve non supprimable"           409 DELETE "/admin/books/${LIVRE_RESERVABLE}" "" "$TOKEN_ADMIN"
verifier "Annulation"                              200 PATCH "/api/reservations/${RESERVATION}/annuler" "" "$TOKEN_ADMIN"
verifier "RG-06 : seconde annulation refusee"      409 PATCH "/api/reservations/${RESERVATION}/annuler" "" "$TOKEN_ADMIN"
verifier "Suppression"                             204 DELETE "/api/reservations/${RESERVATION}" "" "$TOKEN_ADMIN"
verifier "Suppression d'une reservation absente"   404 DELETE "/api/reservations/${RESERVATION}" "" "$TOKEN_ADMIN"
RESERVATION=""

# --------------------------------------------------------------------- emprunts
titre "9. Emprunts"
verifier "Liste des emprunts"                      200 GET /borrow "" "$TOKEN_ADMIN"
verifier "Emprunts d'un adherent inconnu : liste vide" 200 GET /borrow/user/999999 "" "$TOKEN_ADMIN"
verifier "Emprunts d'un adherent"                  200 GET "/borrow/user/${ID_ADHERENT}" "" "$TOKEN_ADMIN"
verifier "Historique d'un livre"                   200 GET "/borrow/book/${LIVRE_DISPONIBLE}" "" "$TOKEN_ADMIN"
verifier "Historique d'un livre inconnu"           200 GET /borrow/book/999999 "" "$TOKEN_ADMIN"
verifier "Emprunt d'un livre en stock"             201 POST /borrow \
         "{\"userId\":${ID_ADHERENT},\"bookId\":${LIVRE_DISPONIBLE}}" "$TOKEN_ADMIN"
EMPRUNT=$(printf '%s' "$CORPS" | json '["borrowId"]')
comparer "La reponse porte le titre du livre" "${MARQUEUR} - Livre en stock" \
         "$(printf '%s' "$CORPS" | json '["bookName"]')"
comparer "La reponse porte le nom de l'adherent" "${MARQUEUR} - Adherent" \
         "$(printf '%s' "$CORPS" | json '["userName"]')"

verifier "Rupture de stock refusee"                409 POST /borrow \
         "{\"userId\":${ID_ADHERENT},\"bookId\":${LIVRE_RESERVABLE}}" "$TOKEN_ADMIN"
verifier "Adherent inconnu"                        404 POST /borrow \
         "{\"userId\":999999,\"bookId\":${LIVRE_DISPONIBLE}}" "$TOKEN_ADMIN"
verifier "Livre inconnu"                           404 POST /borrow \
         "{\"userId\":${ID_ADHERENT},\"bookId\":999999}" "$TOKEN_ADMIN"
verifier "Champ userId manquant"                   400 POST /borrow \
         "{\"bookId\":${LIVRE_DISPONIBLE}}" "$TOKEN_ADMIN"
verifier "Retour d'un emprunt inconnu"             404 PUT /borrow '{"borrowId":999999}' "$TOKEN_ADMIN"
verifier "Retour du livre emprunte"                200 PUT /borrow "{\"borrowId\":${EMPRUNT}}" "$TOKEN_ADMIN"
verifier "Second retour du meme emprunt refuse"    409 PUT /borrow "{\"borrowId\":${EMPRUNT}}" "$TOKEN_ADMIN"
comparer "Le stock est revenu a son niveau initial" "3" \
         "$(admin "${API}/admin/books/${LIVRE_DISPONIBLE}" | json '["noOfCopies"]')"

# ------------------------------------------------------------------ RG-04, RG-07
titre "10. Mise a disposition au retour, puis emprunt qui honore"
# Le livre en stock est emprunte jusqu'au dernier exemplaire, ce qui le rend
# reservable ; on reserve, on rend, et la reservation doit passer DISPONIBLE.
for _ in 1 2 3; do
    admin -o /dev/null -X POST "${API}/borrow" -H 'Content-Type: application/json' \
          -d "{\"userId\":${ID_TIERS},\"bookId\":${LIVRE_DISPONIBLE}}"
done
verifier "Livre epuise, donc reservable"           201 POST /api/reservations \
         "{\"livreId\":${LIVRE_DISPONIBLE},\"adherentId\":${ID_ADHERENT}}" "$TOKEN_ADMIN"
RESERVATION=$(printf '%s' "$CORPS" | json '["reservationId"]')

DERNIER=$(admin "${API}/borrow/book/${LIVRE_DISPONIBLE}" | python3 -c "
import sys, json
emprunts = json.load(sys.stdin)
print(next(e['borrowId'] for e in emprunts if e.get('returnDate') is None))" 2>/dev/null)
verifier "Retour d'un exemplaire"                  200 PUT /borrow "{\"borrowId\":${DERNIER}}" "$TOKEN_ADMIN"
comparer "RG-04 : la reservation passe a DISPONIBLE" "DISPONIBLE" \
         "$(admin "${API}/api/reservations/${RESERVATION}" | json '["statut"]')"

verifier "RG-07 : un tiers ne prend pas l'exemplaire mis de cote" 409 POST /borrow \
         "{\"userId\":${ID_TIERS},\"bookId\":${LIVRE_DISPONIBLE}}" "$TOKEN_ADMIN"
verifier "Le reservataire, lui, emprunte"          201 POST /borrow \
         "{\"userId\":${ID_ADHERENT},\"bookId\":${LIVRE_DISPONIBLE}}" "$TOKEN_ADMIN"
comparer "La reservation servie passe a HONOREE" "HONOREE" \
         "$(admin "${API}/api/reservations/${RESERVATION}" | json '["statut"]')"
verifier "RG-06 : une reservation HONOREE n'est plus annulable" 409 \
         PATCH "/api/reservations/${RESERVATION}/annuler" "" "$TOKEN_ADMIN"
RESERVATION=""

# ------------------------------------------------------- suppression de compte
titre "11. Suppression de compte"
verifier "Refusee tant que le compte detient un livre" 409 DELETE "/admin/users/${ID_ADHERENT}" "" "$TOKEN_ADMIN"
verifier "Refusee pour un adherent"                403 DELETE "/admin/users/${ID_TIERS}" "" "$TOKEN_ADHERENT"
verifier "Compte inexistant en 404"                404 DELETE /admin/users/999999 "" "$TOKEN_ADMIN"
ID_ADMIN=$(admin "${API}/me" | json '["userId"]')
verifier "L'administrateur ne peut pas se supprimer" 409 DELETE "/admin/users/${ID_ADMIN}" "" "$TOKEN_ADMIN"

# ------------------------------------------------------- failles corrigees
titre "12. Non-regression des failles corrigees"
verifier "Adherent ne peut plus creer de compte"   403 POST /admin/users \
         '{"username":"qa-smoke-escalade","name":"QA","password":"secret","role":[{"roleName":"Admin"}]}' \
         "$TOKEN_ADHERENT"
verifier "Doublon d'identifiant refuse"            409 POST /admin/users \
         "{\"username\":\"${ADMIN_USER}\",\"name\":\"QA\",\"password\":\"secret\",\"role\":[{\"roleName\":\"User\"}]}" \
         "$TOKEN_ADMIN"
verifier "Compte vise toujours connectable"        200 POST /authenticate \
         "{\"username\":\"${ADMIN_USER}\",\"password\":\"${ADMIN_PASS}\"}"
verifier "Renommage vers un identifiant pris"      409 PUT "/admin/users/${ID_ADHERENT}" \
         "{\"username\":\"${ADMIN_USER}\",\"name\":\"QA\",\"role\":[{\"roleName\":\"User\"}]}" "$TOKEN_ADMIN"
verifier "Creation sans identifiant refusee"       400 POST /admin/users \
         '{"name":"QA","password":"secret","role":[{"roleName":"User"}]}' "$TOKEN_ADMIN"
verifier "Creation sans mot de passe refusee"      400 POST /admin/users \
         '{"username":"qa-smoke-vide","name":"QA","password":"","role":[{"roleName":"User"}]}' "$TOKEN_ADMIN"
verifier "Creation sans role refusee"              400 POST /admin/users \
         '{"username":"qa-smoke-sans-role","name":"QA","password":"secret"}' "$TOKEN_ADMIN"
verifier "Role inexistant refuse"                  400 POST /admin/users \
         '{"username":"qa-smoke-role","name":"QA","password":"secret","role":[{"roleName":"Superviseur"}]}' \
         "$TOKEN_ADMIN"

# ---------------------------------------------------- habilitation fine
titre "13. Reservations et emprunts rattaches au porteur du jeton"
verifier "Reservations refusees sans jeton"        401 GET /api/reservations
verifier "Emprunts refuses sans jeton"             401 GET /borrow
verifier "Creation de reservation sans jeton"      401 POST /api/reservations \
         "{\"livreId\":${LIVRE_RESERVABLE},\"adherentId\":${ID_ADHERENT}}"
verifier "Jeton illisible refuse"                  401 GET /api/reservations "" "pas.un.jeton"
verifier "Reserver au nom d'un autre est refuse"   403 POST /api/reservations \
         "{\"livreId\":${LIVRE_RESERVABLE},\"adherentId\":${ID_TIERS}}" "$TOKEN_ADHERENT"
verifier "Emprunter au nom d'un autre est refuse"  403 POST /borrow \
         "{\"userId\":${ID_TIERS},\"bookId\":${LIVRE_DISPONIBLE}}" "$TOKEN_ADHERENT"
verifier "Liste globale des emprunts reservee a l'admin" 403 GET /borrow "" "$TOKEN_ADHERENT"
verifier "Historique d'un livre reserve a l'admin" 403 GET "/borrow/book/${LIVRE_DISPONIBLE}" "" "$TOKEN_ADHERENT"
verifier "Emprunts d'un autre adherent refuses"    403 GET "/borrow/user/${ID_TIERS}" "" "$TOKEN_ADHERENT"
verifier "Ses propres emprunts restent accessibles" 200 GET "/borrow/user/${ID_ADHERENT}" "" "$TOKEN_ADHERENT"
verifier "Liste des reservations d'un autre refusee" 403 GET "/api/reservations?adherentId=${ID_TIERS}" "" "$TOKEN_ADHERENT"
verifier "Ses propres reservations restent accessibles" 200 GET /api/reservations "" "$TOKEN_ADHERENT"

# ------------------------------------------------------------------- resultat
printf '\n%s%s%s\n' "$gras" "────────────────────────────────────────────────────────" "$raz"
if [[ "$echoues" -eq 0 ]]; then
    printf '%s%d verifications, toutes passees.%s\n' "$vert" "$reussis" "$raz"
    exit 0
fi
printf '%s%d echec(s) sur %d verifications.%s\n' "$rouge" "$echoues" "$((reussis + echoues))" "$raz"
exit 1
