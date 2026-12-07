import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthApi } from '../../api/auth-api.service';
import { messageFor } from '../../core/error-messages';
import { SessionStore } from '../../core/session.store';
import { AlertComponent } from '../../shared/alert.component';

/** Activación explícita del perfil de profesor con la misma cuenta, con aceptación de condiciones (CA-07, CA-15). */
@Component({
  selector: 'af-activate-teacher',
  imports: [ReactiveFormsModule, MatButtonModule, MatCheckboxModule, MatProgressBarModule, RouterLink, AlertComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page-narrow" id="main">
      <h1 tabindex="-1">Activar perfil de profesor</h1>
      @if (session.isTeacher()) {
        <af-alert kind="info">Tu perfil de profesor ya está activo.</af-alert>
        <p><a routerLink="/app/teacher/students">Ir a mis alumnos</a></p>
      } @else {
        <p>Usarás la misma cuenta y los mismos datos de acceso. Tus roles de siempre se mantienen.</p>
        @if (error()) { <af-alert kind="error">{{ error() }}</af-alert> }
        <form class="stack" [formGroup]="form" (ngSubmit)="submit()" novalidate>
          <div>
            <mat-checkbox formControlName="acceptTerms" [aria-describedby]="termsError()">Acepto las condiciones de uso para profesores (texto de demostración)</mat-checkbox>
            @if (form.controls.acceptTerms.touched && form.controls.acceptTerms.invalid) {
              <p class="field-error" id="terms-error" role="alert">Debes aceptar las condiciones para activar el perfil.</p>
            }
          </div>
          <button mat-flat-button type="submit" [disabled]="loading()">Activar perfil de profesor</button>
          @if (loading()) { <mat-progress-bar mode="indeterminate" aria-label="Activando" /> }
        </form>
      }
    </main>
  `,
  styles: `.field-error { color: #b3261e; margin: .25rem 0 0; font-size: .875rem; }`,
})
export class ActivateTeacherPage {
  protected readonly session = inject(SessionStore);
  private readonly api = inject(AuthApi);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly form = this.fb.nonNullable.group({ acceptTerms: [false, [Validators.requiredTrue]] });

  protected termsError(): string {
    return this.form.controls.acceptTerms.touched && this.form.controls.acceptTerms.invalid ? 'terms-error' : '';
  }

  async submit(): Promise<void> {
    this.error.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.loading.set(true);
    try {
      await firstValueFrom(this.api.activateTeacher());
      await this.session.refresh();
      await this.router.navigateByUrl('/app/teacher/students');
    } catch (e) {
      this.error.set(messageFor(e));
    } finally {
      this.loading.set(false);
    }
  }
}
