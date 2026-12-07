import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { Router, RouterLink } from '@angular/router';
import { SessionStore } from '../../core/session.store';

@Component({
  selector: 'af-profile',
  imports: [MatButtonModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page" id="main">
      <h1 tabindex="-1">Mi perfil</h1>
      @if (session.me(); as me) {
        <section aria-labelledby="who">
          <h2 id="who">{{ me.displayName }}</h2>
          <p class="muted">Roles disponibles en tu cuenta</p>
          <ul class="roles" aria-label="Roles">
            @if (session.isTeacher()) { <li>Profesor</li> }
            @if (session.isStudent()) { <li>Alumno</li> }
            @if (session.roles().length === 0) { <li>Sin roles activos</li> }
          </ul>
          @if (!session.isTeacher()) {
            <p>¿Quieres también gestionar alumnos? Puedes activar tu perfil de profesor con la misma cuenta.</p>
            <a mat-stroked-button routerLink="/app/activate-teacher">Activar perfil de profesor</a>
          }
        </section>
        <section aria-labelledby="pwd">
          <h2 id="pwd">Contraseña</h2>
          <p>Para cambiar tu contraseña te enviaremos un enlace al correo de tu cuenta.</p>
          <a mat-stroked-button routerLink="/forgot-password">Cambiar contraseña</a>
        </section>
        <section aria-labelledby="out">
          <h2 id="out">Sesión</h2>
          <button mat-flat-button type="button" (click)="logout()" [disabled]="busy()">Cerrar sesión</button>
        </section>
      }
    </main>
  `,
  styles: `
    section { margin-bottom: 1.5rem; }
    .roles { display: flex; gap: .5rem; padding: 0; list-style: none; }
    .roles li { border: 1px solid var(--mat-sys-outline, #777); border-radius: 16px; padding: .25rem .75rem; }
  `,
})
export class ProfilePage {
  protected readonly session = inject(SessionStore);
  private readonly router = inject(Router);
  protected readonly busy = signal(false);

  async logout(): Promise<void> {
    this.busy.set(true);
    await this.session.logout();
    await this.router.navigateByUrl('/login');
  }
}
