import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatToolbarModule } from '@angular/material/toolbar';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { SessionStore } from '../core/session.store';

type Context = 'teacher' | 'student';

/**
 * Estructura de la parte autenticada: navegación por rol y selector de contexto cuando hay más de un rol.
 * El contexto vive en la URL (/app/teacher, /app/student) y no concede permisos: cada solicitud la valida el backend.
 */
@Component({
  selector: 'af-shell',
  imports: [MatButtonModule, MatButtonToggleModule, MatToolbarModule, RouterLink, RouterLinkActive, RouterOutlet],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <a class="skip-link" href="#main" (click)="skip($event)">Saltar al contenido</a>
    <mat-toolbar>
      <a class="brand" routerLink="/app">App Fitness</a>
      <span class="spacer"></span>
      @if (session.me(); as me) {
        <span class="who"><span class="visually-hidden">Sesión iniciada como </span>{{ me.displayName }}</span>
      }
      <button mat-button type="button" (click)="logout()">Cerrar sesión</button>
    </mat-toolbar>
    <div class="subbar">
      @if (session.hasSeveralRoles()) {
        <mat-button-toggle-group aria-label="Cambiar de contexto" [value]="context()" (change)="switchTo($event.value)" hideSingleSelectionIndicator>
          <mat-button-toggle value="teacher">Profesor</mat-button-toggle>
          <mat-button-toggle value="student">Alumno</mat-button-toggle>
        </mat-button-toggle-group>
      }
      <nav aria-label="Navegación principal">
        @if (context() === 'teacher') {
          <a routerLink="/app/teacher/home" routerLinkActive="active">Inicio</a>
          <a routerLink="/app/teacher/students" routerLinkActive="active">Alumnos</a>
          <a routerLink="/app/teacher/invitations" routerLinkActive="active">Invitaciones</a>
        } @else if (context() === 'student') {
          <a routerLink="/app/student/plans" routerLinkActive="active">Mis planificaciones</a>
          <a routerLink="/app/student/places" routerLinkActive="active">Mis lugares</a>
          <a routerLink="/app/student/teachers" routerLinkActive="active">Mis profesores</a>
        }
        <a routerLink="/app/profile" routerLinkActive="active">Mi perfil</a>
      </nav>
    </div>
    <router-outlet />
  `,
  styles: `
    mat-toolbar { gap: .5rem; flex-wrap: wrap; height: auto; min-height: 56px; padding-block: .25rem; }
    .brand { color: inherit; text-decoration: none; font-weight: 500; }
    .spacer { flex: 1; }
    .who { font-size: .875rem; min-width: 0; max-width: 40vw; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    @media (max-width: 30rem) { .who { display: none; } }
    .subbar { display: flex; flex-wrap: wrap; align-items: center; gap: 1rem; padding: .5rem 1rem; border-bottom: 1px solid var(--mat-sys-outline-variant, #ccc); }
    nav { display: flex; flex-wrap: wrap; gap: 1rem; }
    nav a { padding: .5rem 0; text-decoration: none; }
    nav a.active { font-weight: 700; border-bottom: 3px solid var(--mat-sys-primary, #0b57d0); }
  `,
})
export class ShellComponent {
  protected readonly session = inject(SessionStore);
  private readonly router = inject(Router);
  protected readonly context = signal<Context | null>(this.contextOf(this.router.url));
  private navigations = this.router.navigated ? 1 : 0;

  constructor() {
    this.router.events
      .pipe(filter((e): e is NavigationEnd => e instanceof NavigationEnd), takeUntilDestroyed(inject(DestroyRef)))
      .subscribe((e) => {
        this.context.set(this.contextOf(e.urlAfterRedirects));
        // Al cambiar de pantalla el foco pasa al título, para teclado y lectores de pantalla. En la primera carga no:
        // así el primer Tab sigue llegando al enlace «Saltar al contenido».
        if (this.navigations++ > 0) setTimeout(() => document.querySelector<HTMLElement>('main h1')?.focus());
      });
  }

  private contextOf(url: string): Context | null {
    if (url.startsWith('/app/teacher')) return 'teacher';
    if (url.startsWith('/app/student')) return 'student';
    return null;
  }

  switchTo(value: Context): void {
    void this.router.navigateByUrl(value === 'teacher' ? '/app/teacher/home' : '/app/student/plans');
  }

  skip(event: Event): void {
    event.preventDefault();
    document.querySelector<HTMLElement>('main')?.focus();
  }

  async logout(): Promise<void> {
    await this.session.logout();
    await this.router.navigateByUrl('/login');
  }
}
