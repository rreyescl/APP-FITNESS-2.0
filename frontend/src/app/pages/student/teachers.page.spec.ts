import { screen, within } from '@testing-library/angular';
import { STUDENT, mount, respond, respondProblem } from '../../testing/test-utils';
import { TeachersPage } from './teachers.page';

const T = { linkId: 'l-9', displayName: 'Profe Ana', since: '2026-12-01T10:00:00Z' };

describe('TeachersPage', () => {
  it('lista los profesores vinculados', async () => {
    const { view, http } = await mount(TeachersPage, { session: STUDENT });
    expect(screen.getByRole('progressbar', { name: 'Cargando profesores' })).toBeTruthy();
    respond(http.expectOne('/api/v1/student/teachers'), [T]);
    expect(await screen.findByText('Profe Ana')).toBeTruthy();
    expect(view.container.textContent).not.toContain('l-9');
  });

  it('sin vínculos explica cómo llega una invitación', async () => {
    const { http } = await mount(TeachersPage, { session: STUDENT });
    respond(http.expectOne('/api/v1/student/teachers'), []);
    expect(await screen.findByText(/Todavía no estás vinculado/)).toBeTruthy();
    expect(screen.getByText(/recibirás un correo/)).toBeTruthy();
  });

  it('un error de carga permite reintentar', async () => {
    const { user, http } = await mount(TeachersPage, { session: STUDENT });
    respondProblem(http.expectOne('/api/v1/student/teachers'), 0 + 500, 'internal_error');
    expect((await screen.findByRole('alert')).textContent).toContain('Algo salió mal');
    await user.click(screen.getByRole('button', { name: 'Reintentar' }));
    respond(http.expectOne('/api/v1/student/teachers'), [T]);
    expect(await screen.findByText('Profe Ana')).toBeTruthy();
  });

  it('finalizar pide confirmación y recarga desde el backend; un fallo no quita el profesor', async () => {
    const { user, http } = await mount(TeachersPage, { session: STUDENT });
    respond(http.expectOne('/api/v1/student/teachers'), [T]);
    await user.click(await screen.findByRole('button', { name: 'Finalizar vinculación con Profe Ana' }));
    await user.click(within(await screen.findByRole('dialog')).getByRole('button', { name: 'Finalizar vinculación' }));
    respondProblem(http.expectOne('/api/v1/student/teachers/l-9/termination'), 404, 'not_found');
    expect((await screen.findByRole('alert')).textContent).toContain('No encontramos');
    expect(screen.getByText('Profe Ana')).toBeTruthy();

    await user.click(screen.getByRole('button', { name: 'Finalizar vinculación con Profe Ana' }));
    await user.click(within(await screen.findByRole('dialog')).getByRole('button', { name: 'Finalizar vinculación' }));
    respond(http.expectOne('/api/v1/student/teachers/l-9/termination'), null, 204);
    respond(await vi.waitFor(() => http.expectOne('/api/v1/student/teachers')), []);
    expect(await screen.findByText(/Todavía no estás vinculado/)).toBeTruthy();
  });
});
