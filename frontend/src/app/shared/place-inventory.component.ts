import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { EquipmentCategory, PlaceItem } from '../core/models';
import { groupByCategory } from './place-format';

/** Inventario de un lugar en modo lectura, agrupado por categoría del catálogo central. */
@Component({
  selector: 'af-place-inventory',
  changeDetection: ChangeDetectionStrategy.OnPush,
  styles: `
    dl { margin: 0; display: grid; gap: .5rem; }
    dt { font-weight: 600; }
    dd { margin: 0; }
    .retired { font-style: italic; }
  `,
  template: `
    @if (groups().length === 0 && custom().length === 0) {
      <p class="muted">Sin equipamiento registrado.</p>
    } @else {
      <dl>
        @for (g of groups(); track g.code) {
          <div>
            <dt>{{ g.name }}</dt>
            <dd>
              @for (i of g.items; track i.code; let last = $last) {
                <span [class.retired]="i.retired">{{ i.name }}@if (i.retired) { (retirado del catálogo)}</span>@if (!last) {, }
              }
            </dd>
          </div>
        }
        @if (custom().length > 0) {
          <div>
            <dt>Equipamiento adicional</dt>
            <dd>{{ custom().join(', ') }}</dd>
          </div>
        }
      </dl>
    }
  `,
})
export class PlaceInventoryComponent {
  readonly equipment = input.required<PlaceItem[]>();
  readonly custom = input.required<string[]>();
  readonly catalog = input.required<EquipmentCategory[]>();
  protected readonly groups = computed(() => groupByCategory(this.equipment(), this.catalog()));
}
