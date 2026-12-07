import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { screen } from '@testing-library/angular';
import { DUAL, STUDENT, TEACHER, mount } from '../testing/test-utils';
import { ShellComponent } from './shell.component';

@Component({ template: '<main><h1 tabindex="-1">Página</h1></main>' })
class Dummy {}

const ROUTES = [
  { path: 'app/teacher/home', component: Dummy },
  { path: 'app/student/plans', component: Dummy },
  { path: 'app/teacher/students', component: Dummy },
  { path: 'app/teacher/invitations', component: Dummy },
  { path: 'app/student/teachers', component: Dummy },
  { path: 'app/profile', component: Dummy },
  { path: 'login', component: Dummy },
];

async function open(session: typeof TEACHER, url: string) {
  const h = await mount(ShellComponent, { session, routes: ROUTES });
  await TestBed.inject(Router).navigateByUrl(url);
  await new Promise((r) => setTimeout(r)); // deja terminar el movimiento de foco de la navegación
  return h;
}

describe('ShellComponent', () => {
  it('un profesor ve su navegación y no ve el selector de contexto', async () => {
    await open(TEACHER, '/app/teacher/students');
    expect(await screen.findByRole('link', { name: 'Invitaciones' })).toBeTruthy();
    expect(screen.getByRole('link', { name: 'Alumnos' })).toBeTruthy();
    expect(screen.queryByRole('link', { name: 'Mis profesores' })).toBeNull();
    expect(screen.queryByRole('radiogroup', { name: 'Cambiar de contexto' })).toBeNull();
    expect(screen.getByText('Profe Ana')).toBeTruthy();
  });

  it('un alumno ve solo la navegación de alumno', async () => {
    await open(STUDENT, '/app/student/teachers');
    expect(await screen.findByRole('link', { name: 'Mis profesores' })).toBeTruthy();
    expect(screen.queryByRole('link', { name: 'Invitaciones' })).toBeNull();
    expect(screen.queryByRole('radiogroup', { name: 'Cambiar de contexto' })).toBeNull();
  });

  it('quien tiene dos roles ve el selector y cambia de contexto sin volver a iniciar sesión', async () => {
    const { user, http } = await open(DUAL, '/app/teacher/students');
    const group = await screen.findByRole('radiogroup', { name: 'Cambiar de contexto' });
    expect(group).toBeTruthy();
    expect(screen.getByRole('link', { name: 'Invitaciones' })).toBeTruthy();
    await user.click(screen.getByRole('radio', { name: 'Alumno' }));
    expect(await screen.findByRole('link', { name: 'Mis profesores' })).toBeTruthy();
    expect(screen.queryByRole('link', { name: 'Invitaciones' })).toBeNull();
    expect(TestBed.inject(Router).url).toBe('/app/student/plans');
    http.expectNone('/api/v1/auth/sessions'); // no se reautentica
    await user.click(screen.getByRole('radio', { name: 'Profesor' }));
    expect(await screen.findByRole('link', { name: 'Invitaciones' })).toBeTruthy();
  });

  it('el selector se maneja con teclado', async () => {
    const { user } = await open(DUAL, '/app/teacher/students');
    await screen.findByRole('radiogroup', { name: 'Cambiar de contexto' });
    screen.getByRole('radio', { name: 'Alumno' }).focus();
    await user.keyboard('{Enter}');
    expect(await screen.findByRole('link', { name: 'Mis profesores' })).toBeTruthy();
  });

  it('cerrar sesión llama al backend y lleva a iniciar sesión', async () => {
    const { user, http } = await open(TEACHER, '/app/teacher/students');
    await user.click(await screen.findByRole('button', { name: 'Cerrar sesión' }));
    http.expectOne('/api/v1/auth/sessions/current').flush(null, { status: 204, statusText: 'No Content' });
    await vi.waitFor(() => expect(TestBed.inject(Router).url).toBe('/login'));
  });

  it('en la primera carga no mueve el foco (el primer Tab llega a «Saltar al contenido»); al navegar, sí lo lleva al título', async () => {
    const { user } = await mount(ShellComponent, { session: TEACHER, routes: ROUTES }); // una sola navegación inicial
    await screen.findByRole('link', { name: 'Mi perfil' });
    await new Promise((r) => setTimeout(r, 20));
    expect(document.activeElement?.tagName).not.toBe('H1');
    await TestBed.inject(Router).navigateByUrl('/app/teacher/students');
    await user.click(await screen.findByRole('link', { name: 'Invitaciones' }));
    await vi.waitFor(() => expect(document.activeElement?.tagName).toBe('H1'));
  });

  it('ofrece un enlace para saltar al contenido', async () => {
    await open(TEACHER, '/app/teacher/students');
    expect((await screen.findByRole('link', { name: 'Saltar al contenido' })).getAttribute('href')).toBe('#main');
  });
});
