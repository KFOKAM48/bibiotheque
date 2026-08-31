import { HttpErrorResponse } from '@angular/common/http';

/**
 * Traduit une reponse d'erreur HTTP en une phrase affichable.
 *
 * <p>Le backend expose deux enveloppes distinctes, et c'est tout l'enjeu de
 * cette fonction :
 *
 * <ul>
 *   <li>GlobalExceptionHandler, pour 400 / 404 / 409, renvoie
 *       {@code {"status":"409","message":"RG-01 : ..."}}. Le champ `message`
 *       est redige pour l'utilisateur final : on l'affiche tel quel.</li>
 *   <li>401 et 403 sortent par le mecanisme d'erreur par defaut de Spring,
 *       {@code {"timestamp":...,"status":403,"error":"Forbidden","path":...}},
 *       <b>sans champ `message`</b>.</li>
 * </ul>
 *
 * <p>S'y ajoute le cas ou le corps n'est pas du JSON du tout : backend arrete
 * derriere nginx, le proxy repond 502 avec une page HTML. Lire `.message` sur
 * cette chaine donnerait `undefined`, donc un message vide — l'echec silencieux
 * que la consigne interdit explicitement.
 */
export function messageErreur(err: HttpErrorResponse): string {
  // status 0 : la requete n'a jamais abouti — connexion refusee (`ng serve`
  // contre un backend eteint), DNS, CORS bloque.
  // 502/503/504 : elle est morte chez un intermediaire — c'est ce que renvoie
  // nginx, avec un corps HTML, quand le conteneur backend est arrete.
  if (err.status === 0 || (err.status >= 502 && err.status <= 504)) {
    return SERVEUR_INACCESSIBLE;
  }

  // 500 : le serveur a bien repondu, mais il a echoue. Le cas courant en
  // developpement est la base de donnees arretee — verifie : le backend reste
  // debout et renvoie l'enveloppe Spring par defaut, sans champ `message`.
  // Le distinguer du cas precedent evite d'envoyer l'utilisateur verifier un
  // backend qui, lui, tourne tres bien.
  if (err.status >= 500) {
    return ERREUR_INTERNE;
  }

  // Cas nominal de l'epreuve : le serveur a formule le refus, il fait foi.
  // Teste avant 401/403 a dessein — si un message existe, il est toujours plus
  // precis que le libelle generique attache au code.
  const message = messageDuCorps(err.error);
  if (message) {
    return LIBELLES_TECHNIQUES[message] ?? message;
  }

  if (err.status === 401) {
    return 'Votre session a expiré. Reconnectez-vous pour continuer.';
  }
  if (err.status === 403) {
    return "Vous n'avez pas les droits nécessaires pour cette opération.";
  }

  // Jamais un « une erreur est survenue » nu : le code HTTP reste la seule
  // information exploitable, autant la donner.
  return `Erreur inattendue (HTTP ${err.status}).`;
}

/**
 * Les rares messages du backend qui sont des codes, pas des phrases.
 *
 * <p>`POST /authenticate` repond `INVALID_CREDENTIALS` : c'est un libelle de
 * contrat, volontairement identique pour un mot de passe faux et pour un compte
 * inexistant — les distinguer dirait a un attaquant quels identifiants
 * existent. Il est traduit ici, et nulle part ailleurs, pour que la regle du
 * projet — afficher le message du serveur tel quel — reste vraie partout
 * ailleurs.
 */
const LIBELLES_TECHNIQUES: Record<string, string> = {
  INVALID_CREDENTIALS: 'Identifiant ou mot de passe incorrect.',
};

/** Le backend n'a pas repondu du tout : eteint, injoignable, ou proxy en echec. */
export const SERVEUR_INACCESSIBLE =
  'Le serveur est inaccessible. Vérifiez que le backend est démarré, puis réessayez.';

/** Le backend a repondu, mais en erreur — typiquement sa base de donnees. */
export const ERREUR_INTERNE =
  'Le serveur a rencontré une erreur interne. La base de données est peut-être ' +
  'indisponible. Réessayez dans un instant.';

/**
 * Extrait le champ `message` du corps d'erreur, s'il y en a un d'exploitable.
 *
 * <p>`corps` est volontairement type `unknown` : HttpClient y depose ce qu'il a
 * pu lire — un objet quand le corps etait du JSON, une chaine quand il ne l'etait
 * pas, `null` quand il etait vide.
 */
function messageDuCorps(corps: unknown): string | null {
  if (typeof corps !== 'object' || corps === null) {
    return null;
  }

  const message = (corps as { message?: unknown }).message;
  if (typeof message !== 'string' || message.trim() === '') {
    return null;
  }

  return message;
}
