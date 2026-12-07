import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { firstValueFrom } from 'rxjs';
import { TeacherApi } from '../../api/teacher-api.service';
import { messageFor } from '../../core/error-messages';
import { Invitation } from '../../core/models';
import { AlertComponent } from '../../shared/alert.component';
import { ConfirmService } from '../../shared/confirm.service';
import { INVITATION_STATUS_LABEL } from '../../shared/status';

const PAGE_SIZE = 50;

const STATUS_HELP: Record<string, string> = {
  PENDING: 'La invitación sigue vigente. La persona aún puede aceptarla.',
  EXPIRED: 'El enlace venció. Puedes reenviarla para que vuelva a estar vigente.',
  ACCEPTED: 'La persona aceptó y quedó vinculada contigo.',
  CANCELLED: 'La cancelaste. El enlace ya no sirve.',
};

/**
 * Invitaciones del profesor. El estado visible es el que entrega el backend: nunca indica si el correo tiene cuenta
 * y un rechazo se sigue viendo como Pendiente.
 */
@Component({
  selector: 'af-invitations',
  imports: [DatePipe, ReactiveFormsModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatProgressBarModule, AlertComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page" id="main">
      <h1 tabindex="-1">Invitaciones</h1>

      <section aria-labelledby="new-title">
        <h2 id="new-title">Invitar a un alumno</h2>
        @if (formError()) { <af-alert kind="error">{{ formError() }}</af-alert> }
        <form class="invite" [formGroup]="form" (ngSubmit)="invite()" novalidate>
          <mat-form-field>
            <mat-label>Correo del alumno</mat-label>
            <input matInput type="email" formControlName="email" autocomplete="off" inputmode="email" required />
            @if (form.controls.email.touched && form.controls.email.invalid) {
              <mat-error>{{ form.controls.email.hasError('required') ? 'Ingresa el correo del alumno.' : 'Revisa el correo: no parece válido.' }}</mat-error>
            }
          </mat-form-field>
          <button mat-flat-button type="submit" [disabled]="sending()">Enviar invitación</button>
        </form>
        @if (sending()) { <mat-progress-bar mode="indeterminate" aria-label="Enviando invitación" /> }
      </section>

      <section aria-labelledby="list-title">
        <h2 id="list-title">Invitaciones enviadas</h2>
        @if (actionError()) { <af-alert kind="error">{{ actionError() }}</af-alert> }
        @if (loading()) {
          <mat-progress-bar mode="indeterminate" aria-label="Cargando invitaciones" />
        } @else if (loadError()) {
          <af-alert kind="error">{{ loadError() }}</af-alert>
          <p><button type="button" (click)="load()">Reintentar</button></p>
        } @else if (items().length === 0) {
          <p>Todavía no enviaste invitaciones.</p>
        } @else {
          <div class="table-wrap">
            <table>
              <caption class="visually-hidden">Invitaciones enviadas</caption>
              <thead>
                <tr><th scope="col">Correo</th><th scope="col">Estado</th><th scope="col">Vence</th><th scope="col">Acciones</th></tr>
              </thead>
              <tbody>
                @for (i of items(); track i.id) {
                  <tr>
                    <th scope="row">{{ i.email }}</th>
                    <td><span class="status" [class]="'status ' + i.status.toLowerCase()">{{ label(i) }}</span></td>
                    <td>{{ i.expiresAt | date: 'dd/MM/yyyy HH:mm' }}</td>
                    <td class="actions">
                      <button mat-button type="button" (click)="toggle(i)" [attr.aria-expanded]="selected()?.id === i.id" [attr.aria-controls]="'detail-' + i.id" [attr.aria-label]="'Ver detalle de ' + i.email">Detalle</button>
                      @if (i.status === 'PENDING' || i.status === 'EXPIRED') {
                        <button mat-button type="button" (click)="resend(i)" [disabled]="busyId() === i.id" [attr.aria-label]="'Reenviar a ' + i.email">Reenviar</button>
                        <button mat-button type="button" (click)="cancel(i)" [disabled]="busyId() === i.id" [attr.aria-label]="'Cancelar invitación a ' + i.email">Cancelar</button>
                      }
                    </td>
                  </tr>
                  @if (selected()?.id === i.id) {
                    <tr class="detail" [id]="'detail-' + i.id">
                      <td colspan="4">
                        <dl>
                          <dt>Correo</dt><dd>{{ i.email }}</dd>
                          <dt>Estado</dt><dd>{{ label(i) }}. {{ help(i) }}</dd>
                          <dt>Creada</dt><dd>{{ i.createdAt | date: 'dd/MM/yyyy HH:mm' }}</dd>
                          <dt>Vence</dt><dd>{{ i.expiresAt | date: 'dd/MM/yyyy HH:mm' }}</dd>
                        </dl>
                      </td>
                    </tr>
                  }
                }
              </tbody>
            </table>
          </div>
          @if (items().length >= pageSize * (page() + 1)) {
            <p><button mat-stroked-button type="button" (click)="more()">Ver más invitaciones</button></p>
          }
        }
      </section>
    </main>
  `,
  styles: `
    section { margin-bottom: 2rem; }
    .invite { display: flex; gap: 1rem; align-items: flex-start; flex-wrap: wrap; }
    .invite mat-form-field { flex: 1 1 18rem; }
    .table-wrap { overflow-x: auto; }
    table { border-collapse: collapse; width: 100%; }
    th, td { text-align: left; padding: .5rem .75rem; border-bottom: 1px solid var(--mat-sys-outline-variant, #ccc); }
    tbody th { font-weight: 500; }
    .actions { white-space: nowrap; }
    .status { padding: .15rem .6rem; border-radius: 12px; border: 1px solid currentColor; font-size: .875rem; }
    .status.pending { color: #8a4b00; } .status.accepted { color: #1e6b34; } .status.expired { color: #5f5f5f; } .status.cancelled { color: #5f5f5f; }
    dl { display: grid; grid-template-columns: max-content 1fr; gap: .25rem 1rem; margin: 0; }
    dt { font-weight: 500; } dd { margin: 0; }
  `,
})
export class InvitationsPage implements OnInit {
  private readonly api = inject(TeacherApi);
  private readonly fb = inject(FormBuilder);
  private readonly confirmDialog = inject(ConfirmService);
  private readonly snack = inject(MatSnackBar);

  protected readonly pageSize = PAGE_SIZE;
  protected readonly page = signal(0);
  protected readonly items = signal<Invitation[]>([]);
  protected readonly loading = signal(true);
  protected readonly sending = signal(false);
  protected readonly busyId = signal<string | null>(null);
  protected readonly selected = signal<Invitation | null>(null);
  protected readonly loadError = signal<string | null>(null);
  protected readonly formError = signal<string | null>(null);
  protected readonly actionError = signal<string | null>(null);
  protected readonly form = this.fb.nonNullable.group({ email: ['', [Validators.required, Validators.email]] });

  ngOnInit(): void {
    void this.load();
  }

  protected label(i: Invitation): string { return INVITATION_STATUS_LABEL[i.status] ?? i.status; }
  protected help(i: Invitation): string { return STATUS_HELP[i.status] ?? ''; }

  async load(): Promise<void> {
    this.loading.set(true);
    this.loadError.set(null);
    this.page.set(0);
    try {
      this.items.set(await firstValueFrom(this.api.invitations(0, PAGE_SIZE)));
    } catch (e) {
      this.loadError.set(messageFor(e));
    } finally {
      this.loading.set(false);
    }
  }

  async more(): Promise<void> {
    const next = this.page() + 1;
    try {
      const more = await firstValueFrom(this.api.invitations(next, PAGE_SIZE));
      this.items.update((cur) => [...cur, ...more]);
      this.page.set(next);
    } catch (e) {
      this.actionError.set(messageFor(e));
    }
  }

  toggle(i: Invitation): void {
    this.selected.set(this.selected()?.id === i.id ? null : i);
  }

  async invite(): Promise<void> {
    this.formError.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.sending.set(true);
    try {
      const email = this.form.getRawValue().email.trim();
      await firstValueFrom(this.api.invite(email));
      this.snack.open('Enviamos la invitación.', 'Cerrar', { duration: 6000 });
      this.form.reset();
      await this.load();
    } catch (e) {
      this.formError.set(messageFor(e));
    } finally {
      this.sending.set(false);
    }
  }

  async resend(i: Invitation): Promise<void> {
    this.actionError.set(null);
    this.busyId.set(i.id);
    try {
      await firstValueFrom(this.api.invite(i.email));
      this.snack.open('Reenviamos la invitación con un enlace nuevo.', 'Cerrar', { duration: 6000 });
      await this.load();
    } catch (e) {
      this.actionError.set(messageFor(e));
    } finally {
      this.busyId.set(null);
    }
  }

  async cancel(i: Invitation): Promise<void> {
    const ok = await this.confirmDialog.ask({
      title: 'Cancelar invitación',
      message: `El enlace enviado a ${i.email} dejará de funcionar.`,
      confirmLabel: 'Cancelar invitación',
    });
    if (!ok) return;
    this.actionError.set(null);
    this.busyId.set(i.id);
    try {
      await firstValueFrom(this.api.cancelInvitation(i.id));
      this.snack.open('La invitación se canceló.', 'Cerrar', { duration: 6000 });
      await this.load();
    } catch (e) {
      this.actionError.set(messageFor(e));
    } finally {
      this.busyId.set(null);
    }
  }
}
