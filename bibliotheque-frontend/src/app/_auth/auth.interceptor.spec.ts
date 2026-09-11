import { HTTP_INTERCEPTORS, HttpClient, provideHttpClient, withInterceptorsFromDi } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';

import { AuthInterceptor } from './auth.interceptor';
import { UserAuthService } from '../_service/user-auth.service';

/**
 * Tests de l'intercepteur HTTP.
 *
 * <p>C'est la piece la plus sensible du frontend pour la seance 4 : c'est elle
 * qui joint le jeton a chaque requete, et elle qui traduit les deux codes du
 * sujet — 401 et 403 — en deux ecrans differents. Elle n'avait aucun test.
 *
 * <p><b>Ce que ces tests ne pretendent pas etre.</b> Ils ne verifient pas la
 * securite : celle-ci est entierement portee par le backend, qui refuse quoi
 * que le navigateur envoie. Ils verifient que le client se comporte
 * correctement face a un backend qui refuse — envoyer le jeton quand il en a
 * un, et rediriger au bon endroit selon le motif du refus.
 */
describe('AuthInterceptor', () => {

  let http: HttpClient;
  let backend: HttpTestingController;
  let router: Router;
  let auth: UserAuthService;

  const URL = 'http://localhost:8080/api/reservations';

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptorsFromDi()),
        provideHttpClientTesting(),
        { provide: HTTP_INTERCEPTORS, useClass: AuthInterceptor, multi: true },
        // Un Router reduit a ce que l'intercepteur appelle : monter le vrai
        // routeur ferait naviguer le test pour rien.
        { provide: Router, useValue: jasmine.createSpyObj('Router', ['navigate']) },
      ],
    });

    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    auth = TestBed.inject(UserAuthService);

    localStorage.clear();
  });

  afterEach(() => {
    backend.verify();
    localStorage.clear();
  });

  describe('Envoi du jeton', () => {

    it("joint l'en-tete Authorization: Bearer au jeton stocke", () => {
      auth.setToken('jeton-de-test');

      http.get(URL).subscribe();

      const requete = backend.expectOne(URL);
      expect(requete.request.headers.get('Authorization')).toBe('Bearer jeton-de-test');
      requete.flush([]);
    });

    /**
     * La requete d'authentification est la seule a partir sans jeton : c'est
     * justement celle qu'on emet quand on n'en a pas encore. `UsersService.login`
     * pose cet en-tete.
     */
    it("n'ajoute aucun jeton quand la requete porte l'en-tete No-Auth", () => {
      auth.setToken('jeton-de-test');

      http.get(URL, { headers: { 'No-Auth': 'True' } }).subscribe();

      const requete = backend.expectOne(URL);
      expect(requete.request.headers.has('Authorization')).toBeFalse();
      requete.flush([]);
    });
  });

  describe('Traduction des refus du serveur', () => {

    /**
     * 401 = « je ne sais pas qui vous etes ». La reponse cote client est donc
     * de renvoyer vers la page de connexion.
     */
    it('redirige vers /login sur un 401 (jeton absent, invalide ou expire)', () => {
      auth.setToken('jeton-perime');

      http.get(URL).subscribe({ error: () => { /* attendu */ } });

      backend.expectOne(URL).flush(
        { status: '401', message: 'Unauthorized' },
        { status: 401, statusText: 'Unauthorized' });

      expect(router.navigate).toHaveBeenCalledWith(['/login']);
    });

    /**
     * 403 = « je sais qui vous etes, mais vous n'avez pas le droit ». Renvoyer
     * ici vers /login serait un contresens : l'utilisateur est deja connecte, se
     * reconnecter ne lui donnerait aucun droit de plus.
     */
    it('redirige vers /forbidden sur un 403, et non vers /login', () => {
      auth.setToken('jeton-valide');

      http.get(`${URL}/42`).subscribe({ error: () => { /* attendu */ } });

      backend.expectOne(`${URL}/42`).flush(
        { status: '403', message: 'Un adherent ne peut agir que sur ses propres reservations et emprunts.' },
        { status: 403, statusText: 'Forbidden' });

      expect(router.navigate).toHaveBeenCalledWith(['/forbidden']);
      expect(router.navigate).not.toHaveBeenCalledWith(['/login']);
    });

    /**
     * Un 409 est le fonctionnement normal des regles de gestion (RG-01 a RG-06) :
     * l'ecran doit afficher le message a cote du formulaire, pas quitter la page.
     */
    it('ne redirige pas sur un 409, qui est un refus metier et non un refus de droit', () => {
      auth.setToken('jeton-valide');

      http.post(URL, { livreId: 1 }).subscribe({ error: () => { /* attendu */ } });

      backend.expectOne(URL).flush(
        { status: '409', message: 'RG-03 : cet adherent a deja 3 reservations actives…' },
        { status: 409, statusText: 'Conflict' });

      expect(router.navigate).not.toHaveBeenCalled();
    });

    /**
     * Rediriger ne doit pas avaler l'erreur : le composant a besoin de la
     * recevoir pour arreter son indicateur de chargement et afficher un message.
     */
    it("propage l'erreur au composant apres avoir redirige", () => {
      auth.setToken('jeton-valide');
      let recue: unknown = null;

      http.get(URL).subscribe({ error: err => recue = err });

      backend.expectOne(URL).flush({}, { status: 403, statusText: 'Forbidden' });

      expect(recue).withContext("l'erreur doit atteindre l'appelant").toBeTruthy();
    });
  });
});
