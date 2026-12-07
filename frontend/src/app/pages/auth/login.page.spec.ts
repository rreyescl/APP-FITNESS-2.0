import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router } from '@angular/router';
import { screen } from '@testing-library/angular';
import { SessionStore } from '../../core/session.store';
import { DUAL, TEACHER, mount, respond, respondProblem } from '../../testing/test-utils';
import { LoginPage } from './login.page';

describe('LoginPage', () => {
  it('valida los campos antes de llamar al servidor', async () => {
    const { user, http } = await mount(LoginPage);
    await user.click(screen.getByRole('button', { name: 'Iniciar sesión' }));
    expect(await screen.findByText('Ingresa tu correo electrónico.')).toBeTruthy();
    expect(screen.getByText('Ingresa tu contraseña.')).toBeTruthy();
    await user.type(screen.getByLabelText(/Correo electrónico/), 'no-es-correo');
    await user.tab();
    expect(await screen.findByText('Revisa el correo: no parece válido.')).toBeTruthy();
    http.expectNone('/api/v1/auth/sessions');
  });

  it('inicia sesión, guarda solo lo que entrega el backend y navega al destino seguro', async () => {
    const { user, http } = await mount(LoginPage, {
      providers: [{ provide: ActivatedRoute, useValue: { snapshot: { queryParamMap: new Map([['returnUrl', '/app/teacher/invitations']]) } } }],
    });
    const nav = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    await user.type(screen.getByLabelText(/Correo electrónico/), ' profe@example.test ');
    await user.type(screen.getByLabelText(/Contraseña/), 'una-clave-larga-de-demo');
    await user.click(screen.getByRole('button', { name: 'Iniciar sesión' }));
    const req = http.expectOne('/api/v1/auth/sessions');
    expect(req.request.body).toEqual({ email: 'profe@example.test', password: 'una-clave-larga-de-demo' });
    respond(req, TEACHER);
    await vi.waitFor(() => expect(nav).toHaveBeenCalledWith('/app/teacher/invitations'));
    expect(TestBed.inject(SessionStore).me()?.displayName).toBe('Profe Ana');
    expect(localStorage.length + sessionStorage.length).toBe(0);
  });

  it('ignora un returnUrl externo', async () => {
    const { user, http } = await mount(LoginPage, {
      providers: [{ provide: ActivatedRoute, useValue: { snapshot: { queryParamMap: new Map([['returnUrl', 'https://evil.example']]) } } }],
    });
    const nav = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    await user.type(screen.getByLabelText(/Correo electrónico/), 'a@example.test');
    await user.type(screen.getByLabelText(/Contraseña/), 'x');
    await user.click(screen.getByRole('button', { name: 'Iniciar sesión' }));
    respond(http.expectOne('/api/v1/auth/sessions'), DUAL);
    await vi.waitFor(() => expect(nav).toHaveBeenCalledWith('/app'));
  });

  it('no simula éxito si el backend rechaza: muestra un error genérico y no abre sesión', async () => {
    const { user, http } = await mount(LoginPage);
    await user.type(screen.getByLabelText(/Correo electrónico/), 'a@example.test');
    await user.type(screen.getByLabelText(/Contraseña/), 'incorrecta-123');
    await user.click(screen.getByRole('button', { name: 'Iniciar sesión' }));
    respondProblem(http.expectOne('/api/v1/auth/sessions'), 401, 'invalid_credentials');
    const alert = await screen.findByRole('alert');
    expect(alert.textContent).toContain('El correo o la contraseña no son correctos.');
    expect(alert.textContent).not.toContain('invalid_credentials');
    expect(TestBed.inject(SessionStore).me()).toBeNull();
    expect((screen.getByLabelText(/Contraseña/) as HTMLInputElement).value).toBe('');
  });

  it('con límite de intentos informa cuánto esperar', async () => {
    const { user, http } = await mount(LoginPage);
    await user.type(screen.getByLabelText(/Correo electrónico/), 'a@example.test');
    await user.type(screen.getByLabelText(/Contraseña/), 'x');
    await user.click(screen.getByRole('button', { name: 'Iniciar sesión' }));
    respondProblem(http.expectOne('/api/v1/auth/sessions'), 429, 'too_many_attempts', { retryAfterSeconds: 30 });
    expect((await screen.findByRole('alert')).textContent).toContain('30 segundos');
  });

  it('se puede completar con el teclado: Enter envía el formulario', async () => {
    const { user, http } = await mount(LoginPage);
    await user.click(screen.getByLabelText(/Correo electrónico/));
    await user.keyboard('a@example.test');
    await user.tab();
    await user.keyboard('clave-larga-de-prueba{Enter}');
    const req = http.expectOne('/api/v1/auth/sessions');
    expect(req.request.method).toBe('POST');
    respondProblem(req, 401, 'invalid_credentials');
    await screen.findByRole('alert');
  });

  it('muestra el aviso de sesión vencida sin revelar nada más', async () => {
    await mount(LoginPage, { providers: [{ provide: ActivatedRoute, useValue: { snapshot: { queryParamMap: new Map([['expired', '1']]) } } }] });
    expect(screen.getByText(/Tu sesión terminó/)).toBeTruthy();
  });
});
