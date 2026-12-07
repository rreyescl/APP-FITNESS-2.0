import { ChangeDetectionStrategy, Component, OnInit, inject, input, signal } from '@angular/core';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { PlanApi } from '../../api/plan-api.service';
import { messageFor } from '../../core/error-messages';
import { StudentPlanView } from '../../core/models';
import { AlertComponent } from '../../shared/alert.component';
import { PlanViewComponent } from '../../shared/plan-view.component';

/** Detalle de una planificación para el alumno (mobile-first). Solo consulta: el registro de ejecución no está en esta demo. */
@Component({
  selector: 'af-student-plan',
  imports: [MatProgressBarModule, RouterLink, AlertComponent, PlanViewComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page-narrow wide" id="main">
      <p><a routerLink="/app/student/plans">← Mis planificaciones</a></p>
      @if (loading()) {
        <h1 tabindex="-1">Planificación</h1>
        <mat-progress-bar mode="indeterminate" aria-label="Cargando planificación" />
      } @else if (notFound()) {
        <h1 tabindex="-1">Planificación no disponible</h1>
        <af-alert kind="info">Esta planificación no está disponible.</af-alert>
      } @else if (error()) {
        <h1 tabindex="-1">Planificación</h1>
        <af-alert kind="error">{{ error() }}</af-alert>
      } @else if (data(); as p) {
        <h1 tabindex="-1" id="plan-title">{{ p.content.name }}</h1>
        <p class="muted">Preparada por {{ p.teacherDisplayName }}</p>
        <af-plan-view [plan]="p.content" [showTitle]="false" headingId="plan-title" />
      }
    </main>
  `,
  styles: `.wide { max-width: 40rem; }`,
})
export class StudentPlanPage implements OnInit {
  readonly planId = input.required<string>();
  private readonly api = inject(PlanApi);
  protected readonly loading = signal(true);
  protected readonly notFound = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly data = signal<StudentPlanView | null>(null);

  async ngOnInit(): Promise<void> {
    try {
      this.data.set(await firstValueFrom(this.api.studentPlan(this.planId())));
    } catch (e) {
      if ((e as { status?: number }).status === 404) this.notFound.set(true);
      else this.error.set(messageFor(e));
    } finally {
      this.loading.set(false);
    }
  }
}
