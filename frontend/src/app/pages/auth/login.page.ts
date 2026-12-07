import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { AuthApi } from '../../api/auth-api.service';
import { messageFor } from '../../core/error-messages';
import { takeSafeReturnUrl } from '../../core/guards';
import { SessionStore } from '../../core/session.store';
import { AlertComponent } from '../../shared/alert.component';

@Component({
  selector: 'af-login',
  imports: [ReactiveFormsModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatProgressBarModule, RouterLink, AlertComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page-narrow" id="main">
      <h1 tabindex="-1">Iniciar sesión</h1>
      @if (expired()) {
        <af-alert kind="info">Tu sesión terminó. Inicia sesión de nuevo para continuar.</af-alert>
      }
      @if (error()) {
        <af-alert kind="error">{{ error() }}</af-alert>
      }
      <form class="stack" [formGroup]="form" (ngSubmit)="submit()" novalidate>
        <mat-form-field>
          <mat-label>Correo electrónico</mat-label>
          <input matInput type="email" formControlName="email" autocomplete="username" inputmode="email" required />
          @if (form.controls.email.touched && form.controls.email.invalid) {
            <mat-error>{{ form.controls.email.hasError('required') ? 'Ingresa tu correo electrónico.' : 'Revisa el correo: no parece válido.' }}</mat-error>
          }
        </mat-form-field>
        <mat-form-field>
          <mat-label>Contraseña</mat-label>
          <input matInput type="password" formControlName="password" autocomplete="current-password" required />
          @if (form.controls.password.touched && form.controls.password.invalid) {
            <mat-error>Ingresa tu contraseña.</mat-error>
          }
        </mat-form-field>
        <button mat-flat-button type="submit" [disabled]="loading()">Iniciar sesión</button>
        @if (loading()) { <mat-progress-bar mode="indeterminate" aria-label="Iniciando sesión" /> }
      </form>
      <p><a routerLink="/forgot-password">Olvidé mi contraseña</a></p>
      <p>¿Eres profesor y aún no tienes cuenta? <a routerLink="/register">Crear cuenta</a></p>
    </main>
  `,
})
export class LoginPage {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(AuthApi);
  private readonly session = inject(SessionStore);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly expired = signal(this.route.snapshot.queryParamMap.get('expired') === '1');
  protected readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]],
  });

  async submit(): Promise<void> {
    this.error.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.loading.set(true);
    try {
      const { email, password } = this.form.getRawValue();
      const me = await firstValueFrom(this.api.login(email.trim(), password));
      this.session.set(me);
      await this.router.navigateByUrl(takeSafeReturnUrl(this.route.snapshot.queryParamMap.get('returnUrl')));
    } catch (e) {
      this.error.set(messageFor(e));
      this.form.controls.password.reset('');
    } finally {
      this.loading.set(false);
    }
  }
}
