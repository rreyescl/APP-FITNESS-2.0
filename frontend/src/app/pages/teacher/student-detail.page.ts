import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, inject, input, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { TeacherApi } from '../../api/teacher-api.service';
import { messageFor } from '../../core/error-messages';
import { StudentLink } from '../../core/models';
import { AlertComponent } from '../../shared/alert.component';
import { ConfirmService } from '../../shared/confirm.service';
import { PlanApi } from '../../api/plan-api.service';
import { PlanSummary } from '../../core/models';
import { PLAN_STATUS_LABEL, validity } from '../../shared/plan-format';
import { PlaceApi } from '../../api/place-api.service';
import { EquipmentCategory, TeacherPlace } from '../../core/models';
import { PLACE_KIND_LABEL } from '../../shared/place-format';
import { PlaceInventoryComponent } from '../../shared/place-inventory.component';

/** Detalle de una vinculación. Si ya no existe o no es del profesor, el backend responde igual (404). */
@Component({
  selector: 'af-student-detail',
  imports: [DatePipe, MatButtonModule, MatProgressBarModule, RouterLink, AlertComponent, PlaceInventoryComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  styles: `
    section { margin-top: 1.5rem; }
    .list { list-style: none; padding: 0; display: grid; gap: .5rem; }
    .list li { display: flex; flex-wrap: wrap; gap: .25rem 1rem; align-items: center; padding: .75rem 1rem; border: 1px solid var(--mat-sys-outline-variant, #ccc); border-radius: 12px; }
    .status { padding: .15rem .6rem; border-radius: 12px; border: 1px solid currentColor; font-size: .875rem; }
    .status.draft { color: #5f5f5f; } .status.published { color: #1e6b34; } .status.published_with_changes { color: #8a4b00; }
    h2 { margin: 0; }
    .places { list-style: none; padding: 0; display: grid; gap: .75rem; }
    .places li { padding: .75rem 1rem; border: 1px solid var(--mat-sys-outline-variant, #ccc); border-radius: 12px; }
    .places h3 { margin: 0 0 .25rem; }
  `,
  template: `
    <main class="page" id="main">
      <p><a routerLink="/app/teacher/students">← Volver a mis alumnos</a></p>
      @if (loading()) {
        <mat-progress-bar mode="indeterminate" aria-label="Cargando vinculación" />
      } @else if (notFound()) {
        <h1 tabindex="-1">Vinculación no disponible</h1>
        <af-alert kind="info">Esta vinculación ya no está disponible. Puede que haya finalizado.</af-alert>
      } @else if (loadError()) {
        <h1 tabindex="-1">Vinculación</h1>
        <af-alert kind="error">{{ loadError() }}</af-alert>
      } @else if (student(); as s) {
        <h1 tabindex="-1">{{ s.displayName }}</h1>
        @if (error()) { <af-alert kind="error">{{ error() }}</af-alert> }
        <dl>
          <dt>Vinculado desde</dt>
          <dd>{{ s.since | date: 'dd/MM/yyyy HH:mm' }}</dd>
        </dl>
        <section class="plans" aria-labelledby="planes">
          <div class="row between">
            <h2 id="planes">Planificaciones</h2>
            <a mat-flat-button [routerLink]="['/app/teacher/plans/new']" [queryParams]="{ linkId: linkId() }">Nueva planificación</a>
          </div>
          @if (plansError()) {
            <af-alert kind="error">{{ plansError() }}</af-alert>
          } @else if (plans().length === 0) {
            <p class="muted">Todavía no hay planificaciones para {{ s.displayName }}.</p>
          } @else {
            <ul class="list" aria-label="Planificaciones de {{ s.displayName }}">
              @for (p of plans(); track p.id) {
                <li>
                  <a [routerLink]="['/app/teacher/plans', p.id]">{{ p.name }}</a>
                  <span class="muted">{{ range(p.startDate, p.endDate) }} · versión {{ p.latestVersion }}</span>
                  <span class="status" [class]="'status ' + p.status.toLowerCase()">{{ label[p.status] }}</span>
                </li>
              }
            </ul>
          }
        </section>
        <section aria-labelledby="lugares">
          <h2 id="lugares">Lugares e inventario</h2>
          <p class="muted">Información del alumno, solo de consulta.</p>
          @if (placesError()) {
            <af-alert kind="error">{{ placesError() }}</af-alert>
          } @else if (places().length === 0) {
            <p class="muted">{{ s.displayName }} todavía no registró lugares de entrenamiento.</p>
          } @else {
            <ul class="places" aria-label="Lugares de {{ s.displayName }}">
              @for (p of places(); track p.id) {
                <li>
                  <h3>{{ p.name }}</h3>
                  <p class="muted">{{ kind[p.kind] }} · actualizado el {{ p.updatedAt | date: 'dd/MM/yyyy' }}</p>
                  <af-place-inventory [equipment]="p.equipment" [custom]="p.customEquipment" [catalog]="catalog()" />
                </li>
              }
            </ul>
          }
        </section>
        <section class="danger" aria-labelledby="vinculo">
          <h2 id="vinculo">Vinculación</h2>
          <button mat-stroked-button type="button" (click)="end()" [disabled]="busy()">Finalizar vinculación</button>
          @if (busy()) { <mat-progress-bar mode="indeterminate" aria-label="Finalizando" /> }
        </section>
      }
    </main>
  `,
})
export class StudentDetailPage implements OnInit {
  readonly linkId = input.required<string>();
  private readonly api = inject(TeacherApi);
  private readonly confirmDialog = inject(ConfirmService);
  private readonly snack = inject(MatSnackBar);
  private readonly router = inject(Router);
  private readonly planApi = inject(PlanApi);
  protected readonly plans = signal<PlanSummary[]>([]);
  protected readonly plansError = signal<string | null>(null);
  private readonly placeApi = inject(PlaceApi);
  protected readonly places = signal<TeacherPlace[]>([]);
  protected readonly catalog = signal<EquipmentCategory[]>([]);
  protected readonly placesError = signal<string | null>(null);
  protected readonly kind = PLACE_KIND_LABEL;
  protected readonly label = PLAN_STATUS_LABEL;
  protected range = validity;

  protected readonly loading = signal(true);
  protected readonly busy = signal(false);
  protected readonly notFound = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly loadError = signal<string | null>(null);
  protected readonly student = signal<StudentLink | null>(null);

  async ngOnInit(): Promise<void> {
    try {
      this.student.set(await firstValueFrom(this.api.student(this.linkId())));
      try {
        this.plans.set(await firstValueFrom(this.planApi.plansForStudent(this.linkId())));
      } catch (e) {
        this.plansError.set(messageFor(e));
      }
      void this.loadPlaces();
    } catch (e) {
      if ((e as { status?: number }).status === 404) this.notFound.set(true);
      else this.loadError.set(messageFor(e));
    } finally {
      this.loading.set(false);
    }
  }

  /** Lugares del alumno (solo lectura). Se cargan aparte: un error aquí no oculta el resto del detalle. */
  private async loadPlaces(): Promise<void> {
    try {
      const [catalog, places] = await Promise.all([firstValueFrom(this.placeApi.catalog()), firstValueFrom(this.placeApi.forStudent(this.linkId()))]);
      this.catalog.set(catalog);
      this.places.set(places);
    } catch (e) {
      this.placesError.set(messageFor(e));
    }
  }

  async end(): Promise<void> {
    const s = this.student();
    if (!s) return;
    const ok = await this.confirmDialog.ask({
      title: 'Finalizar vinculación',
      message: `Dejarás de tener acceso a ${s.displayName} y la otra persona recibirá un aviso. Esta acción tiene efecto inmediato.`,
      confirmLabel: 'Finalizar vinculación',
    });
    if (!ok) return;
    this.busy.set(true);
    this.error.set(null);
    try {
      await firstValueFrom(this.api.endLink(this.linkId()));
      this.snack.open('La vinculación finalizó.', 'Cerrar', { duration: 6000 });
      await this.router.navigateByUrl('/app/teacher/students');
    } catch (e) {
      this.error.set(messageFor(e));
    } finally {
      this.busy.set(false);
    }
  }
}
