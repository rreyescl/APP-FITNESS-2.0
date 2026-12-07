import { ChangeDetectionStrategy, Component, OnInit, inject, input, signal } from '@angular/core';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { PlanApi } from '../../api/plan-api.service';
import { messageFor } from '../../core/error-messages';
import { VersionView } from '../../core/models';
import { AlertComponent } from '../../shared/alert.component';
import { PlanViewComponent } from '../../shared/plan-view.component';

/** Una versión del historial, tal como quedó guardada (D-023: cada versión se consulta sin depender de las posteriores). */
@Component({
  selector: 'af-version-view',
  imports: [MatProgressBarModule, RouterLink, AlertComponent, PlanViewComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page-narrow wide" id="main">
      <p><a [routerLink]="['/app/teacher/plans', planId()]">← Volver al editor</a></p>
      <h1 tabindex="-1">Versión {{ version() }}</h1>
      @if (loading()) {
        <mat-progress-bar mode="indeterminate" aria-label="Cargando versión" />
      } @else if (error()) {
        <af-alert kind="error">{{ error() }}</af-alert>
      } @else if (data(); as v) {
        <p class="muted">{{ v.publishedAt ? 'Versión publicada.' : 'Versión guardada como borrador; el alumno no la ve.' }} Solo lectura.</p>
        <af-plan-view [plan]="v.content" />
      }
    </main>
  `,
  styles: `.wide { max-width: 48rem; }`,
})
export class VersionViewPage implements OnInit {
  readonly planId = input.required<string>();
  readonly version = input.required<string>();
  private readonly api = inject(PlanApi);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly data = signal<VersionView | null>(null);

  async ngOnInit(): Promise<void> {
    try {
      this.data.set(await firstValueFrom(this.api.version(this.planId(), Number(this.version()))));
    } catch (e) {
      this.error.set((e as { status?: number }).status === 404 ? 'Esta versión no está disponible.' : messageFor(e));
    } finally {
      this.loading.set(false);
    }
  }
}
