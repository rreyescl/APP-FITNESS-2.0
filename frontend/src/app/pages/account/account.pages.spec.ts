import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { screen } from '@testing-library/angular';
import { SessionStore } from '../../core/session.store';
import { DUAL, STUDENT, TEACHER, mount, respond, respondProblem } from '../../testing/test-utils';
import { ActivateTeacherPage } from './activate-teacher.page';
import { ProfilePage } from './profile.page';

describe('ProfilePage', () => {
  it('muestra el nombre y los roles disponibles, sin identificadores técnicos', async () => {
    const { view } = await mount(ProfilePage, { session: DUAL });
    expect(screen.getByRole('heading', { name: 'Persona Dual' })).toBeTruthy();
    const roles = screen.getByRole('list', { name: 'Roles' });
    expect(roles.textContent).toContain('Profesor');
    expect(roles.textContent).toContain('Alumno');
    expect(view.container.textContent).not.toContain('p-3');
    expect(screen.queryByRole('link', { name: 'Activar perfil de profesor' })).toBeNull();
  });

  it('un alumno ve cómo activar el perfil de profesor', async () => {
    await mount(ProfilePage, { session: STUDENT });
    expect(screen.getByRole('link', { name: 'Activar perfil de profesor' })).toBeTruthy();
    expect(screen.getByRole('link', { name: 'Cambiar contraseña' })).toBeTruthy();
  });

  it('cerrar sesión llama al backend, limpia el estado y lleva a iniciar sesión', async () => {
    const { user, http } = await mount(ProfilePage, { session: TEACHER });
    const nav = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    await user.click(screen.getByRole('button', { name: 'Cerrar sesión' }));
    const req = http.expectOne('/api/v1/auth/sessions/current');
    expect(req.request.method).toBe('DELETE');
    req.flush(null, { status: 204, statusText: 'No Content' });
    await vi.waitFor(() => expect(nav).toHaveBeenCalledWith('/login'));
    expect(TestBed.inject(SessionStore).me()).toBeNull();
  });
});

describe('ActivateTeacherPage', () => {
  it('exige aceptar las condiciones y activa con la misma cuenta; después refresca los perfiles', async () => {
    const { user, http } = await mount(ActivateTeacherPage, { session: STUDENT });
    const nav = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    await user.click(screen.getByRole('button', { name: 'Activar perfil de profesor' }));
    expect(await screen.findByRole('alert')).toBeTruthy();
    http.expectNone('/api/v1/me/teacher-profile');
    await user.click(screen.getByRole('checkbox'));
    await user.click(screen.getByRole('button', { name: 'Activar perfil de profesor' }));
    const req = http.expectOne('/api/v1/me/teacher-profile');
    expect(req.request.body).toEqual({ acceptTerms: true });
    respond(req, { profiles: ['TEACHER', 'STUDENT'] });
    respond(await vi.waitFor(() => http.expectOne('/api/v1/me')), DUAL);
    await vi.waitFor(() => expect(nav).toHaveBeenCalledWith('/app/teacher/students'));
    expect(TestBed.inject(SessionStore).isTeacher()).toBe(true);
  });

  it('si el backend rechaza, no cambia los perfiles ni navega', async () => {
    const { user, http } = await mount(ActivateTeacherPage, { session: STUDENT });
    const nav = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    await user.click(screen.getByRole('checkbox'));
    await user.click(screen.getByRole('button', { name: 'Activar perfil de profesor' }));
    respondProblem(http.expectOne('/api/v1/me/teacher-profile'), 500, 'internal_error');
    expect((await screen.findByRole('alert')).textContent).toContain('Algo salió mal');
    expect(TestBed.inject(SessionStore).isTeacher()).toBe(false);
    expect(nav).not.toHaveBeenCalled();
  });

  it('quien ya es profesor lo ve y no vuelve a activar', async () => {
    await mount(ActivateTeacherPage, { session: TEACHER });
    expect(screen.getByText('Tu perfil de profesor ya está activo.')).toBeTruthy();
    expect(screen.queryByRole('checkbox')).toBeNull();
  });
});
