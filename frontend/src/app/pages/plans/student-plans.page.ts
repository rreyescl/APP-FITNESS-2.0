import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { PlanApi } from '../../api/plan-api.service';
import { messageFor } from '../../core/error-messages';
import { StudentPlanSummary } from '../../core/models';
import { SessionStore } from '../../core/session.store';
import { AlertComponent } from '../../shared/alert.component';
import { validity } from '../../shared/plan-format';

/** Inicio del alumno (mobile-first): planificaciones publicadas que ya puede consultar. */
@Component({
  selector: 'af-student-plans',
  imports: [MatProgressBarModule, RouterLink, AlertComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page" id="main">
      <h1 tabindex="-1">Mis planificaciones</h1>
      <p class="muted">Hola, {{ session.me()?.displayName }}.</p>
      @if (loading()) {
        <mat-progress-bar mode="indeterminate" aria-label="Cargando planificaciones" />
      } @else if (error()) {
        <af-alert kind="error">{{ error() }}</af-alert>
        <p><button type="button" (click)="load()">Reintentar</button></p>
      } @else if (plans().length === 0) {
        <p>Todavía no tienes planificaciones disponibles.</p>
        <p class="muted">Cuando tu profesor publique una, aparecerá aquí a partir de su fecha de inicio.</p>
      } @else {
        <ul class="cards" aria-label="Planificaciones disponibles">
          @for (p of plans(); track p.id) {
            <li>
              <a class="card" [routerLink]="['/app/student/plans', p.id]">
                <span class="name">{{ p.name }}</span>
                <span class="validity">{{ range(p.startDate, p.endDate) }}</span>
                <span class="muted">Con {{ p.teacherDisplayName }}</span>
                @if (p.description) { <span class="description">{{ p.description }}</span> }
              </a>
            </li>
          }
        </ul>
      }
    </main>
  `,
  styles: `
    .cards { list-style: none; padding: 0; display: grid; gap: .75rem; }
    .card { display: grid; gap: .25rem; padding: 1rem; border: 1px solid var(--mat-sys-outline-variant, #ccc); border-radius: 16px; text-decoration: none; color: inherit; min-height: 44px; }
    .card:hover { border-color: var(--mat-sys-primary, #0b57d0); }
    .name { font: var(--mat-sys-title-medium); color: var(--mat-sys-primary, #0b57d0); text-decoration: underline; }
    .validity { font-weight: 500; }
    .description { display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
    @media (min-width: 48rem) { .cards { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
  `,
})
export class StudentPlansPage implements OnInit {
  protected readonly session = inject(SessionStore);
  private readonly api = inject(PlanApi);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly plans = signal<StudentPlanSummary[]>([]);
  protected range = validity;

  ngOnInit(): void { void this.load(); }

  async load(): Promise<void> {
    this.loading.set(true);
    this.error.set(null);
    try {
      this.plans.set(await firstValueFrom(this.api.studentPlans()));
    } catch (e) {
      this.error.set(messageFor(e));
    } finally {
      this.loading.set(false);
    }
  }
}
