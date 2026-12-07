import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { authGuard, guestGuard, roleGuard, takeSafeReturnUrl } from './guards';
import { SessionStore } from './session.store';

describe('guardas de navegación (ayuda, no autorización)', () => {
  let session: SessionStore;
  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()] });
    session = TestBed.inject(SessionStore);
  });
  const run = (guard: (...a: never[]) => unknown, url = '/app/x') =>
    TestBed.runInInjectionContext(() => (guard as (r: ActivatedRouteSnapshot, s: RouterStateSnapshot) => unknown)({} as ActivatedRouteSnapshot, { url } as RouterStateSnapshot));

  it('sin sesión lleva a iniciar sesión con el destino', () => {
    const r = run(authGuard as never, '/app/teacher/students') as UrlTree;
    expect(TestBed.inject(Router).serializeUrl(r)).toBe('/login?returnUrl=%2Fapp%2Fteacher%2Fstudents');
  });

  it('con sesión deja pasar y oculta login y registro', () => {
    session.set({ personId: 'p', displayName: 'A', profiles: ['STUDENT'] });
    expect(run(authGuard as never)).toBe(true);
    expect(TestBed.inject(Router).serializeUrl(run(guestGuard as never) as UrlTree)).toBe('/app');
  });

  it('la guarda de rol solo deja pasar al rol que tiene el perfil', () => {
    session.set({ personId: 'p', displayName: 'A', profiles: ['STUDENT'] });
    expect(run(roleGuard('STUDENT') as never)).toBe(true);
    expect(TestBed.inject(Router).serializeUrl(run(roleGuard('TEACHER') as never) as UrlTree)).toBe('/app/not-available');
  });

  it('takeSafeReturnUrl solo acepta rutas internas', () => {
    expect(takeSafeReturnUrl('/app/profile')).toBe('/app/profile');
    for (const bad of [null, '', 'https://evil.example', '//evil.example', '/\\evil', 'javascript:alert(1)', '/a://b']) {
      expect(takeSafeReturnUrl(bad)).toBe('/app');
    }
  });
});
