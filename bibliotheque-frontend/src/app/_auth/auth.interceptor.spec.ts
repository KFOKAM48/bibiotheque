import { TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { Router } from '@angular/router';
import { AuthInterceptor } from './auth.interceptor';
import { UserAuthService } from '../_service/user-auth.service';
import { HTTP_INTERCEPTORS, HttpClient } from '@angular/common/http';

describe('AuthInterceptor', () => {
  let httpMock: HttpTestingController;
  let httpClient: HttpClient;
  let userAuthService: jasmine.SpyObj<UserAuthService>;
  let router: jasmine.SpyObj<Router>;

  beforeEach(() => {
    const authSpy = jasmine.createSpyObj('UserAuthService', ['getToken', 'clear']);
    const routerSpy = jasmine.createSpyObj('Router', ['navigate']);

    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [
        { provide: UserAuthService, useValue: authSpy },
        { provide: Router, useValue: routerSpy },
        { provide: HTTP_INTERCEPTORS, useClass: AuthInterceptor, multi: true }
      ]
    });

    httpMock = TestBed.inject(HttpTestingController);
    httpClient = TestBed.inject(HttpClient);
    userAuthService = TestBed.inject(UserAuthService) as jasmine.SpyObj<UserAuthService>;
    router = TestBed.inject(Router) as jasmine.SpyObj<Router>;
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should add Authorization header when token exists', () => {
    userAuthService.getToken.and.returnValue('test-jwt-token');

    httpClient.get('/api/reservations').subscribe();

    const req = httpMock.expectOne('/api/reservations');
    expect(req.request.headers.get('Authorization')).toBe('Bearer test-jwt-token');
    req.flush([]);
  });

  it('should not add Authorization header when No-Auth header is True', () => {
    httpClient.get('/authenticate', { headers: { 'No-Auth': 'True' } }).subscribe();

    const req = httpMock.expectOne('/authenticate');
    expect(req.request.headers.get('Authorization')).toBeNull();
    req.flush({});
  });

  it('should navigate to /login on 401 error', () => {
    userAuthService.getToken.and.returnValue('expired-token');

    httpClient.get('/api/reservations').subscribe({
      error: (err) => {
        expect(err.status).toBe(401);
      }
    });

    const req = httpMock.expectOne('/api/reservations');
    req.flush('Unauthorized', { status: 401, statusText: 'Unauthorized' });

    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });

  it('should navigate to /forbidden on 403 error', () => {
    userAuthService.getToken.and.returnValue('valid-token');

    httpClient.get('/api/reservations/99').subscribe({
      error: (err) => {
        expect(err.status).toBe(403);
      }
    });

    const req = httpMock.expectOne('/api/reservations/99');
    req.flush('Forbidden', { status: 403, statusText: 'Forbidden' });

    expect(router.navigate).toHaveBeenCalledWith(['/forbidden']);
  });
});
