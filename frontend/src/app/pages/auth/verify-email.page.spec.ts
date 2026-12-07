import { screen } from '@testing-library/angular';
import { mount, respond, respondProblem } from '../../testing/test-utils';
import { VerifyEmailPage } from './verify-email.page';

describe('VerifyEmailPage', () => {
  beforeEach(() => history.replaceState(null, '', '/verify-email#token=tok-123'));
  afterEach(() => history.replaceState(null, '', '/'));

  it('enlace original: consulta sin consumir y confirma solo con la contraseña del registro (R-03)', async () => {
    const { user, http } = await mount(VerifyEmailPage);
    expect(location.hash).toBe('');
    respond(http.expectOne('/api/v1/auth/email-verifications/lookups'), { requiresNewPassword: false });
    const button = await screen.findByRole('button', { name: 'Confirmar correo' });
    await user.click(button);
    expect(await screen.findByText('Escribe la contraseña que elegiste al crear la cuenta.', { selector: 'mat-error' })).toBeTruthy();
    http.expectNone('/api/v1/auth/email-verifications');
    await user.type(screen.getByLabelText(/Contraseña de la cuenta/), 'la-clave-del-registro');
    await user.click(button);
    const req = http.expectOne('/api/v1/auth/email-verifications');
    expect(req.request.body).toEqual({ token: 'tok-123', password: 'la-clave-del-registro' });
    respond(req, null, 204);
    expect(await screen.findByText(/Tu correo quedó confirmado/)).toBeTruthy();
  });

  it('enlace original con contraseña equivocada: no confirma, explica cómo seguir y permite reintentar', async () => {
    const { user, http } = await mount(VerifyEmailPage);
    respond(http.expectOne('/api/v1/auth/email-verifications/lookups'), { requiresNewPassword: false });
    await user.type(await screen.findByLabelText(/Contraseña de la cuenta/), 'otra-clave-distinta');
    await user.click(screen.getByRole('button', { name: 'Confirmar correo' }));
    respondProblem(http.expectOne('/api/v1/auth/email-verifications'), 400, 'verification_password_invalid');
    expect((await screen.findByRole('alert')).textContent).toContain('regístrate de nuevo con este correo');
    expect(screen.queryByText(/Tu correo quedó confirmado/)).toBeNull();
    expect((screen.getByLabelText(/Contraseña de la cuenta/) as HTMLInputElement).value).toBe('');
    expect(screen.getByRole('link', { name: 'Regístrate de nuevo con este correo' })).toBeTruthy();
  });

  it('enlace original agotado o vencido: pasa a «enlace no válido»', async () => {
    const { user, http } = await mount(VerifyEmailPage);
    respond(http.expectOne('/api/v1/auth/email-verifications/lookups'), { requiresNewPassword: false });
    await user.type(await screen.findByLabelText(/Contraseña de la cuenta/), 'la-clave-del-registro');
    await user.click(screen.getByRole('button', { name: 'Confirmar correo' }));
    respondProblem(http.expectOne('/api/v1/auth/email-verifications'), 400, 'token_invalid');
    expect((await screen.findByRole('alert')).textContent).toContain('no es válido o ya venció');
    expect(screen.queryByLabelText(/Contraseña de la cuenta/)).toBeNull();
  });

  it('cuenta reanudada (D-034): exige contraseña nueva y la envía junto al token', async () => {
    const { user, http } = await mount(VerifyEmailPage);
    respond(http.expectOne('/api/v1/auth/email-verifications/lookups'), { requiresNewPassword: true });
    expect(await screen.findByText(/La contraseña anterior de esta cuenta dejará de funcionar/)).toBeTruthy();
    expect(screen.queryByRole('button', { name: 'Confirmar correo' })).toBeNull();
    expect(screen.queryByLabelText(/Contraseña de la cuenta/)).toBeNull();
    await user.click(screen.getByRole('button', { name: 'Confirmar y guardar contraseña' }));
    expect(await screen.findByText(/al menos 10 caracteres/, { selector: 'mat-error' })).toBeTruthy();
    http.expectNone('/api/v1/auth/email-verifications');
    await user.type(screen.getByLabelText(/^Contraseña nueva/), 'contrasena-nueva-del-titular');
    await user.type(screen.getByLabelText(/Repite la contraseña/), 'contrasena-nueva-del-titular');
    await user.click(screen.getByRole('button', { name: 'Confirmar y guardar contraseña' }));
    const req = http.expectOne('/api/v1/auth/email-verifications');
    expect(req.request.body).toEqual({ token: 'tok-123', newPassword: 'contrasena-nueva-del-titular' });
    respond(req, null, 204);
    expect(await screen.findByText(/Tu correo quedó confirmado/)).toBeTruthy();
    expect(screen.queryByLabelText(/^Contraseña nueva/)).toBeNull();
  });

  it('si el backend rechaza la contraseña, no da la cuenta por verificada y permite corregirla', async () => {
    const { user, http } = await mount(VerifyEmailPage);
    respond(http.expectOne('/api/v1/auth/email-verifications/lookups'), { requiresNewPassword: true });
    await screen.findByLabelText(/^Contraseña nueva/);
    await user.type(screen.getByLabelText(/^Contraseña nueva/), 'password1234');
    await user.type(screen.getByLabelText(/Repite la contraseña/), 'password1234');
    await user.click(screen.getByRole('button', { name: 'Confirmar y guardar contraseña' }));
    respondProblem(http.expectOne('/api/v1/auth/email-verifications'), 400, 'password_too_common');
    expect((await screen.findByRole('alert')).textContent).toContain('demasiado común');
    expect(screen.queryByText(/Tu correo quedó confirmado/)).toBeNull();
    expect(screen.getByRole('button', { name: 'Confirmar y guardar contraseña' })).toBeTruthy();
  });

  it('enlace inválido, vencido o ya usado: mensaje claro y salida a registrarse', async () => {
    const { http } = await mount(VerifyEmailPage);
    respondProblem(http.expectOne('/api/v1/auth/email-verifications/lookups'), 400, 'token_invalid');
    expect((await screen.findByRole('alert')).textContent).toContain('El enlace no es válido o ya venció');
    expect(screen.getByRole('link', { name: 'Crear cuenta' })).toBeTruthy();
  });

  it('sin token en la dirección no llama al servidor', async () => {
    history.replaceState(null, '', '/verify-email');
    const { http } = await mount(VerifyEmailPage);
    expect(await screen.findByRole('alert')).toBeTruthy();
    http.expectNone(() => true);
  });
});
