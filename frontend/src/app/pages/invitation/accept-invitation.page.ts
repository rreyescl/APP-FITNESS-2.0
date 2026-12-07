import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { InvitationApi } from '../../api/invitation-api.service';
import { messageFor } from '../../core/error-messages';
import { takeFragmentParam } from '../../core/fragment-token';
import { InvitationTokenStore } from '../../core/invitation-token.store';
import { Acceptance, PublicInvitation } from '../../core/models';
import { SessionStore } from '../../core/session.store';
import { AlertComponent } from '../../shared/alert.component';
import { PASSWORD_MAX, PASSWORD_MIN, linkConfirm, sameAs } from '../../shared/form-utils';

type Step = 'loading' | 'invalid' | 'ready' | 'accepted' | 'declined';

/**
 * Recibe el enlace de una invitación. Mostrar la invitación no acepta nada: aceptar y rechazar son acciones explícitas.
 * La pantalla es la misma exista o no una cuenta con el correo invitado. La aceptación solo funciona con la cuenta
 * cuyo correo coincide: el backend lo decide.
 */
@Component({
  selector: 'af-accept-invitation',
  imports: [DatePipe, ReactiveFormsModule, MatButtonModule, MatCheckboxModule, MatFormFieldModule, MatInputModule, MatProgressBarModule, RouterLink, AlertComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page-narrow" id="main">
      <h1 tabindex="-1">Invitación para ser alumno</h1>
      @switch (step()) {
        @case ('loading') { <mat-progress-bar mode="indeterminate" aria-label="Comprobando la invitación" /> }
        @case ('invalid') {
          <af-alert kind="error" [focusOnShow]="true">{{ error() ?? 'La invitación no es válida, ya venció o no está disponible.' }}</af-alert>
          <p class="muted">Pide a tu profesor que te envíe una invitación nueva.</p>
          @if (session.me()) {
            <p><a routerLink="/app">Ir a mi cuenta</a></p>
          }
        }
        @case ('declined') {
          <af-alert kind="success" [focusOnShow]="true">Rechazaste la invitación. No se creó ninguna vinculación.</af-alert>
        }
        @case ('accepted') {
          <af-alert kind="success" [focusOnShow]="true">
            @if (acceptance()?.outcome === 'LINKED') { Quedaste vinculado con {{ acceptance()?.teacherDisplayName }}. }
            @else { Ya estabas vinculado con {{ acceptance()?.teacherDisplayName }}. }
          </af-alert>
          <p><a routerLink="/app/student/teachers">Ver mis profesores</a></p>
        }
        @default {
          @if (error()) { <af-alert kind="error">{{ error() }}</af-alert> }
          <p><strong>{{ invitation()?.teacherDisplayName }}</strong> te invita a ser su alumno en App Fitness.</p>
          <p class="muted">Invitación para <strong>{{ invitation()?.invitedEmail }}</strong>. Vence el {{ invitation()?.expiresAt | date: 'dd/MM/yyyy HH:mm' }}.
            Al aceptar quedarás vinculado con tu profesor. Puedes finalizar la vinculación cuando quieras.</p>

          @if (session.me(); as me) {
            <p>Estás conectado como <strong>{{ me.displayName }}</strong>.</p>
            <div class="row">
              <button mat-flat-button type="button" (click)="accept()" [disabled]="busy()">Aceptar invitación</button>
              <button mat-stroked-button type="button" (click)="decline()" [disabled]="busy()">Rechazar</button>
            </div>
            @if (wrongAccount()) {
              <p>Si esta invitación es para otra cuenta, <button mat-button type="button" (click)="switchAccount()">cierra la sesión</button> e inicia con la cuenta correcta.</p>
            }
          } @else {
            <p>Para aceptar necesitas una cuenta con ese correo.</p>
            <div class="row">
              <button mat-flat-button type="button" (click)="goLogin()">Ya tengo cuenta</button>
              <button mat-stroked-button type="button" (click)="creating.set(true)" [attr.aria-expanded]="creating()">Crear cuenta</button>
              <button mat-button type="button" (click)="decline()" [disabled]="busy()">Rechazar</button>
            </div>
            @if (creating()) {
              <h2>Crear tu cuenta</h2>
              <form class="stack" [formGroup]="form" (ngSubmit)="register()" novalidate>
                <mat-form-field>
                  <mat-label>Nombre</mat-label>
                  <input matInput formControlName="displayName" autocomplete="name" maxlength="80" required />
                  @if (form.controls.displayName.touched && form.controls.displayName.invalid) { <mat-error>Ingresa tu nombre.</mat-error> }
                </mat-form-field>
                <mat-form-field>
                  <mat-label>Contraseña</mat-label>
                  <input matInput type="password" formControlName="password" autocomplete="new-password" required />
                  <mat-hint>Al menos {{ min }} caracteres.</mat-hint>
                  @if (form.controls.password.touched && form.controls.password.invalid) { <mat-error>La contraseña debe tener al menos {{ min }} caracteres.</mat-error> }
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
                <button mat-flat-button type="submit" [disabled]="busy()">Crear cuenta</button>
              </form>
            }
          }
          @if (busy()) { <mat-progress-bar mode="indeterminate" aria-label="Procesando" /> }
        }
      }
    </main>
  `,
  styles: `.field-error { color: #b3261e; margin: .25rem 0 0; font-size: .875rem; }`,
})
export class AcceptInvitationPage implements OnInit {
  protected readonly session = inject(SessionStore);
  private readonly api = inject(InvitationApi);
  private readonly tokens = inject(InvitationTokenStore);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);

  protected readonly min = PASSWORD_MIN;
  protected readonly step = signal<Step>('loading');
  protected readonly invitation = signal<PublicInvitation | null>(null);
  protected readonly acceptance = signal<Acceptance | null>(null);
  protected readonly busy = signal(false);
  protected readonly creating = signal(false);
  protected readonly wrongAccount = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly form = this.fb.nonNullable.group(
    {
      displayName: ['', [Validators.required, Validators.maxLength(80)]],
      password: ['', [Validators.required, Validators.minLength(PASSWORD_MIN), Validators.maxLength(PASSWORD_MAX)]],
      confirm: ['', [Validators.required, sameAs('password')]],
      acceptTerms: [false, [Validators.requiredTrue]],
    },
  );

  constructor() {
    linkConfirm(this.form);
  }

  async ngOnInit(): Promise<void> {
    const fromUrl = takeFragmentParam('token');
    if (fromUrl) this.tokens.set(fromUrl);
    const token = this.tokens.token();
    if (!token) {
      this.step.set('invalid');
      return;
    }
    try {
      this.invitation.set(await firstValueFrom(this.api.lookup(token)));
      this.step.set('ready');
    } catch (e) {
      this.error.set(messageFor(e));
      this.step.set('invalid');
    }
  }

  protected termsError(): string {
    return this.form.controls.acceptTerms.touched && this.form.controls.acceptTerms.invalid ? 'terms-error' : '';
  }

  goLogin(): void {
    void this.router.navigate(['/login'], { queryParams: { returnUrl: '/accept-invitation' } });
  }

  async register(): Promise<void> {
    const token = this.tokens.token();
    if (!token) return;
    this.error.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.busy.set(true);
    try {
      const v = this.form.getRawValue();
      await firstValueFrom(this.api.register({ token, displayName: v.displayName.trim(), password: v.password, acceptTerms: v.acceptTerms }));
      this.form.reset();
      await this.session.refresh(); // la sesión ya quedó iniciada; aceptar sigue siendo un clic explícito
    } catch (e) {
      this.error.set(messageFor(e));
    } finally {
      this.busy.set(false);
    }
  }

  async accept(): Promise<void> {
    const token = this.tokens.token();
    if (!token) return;
    this.error.set(null);
    this.wrongAccount.set(false);
    this.busy.set(true);
    try {
      this.acceptance.set(await firstValueFrom(this.api.accept(token)));
      this.tokens.clear();
      await this.session.refresh();
      this.step.set('accepted');
    } catch (e) {
      this.error.set(messageFor(e));
      this.wrongAccount.set((e as { code?: string }).code === 'invitation_invalid');
    } finally {
      this.busy.set(false);
    }
  }

  async decline(): Promise<void> {
    const token = this.tokens.token();
    if (!token) return;
    this.error.set(null);
    this.busy.set(true);
    try {
      await firstValueFrom(this.api.decline(token));
      this.tokens.clear();
      this.step.set('declined');
    } catch (e) {
      this.error.set(messageFor(e));
    } finally {
      this.busy.set(false);
    }
  }

  async switchAccount(): Promise<void> {
    await this.session.logout();
    this.error.set(null);
    this.wrongAccount.set(false);
  }
}
