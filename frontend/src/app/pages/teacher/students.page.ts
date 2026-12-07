import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { TeacherApi } from '../../api/teacher-api.service';
import { messageFor } from '../../core/error-messages';
import { StudentLink } from '../../core/models';
import { AlertComponent } from '../../shared/alert.component';

@Component({
  selector: 'af-students',
  imports: [DatePipe, MatProgressBarModule, RouterLink, AlertComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page" id="main">
      <h1 tabindex="-1">Mis alumnos</h1>
      @if (loading()) {
        <mat-progress-bar mode="indeterminate" aria-label="Cargando alumnos" />
      } @else if (error()) {
        <af-alert kind="error">{{ error() }}</af-alert>
        <p><button type="button" (click)="load()">Reintentar</button></p>
      } @else if (students().length === 0) {
        <p>Todavía no tienes alumnos vinculados.</p>
        <p><a routerLink="/app/teacher/invitations">Invita a tu primer alumno</a></p>
      } @else {
        <ul class="list" aria-label="Alumnos vinculados">
          @for (s of students(); track s.linkId) {
            <li>
              <a [routerLink]="['/app/teacher/students', s.linkId]">{{ s.displayName }}</a>
              <span class="muted">Vinculado desde el {{ s.since | date: 'dd/MM/yyyy' }}</span>
            </li>
          }
        </ul>
      }
    </main>
  `,
  styles: `
    .list { list-style: none; padding: 0; display: grid; gap: .75rem; }
    .list li { display: flex; flex-direction: column; gap: .25rem; padding: .75rem 1rem; border: 1px solid var(--mat-sys-outline-variant, #ccc); border-radius: 12px; }
  `,
})
export class StudentsPage implements OnInit {
  private readonly api = inject(TeacherApi);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly students = signal<StudentLink[]>([]);

  ngOnInit(): void {
    void this.load();
  }

  async load(): Promise<void> {
    this.loading.set(true);
    this.error.set(null);
    try {
      this.students.set(await firstValueFrom(this.api.students()));
    } catch (e) {
      this.error.set(messageFor(e));
    } finally {
      this.loading.set(false);
    }
  }
}
