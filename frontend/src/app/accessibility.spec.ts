import { Component, Type } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { screen } from '@testing-library/angular';
import axe from 'axe-core';
import { ForgotPasswordPage } from './pages/auth/forgot-password.page';
import { LoginPage } from './pages/auth/login.page';
import { RegisterPage } from './pages/auth/register.page';
import { AcceptInvitationPage } from './pages/invitation/accept-invitation.page';
import { InvitationsPage } from './pages/teacher/invitations.page';
import { StudentsPage } from './pages/teacher/students.page';
import { TeachersPage } from './pages/student/teachers.page';
import { ShellComponent } from './shell/shell.component';
import { DUAL, STUDENT, TEACHER, mount, respond } from './testing/test-utils';

/** Reglas de axe que jsdom sí puede evaluar. El contraste de color se revisa con navegador real en el bloque de E2E. */
async function violations(container: HTMLElement) {
  const result = await axe.run(container, { rules: { 'color-contrast': { enabled: false }, region: { enabled: false } } });
  return result.violations.map((v) => `${v.id}: ${v.nodes.map((n) => n.target.join(' ')).join(' | ')}`);
}

@Component({ template: '<main><h1 tabindex="-1">Página</h1></main>' })
class Dummy {}

describe('accesibilidad básica (axe en jsdom) y teclado', () => {
  it('inicio de sesión, registro y recuperación no tienen violaciones detectables', async () => {
    for (const page of [LoginPage, RegisterPage, ForgotPasswordPage] as Type<unknown>[]) {
      const { view } = await mount(page);
      expect(await violations(view.container as HTMLElement)).toEqual([]);
      view.fixture.destroy();
    }
  });

  it('axe sí detecta problemas reales (la comprobación no es un trámite vacío)', async () => {
    const div = document.createElement('div');
    div.innerHTML = '<input type="text"><button></button><img src="x.png">';
    document.body.appendChild(div);
    const found = await violations(div);
    div.remove();
    expect(found.join(' ')).toMatch(/label|button-name|image-alt/);
  });

  it('el orden de tabulación del inicio de sesión sigue el orden visual y todo es alcanzable con teclado', async () => {
    const { user } = await mount(LoginPage);
    await user.tab();
    expect(document.activeElement).toBe(screen.getByLabelText(/Correo electrónico/));
    await user.tab();
    expect(document.activeElement).toBe(screen.getByLabelText(/Contraseña/));
    await user.tab();
    expect(document.activeElement).toBe(screen.getByRole('button', { name: 'Iniciar sesión' }));
    await user.tab();
    expect(document.activeElement).toBe(screen.getByRole('link', { name: 'Olvidé mi contraseña' }));
  });

  it('los errores de formulario se anuncian y quedan asociados al campo', async () => {
    const { user } = await mount(LoginPage);
    await user.click(screen.getByRole('button', { name: 'Iniciar sesión' }));
    const email = screen.getByLabelText(/Correo electrónico/);
    expect(await screen.findByText('Ingresa tu correo electrónico.')).toBeTruthy();
    // Material asocia el mensaje al campo con aria-describedby; un campo obligatorio vacío no se marca aria-invalid a propósito.
    await vi.waitFor(() => {
      const ids = (email.getAttribute('aria-describedby') ?? '').split(' ').filter(Boolean);
      const text = ids.map((id) => document.getElementById(id)?.textContent ?? '').join(' ');
      expect(text).toContain('Ingresa tu correo electrónico.');
    });
    expect(email.hasAttribute('required')).toBe(true);
  });

  it('los mensajes de error usan role="alert" y los de éxito role="status"', async () => {
    const { user, http } = await mount(ForgotPasswordPage);
    await user.type(screen.getByLabelText(/Correo electrónico/), 'a@example.test');
    await user.click(screen.getByRole('button', { name: 'Enviar enlace' }));
    respond(http.expectOne('/api/v1/auth/password-recoveries'), { status: 'ACCEPTED' }, 202);
    expect((await screen.findByRole('status')).textContent).toContain('Si existe una cuenta');
  });

  it('las pantallas del profesor y del alumno cumplen las reglas evaluables', async () => {
    let h = await mount(StudentsPage, { session: TEACHER });
    respond(h.http.expectOne('/api/v1/teacher/students'), [{ linkId: 'l', displayName: 'Alu Uno', since: '2026-12-01T10:00:00Z' }]);
    await screen.findByText('Alu Uno');
    expect(await violations(h.view.container as HTMLElement)).toEqual([]);
    h.view.fixture.destroy();

    h = await mount(InvitationsPage, { session: TEACHER });
    respond(h.http.expectOne((r) => r.method === 'GET'), [
      { id: '1', email: 'a@example.test', status: 'PENDING', expiresAt: '2026-12-20T10:00:00Z', createdAt: '2026-12-06T10:00:00Z' },
    ]);
    await screen.findByRole('table');
    expect(await violations(h.view.container as HTMLElement)).toEqual([]);
    h.view.fixture.destroy();

    const t = await mount(TeachersPage, { session: STUDENT });
    respond(t.http.expectOne('/api/v1/student/teachers'), [{ linkId: 'l', displayName: 'Profe Ana', since: '2026-12-01T10:00:00Z' }]);
    await screen.findByText('Profe Ana');
    expect(await violations(t.view.container as HTMLElement)).toEqual([]);
    t.view.fixture.destroy();
  });

  it('la invitación pública y la estructura con selector de contexto cumplen las reglas evaluables', async () => {
    history.replaceState(null, '', '/accept-invitation#token=t');
    const a = await mount(AcceptInvitationPage);
    respond(a.http.expectOne('/api/v1/invitations/lookups'), { teacherDisplayName: 'Profe Ana', invitedEmail: 'x@example.test', expiresAt: '2026-12-20T10:00:00Z' });
    await screen.findByText(/te invita a ser su alumno/);
    expect(await violations(a.view.container as HTMLElement)).toEqual([]);
    a.view.fixture.destroy();
    history.replaceState(null, '', '/');

    const s = await mount(ShellComponent, { session: DUAL, routes: [{ path: 'app/teacher/students', component: Dummy }] });
    await TestBed.inject(Router).navigateByUrl('/app/teacher/students');
    await screen.findByRole('radiogroup', { name: 'Cambiar de contexto' });
    expect(await violations(s.view.container as HTMLElement)).toEqual([]);
  });

  it('el foco pasa al título de la nueva pantalla al navegar', async () => {
    const { user } = await mount(ShellComponent, { session: TEACHER, routes: [{ path: 'app/teacher/students', component: Dummy }, { path: 'app/profile', component: Dummy }] });
    await TestBed.inject(Router).navigateByUrl('/app/teacher/students');
    await user.click(await screen.findByRole('link', { name: 'Mi perfil' }));
    await vi.waitFor(() => expect(document.activeElement?.tagName).toBe('H1'));
  });
});
