import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { screen, within } from '@testing-library/angular';
import { RegisterPage } from './pages/auth/register.page';
import { ForgotPasswordPage } from './pages/auth/forgot-password.page';
import { InvitationsPage } from './pages/teacher/invitations.page';
import { ConfirmService } from './shared/confirm.service';
import { ShellComponent } from './shell/shell.component';
import { TEACHER, mount, respond } from './testing/test-utils';

@Component({ template: '<main><h1 tabindex="-1">Página</h1></main>' })
class Dummy {}

/** Semántica para lectores de pantalla (preparación de la revisión con VoiceOver, CA-24). */
describe('lectores de pantalla', () => {
  it('al sustituir el formulario por el resultado, el foco pasa al mensaje (no queda en un botón eliminado)', async () => {
    const { user, http } = await mount(ForgotPasswordPage);
    await user.type(screen.getByLabelText(/Correo electrónico/), 'a@example.test');
    await user.click(screen.getByRole('button', { name: 'Enviar enlace' }));
    respond(http.expectOne('/api/v1/auth/password-recoveries'), { status: 'ACCEPTED' }, 202);
    const status = await screen.findByRole('status');
    await vi.waitFor(() => expect(document.activeElement).toBe(status));
  });

  it('el error de la casilla de condiciones queda asociado a la casilla', async () => {
    const { user } = await mount(RegisterPage);
    await user.click(screen.getByRole('button', { name: 'Crear cuenta' }));
    const error = await screen.findByText(/Debes aceptar las condiciones/);
    const checkbox = screen.getByRole('checkbox');
    expect(checkbox.getAttribute('aria-describedby') ?? '').toContain(error.id);
  });

  it('el nombre de la persona en la cabecera se anuncia con su contexto', async () => {
    await mount(ShellComponent, { session: TEACHER, routes: [{ path: 'app/teacher/students', component: Dummy }] });
    await TestBed.inject(Router).navigateByUrl('/app/teacher/students');
    const who = await screen.findByText(/Sesión iniciada como/);
    expect(who.closest('.who')?.textContent?.replace(/\s+/g, ' ').trim()).toBe('Sesión iniciada como Profe Ana');
    expect(who.closest('.who')?.hasAttribute('aria-label')).toBe(false);
  });

  it('el botón Detalle indica qué fila controla y si está desplegada', async () => {
    const { user, http } = await mount(InvitationsPage, { session: TEACHER });
    respond(http.expectOne((r) => r.method === 'GET'), [
      { id: 'i-1', email: 'a@example.test', status: 'PENDING', expiresAt: '2026-12-20T10:00:00Z', createdAt: '2026-12-06T10:00:00Z' },
    ]);
    const button = await screen.findByRole('button', { name: 'Ver detalle de a@example.test' });
    expect(button.getAttribute('aria-controls')).toBe('detail-i-1');
    await user.click(button);
    expect(document.getElementById('detail-i-1')).toBeTruthy();
    expect(button.getAttribute('aria-expanded')).toBe('true');
  });

  it('el diálogo de confirmación es modal y su mensaje lo describe', async () => {
    const { user } = await mount(Dummy);
    const answer = TestBed.inject(ConfirmService).ask({ title: 'Finalizar', message: 'Tiene efecto inmediato.', confirmLabel: 'Sí' });
    const dialog = await screen.findByRole('dialog', { name: 'Finalizar' });
    expect(dialog.getAttribute('aria-modal')).toBe('true');
    expect(document.getElementById(dialog.getAttribute('aria-describedby') ?? '')?.textContent).toContain('Tiene efecto inmediato.');
    await user.click(within(dialog).getByRole('button', { name: 'Cancelar' }));
    expect(await answer).toBe(false);
  });
});
