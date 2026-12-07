import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { PlanSnapshot } from '../core/models';
import { prescriptionText, safeTutorialUrl, validity } from './plan-format';

/**
 * Vista de una planificación (vista previa del profesor, versiones del historial y vista del alumno). Mobile-first:
 * una tarjeta por sesión con sus ejercicios en orden. Las etiquetas de sesión son descriptivas (D-025) y el orden es
 * sugerido (D-026).
 */
@Component({
  selector: 'af-plan-view',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <article class="plan" [attr.aria-labelledby]="headingId()">
      <header>
        @if (showTitle()) { <h2 [id]="headingId()" class="plan-name">{{ plan().name }}</h2> }
        <p class="validity">{{ range() }}</p>
        @if (plan().description) { <p class="description">{{ plan().description }}</p> }
      </header>
      @for (block of plan().blocks; track block.order) {
        @if (plan().blocks.length > 1) { <h3 class="block">{{ block.name }}</h3> }
        @for (week of block.weeks; track week.number) {
          @if (block.weeks.length > 1) { <h4 class="week">Semana {{ week.number }}</h4> }
          @if (week.sessions.length === 0) { <p class="muted">Sin sesiones.</p> }
          <ol class="sessions" aria-label="Sesiones">
            @for (s of week.sessions; track s.order) {
              <li class="session">
                <h3 class="session-title"><span class="session-number">Sesión {{ s.order }}</span> {{ s.label }}</h3>
                @if (s.exercises.length === 0) {
                  <p class="muted">Sin ejercicios.</p>
                } @else {
                  <ol class="exercises" [attr.aria-label]="'Ejercicios de ' + s.label">
                    @for (e of s.exercises; track e.order) {
                      <li>
                        <span class="exercise-name">{{ e.exerciseName }}</span>
                        <span class="prescription">{{ text(e.prescription) }}</span>
                        @if (e.notes) { <span class="notes">{{ e.notes }}</span> }
                        @if (tutorial(e.tutorialUrl); as url) {
                          <a class="tutorial" [href]="url" target="_blank" rel="noopener noreferrer"
                             [attr.aria-label]="'Ver tutorial de ' + e.exerciseName + ' en YouTube (se abre en una pestaña nueva)'">
                            <svg aria-hidden="true" focusable="false" viewBox="0 0 24 24" width="18" height="18"><path fill="currentColor" d="M8 5v14l11-7z" /></svg>
                            Ver tutorial
                          </a>
                        }
                      </li>
                    }
                  </ol>
                }
              </li>
            }
          </ol>
        }
      }
    </article>
  `,
  styles: `
    .plan { display: grid; gap: 1rem; }
    header { display: grid; gap: .25rem; }
    .plan-name { font: var(--mat-sys-headline-small); margin: 0; }
    .validity { margin: 0; font-weight: 500; color: var(--mat-sys-primary, #0b57d0); }
    .description { margin: .25rem 0 0; white-space: pre-line; }
    .sessions, .exercises { list-style: none; padding: 0; margin: 0; display: grid; gap: .75rem; }
    .session { border: 1px solid var(--mat-sys-outline-variant, #ccc); border-radius: 16px; padding: 1rem; background: var(--mat-sys-surface-container-lowest, #fff); }
    .session-title { margin: 0 0 .75rem; font: var(--mat-sys-title-medium); }
    .session-number { display: block; font: var(--mat-sys-label-medium); color: var(--mat-sys-on-surface-variant, #444); }
    .exercises li { display: grid; gap: .15rem; padding: .5rem 0; border-top: 1px solid var(--mat-sys-outline-variant, #e0e0e0); }
    .exercises li:first-child { border-top: 0; padding-top: 0; }
    .exercise-name { font-weight: 500; }
    .prescription { font-variant-numeric: tabular-nums; }
    .notes { color: var(--mat-sys-on-surface-variant, #444); font-size: .9rem; }
    .block { margin: .5rem 0 0; } .week { margin: 0; }
    .tutorial { justify-self: start; display: inline-flex; align-items: center; gap: .35rem; margin-top: .35rem; padding: .5rem .9rem;
      min-height: 44px; box-sizing: border-box; border: 1px solid var(--mat-sys-primary, #0b57d0); border-radius: 22px;
      color: var(--mat-sys-primary, #0b57d0); text-decoration: none; font-weight: 500; }
    .tutorial:hover { background: var(--mat-sys-primary-container, #d3e3fd); }
  `,
})
export class PlanViewComponent {
  readonly plan = input.required<PlanSnapshot>();
  readonly headingId = input('plan-title');
  /** Si es falso, el título lo pone la página (como h1) con el id indicado en headingId. */
  readonly showTitle = input(true);
  protected readonly range = computed(() => validity(this.plan().startDate, this.plan().endDate));
  protected text = prescriptionText;
  protected tutorial = safeTutorialUrl;
}
