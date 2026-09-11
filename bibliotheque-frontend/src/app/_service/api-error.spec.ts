import { HttpErrorResponse } from '@angular/common/http';
import { ERREUR_INTERNE, messageErreur, SERVEUR_INACCESSIBLE } from './api-error';

/**
 * Ces cas reproduisent les reponses reellement observees contre l'API
 * (relevees a la main avec curl). C'est le maillon qui porte l'affichage des
 * erreurs metier : s'il se trompe, l'utilisateur ne voit rien.
 */
describe('messageErreur', () => {

  function erreur(status: number, body: unknown): HttpErrorResponse {
    return new HttpErrorResponse({ status, error: body });
  }

  it('rend le message metier d’un 409 (RG-01) tel quel, accents compris', () => {
    const message = 'RG-01 : le livre "L2" est disponible, il ne peut pas être réservé.';
    expect(messageErreur(erreur(409, { status: '409', message }))).toBe(message);
  });

  it('rend le message metier d’un 409 de quota (RG-03)', () => {
    const message = 'RG-03 : cet adhérent a déjà 3 réservations actives, la limite est atteinte.';
    expect(messageErreur(erreur(409, { status: '409', message }))).toBe(message);
  });

  it('rend le message de validation d’un 400', () => {
    const message = 'Le champ livreId est obligatoire.';
    expect(messageErreur(erreur(400, { status: '400', message }))).toBe(message);
  });

  it('rend le message d’un 404', () => {
    const message = "Livre avec l'id 999999 introuvable.";
    expect(messageErreur(erreur(404, { status: '404', message }))).toBe(message);
  });

  it('signale un serveur injoignable quand la requete n’aboutit pas (status 0)', () => {
    expect(messageErreur(erreur(0, null))).toBe(SERVEUR_INACCESSIBLE);
  });

  it('signale un serveur injoignable sur le 502 HTML de nginx, sans planter sur le corps non-JSON', () => {
    expect(messageErreur(erreur(502, '<html><body>502 Bad Gateway</body></html>')))
      .toBe(SERVEUR_INACCESSIBLE);
  });

  it('distingue le 500 base indisponible du backend eteint, et mentionne la base', () => {
    // Corps releve reellement avec le conteneur `db` arrete et le backend debout.
    const corpsSpring = {
      timestamp: '2026-08-28T09:29:12.059Z',
      status: 500,
      error: 'Internal Server Error',
      path: '/api/reservations',
    };
    const message = messageErreur(erreur(500, corpsSpring));
    expect(message).toBe(ERREUR_INTERNE);
    expect(message).not.toBe(SERVEUR_INACCESSIBLE);
    expect(message).toContain('base de données');
  });

  it('retombe sur un libelle explicite pour un 403 sans champ message', () => {
    const corpsSpring = { timestamp: '2026-08-28T08:55:52.121Z', status: 403, error: 'Forbidden', path: '/admin/users' };
    expect(messageErreur(erreur(403, corpsSpring))).toContain('droits');
  });

  it('retombe sur un libelle explicite pour un 401 sans champ message', () => {
    expect(messageErreur(erreur(401, { status: 401, error: 'Unauthorized' }))).toContain('session');
  });

  it('cite le code HTTP plutot qu’un message generique quand rien n’est exploitable', () => {
    expect(messageErreur(erreur(418, null))).toBe('Erreur inattendue (HTTP 418).');
  });

  it('ignore un champ message vide et ne renvoie jamais une chaine vide', () => {
    expect(messageErreur(erreur(400, { message: '   ' }))).not.toBe('');
  });

  it('prefere le message du serveur au libelle generique du code', () => {
    const message = 'Un adherent ne peut agir que sur ses propres reservations.';
    expect(messageErreur(erreur(403, { message }))).toBe(message);
  });
});
