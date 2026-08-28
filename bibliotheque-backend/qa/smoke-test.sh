#!/usr/bin/env bash
#
# Smoke test de l'API Bibliotheque.
#
# Parcourt en une seule commande la sante du service, l'authentification, la
# matrice d'autorisation du catalogue et le cycle de vie complet d'une
# reservation, regles de gestion comprises.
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
# Deux reserves :
#   - il ne cree jamais de compte utilisateur, l'API n'exposant aucune route
#     pour en supprimer un ; la section 9 ne joue donc que des cas de refus ;
#   - l'emprunt de la section 7 laisse une ligne `borrow` orpheline a chaque
#     execution, pour la meme raison : aucune route n'efface un emprunt, et
#     `borrow` ne porte aucune cle etrangere qui l'en empecherait.
#
# Nettoyage manuel de ces lignes, si besoin :
#   DELETE FROM borrow b WHERE NOT EXISTS
#       (SELECT 1 FROM books k WHERE k.book_id = b.book_id);

set -uo pipefail

API="${1:-http://localhost:8090}"

ADMIN_USER="${ADMIN_USER:-admin}"
ADMIN_PASS="${ADMIN_PASS:-admin123}"
# Adherent utilise comme reservataire. Cree par la migration V2.
ADHERENT_USER="${ADHERENT_USER:-A1}"
ADHERENT_PASS="${ADHERENT_PASS:-a1123}"

MARQUEUR="QA-SMOKE"

vert=$'\033[32m'; rouge=$'\033[31m'; gris=$'\033[90m'; gras=$'\033[1m'; raz=$'\033[0m'

reussis=0
echoues=0

# Renseignes au fil du parcours, relus par le nettoyage.
TOKEN_ADMIN=""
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

titre() { printf '\n%s%s%s\n' "$gras" "$1" "$raz"; }

nettoyer() {
    titre "Nettoyage"
    for livre in "$LIVRE_RESERVABLE" "$LIVRE_DISPONIBLE"; do
        [[ -z "$livre" || -z "$TOKEN_ADMIN" ]] && continue

        # Toute reservation subsistante bloque la suppression du livre en 409 :
        # on solde la file avant, sans presumer de l'endroit ou le parcours
        # s'est arrete.
        for resa in $(curl -s "${API}/api/reservations" \
                          -H "Authorization: Bearer ${TOKEN_ADMIN}" | python3 -c "
import sys, json
try:
    print(' '.join(str(r['reservationId']) for r in json.load(sys.stdin)
                   if r['livreId'] == ${livre}))
except Exception:
    pass" 2>/dev/null); do
            curl -s -o /dev/null -X DELETE "${API}/api/reservations/${resa}" \
                 -H "Authorization: Bearer ${TOKEN_ADMIN}"
        done

        curl -s -o /dev/null -X DELETE "${API}/admin/books/${livre}" \
             -H "Authorization: Bearer ${TOKEN_ADMIN}"
    done
    printf '  %sobjets %s supprimes%s\n' "$gris" "$MARQUEUR" "$raz"
    # L'emprunt joue en section 7 survit a la suppression de son livre : la table
    # `borrow` ne porte aucune cle etrangere et aucune route ne permet d'effacer
    # un emprunt. Chaque execution laisse donc une ligne d'historique orpheline.
    printf '  %sreste une ligne borrow orpheline (aucune route ne supprime un emprunt)%s\n' "$gris" "$raz"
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

verifier "Connexion adherent"                      200 POST /authenticate \
         "{\"username\":\"${ADHERENT_USER}\",\"password\":\"${ADHERENT_PASS}\"}"
TOKEN_ADHERENT=$(printf '%s' "$CORPS" | json '["jwtToken"]')

verifier "Mot de passe incorrect rejete"           401 POST /authenticate \
         "{\"username\":\"${ADMIN_USER}\",\"password\":\"mot-de-passe-invalide\"}"
verifier "Compte inexistant rejete"                401 POST /authenticate \
         '{"username":"compte-qui-nexiste-pas","password":"x"}'
verifier "Corps JSON malforme rejete"              400 POST /authenticate '{"username":'

if [[ -z "$TOKEN_ADMIN" ]]; then
    printf '\n%sAucun jeton administrateur : la suite du parcours est impossible.%s\n' "$rouge" "$raz"
    exit 1
fi

# Identifiant de l'adherent, requis comme adherentId des reservations.
CORPS=$(curl -s "${API}/admin/users" -H "Authorization: Bearer ${TOKEN_ADMIN}")
ID_ADHERENT=$(printf '%s' "$CORPS" | python3 -c "
import sys, json
comptes = json.load(sys.stdin)
print(next(c['userId'] for c in comptes if c['username'] == '${ADHERENT_USER}'))" 2>/dev/null)

# ------------------------------------------------------------------ catalogue
titre "3. Catalogue et matrice d'autorisation"
verifier "Liste des livres refusee sans jeton"     401 GET /admin/books
verifier "Liste des livres refusee, jeton bidon"   401 GET /admin/books "" "pas.un.jeton"
verifier "Liste des livres ouverte a l'adherent"   200 GET /admin/books "" "$TOKEN_ADHERENT"
verifier "Detail d'un livre interdit a l'adherent" 403 GET /admin/books/1 "" "$TOKEN_ADHERENT"

verifier "Creation d'un livre indisponible"        200 POST /admin/books \
         "{\"bookName\":\"${MARQUEUR} - Livre indisponible\",\"bookAuthor\":\"QA\",\"bookGenre\":\"Test\",\"noOfCopies\":0}" \
         "$TOKEN_ADMIN"
LIVRE_RESERVABLE=$(printf '%s' "$CORPS" | json '["bookId"]')

verifier "Creation d'un livre en stock"            200 POST /admin/books \
         "{\"bookName\":\"${MARQUEUR} - Livre en stock\",\"bookAuthor\":\"QA\",\"bookGenre\":\"Test\",\"noOfCopies\":3}" \
         "$TOKEN_ADMIN"
LIVRE_DISPONIBLE=$(printf '%s' "$CORPS" | json '["bookId"]')

verifier "Creation de livre interdite a l'adherent" 403 POST /admin/books \
         "{\"bookName\":\"${MARQUEUR} - refuse\"}" "$TOKEN_ADHERENT"
verifier "Detail d'un livre sous jeton admin"      200 GET "/admin/books/${LIVRE_DISPONIBLE}" "" "$TOKEN_ADMIN"
verifier "Livre inexistant en 404"                 404 GET /admin/books/999999 "" "$TOKEN_ADMIN"
verifier "Modification d'un livre"                 200 PUT "/admin/books/${LIVRE_DISPONIBLE}" \
         "{\"bookName\":\"${MARQUEUR} - Livre en stock\",\"bookAuthor\":\"QA revise\",\"bookGenre\":\"Test\",\"noOfCopies\":3}" \
         "$TOKEN_ADMIN"
verifier "Modification interdite a l'adherent"     403 PUT "/admin/books/${LIVRE_DISPONIBLE}" \
         '{"bookName":"pirate"}' "$TOKEN_ADHERENT"
verifier "Modification d'un livre inexistant"      404 PUT /admin/books/999999 \
         '{"bookName":"fantome"}' "$TOKEN_ADMIN"
verifier "Suppression interdite a l'adherent"      403 DELETE "/admin/books/${LIVRE_DISPONIBLE}" "" "$TOKEN_ADHERENT"
verifier "Suppression d'un livre inexistant"       404 DELETE /admin/books/999999 "" "$TOKEN_ADMIN"

# ------------------------------------------------------------------- comptes
titre "4. Comptes"
verifier "Liste des comptes refusee sans jeton"    401 GET /admin/users
verifier "Liste des comptes interdite a l'adherent" 403 GET /admin/users "" "$TOKEN_ADHERENT"
verifier "Liste des comptes sous jeton admin"      200 GET /admin/users "" "$TOKEN_ADMIN"
verifier "Consultation d'un compte"                200 GET "/admin/users/${ID_ADHERENT}" "" "$TOKEN_ADMIN"
verifier "Consultation interdite a l'adherent"     403 GET "/admin/users/${ID_ADHERENT}" "" "$TOKEN_ADHERENT"
verifier "Compte inexistant en 404"                404 GET /admin/users/999999 "" "$TOKEN_ADMIN"

# Le compte est relu puis reecrit a l'identique : la route est exercee pour de
# bon, sans rien modifier. Rejouer le corps tel qu'il sort de l'API est aussi la
# seule facon sure de ne pas effacer les roles, que PUT ecrase avec ce qu'il
# recoit.
COMPTE=$(curl -s "${API}/admin/users/${ID_ADHERENT}" -H "Authorization: Bearer ${TOKEN_ADMIN}")
verifier "Modification d'un compte, a l'identique" 200 PUT "/admin/users/${ID_ADHERENT}" \
         "$COMPTE" "$TOKEN_ADMIN"
verifier "Modification interdite a l'adherent"     403 PUT "/admin/users/${ID_ADHERENT}" \
         "$COMPTE" "$TOKEN_ADHERENT"
verifier "Modification d'un compte inexistant"     404 PUT /admin/users/999999 \
         "$COMPTE" "$TOKEN_ADMIN"

CORPS=$(curl -s "${API}/admin/users/${ID_ADHERENT}" -H "Authorization: Bearer ${TOKEN_ADMIN}")
if [[ "$CORPS" == *"\"username\":\"${ADHERENT_USER}\""* ]]; then
    printf '  %s✓%s %-58s %sintact%s\n' "$vert" "$raz" "Le compte est inchange apres relecture-reecriture" "$gris" "$raz"
    reussis=$((reussis + 1))
else
    printf '  %s✗%s %-58s %s%s%s\n' "$rouge" "$raz" "Le compte est inchange apres relecture-reecriture" "$rouge" "$CORPS" "$raz"
    echoues=$((echoues + 1))
fi

# --------------------------------------------------------------- reservations
titre "5. Reservations : validation et regles de gestion"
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

titre "6. Reservations : cycle de vie"
verifier "Creation d'une reservation"              201 POST /api/reservations \
         "{\"livreId\":${LIVRE_RESERVABLE},\"adherentId\":${ID_ADHERENT}}" "$TOKEN_ADMIN"
RESERVATION=$(printf '%s' "$CORPS" | json '["reservationId"]')

statut=$(printf '%s' "$CORPS" | json '["statut"]')
if [[ "$statut" == "EN_ATTENTE" ]]; then
    printf '  %s✓%s %-58s %s%s%s\n' "$vert" "$raz" "Statut initial EN_ATTENTE" "$gris" "$statut" "$raz"
    reussis=$((reussis + 1))
else
    printf '  %s✗%s %-58s %sobtenu %s%s\n' "$rouge" "$raz" "Statut initial EN_ATTENTE" "$rouge" "$statut" "$raz"
    echoues=$((echoues + 1))
fi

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
titre "7. Emprunts"
verifier "Liste des emprunts"                      200 GET /borrow "" "$TOKEN_ADMIN"
verifier "Emprunts d'un adherent inconnu : liste vide" 200 GET /borrow/user/999999 "" "$TOKEN_ADMIN"
verifier "Emprunts d'un adherent"                  200 GET "/borrow/user/${ID_ADHERENT}" "" "$TOKEN_ADMIN"
verifier "Historique d'un livre"                   200 GET "/borrow/book/${LIVRE_DISPONIBLE}" "" "$TOKEN_ADMIN"
verifier "Historique d'un livre inconnu"           200 GET /borrow/book/999999 "" "$TOKEN_ADMIN"
verifier "Emprunt d'un livre en stock"             201 POST /borrow \
         "{\"userId\":${ID_ADHERENT},\"bookId\":${LIVRE_DISPONIBLE}}" "$TOKEN_ADMIN"
verifier "Rupture de stock refusee"                409 POST /borrow \
         "{\"userId\":${ID_ADHERENT},\"bookId\":${LIVRE_RESERVABLE}}" "$TOKEN_ADMIN"
verifier "Adherent inconnu"                        404 POST /borrow \
         "{\"userId\":999999,\"bookId\":${LIVRE_DISPONIBLE}}" "$TOKEN_ADMIN"
verifier "Livre inconnu"                           404 POST /borrow \
         "{\"userId\":${ID_ADHERENT},\"bookId\":999999}" "$TOKEN_ADMIN"
verifier "Champ userId manquant"                   400 POST /borrow \
         "{\"bookId\":${LIVRE_DISPONIBLE}}" "$TOKEN_ADMIN"
verifier "Retour d'un emprunt inconnu"             404 PUT /borrow '{"borrowId":999999}' "$TOKEN_ADMIN"

# Le livre est encore detenu : le rendre avant de pouvoir le supprimer.
CORPS=$(curl -s "${API}/borrow/book/${LIVRE_DISPONIBLE}" -H "Authorization: Bearer ${TOKEN_ADMIN}")
EMPRUNT=$(printf '%s' "$CORPS" | json '[0]["borrowId"]')
[[ -n "$EMPRUNT" ]] && verifier "Retour du livre emprunte" 200 PUT /borrow "{\"borrowId\":${EMPRUNT}}" "$TOKEN_ADMIN"

# ------------------------------------------------------------------ RG-04
titre "8. RG-04 : mise a disposition au retour"
# Le livre en stock est emprunte jusqu'au dernier exemplaire, ce qui le rend
# reservable ; on reserve, on rend, et la reservation doit passer DISPONIBLE.
for _ in 1 2 3; do
    curl -s -o /dev/null -X POST "${API}/borrow" -H 'Content-Type: application/json' \
         -H "Authorization: Bearer ${TOKEN_ADMIN}" \
         -d "{\"userId\":${ID_ADHERENT},\"bookId\":${LIVRE_DISPONIBLE}}"
done
verifier "Livre epuise, donc reservable"           201 POST /api/reservations \
         "{\"livreId\":${LIVRE_DISPONIBLE},\"adherentId\":${ID_ADHERENT}}" "$TOKEN_ADMIN"
RESERVATION=$(printf '%s' "$CORPS" | json '["reservationId"]')

DERNIER=$(curl -s "${API}/borrow/book/${LIVRE_DISPONIBLE}" -H "Authorization: Bearer ${TOKEN_ADMIN}" | python3 -c "
import sys, json
emprunts = json.load(sys.stdin)
print(next(e['borrowId'] for e in emprunts if e.get('returnDate') is None))" 2>/dev/null)
verifier "Retour d'un exemplaire"                  200 PUT /borrow "{\"borrowId\":${DERNIER}}" "$TOKEN_ADMIN"

CORPS=$(curl -s "${API}/api/reservations/${RESERVATION}" -H "Authorization: Bearer ${TOKEN_ADMIN}")
statut=$(printf '%s' "$CORPS" | json '["statut"]')
if [[ "$statut" == "DISPONIBLE" ]]; then
    printf '  %s✓%s %-58s %s%s%s\n' "$vert" "$raz" "La reservation passe a DISPONIBLE" "$gris" "$statut" "$raz"
    reussis=$((reussis + 1))
else
    printf '  %s✗%s %-58s %sobtenu %s%s\n' "$rouge" "$raz" "La reservation passe a DISPONIBLE" "$rouge" "$statut" "$raz"
    echoues=$((echoues + 1))
fi
verifier "RG-05 : une reservation DISPONIBLE est annulable" 200 \
         PATCH "/api/reservations/${RESERVATION}/annuler" "" "$TOKEN_ADMIN"

# Rendre les exemplaires restants pour liberer la suppression du livre.
for id in $(curl -s "${API}/borrow/book/${LIVRE_DISPONIBLE}" -H "Authorization: Bearer ${TOKEN_ADMIN}" | python3 -c "
import sys, json
print(' '.join(str(e['borrowId']) for e in json.load(sys.stdin) if e.get('returnDate') is None))" 2>/dev/null); do
    curl -s -o /dev/null -X PUT "${API}/borrow" -H 'Content-Type: application/json' \
         -H "Authorization: Bearer ${TOKEN_ADMIN}" -d "{\"borrowId\":${id}}"
done
curl -s -o /dev/null -X DELETE "${API}/api/reservations/${RESERVATION}" -H "Authorization: Bearer ${TOKEN_ADMIN}"
RESERVATION=""

# ------------------------------------------------------- failles corrigees
# Uniquement des cas de refus : l'API n'expose aucune route de suppression de
# compte, un test qui en creerait un le laisserait derriere lui.
titre "9. Non-regression des failles corrigees"
verifier "Adherent ne peut plus creer de compte"   403 POST /admin/users \
         '{"username":"qa-smoke-escalade","name":"QA","password":"s","role":[{"roleName":"Admin"}]}' \
         "$TOKEN_ADHERENT"
verifier "Doublon d'identifiant refuse"            409 POST /admin/users \
         "{\"username\":\"${ADMIN_USER}\",\"name\":\"QA\",\"password\":\"s\"}" "$TOKEN_ADMIN"
verifier "Compte vise toujours connectable"        200 POST /authenticate \
         "{\"username\":\"${ADMIN_USER}\",\"password\":\"${ADMIN_PASS}\"}"
verifier "Renommage vers un identifiant pris"      409 PUT "/admin/users/${ID_ADHERENT}" \
         "{\"username\":\"${ADMIN_USER}\",\"name\":\"QA\"}" "$TOKEN_ADMIN"
verifier "Creation sans identifiant refusee"       400 POST /admin/users \
         '{"name":"QA","password":"s"}' "$TOKEN_ADMIN"
verifier "Role inexistant refuse"                  400 POST /admin/users \
         '{"username":"qa-smoke-role","name":"QA","password":"s","role":[{"roleName":"Superviseur"}]}' \
         "$TOKEN_ADMIN"

# ---------------------------------------------------- habilitation fine
titre "10. Reservations et emprunts rattaches au porteur du jeton"
verifier "Reservations refusees sans jeton"        401 GET /api/reservations
verifier "Emprunts refuses sans jeton"             401 GET /borrow
verifier "Creation de reservation sans jeton"      401 POST /api/reservations \
         "{\"livreId\":${LIVRE_RESERVABLE},\"adherentId\":${ID_ADHERENT}}"
verifier "Jeton illisible refuse"                  401 GET /api/reservations "" "pas.un.jeton"
verifier "Reserver au nom d'un autre est refuse"   403 POST /api/reservations \
         "{\"livreId\":${LIVRE_RESERVABLE},\"adherentId\":1}" "$TOKEN_ADHERENT"
verifier "Emprunter au nom d'un autre est refuse"  403 POST /borrow \
         "{\"userId\":1,\"bookId\":${LIVRE_DISPONIBLE}}" "$TOKEN_ADHERENT"
verifier "Liste globale des emprunts reservee a l'admin" 403 GET /borrow "" "$TOKEN_ADHERENT"
verifier "Historique d'un livre reserve a l'admin" 403 GET "/borrow/book/${LIVRE_DISPONIBLE}" "" "$TOKEN_ADHERENT"
verifier "Emprunts d'un autre adherent refuses"    403 GET /borrow/user/1 "" "$TOKEN_ADHERENT"
verifier "Ses propres emprunts restent accessibles" 200 GET "/borrow/user/${ID_ADHERENT}" "" "$TOKEN_ADHERENT"
verifier "Liste des reservations d'un autre refusee" 403 GET "/api/reservations?adherentId=1" "" "$TOKEN_ADHERENT"
verifier "Ses propres reservations restent accessibles" 200 GET /api/reservations "" "$TOKEN_ADHERENT"

# ------------------------------------------------------------------- resultat
printf '\n%s%s%s\n' "$gras" "────────────────────────────────────────────────────────" "$raz"
if [[ "$echoues" -eq 0 ]]; then
    printf '%s%d verifications, toutes passees.%s\n' "$vert" "$reussis" "$raz"
    exit 0
fi
printf '%s%d echec(s) sur %d verifications.%s\n' "$rouge" "$echoues" "$((reussis + echoues))" "$raz"
exit 1
