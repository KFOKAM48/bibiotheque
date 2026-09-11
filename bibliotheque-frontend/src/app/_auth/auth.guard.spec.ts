import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot } from '@angular/router';

import { AuthGuard } from './auth.guard';
import { UserAuthService } from '../_service/user-auth.service';

/**
 * Tests du garde de route.
 *
 * <p>Le garde decide quels ecrans s'affichent selon le role. Il ne protege
 * aucune donnee : un utilisateur peut toujours appeler l'API directement, et
 * c'est le backend qui refuse. Ce qu'il evite, c'est d'afficher un ecran voue a
 * se remplir de 403.
 *
 * <p>Le test remplacait un simple « est instanciable », qui ne verifiait aucune
 * des trois decisions que prend cette classe.
 */
describe('AuthGuard', () => {

  let guard: AuthGuard;
  let router: jasmine.SpyObj<Router>;
  let auth: UserAuthService;

  /** Reproduit ce que le routeur passe au garde : le `data.roles` de la route. */
  function routeExigeant(...roles: string[]): ActivatedRouteSnapshot {
    return { data: { roles } } as unknown as ActivatedRouteSnapshot;
  }

  const etat = {} as RouterStateSnapshot;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: Router, useValue: jasmine.createSpyObj('Router', ['navigate']) },
      ],
    });

    guard = TestBed.inject(AuthGuard);
    router = TestBed.inject(Router) as jasmine.SpyObj<Router>;
    auth = TestBed.inject(UserAuthService);

    localStorage.clear();
  });

  afterEach(() => localStorage.clear());

  /** Place en session un utilisateur connecte portant le role indique. */
  function connecter(roleName: string): void {
    auth.setToken('jeton-de-test');
    auth.setRoles([{ roleName }] as unknown as []);
  }

  it('renvoie vers /login quand aucun jeton n\'est stocke', () => {
    expect(guard.canActivate(routeExigeant('Admin'), etat)).toBeFalse();
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });

  it('laisse passer un bibliothecaire sur une route reservee au role Admin', () => {
    connecter('Admin');

    expect(guard.canActivate(routeExigeant('Admin'), etat)).toBeTrue();
    expect(router.navigate).not.toHaveBeenCalled();
  });

  /**
   * L'equivalent cote client de RS-02 : un adherent qui vise un ecran de
   * bibliothecaire est renvoye vers /forbidden, pas vers /login — il est bien
   * authentifie, c'est le droit qui manque.
   */
  it('renvoie un adherent vers /forbidden sur une route reservee au role Admin', () => {
    connecter('User');

    expect(guard.canActivate(routeExigeant('Admin'), etat)).toBeFalse();
    expect(router.navigate).toHaveBeenCalledWith(['/forbidden']);
    expect(router.navigate).not.toHaveBeenCalledWith(['/login']);
  });

  /**
   * L'ecran des reservations est desormais ouvert aux deux roles : chacun doit
   * pouvoir l'atteindre, le contenu affiche differant selon le role.
   */
  it('laisse passer les deux roles sur une route ouverte a Admin et User', () => {
    connecter('User');
    expect(guard.canActivate(routeExigeant('Admin', 'User'), etat)).toBeTrue();

    localStorage.clear();
    router.navigate.calls.reset();

    connecter('Admin');
    expect(guard.canActivate(routeExigeant('Admin', 'User'), etat)).toBeTrue();

    expect(router.navigate).not.toHaveBeenCalled();
  });
});
