import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { AuthService } from '../auth/auth.service';
import { authInterceptor } from './auth.interceptor';

const jwt = () => `header.${btoa(JSON.stringify({ exp: Math.floor(Date.now() / 1000) + 3600 }))}.signature`;

describe('authInterceptor', () => {
  let http: HttpTestingController;
  let client: HttpClient;
  let auth: AuthService;
  let router: Router;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpTestingController);
    client = TestBed.inject(HttpClient);
    auth = TestBed.inject(AuthService);
    router = TestBed.inject(Router);
  });

  afterEach(() => {
    http.verify();
    sessionStorage.clear();
  });

  function signIn(): string {
    const token = jwt();
    auth.login({ email: 'ana@optiflow.test', password: 'secret' }).subscribe();
    http.expectOne('/api/auth/login').flush({
      token, tokenType: 'Bearer', userId: 7, email: 'ana@optiflow.test',
      firstName: 'Ana', lastName: 'García', role: 'SELLER',
    });
    return token;
  }

  it('adds Bearer token to protected API requests', () => {
    const token = signIn();
    client.get('/api/clients').subscribe();
    const request = http.expectOne('/api/clients');
    expect(request.request.headers.get('Authorization')).toBe(`Bearer ${token}`);
    request.flush([]);
  });

  it('does not add Authorization header to login requests', () => {
    signIn();
    client.post('/api/auth/login', { email: 'x', password: 'y' }).subscribe();
    const request = http.expectOne('/api/auth/login');
    expect(request.request.headers.has('Authorization')).toBe(false);
    request.flush({});
  });

  it('does not modify requests to external endpoints', () => {
    signIn();
    client.get('https://example.org/public').subscribe();
    const request = http.expectOne('https://example.org/public');
    expect(request.request.headers.has('Authorization')).toBe(false);
    request.flush({});
  });

  it('logs out and redirects to login on a protected API 401', () => {
    signIn();
    const navigate = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    const errors: number[] = [];
    client.get('/api/clients').subscribe({ error: error => errors.push(error.status) });
    http.expectOne('/api/clients').flush({ message: 'Unauthorized' },
      { status: 401, statusText: 'Unauthorized' });

    expect(errors).toEqual([401]);
    expect(auth.isAuthenticated()).toBe(false);
    expect(navigate).toHaveBeenCalledWith(['/login'], {
      queryParams: { returnUrl: router.url },
    });
  });
});
