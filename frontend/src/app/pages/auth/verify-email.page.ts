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
import { AlertComponent } from '../../shared/alert.component';
import { PASSWORD_MAX, PASSWORD_MIN, linkConfirm, sameAs } from '../../shared/form-utils';

type Step = 'loading' | 'invalid' | 'confirm' | 'new-password' | 'done';

/**
 * Confirma el correo con una acción explícita (el enlace nunca actúa solo). El enlace original pide la contraseña del
 * registro (R-03, decisión aprobada el 2026-12-06). Si el enlace es de una cuenta reanudada,
 * el backend exige elegir una contraseña nueva (D-034): la pantalla solo refleja lo que el backend indica.
 */
@Component({
  selector: 'af-verify-email',
  imports: [ReactiveFormsModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatProgressBarModule, RouterLink, AlertComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page-narrow" id="main">
      <h1 tabindex="-1">Confirmar correo electrónico</h1>
      @switch (step()) {
        @case ('loading') { <mat-progress-bar mode="indeterminate" aria-label="Comprobando el enlace" /> }
        @case ('invalid') {
          <af-alert kind="error" [focusOnShow]="true">{{ error() ?? 'El enlace no es válido o ya venció.' }}</af-alert>
          <p>Si ya creaste tu cuenta, vuelve a registrarte con el mismo correo para recibir un enlace nuevo.</p>
          <p><a routerLink="/register">Crear cuenta</a> · <a routerLink="/login">Iniciar sesión</a></p>
        }
        @case ('done') {
          <af-alert kind="success" [focusOnShow]="true">Tu correo quedó confirmado. Ya puedes iniciar sesión.</af-alert>
          <p><a routerLink="/login">Iniciar sesión</a></p>
        }
        @default {
          @if (error()) { <af-alert kind="error">{{ error() }}</af-alert> }
          @if (step() === 'confirm') {
            <p>Para activar tu cuenta, escribe la contraseña que elegiste al registrarte.</p>
            <form class="stack" [formGroup]="current" (ngSubmit)="confirm()" novalidate>
              <mat-form-field>
                <mat-label>Contraseña de la cuenta</mat-label>
                <input matInput type="password" formControlName="password" autocomplete="current-password" required />
                @if (current.controls.password.touched && current.controls.password.invalid) {
                  <mat-error>Escribe la contraseña que elegiste al crear la cuenta.</mat-error>
                }
              </mat-form-field>
              <button mat-flat-button type="submit" [disabled]="busy()">Confirmar correo</button>
            </form>
            <p class="muted">¿No creaste esta cuenta o no recuerdas la contraseña? <a routerLink="/register">Regístrate de nuevo con este correo</a> y te enviaremos un enlace para elegir una contraseña nueva.</p>
          } @else {
            <af-alert kind="info">Para terminar, elige una contraseña nueva. La contraseña anterior de esta cuenta dejará de funcionar.</af-alert>
            <form class="stack" [formGroup]="form" (ngSubmit)="confirmWithPassword()" novalidate>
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
              <button mat-flat-button type="submit" [disabled]="busy()">Confirmar y guardar contraseña</button>
            </form>
          }
          @if (busy()) { <mat-progress-bar mode="indeterminate" aria-label="Confirmando" /> }
        }
      }
    </main>
  `,
})
export class VerifyEmailPage implements OnInit {
  private readonly api = inject(AuthApi);
  private readonly fb = inject(FormBuilder);
  private token = '';

  protected readonly min = PASSWORD_MIN;
  protected readonly step = signal<Step>('loading');
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly form = this.fb.nonNullable.group(
    {
      password: ['', [Validators.required, Validators.minLength(PASSWORD_MIN), Validators.maxLength(PASSWORD_MAX)]],
      confirm: ['', [Validators.required, sameAs('password')]],
    },
  );

  /** Contraseña del registro, para el enlace original (R-03). */
  protected readonly current = this.fb.nonNullable.group({ password: ['', [Validators.required, Validators.maxLength(PASSWORD_MAX)]] });

  constructor() {
    linkConfirm(this.form);
  }

  async ngOnInit(): Promise<void> {
    this.token = takeFragmentParam('token') ?? '';
    if (!this.token) {
      this.step.set('invalid');
      return;
    }
    try {
      const r = await firstValueFrom(this.api.lookupVerification(this.token));
      this.step.set(r.requiresNewPassword ? 'new-password' : 'confirm');
    } catch (e) {
      this.error.set(messageFor(e));
      this.step.set('invalid');
    }
  }

  async confirm(): Promise<void> {
    if (this.current.invalid) {
      this.current.markAllAsTouched();
      return;
    }
    await this.run(() => firstValueFrom(this.api.verify(this.token, { password: this.current.getRawValue().password })));
  }

  async confirmWithPassword(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    await this.run(() => firstValueFrom(this.api.verify(this.token, { newPassword: this.form.getRawValue().password })));
  }

  private async run(op: () => Promise<unknown>): Promise<void> {
    this.error.set(null);
    this.busy.set(true);
    try {
      await op();
      this.token = '';
      this.form.reset();
      this.current.reset();
      this.step.set('done');
    } catch (e) {
      this.error.set(messageFor(e));
      // Un enlace inválido no se puede reintentar. Una contraseña rechazada sí.
      const code = (e as { code?: string }).code;
      if (code === 'token_invalid') this.step.set('invalid');
      if (code === 'verification_password_invalid') this.current.controls.password.reset('');
    } finally {
      this.busy.set(false);
    }
  }
}
