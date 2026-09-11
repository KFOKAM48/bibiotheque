import { TestBed } from '@angular/core/testing';
import { Router, ActivatedRouteSnapshot, RouterStateSnapshot } from '@angular/router';
import { AuthGuard } from './auth.guard';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';

describe('AuthGuard', () => {
  let guard: AuthGuard;
  let userAuthService: jasmine.SpyObj<UserAuthService>;
  let usersService: jasmine.SpyObj<UsersService>;
  let router: jasmine.SpyObj<Router>;

  beforeEach(() => {
    const authSpy = jasmine.createSpyObj('UserAuthService', ['getToken', 'isLoggedIn']);
    const usersSpy = jasmine.createSpyObj('UsersService', ['roleMatch']);
    const routerSpy = jasmine.createSpyObj('Router', ['navigate']);

    TestBed.configureTestingModule({
      providers: [
        AuthGuard,
        { provide: UserAuthService, useValue: authSpy },
        { provide: UsersService, useValue: usersSpy },
        { provide: Router, useValue: routerSpy }
      ]
    });

    guard = TestBed.inject(AuthGuard);
    userAuthService = TestBed.inject(UserAuthService) as jasmine.SpyObj<UserAuthService>;
    usersService = TestBed.inject(UsersService) as jasmine.SpyObj<UsersService>;
    router = TestBed.inject(Router) as jasmine.SpyObj<Router>;
  });

  it('should be created', () => {
    expect(guard).toBeTruthy();
  });

  it('should redirect to /login when no token', () => {
    (userAuthService.getToken as jasmine.Spy).and.returnValue(null as any);

    const route = { data: { roles: ['ADHERENT'] } } as any as ActivatedRouteSnapshot;
    const state = {} as RouterStateSnapshot;

    const result = guard.canActivate(route, state);

    expect(result).toBeFalse();
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });

  it('should redirect to /login when token exists but no roles defined in route', () => {
    userAuthService.getToken.and.returnValue('valid-token');

    const route = { data: {} } as any as ActivatedRouteSnapshot;
    const state = {} as RouterStateSnapshot;

    const result = guard.canActivate(route, state);

    // La guard redirige vers /login si aucun role n'est défini dans la route
    expect(result).toBeFalse();
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });

  it('should allow access when token exists and role matches', () => {
    userAuthService.getToken.and.returnValue('valid-token');
    usersService.roleMatch.and.returnValue(true);

    const route = { data: { roles: ['ADHERENT'] } } as any as ActivatedRouteSnapshot;
    const state = {} as RouterStateSnapshot;

    const result = guard.canActivate(route, state);

    expect(result).toBeTrue();
    expect(usersService.roleMatch).toHaveBeenCalledWith(['ADHERENT']);
  });

  it('should redirect to /forbidden when role does not match', () => {
    userAuthService.getToken.and.returnValue('valid-token');
    usersService.roleMatch.and.returnValue(false);

    const route = { data: { roles: ['BIBLIOTHECAIRE'] } } as any as ActivatedRouteSnapshot;
    const state = {} as RouterStateSnapshot;

    const result = guard.canActivate(route, state);

    expect(result).toBeFalse();
    expect(router.navigate).toHaveBeenCalledWith(['/forbidden']);
  });
});
