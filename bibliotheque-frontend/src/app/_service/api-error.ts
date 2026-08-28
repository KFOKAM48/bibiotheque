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
  // status 0 : la requete n'a jamais abouti (connexion refusee en `ng serve`,
  // DNS, CORS bloque). 5xx : elle a abouti, mais a un intermediaire ou a un
  // serveur hors service — dont le 502 de nginx quand le conteneur backend est
  // arrete. Les deux disent la meme chose a l'utilisateur.
  if (err.status === 0 || err.status >= 500) {
    return SERVEUR_INACCESSIBLE;
  }

  // Cas nominal de l'epreuve : le serveur a formule le refus, il fait foi.
  // Teste avant 401/403 a dessein — si un message existe, il est toujours plus
  // precis que le libelle generique attache au code.
  const message = messageDuCorps(err.error);
  if (message) {
    return message;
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

/** Message affiche quand le backend ne repond pas, quelle qu'en soit la forme. */
export const SERVEUR_INACCESSIBLE =
  'Le serveur est inaccessible. Vérifiez que le backend est démarré, puis réessayez.';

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
