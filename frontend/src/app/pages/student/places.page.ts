import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { PlaceApi } from '../../api/place-api.service';
import { messageFor } from '../../core/error-messages';
import { Place } from '../../core/models';
import { AlertComponent } from '../../shared/alert.component';
import { PLACE_KIND_LABEL, equipmentCount } from '../../shared/place-format';

/** Lugares de entrenamiento del alumno (D-005). Mobile-first: una tarjeta por lugar. */
@Component({
  selector: 'af-places',
  imports: [DatePipe, MatButtonModule, MatCheckboxModule, MatProgressBarModule, RouterLink, AlertComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  styles: `
    .cards { list-style: none; padding: 0; display: grid; gap: .75rem; }
    .cards li { padding: 1rem; border: 1px solid var(--mat-sys-outline-variant, #ccc); border-radius: 16px; display: grid; gap: .25rem; }
    .cards a { font-weight: 600; min-height: 44px; display: inline-flex; align-items: center; }
    .head { display: flex; flex-wrap: wrap; gap: .75rem; align-items: center; justify-content: space-between; }
  `,
  template: `
    <main class="page" id="main">
      <div class="head">
        <h1 tabindex="-1">Mis lugares</h1>
        <a mat-flat-button routerLink="/app/student/places/new">Añadir lugar</a>
      </div>
      <p class="muted">Registra dónde entrenas y el equipamiento disponible. Tus profesores pueden consultarlo para adaptar tus planificaciones.</p>
      <mat-checkbox [checked]="showArchived()" (change)="toggleArchived($event.checked)">Mostrar lugares archivados</mat-checkbox>
      @if (loading()) {
        <mat-progress-bar mode="indeterminate" aria-label="Cargando lugares" />
      } @else if (loadError()) {
        <af-alert kind="error">{{ loadError() }}</af-alert>
        <p><button type="button" (click)="load()">Reintentar</button></p>
      } @else if (places().length === 0) {
        <p>Todavía no registraste ningún lugar.</p>
        <p class="muted">Puedes entrenar sin lugares registrados. Añade uno cuando quieras indicar tu equipamiento.</p>
      } @else {
        <ul class="cards" aria-label="Lugares de entrenamiento">
          @for (p of places(); track p.id) {
            <li>
              <a [routerLink]="['/app/student/places', p.id]">{{ p.name }}</a>
              <span class="muted">{{ kind[p.kind] }} · {{ count(p.equipment.length, p.customEquipment.length) }}</span>
              @if (p.archivedAt) { <span class="muted">Archivado el {{ p.archivedAt | date: 'dd/MM/yyyy' }}</span> }
            </li>
          }
        </ul>
      }
    </main>
  `,
})
export class PlacesPage implements OnInit {
  private readonly api = inject(PlaceApi);
  protected readonly kind = PLACE_KIND_LABEL;
  protected readonly count = equipmentCount;
  protected readonly loading = signal(true);
  protected readonly loadError = signal<string | null>(null);
  protected readonly places = signal<Place[]>([]);
  protected readonly showArchived = signal(false);

  ngOnInit(): void {
    void this.load();
  }

  toggleArchived(value: boolean): void {
    this.showArchived.set(value);
    void this.load();
  }

  async load(): Promise<void> {
    this.loading.set(true);
    this.loadError.set(null);
    try {
      this.places.set(await firstValueFrom(this.api.list(this.showArchived())));
    } catch (e) {
      this.loadError.set(messageFor(e));
    } finally {
      this.loading.set(false);
    }
  }
}
