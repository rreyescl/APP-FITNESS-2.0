import { DatePipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatRadioModule } from '@angular/material/radio';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { PlaceApi } from '../../api/place-api.service';
import { messageFor } from '../../core/error-messages';
import { EquipmentCategory, Place, PlaceInput, PlaceItem, PlaceKind } from '../../core/models';
import { AlertComponent } from '../../shared/alert.component';
import { ConfirmService } from '../../shared/confirm.service';
import { PLACE_KINDS, PLACE_KIND_LABEL, PLACE_LIMITS } from '../../shared/place-format';
import { PlaceInventoryComponent } from '../../shared/place-inventory.component';

interface Option { code: string; name: string; retired: boolean; }

/**
 * Alta y edición de un lugar del alumno con su inventario (D-005, P-01 a P-09). Mobile-first.
 * Los elementos retirados del catálogo que el lugar ya tenía se muestran marcados y se pueden quitar, no volver a añadir.
 * Un lugar archivado se muestra en modo lectura (P-05).
 */
@Component({
  selector: 'af-place-form',
  imports: [DatePipe, ReactiveFormsModule, MatButtonModule, MatCheckboxModule, MatFormFieldModule, MatInputModule, MatProgressBarModule,
    MatRadioModule, RouterLink, AlertComponent, PlaceInventoryComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  styles: `
    form { display: grid; gap: 1rem; }
    fieldset { border: 1px solid var(--mat-sys-outline-variant, #ccc); border-radius: 12px; padding: .75rem 1rem; margin: 0; }
    legend { font-weight: 600; padding: 0 .25rem; }
    .kinds { display: grid; gap: .25rem; }
    details { border: 1px solid var(--mat-sys-outline-variant, #ccc); border-radius: 12px; padding: 0 1rem; }
    details + details { margin-top: .5rem; }
    summary { min-height: 44px; display: flex; align-items: center; cursor: pointer; font-weight: 600; }
    details fieldset { border: 0; padding: 0 0 .75rem; display: grid; gap: .25rem; }
    .custom { list-style: none; padding: 0; display: grid; gap: .5rem; }
    .custom li { display: flex; gap: .5rem; align-items: center; justify-content: space-between; flex-wrap: wrap; }
    .add { display: flex; gap: .5rem; align-items: flex-start; flex-wrap: wrap; }
    .add mat-form-field { flex: 1 1 14rem; }
    .actions { display: flex; flex-wrap: wrap; gap: .75rem; align-items: center; }
    .danger { margin-top: 2rem; }
  `,
  template: `
    <main class="page-narrow" id="main">
      <p><a routerLink="/app/student/places">← Volver a mis lugares</a></p>
      @if (loading()) {
        <mat-progress-bar mode="indeterminate" aria-label="Cargando lugar" />
      } @else if (notFound()) {
        <h1 tabindex="-1">Lugar no disponible</h1>
        <af-alert kind="info">Este lugar no existe o no está disponible.</af-alert>
      } @else if (loadError()) {
        <h1 tabindex="-1">Lugar</h1>
        <af-alert kind="error">{{ loadError() }}</af-alert>
      } @else if (place()?.archivedAt) {
        <h1 tabindex="-1">{{ place()!.name }}</h1>
        <af-alert kind="info">Este lugar se archivó el {{ place()!.archivedAt | date: 'dd/MM/yyyy' }}. Se conserva, pero ya no se puede modificar ni elegir.</af-alert>
        <p>{{ kindLabel[place()!.kind] }}</p>
        <af-place-inventory [equipment]="place()!.equipment" [custom]="place()!.customEquipment" [catalog]="catalog()" />
      } @else {
        <h1 tabindex="-1">{{ place() ? 'Editar lugar' : 'Nuevo lugar' }}</h1>
        @if (error()) { <af-alert kind="error">{{ error() }}</af-alert> }
        <form [formGroup]="form" (ngSubmit)="save()" novalidate>
          <mat-form-field>
            <mat-label>Nombre del lugar</mat-label>
            <input matInput formControlName="name" [maxlength]="limits.nameMaxLength" required autocomplete="off" />
            <mat-hint>Por ejemplo: «Gimnasio del barrio» o «Casa». No escribas la dirección.</mat-hint>
            @if (form.controls.name.touched && form.controls.name.invalid) { <mat-error>Escribe un nombre de hasta {{ limits.nameMaxLength }} caracteres.</mat-error> }
          </mat-form-field>
          <fieldset>
            <legend>Tipo de lugar</legend>
            <mat-radio-group class="kinds" formControlName="kind" aria-label="Tipo de lugar">
              @for (k of kinds; track k) { <mat-radio-button [value]="k">{{ kindLabel[k] }}</mat-radio-button> }
            </mat-radio-group>
          </fieldset>
          <section aria-labelledby="equipamiento">
            <h2 id="equipamiento">Equipamiento disponible</h2>
            <p class="muted">Marca lo que hay en este lugar. Puedes dejarlo vacío.</p>
            @for (c of options(); track c.code) {
              <details [open]="c.selected > 0">
                <summary>{{ c.name }}@if (c.selected > 0) {&nbsp;({{ c.selected }} {{ c.selected === 1 ? 'marcado' : 'marcados' }})}</summary>
                <fieldset>
                  <legend class="visually-hidden">{{ c.name }}</legend>
                  @for (o of c.items; track o.code) {
                    <mat-checkbox [checked]="selected().has(o.code)" (change)="toggle(o.code, $event.checked)">
                      {{ o.name }}@if (o.retired) { (retirado del catálogo)}
                    </mat-checkbox>
                  }
                </fieldset>
              </details>
            }
          </section>
          <section aria-labelledby="adicional">
            <h2 id="adicional">Equipamiento adicional</h2>
            <p class="muted">Lo que no esté en la lista. Hasta {{ limits.maxCustomItems }} elementos.</p>
            @if (custom().length > 0) {
              <ul class="custom" aria-label="Equipamiento adicional">
                @for (label of custom(); track label; let i = $index) {
                  <li>
                    <span>{{ label }}</span>
                    <button mat-button type="button" (click)="removeCustom(i)" [attr.aria-label]="'Quitar ' + label">Quitar</button>
                  </li>
                }
              </ul>
            }
            <div class="add">
              <mat-form-field>
                <mat-label>Elemento adicional</mat-label>
                <input matInput formControlName="customLabel" [maxlength]="limits.labelMaxLength" autocomplete="off" (keydown.enter)="addCustom($event)" />
                @if (customError()) { <mat-hint class="field-error" role="alert">{{ customError() }}</mat-hint> }
              </mat-form-field>
              <button mat-stroked-button type="button" (click)="addCustom()">Añadir</button>
            </div>
          </section>
          <div class="actions">
            <button mat-flat-button type="submit" [disabled]="busy()">{{ place() ? 'Guardar cambios' : 'Guardar lugar' }}</button>
            <a mat-button routerLink="/app/student/places">Cancelar</a>
          </div>
          @if (busy()) { <mat-progress-bar mode="indeterminate" aria-label="Guardando" /> }
        </form>
        @if (place()) {
          <section class="danger" aria-labelledby="archivar">
            <h2 id="archivar">Archivar</h2>
            <p class="muted">El lugar se conserva, pero deja de aparecer y no se podrá modificar.</p>
            <button mat-stroked-button type="button" (click)="archive()" [disabled]="busy()">Archivar lugar</button>
          </section>
        }
      }
    </main>
  `,
})
export class PlaceFormPage implements OnInit {
  readonly placeId = input<string>();
  private readonly api = inject(PlaceApi);
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  private readonly snack = inject(MatSnackBar);
  private readonly confirmDialog = inject(ConfirmService);

  protected readonly kinds = PLACE_KINDS;
  protected readonly kindLabel = PLACE_KIND_LABEL;
  protected readonly limits = PLACE_LIMITS;
  protected readonly loading = signal(true);
  protected readonly busy = signal(false);
  protected readonly notFound = signal(false);
  protected readonly loadError = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly customError = signal<string | null>(null);
  protected readonly catalog = signal<EquipmentCategory[]>([]);
  protected readonly place = signal<Place | null>(null);
  protected readonly selected = signal<Set<string>>(new Set());
  protected readonly custom = signal<string[]>([]);
  /** Elementos retirados del catálogo que el lugar ya tenía: se pueden conservar o quitar. */
  private readonly retained = signal<PlaceItem[]>([]);

  protected readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(PLACE_LIMITS.nameMaxLength), Validators.pattern(/\S/)]],
    kind: ['GYM' as PlaceKind, Validators.required],
    customLabel: [''],
  });

  protected readonly options = computed(() => {
    const sel = this.selected();
    return this.catalog().map((c) => {
      const items: Option[] = [
        ...c.items.map((i) => ({ code: i.code, name: i.name, retired: false })),
        ...this.retained().filter((r) => r.categoryCode === c.code && !c.items.some((i) => i.code === r.code))
          .map((r) => ({ code: r.code, name: r.name, retired: true })),
      ];
      return { code: c.code, name: c.name, items, selected: items.filter((i) => sel.has(i.code)).length };
    });
  });

  async ngOnInit(): Promise<void> {
    try {
      this.catalog.set(await firstValueFrom(this.api.catalog()));
      const id = this.placeId();
      if (id) {
        const p = await firstValueFrom(this.api.get(id));
        this.place.set(p);
        this.form.patchValue({ name: p.name, kind: p.kind });
        this.selected.set(new Set(p.equipment.map((e) => e.code)));
        this.retained.set(p.equipment.filter((e) => e.retired));
        this.custom.set([...p.customEquipment]);
      }
    } catch (e) {
      if ((e as { status?: number }).status === 404) this.notFound.set(true);
      else this.loadError.set(messageFor(e));
    } finally {
      this.loading.set(false);
    }
  }

  toggle(code: string, checked: boolean): void {
    const next = new Set(this.selected());
    if (checked) next.add(code);
    else next.delete(code);
    this.selected.set(next);
  }

  addCustom(event?: Event): void {
    event?.preventDefault();
    const label = this.form.controls.customLabel.value.trim();
    this.customError.set(null);
    if (!label) return;
    if (label.length > PLACE_LIMITS.labelMaxLength) return this.customError.set(`Usa hasta ${PLACE_LIMITS.labelMaxLength} caracteres.`);
    if (this.custom().some((c) => c.toLowerCase() === label.toLowerCase())) return this.customError.set('Ese elemento ya está en la lista.');
    if (this.custom().length >= PLACE_LIMITS.maxCustomItems) return this.customError.set(`Puedes añadir hasta ${PLACE_LIMITS.maxCustomItems} elementos.`);
    this.custom.set([...this.custom(), label]);
    this.form.controls.customLabel.setValue('');
  }

  removeCustom(index: number): void {
    this.custom.set(this.custom().filter((_, i) => i !== index));
  }

  private input(): PlaceInput {
    const v = this.form.getRawValue();
    const order = this.options().flatMap((c) => c.items.map((i) => i.code));
    return { name: v.name.trim(), kind: v.kind, equipment: order.filter((c) => this.selected().has(c)), customEquipment: this.custom() };
  }

  async save(): Promise<void> {
    this.error.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.busy.set(true);
    try {
      const p = this.place();
      if (p) await firstValueFrom(this.api.update(p.id, p.version, this.input()));
      else await firstValueFrom(this.api.create(this.input()));
      this.snack.open(p ? 'Cambios guardados.' : 'Lugar guardado.', 'Cerrar', { duration: 6000 });
      await this.router.navigateByUrl('/app/student/places');
    } catch (e) {
      this.error.set(messageFor(e));
    } finally {
      this.busy.set(false);
    }
  }

  async archive(): Promise<void> {
    const p = this.place();
    if (!p) return;
    const ok = await this.confirmDialog.ask({
      title: 'Archivar lugar',
      message: `«${p.name}» dejará de aparecer en tus lugares y no se podrá modificar. Se conserva su información.`,
      confirmLabel: 'Archivar',
    });
    if (!ok) return;
    this.busy.set(true);
    this.error.set(null);
    try {
      await firstValueFrom(this.api.archive(p.id));
      this.snack.open('Lugar archivado.', 'Cerrar', { duration: 6000 });
      await this.router.navigateByUrl('/app/student/places');
    } catch (e) {
      this.error.set(messageFor(e));
    } finally {
      this.busy.set(false);
    }
  }
}
