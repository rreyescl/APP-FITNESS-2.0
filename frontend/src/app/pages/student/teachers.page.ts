import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { firstValueFrom } from 'rxjs';
import { StudentApi } from '../../api/student-api.service';
import { messageFor } from '../../core/error-messages';
import { TeacherLink } from '../../core/models';
import { AlertComponent } from '../../shared/alert.component';
import { ConfirmService } from '../../shared/confirm.service';

/** Profesores vinculados al alumno. Mobile-first: una tarjeta por profesor. */
@Component({
  selector: 'af-teachers',
  imports: [DatePipe, MatButtonModule, MatProgressBarModule, AlertComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page" id="main">
      <h1 tabindex="-1">Mis profesores</h1>
      @if (actionError()) { <af-alert kind="error">{{ actionError() }}</af-alert> }
      @if (loading()) {
        <mat-progress-bar mode="indeterminate" aria-label="Cargando profesores" />
      } @else if (loadError()) {
        <af-alert kind="error">{{ loadError() }}</af-alert>
        <p><button type="button" (click)="load()">Reintentar</button></p>
      } @else if (teachers().length === 0) {
        <p>Todavía no estás vinculado con ningún profesor.</p>
        <p class="muted">Cuando un profesor te invite, recibirás un correo con un enlace para aceptar la invitación.</p>
      } @else {
        <ul class="cards" aria-label="Profesores vinculados">
          @for (t of teachers(); track t.linkId) {
            <li>
              <div>
                <strong>{{ t.displayName }}</strong>
                <div class="muted">Vinculado desde el {{ t.since | date: 'dd/MM/yyyy' }}</div>
              </div>
              <button mat-stroked-button type="button" (click)="end(t)" [disabled]="busyId() === t.linkId" [attr.aria-label]="'Finalizar vinculación con ' + t.displayName">Finalizar vinculación</button>
            </li>
          }
        </ul>
      }
    </main>
  `,
  styles: `
    .cards { list-style: none; padding: 0; display: grid; gap: .75rem; }
    .cards li { display: flex; flex-direction: column; gap: .75rem; padding: 1rem; border: 1px solid var(--mat-sys-outline-variant, #ccc); border-radius: 16px; }
    @media (min-width: 40rem) { .cards li { flex-direction: row; justify-content: space-between; align-items: center; } }
  `,
})
export class TeachersPage implements OnInit {
  private readonly api = inject(StudentApi);
  private readonly confirmDialog = inject(ConfirmService);
  private readonly snack = inject(MatSnackBar);

  protected readonly loading = signal(true);
  protected readonly busyId = signal<string | null>(null);
  protected readonly loadError = signal<string | null>(null);
  protected readonly actionError = signal<string | null>(null);
  protected readonly teachers = signal<TeacherLink[]>([]);

  ngOnInit(): void {
    void this.load();
  }

  async load(): Promise<void> {
    this.loading.set(true);
    this.loadError.set(null);
    try {
      this.teachers.set(await firstValueFrom(this.api.teachers()));
    } catch (e) {
      this.loadError.set(messageFor(e));
    } finally {
      this.loading.set(false);
    }
  }

  async end(t: TeacherLink): Promise<void> {
    const ok = await this.confirmDialog.ask({
      title: 'Finalizar vinculación',
      message: `Dejarás de estar vinculado con ${t.displayName} y esa persona recibirá un aviso. Esta acción tiene efecto inmediato.`,
      confirmLabel: 'Finalizar vinculación',
    });
    if (!ok) return;
    this.actionError.set(null);
    this.busyId.set(t.linkId);
    try {
      await firstValueFrom(this.api.endLink(t.linkId));
      this.snack.open('La vinculación finalizó.', 'Cerrar', { duration: 6000 });
      await this.load();
    } catch (e) {
      this.actionError.set(messageFor(e));
    } finally {
      this.busyId.set(null);
    }
  }
}
