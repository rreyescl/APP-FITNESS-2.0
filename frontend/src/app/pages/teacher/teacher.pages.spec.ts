import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { screen, within } from '@testing-library/angular';
import { TEACHER, mount, respond, respondProblem } from '../../testing/test-utils';
import { InvitationsPage } from './invitations.page';
import { StudentDetailPage } from './student-detail.page';
import { StudentsPage } from './students.page';

const INV = (over = {}) => ({ id: 'i-1', email: 'alumna@example.test', status: 'PENDING', expiresAt: '2026-12-20T15:00:00Z', createdAt: '2026-12-06T15:00:00Z', ...over });

describe('StudentsPage', () => {
  it('muestra el estado de carga y luego los alumnos con enlace al detalle', async () => {
    const { http } = await mount(StudentsPage, { session: TEACHER });
    expect(screen.getByRole('progressbar', { name: 'Cargando alumnos' })).toBeTruthy();
    respond(http.expectOne('/api/v1/teacher/students'), [{ linkId: 'l-1', displayName: 'Alu Uno', since: '2026-12-01T10:00:00Z' }]);
    const link = await screen.findByRole('link', { name: 'Alu Uno' });
    expect(link.getAttribute('href')).toBe('/app/teacher/students/l-1');
    expect(screen.getByText(/Vinculado desde el 01\/12\/2026/)).toBeTruthy();
  });

  it('sin alumnos propone invitar al primero', async () => {
    const { http } = await mount(StudentsPage, { session: TEACHER });
    respond(http.expectOne('/api/v1/teacher/students'), []);
    expect(await screen.findByText('Todavía no tienes alumnos vinculados.')).toBeTruthy();
    expect(screen.getByRole('link', { name: 'Invita a tu primer alumno' })).toBeTruthy();
  });

  it('ante un error muestra un mensaje en español y permite reintentar', async () => {
    const { user, http } = await mount(StudentsPage, { session: TEACHER });
    respondProblem(http.expectOne('/api/v1/teacher/students'), 500, 'internal_error');
    expect((await screen.findByRole('alert')).textContent).toContain('Algo salió mal de nuestro lado');
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));
    respond(http.expectOne('/api/v1/teacher/students'), []);
    expect(await screen.findByText('Todavía no tienes alumnos vinculados.')).toBeTruthy();
  });
});

describe('StudentDetailPage', () => {
  it('muestra el detalle de la vinculación sin identificadores técnicos', async () => {
    const { view, http } = await mount(StudentDetailPage, { session: TEACHER, inputs: { linkId: 'l-1' } });
    respond(http.expectOne('/api/v1/teacher/students/l-1'), { linkId: 'l-1', displayName: 'Alu Uno', since: '2026-12-01T10:00:00Z' });
    respond(await vi.waitFor(() => http.expectOne('/api/v1/teacher/students/l-1/plans')), []);
    expect(await screen.findByRole('heading', { name: 'Alu Uno' })).toBeTruthy();
    expect(view.container.textContent).not.toContain('l-1');
  });

  it('una vinculación ajena o finalizada (404 uniforme) se muestra como no disponible', async () => {
    const { http } = await mount(StudentDetailPage, { session: TEACHER, inputs: { linkId: 'otra' } });
    respondProblem(http.expectOne('/api/v1/teacher/students/otra'), 404, 'not_found');
    expect(await screen.findByText(/ya no está disponible/)).toBeTruthy();
    expect(screen.queryByRole('button', { name: 'Finalizar vinculación' })).toBeNull();
  });

  it('finalizar pide confirmación; con Cancelar o Escape no llama al backend', async () => {
    const { user, http } = await mount(StudentDetailPage, { session: TEACHER, inputs: { linkId: 'l-1' } });
    respond(http.expectOne('/api/v1/teacher/students/l-1'), { linkId: 'l-1', displayName: 'Alu Uno', since: '2026-12-01T10:00:00Z' });
    respond(await vi.waitFor(() => http.expectOne('/api/v1/teacher/students/l-1/plans')), []);
    await user.click(await screen.findByRole('button', { name: 'Finalizar vinculación' }));
    const dialog = await screen.findByRole('dialog');
    expect(within(dialog).getByText(/efecto inmediato/)).toBeTruthy();
    await user.click(within(dialog).getByRole('button', { name: 'Cancelar' }));
    await vi.waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());
    http.expectNone('/api/v1/teacher/students/l-1/termination');

    // Escape también cierra el diálogo sin llamar al backend.
    await user.click(screen.getByRole('button', { name: 'Finalizar vinculación' }));
    const second = await screen.findByRole('dialog');
    second.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', code: 'Escape', keyCode: 27, bubbles: true }));
    await vi.waitFor(() => expect(screen.queryByRole('dialog')).toBeNull());
    http.expectNone('/api/v1/teacher/students/l-1/termination');
  });

  it('confirmar finaliza en el backend y vuelve al listado; si falla, no lo da por hecho', async () => {
    const { user, http } = await mount(StudentDetailPage, { session: TEACHER, inputs: { linkId: 'l-1' } });
    const nav = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    respond(http.expectOne('/api/v1/teacher/students/l-1'), { linkId: 'l-1', displayName: 'Alu Uno', since: '2026-12-01T10:00:00Z' });
    respond(await vi.waitFor(() => http.expectOne('/api/v1/teacher/students/l-1/plans')), []);
    await user.click(await screen.findByRole('button', { name: 'Finalizar vinculación' }));
    await user.click(within(await screen.findByRole('dialog')).getByRole('button', { name: 'Finalizar vinculación' }));
    respondProblem(http.expectOne('/api/v1/teacher/students/l-1/termination'), 500, 'internal_error');
    expect((await screen.findByRole('alert')).textContent).toContain('Algo salió mal');
    expect(nav).not.toHaveBeenCalled();
    expect(screen.getByRole('heading', { name: 'Alu Uno' })).toBeTruthy();

    await user.click(screen.getByRole('button', { name: 'Finalizar vinculación' }));
    await user.click(within(await screen.findByRole('dialog')).getByRole('button', { name: 'Finalizar vinculación' }));
    respond(http.expectOne('/api/v1/teacher/students/l-1/termination'), null, 204);
    await vi.waitFor(() => expect(nav).toHaveBeenCalledWith('/app/teacher/students'));
  });
});

describe('InvitationsPage', () => {
  it('lista invitaciones con los cuatro estados visibles y sin pistas sobre cuentas', async () => {
    const { view, http } = await mount(InvitationsPage, { session: TEACHER });
    respond(http.expectOne((r) => r.url === '/api/v1/teacher/invitations' && r.method === 'GET'), [
      INV({ id: '1', email: 'a@example.test', status: 'PENDING' }),
      INV({ id: '2', email: 'b@example.test', status: 'ACCEPTED' }),
      INV({ id: '3', email: 'c@example.test', status: 'EXPIRED' }),
      INV({ id: '4', email: 'd@example.test', status: 'CANCELLED' }),
    ]);
    const table = await screen.findByRole('table');
    for (const label of ['Pendiente', 'Aceptada', 'Vencida', 'Cancelada']) expect(within(table).getByText(label)).toBeTruthy();
    expect(view.container.textContent).not.toMatch(/Rechazada|cuenta registrada|sin cuenta/i);
    // Solo las abiertas se pueden reenviar o cancelar.
    expect(screen.getAllByRole('button', { name: /^Reenviar a/ }).length).toBe(2);
    expect(screen.getAllByRole('button', { name: /^Cancelar invitación a/ }).length).toBe(2);
    expect(screen.getByText(/Vence/, { selector: 'th' })).toBeTruthy();
  });

  it('sin invitaciones lo dice', async () => {
    const { http } = await mount(InvitationsPage, { session: TEACHER });
    respond(http.expectOne((r) => r.method === 'GET'), []);
    expect(await screen.findByText('Todavía no enviaste invitaciones.')).toBeTruthy();
  });

  it('valida el correo y crea la invitación; recarga la lista desde el backend', async () => {
    const { user, http } = await mount(InvitationsPage, { session: TEACHER });
    respond(http.expectOne((r) => r.method === 'GET'), []);
    await screen.findByText('Todavía no enviaste invitaciones.');
    await user.click(screen.getByRole('button', { name: 'Enviar invitación' }));
    expect(await screen.findByText('Ingresa el correo del alumno.')).toBeTruthy();
    http.expectNone((r) => r.method === 'POST');
    await user.type(screen.getByLabelText(/Correo del alumno/), ' Nueva@Example.test ');
    await user.click(screen.getByRole('button', { name: 'Enviar invitación' }));
    const post = http.expectOne((r) => r.method === 'POST' && r.url === '/api/v1/teacher/invitations');
    expect(post.request.body).toEqual({ email: 'Nueva@Example.test' });
    respond(post, INV({ email: 'nueva@example.test' }), 201);
    respond(await vi.waitFor(() => http.expectOne((r) => r.method === 'GET')), [INV({ email: 'nueva@example.test' })]);
    expect(await screen.findByRole('cell', { name: /example\.test/ }).catch(() => screen.findByText('nueva@example.test'))).toBeTruthy();
  });

  it('muestra los rechazos del backend: a uno mismo, ya vinculado y límite alcanzado, sin dar por enviada la invitación', async () => {
    const { user, http } = await mount(InvitationsPage, { session: TEACHER });
    respond(http.expectOne((r) => r.method === 'GET'), []);
    await screen.findByText('Todavía no enviaste invitaciones.');
    const cases: [number, string, string, Record<string, unknown>?][] = [
      [400, 'cannot_invite_self', 'No puedes invitarte a ti mismo.'],
      [409, 'already_linked', 'Ya tienes vinculada a esta persona.'],
      [429, 'invitation_limit_reached', 'Alcanzaste el límite de invitaciones'],
    ];
    for (const [status, code, text] of cases) {
      await user.clear(screen.getByLabelText(/Correo del alumno/));
      await user.type(screen.getByLabelText(/Correo del alumno/), 'x@example.test');
      await user.click(screen.getByRole('button', { name: 'Enviar invitación' }));
      respondProblem(http.expectOne((r) => r.method === 'POST'), status, code, status === 429 ? { retryAfterSeconds: 120 } : {});
      expect((await screen.findByText(new RegExp(text))).textContent).toContain(text);
    }
    expect(screen.getByRole('alert').textContent).toContain('2 minutos');
    http.expectNone((r) => r.method === 'GET');
  });

  it('reenviar usa el mismo endpoint de creación y avisa si todavía no corresponde (429)', async () => {
    const { user, http } = await mount(InvitationsPage, { session: TEACHER });
    respond(http.expectOne((r) => r.method === 'GET'), [INV()]);
    await user.click(await screen.findByRole('button', { name: 'Reenviar a alumna@example.test' }));
    const post = http.expectOne((r) => r.method === 'POST');
    expect(post.request.url).toBe('/api/v1/teacher/invitations');
    expect(post.request.body).toEqual({ email: 'alumna@example.test' });
    respondProblem(post, 429, 'invitation_limit_reached', { retryAfterSeconds: 240 });
    expect((await screen.findByRole('alert')).textContent).toContain('4 minutos');
  });

  it('cancelar pide confirmación y actualiza desde el backend; un 409 se muestra como error', async () => {
    const { user, http } = await mount(InvitationsPage, { session: TEACHER });
    respond(http.expectOne((r) => r.method === 'GET'), [INV()]);
    await user.click(await screen.findByRole('button', { name: 'Cancelar invitación a alumna@example.test' }));
    await user.click(within(await screen.findByRole('dialog')).getByRole('button', { name: 'Cancelar invitación' }));
    respondProblem(http.expectOne('/api/v1/teacher/invitations/i-1/cancellation'), 409, 'invitation_not_cancellable');
    expect((await screen.findByRole('alert')).textContent).toContain('ya fue aceptada');

    await user.click(screen.getByRole('button', { name: 'Cancelar invitación a alumna@example.test' }));
    await user.click(within(await screen.findByRole('dialog')).getByRole('button', { name: 'Cancelar invitación' }));
    respond(http.expectOne('/api/v1/teacher/invitations/i-1/cancellation'), null, 204);
    respond(await vi.waitFor(() => http.expectOne((r) => r.method === 'GET')), [INV({ status: 'CANCELLED' })]);
    expect(await screen.findByText('Cancelada')).toBeTruthy();
  });

  it('el detalle muestra estado y vencimiento y se abre con el teclado', async () => {
    const { user, http } = await mount(InvitationsPage, { session: TEACHER });
    respond(http.expectOne((r) => r.method === 'GET'), [INV({ status: 'EXPIRED' })]);
    const button = await screen.findByRole('button', { name: 'Ver detalle de alumna@example.test' });
    button.focus();
    await user.keyboard('{Enter}');
    expect(await screen.findByText(/El enlace venció/)).toBeTruthy();
    expect(button.getAttribute('aria-expanded')).toBe('true');
  });
});
