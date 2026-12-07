import { screen } from '@testing-library/angular';
import { TestBed } from '@angular/core/testing';
import { SessionStore } from '../../core/session.store';
import { TEACHER, mount, respond, respondProblem } from '../../testing/test-utils';
import { ForgotPasswordPage } from './forgot-password.page';
import { ResetPasswordPage } from './reset-password.page';

describe('ForgotPasswordPage', () => {
  it('muestra siempre el mismo mensaje, exista o no la cuenta', async () => {
    const { user, http } = await mount(ForgotPasswordPage);
    await user.type(screen.getByLabelText(/Correo electrónico/), 'cualquiera@example.test');
    await user.click(screen.getByRole('button', { name: 'Enviar enlace' }));
    const req = http.expectOne('/api/v1/auth/password-recoveries');
    expect(req.request.body).toEqual({ email: 'cualquiera@example.test' });
    respond(req, { status: 'ACCEPTED' }, 202);
    const ok = await screen.findByRole('status');
    expect(ok.textContent).toContain('Si existe una cuenta con ese correo');
  });

  it('valida el correo y muestra los errores reales del servidor', async () => {
    const { user, http } = await mount(ForgotPasswordPage);
    await user.click(screen.getByRole('button', { name: 'Enviar enlace' }));
    expect(await screen.findByText('Ingresa tu correo electrónico.')).toBeTruthy();
    http.expectNone('/api/v1/auth/password-recoveries');
    await user.type(screen.getByLabelText(/Correo electrónico/), 'a@example.test');
    await user.click(screen.getByRole('button', { name: 'Enviar enlace' }));
    respondProblem(http.expectOne('/api/v1/auth/password-recoveries'), 500, 'internal_error');
    expect((await screen.findByRole('alert')).textContent).toContain('Algo salió mal');
    expect(screen.queryByRole('status')).toBeNull();
  });
});

describe('ResetPasswordPage', () => {
  beforeEach(() => history.replaceState(null, '', '/reset-password#token=rec-456'));
  afterEach(() => history.replaceState(null, '', '/'));

  it('cambia la contraseña con el enlace y limpia la sesión local, porque el backend cierra todas las sesiones', async () => {
    const { user, http } = await mount(ResetPasswordPage, { session: TEACHER });
    expect(location.hash).toBe('');
    await user.type(screen.getByLabelText(/^Contraseña nueva/), 'contrasena-recuperada-55');
    await user.type(screen.getByLabelText(/Repite la contraseña/), 'contrasena-recuperada-55');
    await user.click(screen.getByRole('button', { name: 'Guardar contraseña' }));
    const req = http.expectOne('/api/v1/auth/password-recoveries/confirmations');
    expect(req.request.body).toEqual({ token: 'rec-456', newPassword: 'contrasena-recuperada-55' }); // gitleaks:allow (contraseña ficticia de prueba)
    respond(req, null, 204);
    expect((await screen.findByRole('status')).textContent).toContain('cerramos tus sesiones abiertas');
    expect(TestBed.inject(SessionStore).me()).toBeNull();
  });

  it('valida longitud y coincidencia sin llamar al servidor', async () => {
    const { user, http } = await mount(ResetPasswordPage);
    await user.type(screen.getByLabelText(/^Contraseña nueva/), 'corta');
    await user.type(screen.getByLabelText(/Repite la contraseña/), 'distinta');
    await user.click(screen.getByRole('button', { name: 'Guardar contraseña' }));
    expect(await screen.findByText(/al menos 10 caracteres/, { selector: 'mat-error' })).toBeTruthy();
    http.expectNone('/api/v1/auth/password-recoveries/confirmations');
  });

  it('enlace vencido o usado: lo dice y ofrece pedir otro; no muestra éxito', async () => {
    const { user, http } = await mount(ResetPasswordPage);
    await user.type(screen.getByLabelText(/^Contraseña nueva/), 'contrasena-recuperada-55');
    await user.type(screen.getByLabelText(/Repite la contraseña/), 'contrasena-recuperada-55');
    await user.click(screen.getByRole('button', { name: 'Guardar contraseña' }));
    respondProblem(http.expectOne('/api/v1/auth/password-recoveries/confirmations'), 400, 'token_invalid');
    expect((await screen.findByRole('alert')).textContent).toContain('no es válido o ya venció');
    expect(screen.getByRole('link', { name: 'Solicitar un enlace nuevo' })).toBeTruthy();
    expect(screen.queryByRole('status')).toBeNull();
  });

  it('sin token en la dirección ofrece solicitar uno nuevo', async () => {
    history.replaceState(null, '', '/reset-password');
    await mount(ResetPasswordPage);
    expect(screen.getByRole('link', { name: 'Solicitar un enlace nuevo' })).toBeTruthy();
    expect(screen.queryByLabelText(/^Contraseña nueva/)).toBeNull();
  });
});
