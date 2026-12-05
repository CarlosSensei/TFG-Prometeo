import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AuthService } from './auth.service';
import { LoginResponse } from './auth.models';

const makeToken = (expiresAtSeconds: number): string =>
  `header.${btoa(JSON.stringify({ exp: expiresAtSeconds }))}.signature`;

const response = (token: string): LoginResponse => ({
  token,
  tokenType: 'Bearer',
  userId: 7,
  email: 'ana@optiflow.test',
  firstName: 'Ana',
  lastName: 'García',
  role: 'SELLER',
});

describe('AuthService', () => {
  let service: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
    sessionStorage.clear();
  });

  it('starts unauthenticated when session storage is empty', () => {
    expect(service.isAuthenticated()).toBe(false);
    expect(service.getAuthorizationHeader()).toBeNull();
    expect(service.fullName()).toBe('');
    expect(service.initials()).toBe('');
  });

  it('posts login credentials and stores a valid session', () => {
    const token = makeToken(Math.floor(Date.now() / 1000) + 3600);
    let received: LoginResponse | undefined;

    service.login({ email: 'ana@optiflow.test', password: 'secret' })
      .subscribe(value => { received = value; });

    const req = http.expectOne('/api/auth/login');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ email: 'ana@optiflow.test', password: 'secret' });
    req.flush(response(token));

    expect(received?.userId).toBe(7);
    expect(service.isAuthenticated()).toBe(true);
    expect(service.getAuthorizationHeader()).toBe(`Bearer ${token}`);
    expect(service.fullName()).toBe('Ana García');
    expect(service.initials()).toBe('AG');
    expect(sessionStorage.getItem('optiflow_token')).toBe(token);
    expect(JSON.parse(sessionStorage.getItem('optiflow_user') ?? '{}').role).toBe('SELLER');
  });

  it('rejects expired JWTs even when login returned them', () => {
    const token = makeToken(Math.floor(Date.now() / 1000) - 60);
    service.login({ email: 'ana@optiflow.test', password: 'secret' }).subscribe();
    http.expectOne('/api/auth/login').flush(response(token));

    expect(service.isAuthenticated()).toBe(false);
    expect(service.getAuthorizationHeader()).toBeNull();
  });

  it('rejects malformed or JWTs without exp', () => {
    service.login({ email: 'ana@optiflow.test', password: 'secret' }).subscribe();
    http.expectOne('/api/auth/login').flush(response('not-a-jwt'));
    expect(service.isAuthenticated()).toBe(false);
    expect(service.getAuthorizationHeader()).toBeNull();
  });

  it('logs out and removes all session keys', () => {
    const token = makeToken(Math.floor(Date.now() / 1000) + 3600);
    service.login({ email: 'ana@optiflow.test', password: 'secret' }).subscribe();
    http.expectOne('/api/auth/login').flush(response(token));

    service.logout();

    expect(service.isAuthenticated()).toBe(false);
    expect(service.user()).toBeNull();
    expect(service.getAuthorizationHeader()).toBeNull();
    expect(sessionStorage.getItem('optiflow_token')).toBeNull();
    expect(sessionStorage.getItem('optiflow_token_type')).toBeNull();
    expect(sessionStorage.getItem('optiflow_user')).toBeNull();
  });
});
