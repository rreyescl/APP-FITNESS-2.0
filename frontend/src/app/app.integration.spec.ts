import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { screen } from '@testing-library/angular';
import { App } from './app';
import { routes } from './app.routes';
import { SessionStore } from './core/session.store';
import { DUAL, STUDENT, TEACHER, mount, respond, respondProblem } from './testing/test-utils';

async function boot(session: Parameters<typeof mount>[1] extends infer O ? (O extends { session?: infer S } ? S : never) : never) {
  const h = await mount(App, { session, routes });
  return { ...h, router: TestBed.inject(Router) };
}

describe('navegación y protección de rutas (ayuda de navegación; el backend decide)', () => {
  it('sin sesión, una ruta protegida lleva a iniciar sesión y recuerda el destino', async () => {
    const { router } = await boot(null);
    await router.navigateByUrl('/app/teacher/invitations');
    expect(router.url).toBe('/login?returnUrl=%2Fapp%2Fteacher%2Finvitations');
    expect(await screen.findByRole('heading', { name: 'Iniciar sesión' })).toBeTruthy();
  });

  it('un profesor entra a su inicio con el resumen', async () => {
    const { router, http } = await boot(TEACHER);
    await router.navigateByUrl('/app');
    respond(await vi.waitFor(() => http.expectOne('/api/v1/teacher/overview')), { activeStudents: 0, publishedPlans: 0, plansWithDrafts: 0, recentPlans: [] });
    expect(router.url).toBe('/app/teacher/home');
    expect(await screen.findByRole('heading', { name: 'Hola, Profe Ana' })).toBeTruthy();
    expect(screen.getByRole('link', { name: 'invita a un alumno' })).toBeTruthy();
  });

  it('un alumno entra a sus planificaciones', async () => {
    const { router, http } = await boot(STUDENT);
    await router.navigateByUrl('/app');
    respond(await vi.waitFor(() => http.expectOne('/api/v1/student/plans')), []);
    expect(router.url).toBe('/app/student/plans');
    expect(await screen.findByText('Todavía no tienes planificaciones disponibles.')).toBeTruthy();
  });

  it('un alumno no ve el contexto de profesor: la guarda lo manda a una pantalla clara sin llamar al backend', async () => {
    const { router, http } = await boot(STUDENT);
    await router.navigateByUrl('/app/teacher/students');
    expect(router.url).toBe('/app/not-available');
    expect(await screen.findByRole('heading', { name: 'Sección no disponible' })).toBeTruthy();
    http.expectNone('/api/v1/teacher/students');
  });

  it('aunque la guarda deje pasar, un 404 uniforme del backend se muestra como no disponible, nunca como datos', async () => {
    const { router, http } = await boot(DUAL);
    await router.navigateByUrl('/app/teacher/students/ajena');
    respondProblem(await vi.waitFor(() => http.expectOne('/api/v1/teacher/students/ajena')), 404, 'not_found');
    http.match('/api/v1/teacher/students/ajena/plans').forEach((r) => respondProblem(r, 404, 'not_found'));
    expect(await screen.findByText(/ya no está disponible/)).toBeTruthy();
  });

  it('quien tiene dos roles aterriza en profesor y ve el selector', async () => {
    const { router, http } = await boot(DUAL);
    await router.navigateByUrl('/app');
    respond(await vi.waitFor(() => http.expectOne('/api/v1/teacher/overview')), { activeStudents: 0, publishedPlans: 0, plansWithDrafts: 0, recentPlans: [] });
    expect(await screen.findByRole('radiogroup', { name: 'Cambiar de contexto' })).toBeTruthy();
  });

  it('sin ningún rol (alta desde invitación sin aceptar) explica cómo continuar', async () => {
    const { router } = await boot({ personId: 'p', displayName: 'Nueva', profiles: [] });
    await router.navigateByUrl('/app');
    expect(router.url).toBe('/app/no-roles');
    expect(await screen.findByText(/abre el enlace de la invitación/)).toBeTruthy();
  });

  it('una ruta inexistente muestra «no encontrada»', async () => {
    const { router } = await boot(TEACHER);
    await router.navigateByUrl('/app/algo-que-no-existe');
    expect(await screen.findByRole('heading', { name: 'Página no encontrada' })).toBeTruthy();
    await router.navigateByUrl('/otra-cosa');
    expect(await screen.findByRole('heading', { name: 'Página no encontrada' })).toBeTruthy();
  });

  it('sesión vencida durante el uso (401): limpia el estado, lleva a iniciar sesión con aviso y recuerda dónde estaba', async () => {
    const { router, http } = await boot(TEACHER);
    await router.navigateByUrl('/app/teacher/invitations');
    respondProblem(await vi.waitFor(() => http.expectOne((r) => r.method === 'GET' && r.url === '/api/v1/teacher/invitations')), 401, 'unauthenticated');
    await vi.waitFor(() => expect(router.url).toContain('/login'));
    expect(router.url).toContain('returnUrl=%2Fapp%2Fteacher%2Finvitations');
    expect(router.url).toContain('expired=1');
    expect(TestBed.inject(SessionStore).me()).toBeNull();
    expect(await screen.findByText(/Tu sesión terminó/)).toBeTruthy();
  });

  it('quien ya tiene sesión no ve el inicio de sesión', async () => {
    const { router, http } = await boot(TEACHER);
    await router.navigateByUrl('/login');
    respond(await vi.waitFor(() => http.expectOne('/api/v1/teacher/overview')), { activeStudents: 0, publishedPlans: 0, plansWithDrafts: 0, recentPlans: [] });
    expect(router.url).toBe('/app/teacher/home');
  });

  it('las páginas públicas del correo no exigen sesión', async () => {
    history.replaceState(null, '', '/');
    const { router } = await boot(null);
    for (const url of ['/register', '/forgot-password', '/reset-password', '/verify-email']) {
      await router.navigateByUrl(url);
      expect(router.url).toBe(url);
    }
  });
});
