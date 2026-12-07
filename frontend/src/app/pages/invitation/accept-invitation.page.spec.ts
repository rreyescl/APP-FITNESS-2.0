import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { screen } from '@testing-library/angular';
import { InvitationTokenStore } from '../../core/invitation-token.store';
import { SessionStore } from '../../core/session.store';
import { STUDENT, mount, respond, respondProblem } from '../../testing/test-utils';
import { AcceptInvitationPage } from './accept-invitation.page';

const INVITATION = { teacherDisplayName: 'Profe Ana', invitedEmail: 'alumna@example.test', expiresAt: '2026-12-20T12:00:00Z' };

describe('AcceptInvitationPage', () => {
  beforeEach(() => history.replaceState(null, '', '/accept-invitation#token=inv-789'));
  afterEach(() => history.replaceState(null, '', '/'));

  it('muestra quién invita y qué se acepta, sin aceptar nada por sí sola, y quita el enlace de la barra de direcciones', async () => {
    const { http } = await mount(AcceptInvitationPage);
    expect(location.hash).toBe('');
    const req = http.expectOne('/api/v1/invitations/lookups');
    expect(req.request.body).toEqual({ token: 'inv-789' });
    respond(req, INVITATION);
    expect(await screen.findByText(/te invita a ser su alumno/)).toBeTruthy();
    expect(screen.getByText('Profe Ana')).toBeTruthy();
    http.expectNone('/api/v1/invitations/acceptances');
  });

  it('sin sesión ofrece iniciar sesión o crear cuenta con el mismo texto, exista o no la cuenta, y conserva el enlace solo en memoria', async () => {
    const { user, http } = await mount(AcceptInvitationPage);
    respond(http.expectOne('/api/v1/invitations/lookups'), INVITATION);
    await screen.findByText(/te invita a ser su alumno/);
    expect(screen.queryByRole('button', { name: 'Aceptar invitación' })).toBeNull();
    const nav = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    await user.click(screen.getByRole('button', { name: 'Ya tengo cuenta' }));
    expect(nav).toHaveBeenCalledWith(['/login'], { queryParams: { returnUrl: '/accept-invitation' } });
    expect(TestBed.inject(InvitationTokenStore).token()).toBe('inv-789');
    expect(localStorage.length + sessionStorage.length).toBe(0);
  });

  it('crear cuenta desde el enlace: inicia sesión, pero aceptar sigue siendo un clic explícito', async () => {
    const { user, http } = await mount(AcceptInvitationPage);
    respond(http.expectOne('/api/v1/invitations/lookups'), INVITATION);
    await user.click(await screen.findByRole('button', { name: 'Crear cuenta' }));
    await user.click(screen.getAllByRole('button', { name: 'Crear cuenta' }).at(-1)!);
    expect(await screen.findByText('Ingresa tu nombre.')).toBeTruthy();
    http.expectNone('/api/v1/invitations/registrations');
    await user.type(screen.getByLabelText(/Nombre/), 'Alumna Bea');
    await user.type(screen.getByLabelText(/^Contraseña/), 'una-clave-larga-1');
    await user.type(screen.getByLabelText(/Repite la contraseña/), 'una-clave-larga-1');
    await user.click(screen.getByRole('checkbox'));
    await user.click(screen.getAllByRole('button', { name: 'Crear cuenta' }).at(-1)!);
    const reg = http.expectOne('/api/v1/invitations/registrations');
    expect(reg.request.body).toEqual({ token: 'inv-789', displayName: 'Alumna Bea', password: 'una-clave-larga-1', acceptTerms: true });
    respond(reg, { personId: 'p-2', profiles: [] }, 201);
    respond(await vi.waitFor(() => http.expectOne('/api/v1/me')), { personId: 'p-2', displayName: 'Alumna Bea', profiles: [] });
    expect(await screen.findByRole('button', { name: 'Aceptar invitación' })).toBeTruthy();
    http.expectNone('/api/v1/invitations/acceptances');
  });

  it('si ya existe una cuenta con ese correo, el backend responde 409 y la pantalla no crea nada', async () => {
    const { user, http } = await mount(AcceptInvitationPage);
    respond(http.expectOne('/api/v1/invitations/lookups'), INVITATION);
    await user.click(await screen.findByRole('button', { name: 'Crear cuenta' }));
    await user.type(screen.getByLabelText(/Nombre/), 'Otra Persona');
    await user.type(screen.getByLabelText(/^Contraseña/), 'una-clave-larga-1');
    await user.type(screen.getByLabelText(/Repite la contraseña/), 'una-clave-larga-1');
    await user.click(screen.getByRole('checkbox'));
    await user.click(screen.getAllByRole('button', { name: 'Crear cuenta' }).at(-1)!);
    respondProblem(http.expectOne('/api/v1/invitations/registrations'), 409, 'account_exists');
    expect((await screen.findByRole('alert')).textContent).toContain('Ya existe una cuenta con este correo');
    expect(TestBed.inject(SessionStore).me()).toBeNull();
  });

  it('con sesión, aceptar crea la vinculación y lo muestra solo después de la respuesta del backend', async () => {
    const { user, http } = await mount(AcceptInvitationPage, { session: STUDENT });
    respond(http.expectOne('/api/v1/invitations/lookups'), INVITATION);
    await user.click(await screen.findByRole('button', { name: 'Aceptar invitación' }));
    const req = http.expectOne('/api/v1/invitations/acceptances');
    expect(req.request.body).toEqual({ token: 'inv-789' });
    expect(screen.queryByText(/Quedaste vinculado/)).toBeNull();
    respond(req, { outcome: 'LINKED', linkId: 'l-1', teacherDisplayName: 'Profe Ana' });
    respond(await vi.waitFor(() => http.expectOne('/api/v1/me')), { ...STUDENT, profiles: ['STUDENT'] });
    expect(await screen.findByText(/Quedaste vinculado con Profe Ana/)).toBeTruthy();
    expect(TestBed.inject(InvitationTokenStore).token()).toBeNull();
  });

  it('si ya estaba vinculado lo informa sin duplicar', async () => {
    const { user, http } = await mount(AcceptInvitationPage, { session: STUDENT });
    respond(http.expectOne('/api/v1/invitations/lookups'), INVITATION);
    await user.click(await screen.findByRole('button', { name: 'Aceptar invitación' }));
    respond(http.expectOne('/api/v1/invitations/acceptances'), { outcome: 'ALREADY_ACCEPTED', linkId: 'l-1', teacherDisplayName: 'Profe Ana' });
    respond(await vi.waitFor(() => http.expectOne('/api/v1/me')), STUDENT);
    expect(await screen.findByText(/Ya estabas vinculado con Profe Ana/)).toBeTruthy();
  });

  it('cuenta equivocada: el backend rechaza, no hay éxito y se puede cerrar sesión para usar la cuenta correcta', async () => {
    const { user, http } = await mount(AcceptInvitationPage, { session: STUDENT });
    respond(http.expectOne('/api/v1/invitations/lookups'), INVITATION);
    await user.click(await screen.findByRole('button', { name: 'Aceptar invitación' }));
    respondProblem(http.expectOne('/api/v1/invitations/acceptances'), 400, 'invitation_invalid');
    expect((await screen.findByRole('alert')).textContent).toContain('no corresponde a esta cuenta');
    expect(screen.queryByText(/Quedaste vinculado/)).toBeNull();
    await user.click(screen.getByRole('button', { name: 'cierra la sesión' }));
    http.expectOne('/api/v1/auth/sessions/current').flush(null, { status: 204, statusText: 'No Content' });
    await vi.waitFor(() => expect(TestBed.inject(SessionStore).me()).toBeNull());
    expect(await screen.findByRole('button', { name: 'Ya tengo cuenta' })).toBeTruthy();
  });

  it('rechazar: lo confirma solo si el backend responde bien', async () => {
    const { user, http } = await mount(AcceptInvitationPage);
    respond(http.expectOne('/api/v1/invitations/lookups'), INVITATION);
    await user.click(await screen.findByRole('button', { name: 'Rechazar' }));
    respond(http.expectOne('/api/v1/invitations/declinations'), null, 204);
    expect(await screen.findByText(/Rechazaste la invitación/)).toBeTruthy();
  });

  it('invitación vencida, cancelada o inventada: mensaje uniforme', async () => {
    const { http } = await mount(AcceptInvitationPage);
    respondProblem(http.expectOne('/api/v1/invitations/lookups'), 400, 'invitation_invalid');
    expect((await screen.findByRole('alert')).textContent).toContain('no es válida, ya venció o no corresponde');
  });

  it('sin enlace no llama al servidor', async () => {
    history.replaceState(null, '', '/accept-invitation');
    const { http } = await mount(AcceptInvitationPage);
    expect(await screen.findByRole('alert')).toBeTruthy();
    http.expectNone(() => true);
  });
});
