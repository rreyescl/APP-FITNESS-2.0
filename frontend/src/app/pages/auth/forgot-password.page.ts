import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthApi } from '../../api/auth-api.service';
import { messageFor } from '../../core/error-messages';
import { AlertComponent } from '../../shared/alert.component';

/** Solicitud de recuperación. El mensaje es el mismo exista o no la cuenta. */
@Component({
  selector: 'af-forgot-password',
  imports: [ReactiveFormsModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatProgressBarModule, RouterLink, AlertComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page-narrow" id="main">
      <h1 tabindex="-1">Recuperar contraseña</h1>
      @if (done()) {
        <af-alert kind="success" [focusOnShow]="true">
          Si existe una cuenta con ese correo, te enviamos un enlace para elegir una contraseña nueva. El enlace vence en 1 hora.
        </af-alert>
        <p><a routerLink="/login">Volver a iniciar sesión</a></p>
      } @else {
        <p>Ingresa el correo de tu cuenta y te enviaremos un enlace para elegir una contraseña nueva.</p>
        @if (error()) { <af-alert kind="error">{{ error() }}</af-alert> }
        <form class="stack" [formGroup]="form" (ngSubmit)="submit()" novalidate>
          <mat-form-field>
            <mat-label>Correo electrónico</mat-label>
            <input matInput type="email" formControlName="email" autocomplete="email" inputmode="email" required />
            @if (form.controls.email.touched && form.controls.email.invalid) {
              <mat-error>{{ form.controls.email.hasError('required') ? 'Ingresa tu correo electrónico.' : 'Revisa el correo: no parece válido.' }}</mat-error>
            }
          </mat-form-field>
          <button mat-flat-button type="submit" [disabled]="loading()">Enviar enlace</button>
          @if (loading()) { <mat-progress-bar mode="indeterminate" aria-label="Enviando" /> }
        </form>
        <p><a routerLink="/login">Volver a iniciar sesión</a></p>
      }
    </main>
  `,
})
export class ForgotPasswordPage {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(AuthApi);
  protected readonly loading = signal(false);
  protected readonly done = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly form = this.fb.nonNullable.group({ email: ['', [Validators.required, Validators.email]] });

  async submit(): Promise<void> {
    this.error.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.loading.set(true);
    try {
      await firstValueFrom(this.api.requestRecovery(this.form.getRawValue().email.trim()));
      this.done.set(true);
    } catch (e) {
      this.error.set(messageFor(e));
    } finally {
      this.loading.set(false);
    }
  }
}
