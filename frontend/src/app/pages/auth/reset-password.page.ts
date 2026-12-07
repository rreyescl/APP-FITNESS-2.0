import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthApi } from '../../api/auth-api.service';
import { messageFor } from '../../core/error-messages';
import { takeFragmentParam } from '../../core/fragment-token';
import { SessionStore } from '../../core/session.store';
import { AlertComponent } from '../../shared/alert.component';
import { PASSWORD_MAX, PASSWORD_MIN, linkConfirm, sameAs } from '../../shared/form-utils';

/** Elegir una contraseña nueva con el enlace del correo. Al terminar, el backend cierra todas las sesiones. */
@Component({
  selector: 'af-reset-password',
  imports: [ReactiveFormsModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatProgressBarModule, RouterLink, AlertComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page-narrow" id="main">
      <h1 tabindex="-1">Elegir una contraseña nueva</h1>
      @if (done()) {
        <af-alert kind="success" [focusOnShow]="true">Tu contraseña se cambió. Por seguridad cerramos tus sesiones abiertas. Inicia sesión con la nueva contraseña.</af-alert>
        <p><a routerLink="/login">Iniciar sesión</a></p>
      } @else if (!hasToken()) {
        <af-alert kind="error">El enlace no es válido o ya venció.</af-alert>
        <p><a routerLink="/forgot-password">Solicitar un enlace nuevo</a></p>
      } @else {
        @if (error()) {
          <af-alert kind="error">{{ error() }}</af-alert>
          @if (tokenFailed()) { <p><a routerLink="/forgot-password">Solicitar un enlace nuevo</a></p> }
        }
        <form class="stack" [formGroup]="form" (ngSubmit)="submit()" novalidate>
          <mat-form-field>
            <mat-label>Contraseña nueva</mat-label>
            <input matInput type="password" formControlName="password" autocomplete="new-password" required />
            <mat-hint>Al menos {{ min }} caracteres.</mat-hint>
            @if (form.controls.password.touched && form.controls.password.invalid) {
              <mat-error>La contraseña debe tener al menos {{ min }} caracteres.</mat-error>
            }
          </mat-form-field>
          <mat-form-field>
            <mat-label>Repite la contraseña</mat-label>
            <input matInput type="password" formControlName="confirm" autocomplete="new-password" required />
            @if (form.controls.confirm.touched && form.controls.confirm.invalid) {
              <mat-error>{{ form.controls.confirm.hasError('mismatch') ? 'Las contraseñas no coinciden.' : 'Repite la contraseña.' }}</mat-error>
            }
          </mat-form-field>
          <button mat-flat-button type="submit" [disabled]="loading()">Guardar contraseña</button>
          @if (loading()) { <mat-progress-bar mode="indeterminate" aria-label="Guardando" /> }
        </form>
      }
    </main>
  `,
})
export class ResetPasswordPage implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(AuthApi);
  private readonly session = inject(SessionStore);
  private token = '';

  protected readonly min = PASSWORD_MIN;
  protected readonly hasToken = signal(true);
  protected readonly loading = signal(false);
  protected readonly done = signal(false);
  protected readonly tokenFailed = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly form = this.fb.nonNullable.group(
    {
      password: ['', [Validators.required, Validators.minLength(PASSWORD_MIN), Validators.maxLength(PASSWORD_MAX)]],
      confirm: ['', [Validators.required, sameAs('password')]],
    },
  );

  constructor() {
    linkConfirm(this.form);
  }

  ngOnInit(): void {
    this.token = takeFragmentParam('token') ?? '';
    this.hasToken.set(this.token.length > 0);
  }

  async submit(): Promise<void> {
    this.error.set(null);
    this.tokenFailed.set(false);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.loading.set(true);
    try {
      await firstValueFrom(this.api.confirmRecovery(this.token, this.form.getRawValue().password));
      this.token = '';
      this.form.reset();
      this.session.clear(); // el backend cerró todas las sesiones
      this.done.set(true);
    } catch (e) {
      this.error.set(messageFor(e));
      this.tokenFailed.set((e as { code?: string }).code === 'token_invalid');
    } finally {
      this.loading.set(false);
    }
  }
}
