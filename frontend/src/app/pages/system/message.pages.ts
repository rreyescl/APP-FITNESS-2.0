import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { SessionStore } from '../../core/session.store';

@Component({
  selector: 'af-not-found',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page-narrow" id="main" tabindex="-1">
      <h1 tabindex="-1">Página no encontrada</h1>
      <p>No encontramos lo que buscas.</p>
      <p><a routerLink="/app">Ir al inicio</a></p>
    </main>
  `,
})
export class NotFoundPage {}

@Component({
  selector: 'af-not-available',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page-narrow" id="main">
      <h1 tabindex="-1">Sección no disponible</h1>
      <p>Esta sección no está disponible para tu cuenta.</p>
      @if (!session.isTeacher()) {
        <p>Si eres profesor, puedes <a routerLink="/app/activate-teacher">activar tu perfil de profesor</a>.</p>
      }
      <p><a routerLink="/app">Ir al inicio</a></p>
    </main>
  `,
})
export class NotAvailablePage {
  protected readonly session = inject(SessionStore);
}

@Component({
  selector: 'af-no-roles',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page-narrow" id="main">
      <h1 tabindex="-1">Tu cuenta aún no tiene un rol activo</h1>
      <p>Para empezar como alumno, abre el enlace de la invitación que te envió tu profesor.</p>
      <p>Si quieres gestionar alumnos, <a routerLink="/app/activate-teacher">activa tu perfil de profesor</a>.</p>
    </main>
  `,
})
export class NoRolesPage {}
