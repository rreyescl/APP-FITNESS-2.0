import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { PlanApi } from '../../api/plan-api.service';
import { messageFor } from '../../core/error-messages';
import { TeacherOverview } from '../../core/models';
import { SessionStore } from '../../core/session.store';
import { AlertComponent } from '../../shared/alert.component';
import { PLAN_STATUS_LABEL, validity } from '../../shared/plan-format';

/** Inicio del profesor: resumen de alumnos y planificaciones. */
@Component({
  selector: 'af-teacher-home',
  imports: [MatProgressBarModule, RouterLink, AlertComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page" id="main">
      <h1 tabindex="-1">Hola, {{ session.me()?.displayName }}</h1>
      @if (loading()) {
        <mat-progress-bar mode="indeterminate" aria-label="Cargando resumen" />
      } @else if (error()) {
        <af-alert kind="error">{{ error() }}</af-alert>
      } @else if (data(); as d) {
        <ul class="stats" aria-label="Resumen">
          <li><span class="value">{{ d.activeStudents }}</span><span>{{ ' ' + (d.activeStudents === 1 ? 'alumno vinculado' : 'alumnos vinculados') }}</span></li>
          <li><span class="value">{{ d.publishedPlans }}</span><span>{{ ' ' + (d.publishedPlans === 1 ? 'planificación publicada' : 'planificaciones publicadas') }}</span></li>
          <li><span class="value">{{ d.plansWithDrafts }}</span><span>{{ ' con borrador pendiente' }}</span></li>
        </ul>
        <section aria-labelledby="recientes">
          <h2 id="recientes">Planificaciones recientes</h2>
          @if (d.recentPlans.length === 0) {
            @if (d.activeStudents === 0) {
              <p>Para crear una planificación, primero <a routerLink="/app/teacher/invitations">invita a un alumno</a>.</p>
            } @else {
              <p>Todavía no creaste planificaciones. Entra en <a routerLink="/app/teacher/students">Alumnos</a> y elige a quién preparársela.</p>
            }
          } @else {
            <ul class="list">
              @for (p of d.recentPlans; track p.id) {
                <li>
                  <a [routerLink]="['/app/teacher/plans', p.id]">{{ p.name }}</a>
                  <span class="muted">{{ p.studentDisplayName }} · {{ range(p.startDate, p.endDate) }}</span>
                  <span class="status" [class]="'status ' + p.status.toLowerCase()">{{ label[p.status] }}</span>
                </li>
              }
            </ul>
          }
        </section>
      }
    </main>
  `,
  styles: `
    .stats { list-style: none; padding: 0; display: grid; gap: 1rem; grid-template-columns: repeat(auto-fit, minmax(12rem, 1fr)); margin: 0 0 2rem; }
    .stats li { border: 1px solid var(--mat-sys-outline-variant, #ccc); border-radius: 16px; padding: 1rem; display: grid; }
    .value { font: var(--mat-sys-display-small); }
    .list { list-style: none; padding: 0; display: grid; gap: .75rem; }
    .list li { display: flex; flex-wrap: wrap; gap: .5rem 1rem; align-items: center; padding: .75rem 1rem; border: 1px solid var(--mat-sys-outline-variant, #ccc); border-radius: 12px; }
    .status { padding: .15rem .6rem; border-radius: 12px; border: 1px solid currentColor; font-size: .875rem; }
    .status.draft { color: #5f5f5f; } .status.published { color: #1e6b34; } .status.published_with_changes { color: #8a4b00; }
  `,
})
export class TeacherHomePage implements OnInit {
  protected readonly session = inject(SessionStore);
  private readonly api = inject(PlanApi);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly data = signal<TeacherOverview | null>(null);
  protected readonly label = PLAN_STATUS_LABEL;
  protected range = validity;

  async ngOnInit(): Promise<void> {
    try {
      this.data.set(await firstValueFrom(this.api.overview()));
    } catch (e) {
      this.error.set(messageFor(e));
    } finally {
      this.loading.set(false);
    }
  }
}
