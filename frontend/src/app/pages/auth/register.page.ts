import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthApi } from '../../api/auth-api.service';
import { messageFor } from '../../core/error-messages';
import { AlertComponent } from '../../shared/alert.component';
import { PASSWORD_MAX, PASSWORD_MIN, linkConfirm, sameAs } from '../../shared/form-utils';

/**
 * Registro de profesor. La respuesta es la misma exista o no la cuenta: la pantalla nunca dice si el correo ya estaba
 * registrado.
 */
@Component({
  selector: 'af-register',
  imports: [ReactiveFormsModule, MatButtonModule, MatCheckboxModule, MatFormFieldModule, MatInputModule, MatProgressBarModule, RouterLink, AlertComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page-narrow" id="main">
      <h1 tabindex="-1">Crear cuenta de profesor</h1>
      @if (done()) {
        <af-alert kind="success" [focusOnShow]="true">
          Si el correo puede usarse para crear una cuenta, te enviamos un mensaje con un enlace para confirmarlo.
          Revisa tu bandeja de entrada. El enlace vence en 24 horas.
        </af-alert>
        <p><a routerLink="/login">Ir a iniciar sesión</a></p>
      } @else {
        @if (error()) {
          <af-alert kind="error">{{ error() }}</af-alert>
        }
        <form class="stack" [formGroup]="form" (ngSubmit)="submit()" novalidate>
          <mat-form-field>
            <mat-label>Nombre</mat-label>
            <input matInput formControlName="displayName" autocomplete="name" maxlength="80" required />
            @if (form.controls.displayName.touched && form.controls.displayName.invalid) {
              <mat-error>Ingresa tu nombre.</mat-error>
            }
          </mat-form-field>
          <mat-form-field>
            <mat-label>Correo electrónico</mat-label>
            <input matInput type="email" formControlName="email" autocomplete="email" inputmode="email" required />
            @if (form.controls.email.touched && form.controls.email.invalid) {
              <mat-error>{{ form.controls.email.hasError('required') ? 'Ingresa tu correo electrónico.' : 'Revisa el correo: no parece válido.' }}</mat-error>
            }
          </mat-form-field>
          <mat-form-field>
            <mat-label>Contraseña</mat-label>
            <input matInput type="password" formControlName="password" autocomplete="new-password" required aria-describedby="password-help" />
            <mat-hint id="password-help">Al menos {{ min }} caracteres. Puedes usar una frase.</mat-hint>
            @if (form.controls.password.touched && form.controls.password.invalid) {
              <mat-error>{{ form.controls.password.hasError('required') ? 'Elige una contraseña.' : 'La contraseña debe tener al menos ' + min + ' caracteres.' }}</mat-error>
            }
          </mat-form-field>
          <mat-form-field>
            <mat-label>Repite la contraseña</mat-label>
            <input matInput type="password" formControlName="confirm" autocomplete="new-password" required />
            @if (form.controls.confirm.touched && form.controls.confirm.invalid) {
              <mat-error>{{ form.controls.confirm.hasError('mismatch') ? 'Las contraseñas no coinciden.' : 'Repite la contraseña.' }}</mat-error>
            }
          </mat-form-field>
          <div>
            <mat-checkbox formControlName="acceptTerms" [aria-describedby]="termsError()">Acepto las condiciones de uso (texto de demostración)</mat-checkbox>
            @if (form.controls.acceptTerms.touched && form.controls.acceptTerms.invalid) {
              <p class="field-error" id="terms-error" role="alert">Debes aceptar las condiciones para crear la cuenta.</p>
            }
          </div>
          <button mat-flat-button type="submit" [disabled]="loading()">Crear cuenta</button>
          @if (loading()) { <mat-progress-bar mode="indeterminate" aria-label="Creando cuenta" /> }
        </form>
        <p>¿Ya tienes cuenta? <a routerLink="/login">Iniciar sesión</a></p>
      }
    </main>
  `,
  styles: `.field-error { color: #b3261e; margin: .25rem 0 0; font-size: .875rem; }`,
})
export class RegisterPage {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(AuthApi);

  protected readonly min = PASSWORD_MIN;
  protected readonly loading = signal(false);
  protected readonly done = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly form = this.fb.nonNullable.group(
    {
      displayName: ['', [Validators.required, Validators.maxLength(80)]],
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(PASSWORD_MIN), Validators.maxLength(PASSWORD_MAX)]],
      confirm: ['', [Validators.required, sameAs('password')]],
      acceptTerms: [false, [Validators.requiredTrue]],
    },
  );

  constructor() {
    linkConfirm(this.form);
  }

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
      const v = this.form.getRawValue();
      await firstValueFrom(this.api.register({ email: v.email.trim(), displayName: v.displayName.trim(), password: v.password, acceptTerms: v.acceptTerms }));
      this.done.set(true);
    } catch (e) {
      this.error.set(messageFor(e));
    } finally {
      this.loading.set(false);
    }
  }
}
