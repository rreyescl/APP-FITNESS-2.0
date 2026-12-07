import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { apiErrorInterceptor } from './api-error.interceptor';
import { ApiError } from './models';
import { SessionStore } from './session.store';

describe('apiErrorInterceptor', () => {
  let http: HttpClient;
  let ctrl: HttpTestingController;
  let session: SessionStore;
  let router: Router;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(withInterceptors([apiErrorInterceptor])), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpClient);
    ctrl = TestBed.inject(HttpTestingController);
    session = TestBed.inject(SessionStore);
    router = TestBed.inject(Router);
  });

  const problem = (status: number, code: string, extra = {}) => ({ status, statusText: code });

  it('convierte problem+json en ApiError con código y reintento', async () => {
    const p = firstValueFrom(http.post('/api/v1/auth/sessions', {}));
    ctrl.expectOne('/api/v1/auth/sessions').flush({ code: 'too_many_attempts', retryAfterSeconds: 15, correlationId: 'c' }, problem(429, 'x'));
    const err = (await p.catch((e) => e)) as ApiError;
    expect(err).toBeInstanceOf(ApiError);
    expect(err.code).toBe('too_many_attempts');
    expect(err.retryAfterSeconds).toBe(15);
  });

  it('usa un código genérico si el cuerpo no es de la API y marca los fallos de red', async () => {
    const a = firstValueFrom(http.get('/api/v1/x'));
    ctrl.expectOne('/api/v1/x').flush('<html>boom</html>', problem(502, 'bad'));
    expect(((await a.catch((e) => e)) as ApiError).code).toBe('internal_error');
    const b = firstValueFrom(http.get('/api/v1/y'));
    ctrl.expectOne('/api/v1/y').error(new ProgressEvent('error'));
    expect(((await b.catch((e) => e)) as ApiError).code).toBe('network');
  });

  it('si la sesión vence mientras se usa la aplicación, limpia el estado y lleva a iniciar sesión conservando el destino', async () => {
    session.set({ personId: 'p', displayName: 'Ana', profiles: ['TEACHER'] });
    await router.navigateByUrl('/');
    const nav = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    const p = firstValueFrom(http.get('/api/v1/teacher/students'));
    ctrl.expectOne('/api/v1/teacher/students').flush({ code: 'unauthenticated' }, problem(401, 'x'));
    await p.catch(() => undefined);
    expect(session.me()).toBeNull();
    expect(session.expired()).toBe(true);
    expect(nav).toHaveBeenCalledWith(['/login'], { queryParams: { returnUrl: '/', expired: 1 } });
  });

  it('un 401 sin sesión previa (por ejemplo un acceso con contraseña errónea) no redirige', async () => {
    const nav = vi.spyOn(router, 'navigate').mockResolvedValue(true);
    const p = firstValueFrom(http.post('/api/v1/auth/sessions', {}));
    ctrl.expectOne('/api/v1/auth/sessions').flush({ code: 'invalid_credentials' }, problem(401, 'x'));
    expect(((await p.catch((e) => e)) as ApiError).code).toBe('invalid_credentials');
    expect(nav).not.toHaveBeenCalled();
    expect(session.expired()).toBe(false);
  });

  it('si el token anti-CSRF venció pide uno nuevo y reintenta una sola vez', async () => {
    const p = firstValueFrom(http.post('/api/v1/teacher/invitations', { email: 'a@example.test' }));
    ctrl.expectOne('/api/v1/teacher/invitations').flush({ code: 'csrf_invalid' }, problem(403, 'x'));
    ctrl.expectOne('/api/v1/auth/csrf').flush('', { status: 204, statusText: 'No Content' });
    ctrl.expectOne('/api/v1/teacher/invitations').flush({ id: '1' });
    expect(await p).toEqual({ id: '1' });
  });

  it('no reintenta indefinidamente: un segundo csrf_invalid llega al usuario como error', async () => {
    const p = firstValueFrom(http.post('/api/v1/teacher/invitations', {}));
    ctrl.expectOne('/api/v1/teacher/invitations').flush({ code: 'csrf_invalid' }, problem(403, 'x'));
    ctrl.expectOne('/api/v1/auth/csrf').flush('', { status: 204, statusText: 'No Content' });
    ctrl.expectOne('/api/v1/teacher/invitations').flush({ code: 'csrf_invalid' }, problem(403, 'x'));
    expect(((await p.catch((e) => e)) as ApiError).code).toBe('csrf_invalid');
    ctrl.verify();
  });
});
