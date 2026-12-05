import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, provideRouter, Router, RouterStateSnapshot, UrlTree } from '@angular/router';
import { AuthService } from '../auth/auth.service';
import { authGuard } from './auth.guard';

describe('authGuard', () => {
  let authenticated = false;
  let router: Router;

  beforeEach(() => {
    authenticated = false;
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: { isAuthenticated: () => authenticated } },
      ],
    });
    router = TestBed.inject(Router);
  });

  const evaluate = (url: string) =>
    TestBed.runInInjectionContext(() => authGuard(
      {} as ActivatedRouteSnapshot,
      { url } as RouterStateSnapshot,
    ));

  it('allows access to private routes for authenticated users', () => {
    authenticated = true;
    expect(evaluate('/clients')).toBe(true);
  });

  it('redirects unauthenticated users to login preserving returnUrl', () => {
    const result = evaluate('/quotes/42/edit');
    expect(result instanceof UrlTree).toBe(true);
    expect(router.serializeUrl(result as UrlTree))
      .toBe('/login?returnUrl=%2Fquotes%2F42%2Fedit');
  });

  it('preserves query parameters within returnUrl', () => {
    const result = evaluate('/orders?page=2');
    expect(router.serializeUrl(result as UrlTree))
      .toBe('/login?returnUrl=%2Forders%3Fpage%3D2');
  });
});
