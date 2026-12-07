import { screen } from '@testing-library/angular';
import { mount, respond, respondProblem } from '../../testing/test-utils';
import { RegisterPage } from './register.page';

async function fill(user: Awaited<ReturnType<typeof mount>>['user'], over: Partial<Record<'name' | 'email' | 'pass' | 'confirm', string>> = {}, terms = true) {
  await user.type(screen.getByLabelText(/Nombre/), over.name ?? 'Ana Ficticia');
  await user.type(screen.getByLabelText(/Correo electrónico/), over.email ?? 'ana@example.test');
  await user.type(screen.getByLabelText(/^Contraseña/), over.pass ?? 'una-clave-larga-1');
  await user.type(screen.getByLabelText(/Repite la contraseña/), over.confirm ?? over.pass ?? 'una-clave-larga-1');
  if (terms) await user.click(screen.getByRole('checkbox'));
}

describe('RegisterPage', () => {
  it('valida contraseña corta, contraseñas distintas y condiciones antes de enviar', async () => {
    const { user, http } = await mount(RegisterPage);
    await fill(user, { pass: 'corta', confirm: 'otra' }, false);
    await user.click(screen.getByRole('button', { name: 'Crear cuenta' }));
    expect(await screen.findByText(/al menos 10 caracteres/, { selector: 'mat-error' })).toBeTruthy();
    expect(screen.getByRole('alert').textContent).toContain('aceptar las condiciones');
    http.expectNone('/api/v1/auth/registrations');
  });

  it('avisa si las contraseñas no coinciden', async () => {
    const { user, http } = await mount(RegisterPage);
    await fill(user, { pass: 'una-clave-larga-1', confirm: 'una-clave-larga-2' });
    await user.click(screen.getByRole('button', { name: 'Crear cuenta' }));
    expect(await screen.findByText('Las contraseñas no coinciden.')).toBeTruthy();
    http.expectNone('/api/v1/auth/registrations');
  });

  it('envía los datos y muestra un mensaje neutro que no revela si el correo ya existía', async () => {
    const { user, http } = await mount(RegisterPage);
    await fill(user);
    await user.click(screen.getByRole('button', { name: 'Crear cuenta' }));
    const req = http.expectOne('/api/v1/auth/registrations');
    expect(req.request.body).toEqual({ email: 'ana@example.test', displayName: 'Ana Ficticia', password: 'una-clave-larga-1', acceptTerms: true });
    respond(req, { status: 'ACCEPTED' }, 202);
    const ok = await screen.findByRole('status');
    expect(ok.textContent).toContain('Si el correo puede usarse');
    expect(ok.textContent).not.toMatch(/ya (existe|está registrado)/i);
  });

  it('muestra los errores del backend sin dar por creada la cuenta', async () => {
    const { user, http } = await mount(RegisterPage);
    await fill(user, { pass: 'password1234' });
    await user.click(screen.getByRole('button', { name: 'Crear cuenta' }));
    respondProblem(http.expectOne('/api/v1/auth/registrations'), 400, 'password_too_common');
    expect((await screen.findByRole('alert')).textContent).toContain('demasiado común');
    expect(screen.queryByRole('status')).toBeNull();
  });
});
