/**
 * Extrait le message d'erreur à afficher à l'utilisateur.
 *
 * Le backend renvoie ses erreurs métier via GlobalExceptionHandler sous la forme
 * { timestamp, status, error, message } — le champ "message" est déjà rédigé en
 * français et destiné à l'utilisateur final. On le privilégie systématiquement ;
 * le texte de secours ne sert que si l'API n'a rien dit d'exploitable.
 */
export function messageErreur(err: any, secours: string): string {
  if (!err || typeof err.status !== 'number') {
    return secours;
  }

  // Statut 0 : le serveur n'a jamais répondu (API éteinte, CORS bloqué, réseau coupé).
  if (err.status === 0) {
    return "Le serveur ne répond pas. Vérifiez que l'API est bien démarrée sur le port 8080.";
  }

  const corps = err.error;

  if (typeof corps === 'string' && corps.trim().length > 0) {
    // Certaines réponses arrivent en texte brut plutôt qu'en JSON déjà analysé.
    try {
      const json = JSON.parse(corps);
      if (json && json.message) {
        return json.message;
      }
    } catch (e) {
      // Ce n'était pas du JSON : on affiche le texte tel quel.
    }
    return corps;
  }

  if (corps && corps.message) {
    return corps.message;
  }

  if (err.status === 401) {
    return 'Votre session a expiré. Reconnectez-vous pour continuer.';
  }
  if (err.status === 403) {
    return "Vous n'avez pas les droits nécessaires pour effectuer cette action.";
  }
  if (err.status >= 500) {
    return 'Le serveur a rencontré une erreur interne. Réessayez dans un instant.';
  }

  return secours;
}
