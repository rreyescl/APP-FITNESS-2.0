import { ChangeDetectionStrategy, Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { AbstractControl, FormArray, FormBuilder, FormControl, FormGroup, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatAutocompleteModule, MatAutocompleteSelectedEvent } from '@angular/material/autocomplete';
import { MatSnackBar } from '@angular/material/snack-bar';
import { Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { PlanApi } from '../../api/plan-api.service';
import { TeacherApi } from '../../api/teacher-api.service';
import { messageFor } from '../../core/error-messages';
import { Exercise, PlanContentInput, PlanDetail, PlanSnapshot, Prescription } from '../../core/models';
import { AlertComponent } from '../../shared/alert.component';
import { ConfirmService } from '../../shared/confirm.service';
import { PLAN_STATUS_LABEL, calendarDate, safeTutorialUrl, searchKey } from '../../shared/plan-format';
import { PlanViewComponent } from '../../shared/plan-view.component';

type ExerciseForm = FormGroup<{
  exerciseId: FormControl<string>;
  search: FormControl<string>;
  sets: FormControl<number | null>;
  reps: FormControl<number | null>;
  duration_s: FormControl<number | null>;
  load_kg: FormControl<number | null>;
  notes: FormControl<string>;
}>;
type SessionForm = FormGroup<{ label: FormControl<string>; exercises: FormArray<ExerciseForm> }>;

const INTEGER = /^\d+$/;

/** El texto del buscador solo es válido si corresponde a un ejercicio elegido de la lista (el error se ve en el campo). */
function chosen(control: AbstractControl): ValidationErrors | null {
  return control.parent?.get('exerciseId')?.value ? null : { notChosen: true };
}

/**
 * Editor de planificaciones (desktop-first). Cada «Guardar borrador» crea una versión completa nueva (D-023, D-029).
 * Publicar es una acción explícita, con confirmación, sobre la versión guardada. Si la planificación ya estaba
 * publicada, los cambios quedan en borrador y el alumno sigue viendo la última versión publicada.
 * El editor de esta demo trabaja con un bloque de una semana; la estructura de D-004 se conserva en la fotografía.
 */
@Component({
  selector: 'af-plan-editor',
  imports: [ReactiveFormsModule, MatAutocompleteModule, MatButtonModule, MatFormFieldModule, MatInputModule, MatProgressBarModule,
    RouterLink, AlertComponent, PlanViewComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page editor-page" id="main">
      <p><a [routerLink]="backLink()">← Volver a {{ studentName() || 'la alumna o el alumno' }}</a></p>
      @if (loading()) {
        <mat-progress-bar mode="indeterminate" aria-label="Cargando planificación" />
      } @else if (loadError()) {
        <h1 tabindex="-1">Planificación</h1>
        <af-alert kind="error">{{ loadError() }}</af-alert>
      } @else {
        <div class="title-row">
          <h1 tabindex="-1">{{ detail() ? 'Editar planificación' : 'Nueva planificación' }}</h1>
          @if (detail(); as d) {
            <span class="status" [class]="'status ' + d.status.toLowerCase()">{{ statusLabel(d) }}</span>
          }
        </div>
        <p class="muted">Para {{ studentName() }}.
          @if (detail(); as d) { Versión guardada: {{ d.latestVersion }}@if (d.publishedVersion) {. Publicada: versión {{ d.publishedVersion }}}. }
        </p>
        @if (multiWeek()) {
          <af-alert kind="info">Esta planificación tiene varios bloques o semanas. El editor de la demo solo edita planificaciones de un bloque y una semana; puedes verla en la vista previa y en el historial.</af-alert>
        }
        @if (error()) { <af-alert kind="error">{{ error() }}</af-alert> }

        <div class="layout">
          <form [formGroup]="form" (ngSubmit)="save()" novalidate class="editor" aria-label="Contenido de la planificación">
            <section class="card" aria-labelledby="datos">
              <h2 id="datos">Datos generales</h2>
              <mat-form-field>
                <mat-label>Nombre de la planificación</mat-label>
                <input matInput formControlName="name" maxlength="120" required />
                @if (form.controls.name.touched && form.controls.name.invalid) { <mat-error>Escribe un nombre.</mat-error> }
              </mat-form-field>
              <mat-form-field>
                <mat-label>Descripción (opcional)</mat-label>
                <textarea matInput formControlName="description" rows="3" maxlength="2000"></textarea>
              </mat-form-field>
              <div class="dates">
                <mat-form-field>
                  <mat-label>Inicio de la vigencia</mat-label>
                  <input matInput type="date" formControlName="startDate" required />
                  @if (form.controls.startDate.touched && form.controls.startDate.invalid) { <mat-error>Indica la fecha de inicio.</mat-error> }
                </mat-form-field>
                <mat-form-field>
                  <mat-label>Término de la vigencia</mat-label>
                  <input matInput type="date" formControlName="endDate" required />
                  @if (form.controls.endDate.touched && form.controls.endDate.invalid) { <mat-error>Indica la fecha de término.</mat-error> }
                </mat-form-field>
              </div>
              @if (datesInverted()) { <p class="field-error" role="alert">La fecha de término debe ser igual o posterior a la de inicio.</p> }
            </section>

            <section aria-labelledby="sesiones" formArrayName="sessions" class="sessions">
              <div class="row between">
                <h2 id="sesiones">Sesiones de entrenamiento</h2>
                <button mat-stroked-button type="button" (click)="addSession()" [disabled]="multiWeek()">Añadir sesión</button>
              </div>
              @if (sessions.length === 0) { <p class="muted">Todavía no hay sesiones. Añade la primera.</p> }
              @for (s of sessions.controls; track s; let si = $index) {
                <fieldset class="card session" [formGroupName]="si">
                  <legend>Sesión {{ si + 1 }}</legend>
                  <div class="row">
                    <mat-form-field class="grow">
                      <mat-label>Nombre o día de la sesión</mat-label>
                      <input matInput formControlName="label" maxlength="80" required placeholder="Por ejemplo: Día 1 — Piernas" />
                      @if (s.controls.label.touched && s.controls.label.invalid) { <mat-error>Ponle un nombre a la sesión.</mat-error> }
                    </mat-form-field>
                    <div class="tools" role="group" [attr.aria-label]="'Acciones de la sesión ' + (si + 1)">
                      <button mat-button type="button" (click)="move(sessions, si, -1)" [disabled]="si === 0" [attr.aria-label]="'Subir sesión ' + (si + 1)">Subir</button>
                      <button mat-button type="button" (click)="move(sessions, si, 1)" [disabled]="si === sessions.length - 1" [attr.aria-label]="'Bajar sesión ' + (si + 1)">Bajar</button>
                      <button mat-button type="button" (click)="sessions.removeAt(si); form.markAsDirty()" [attr.aria-label]="'Quitar sesión ' + (si + 1)">Quitar</button>
                    </div>
                  </div>
                  <div formArrayName="exercises" class="exercises">
                    @for (e of s.controls.exercises.controls; track e; let ei = $index) {
                      <div class="exercise" [formGroupName]="ei" role="group" [attr.aria-label]="'Ejercicio ' + (ei + 1) + ' de la sesión ' + (si + 1)">
                        <div class="row">
                          <span class="index" aria-hidden="true">{{ ei + 1 }}</span>
                          <mat-form-field class="grow">
                            <mat-label>Ejercicio</mat-label>
                            <input matInput formControlName="search" [matAutocomplete]="auto" required autocomplete="off"
                                   (input)="typed(e)" />
                            <mat-autocomplete #auto="matAutocomplete" (optionSelected)="choose(e, $event)">
                              @for (x of matches(e); track x.id) {
                                <mat-option [value]="x.name" [attr.data-id]="x.id" [attr.aria-label]="x.tutorialUrl ? x.name + ', con tutorial' : x.name">
                                  <span class="option-name">{{ x.name }}</span>@if (x.tutorialUrl) { <span class="badge" aria-hidden="true">Con tutorial</span> }
                                </mat-option>
                              } @empty {
                                <mat-option disabled>No hay ejercicios con ese nombre</mat-option>
                              }
                            </mat-autocomplete>
                            <mat-hint>Escribe para buscar en el catálogo.</mat-hint>
                            @if (e.controls.search.invalid) { <mat-error>Elige un ejercicio de la lista.</mat-error> }
                          </mat-form-field>
                          <div class="tools" role="group" [attr.aria-label]="'Acciones del ejercicio ' + (ei + 1)">
                            <button mat-button type="button" (click)="move(s.controls.exercises, ei, -1)" [disabled]="ei === 0" [attr.aria-label]="'Subir ejercicio ' + (ei + 1) + ' de la sesión ' + (si + 1)">Subir</button>
                            <button mat-button type="button" (click)="move(s.controls.exercises, ei, 1)" [disabled]="ei === s.controls.exercises.length - 1" [attr.aria-label]="'Bajar ejercicio ' + (ei + 1) + ' de la sesión ' + (si + 1)">Bajar</button>
                            <button mat-button type="button" (click)="s.controls.exercises.removeAt(ei); form.markAsDirty()" [attr.aria-label]="'Quitar ejercicio ' + (ei + 1) + ' de la sesión ' + (si + 1)">Quitar</button>
                          </div>
                        </div>
                        @if (e.controls.exerciseId.value && !selected(e)) {
                          <p class="field-error tutorial-line" role="alert">Este ejercicio ya no está en el catálogo. Elige otro de la lista para poder guardar.</p>
                        }
                        @if (selected(e); as x) {
                          <p class="tutorial-line">
                            @if (tutorialOf(x); as url) {
                              <a [href]="url" target="_blank" rel="noopener noreferrer" [attr.aria-label]="'Ver tutorial de ' + x.name + ' en YouTube (se abre en una pestaña nueva)'">Ver tutorial</a>
                            } @else {
                              <span class="muted">Este ejercicio no tiene tutorial.</span>
                            }
                          </p>
                        }
                        <div class="params">
                          <mat-form-field>
                            <mat-label>Series</mat-label>
                            <input matInput type="number" inputmode="numeric" min="1" max="20" formControlName="sets" />
                            @if (e.controls.sets.invalid) { <mat-error>Entre 1 y 20, sin decimales.</mat-error> }
                          </mat-form-field>
                          @if (kindOf(e) !== 'TIME') {
                            <mat-form-field>
                              <mat-label>Repeticiones</mat-label>
                              <input matInput type="number" inputmode="numeric" min="1" max="200" formControlName="reps" />
                              @if (e.controls.reps.invalid) { <mat-error>Entre 1 y 200, sin decimales.</mat-error> }
                            </mat-form-field>
                          }
                          @if (kindOf(e) !== 'REPETITIONS') {
                            <mat-form-field>
                              <mat-label>Duración (segundos)</mat-label>
                              <input matInput type="number" inputmode="numeric" min="5" max="10800" formControlName="duration_s" />
                              @if (e.controls.duration_s.invalid) { <mat-error>Entre 5 y 10800 segundos, sin decimales.</mat-error> }
                            </mat-form-field>
                          }
                          <mat-form-field>
                            <mat-label>Carga en kg (opcional)</mat-label>
                            <input matInput type="number" inputmode="decimal" min="0" max="500" step="0.5" formControlName="load_kg" />
                            @if (e.controls.load_kg.invalid) { <mat-error>Entre 0 y 500 kg.</mat-error> }
                          </mat-form-field>
                          <mat-form-field class="notes">
                            <mat-label>Indicaciones (opcional)</mat-label>
                            <input matInput formControlName="notes" maxlength="500" />
                          </mat-form-field>
                        </div>
                      </div>
                    }
                    @if (s.controls.exercises.length === 0) { <p class="muted">Sin ejercicios todavía.</p> }
                    <button mat-stroked-button type="button" (click)="addExercise(s)">Añadir ejercicio a la sesión {{ si + 1 }}</button>
                  </div>
                </fieldset>
              }
            </section>

            <div class="actions card" role="group" aria-label="Acciones de la planificación">
              <button mat-flat-button type="submit" [disabled]="busy() || multiWeek()">Guardar borrador</button>
              <button mat-stroked-button type="button" (click)="togglePreview()" [attr.aria-expanded]="preview()" aria-controls="vista-previa">{{ preview() ? 'Ocultar vista previa' : 'Vista previa' }}</button>
              <button mat-flat-button type="button" class="publish" (click)="publish()" [disabled]="!canPublish()">{{ publishLabel() }}</button>
              @if (detail() && form.dirty) { <span class="muted">Guarda los cambios antes de publicar.</span> }
              @if (busy()) { <mat-progress-bar mode="indeterminate" aria-label="Procesando" /> }
            </div>
          </form>

          <aside class="side">
            @if (preview()) {
              <section id="vista-previa" class="card" aria-label="Vista previa (como la verá el alumno)">
                <p class="muted">Vista previa: así la verá el alumno cuando esté publicada y haya llegado la fecha de inicio.</p>
                <af-plan-view [plan]="previewSnapshot()" headingId="preview-title" />
              </section>
            }
            @if (detail(); as d) {
              <section class="card" aria-labelledby="historial">
                <h2 id="historial">Historial de versiones</h2>
                <ol class="versions">
                  @for (v of d.versions; track v.version) {
                    <li>
                      <a [routerLink]="['/app/teacher/plans', d.id, 'versions', v.version]">Versión {{ v.version }}</a>
                      <span class="muted">{{ v.publishedAt ? 'Publicada' : 'Borrador' }}@if (v.version === d.publishedVersion) { · vigente para el alumno }</span>
                    </li>
                  }
                </ol>
              </section>
            }
          </aside>
        </div>
      }
    </main>
  `,
  styles: `
    .editor-page { max-width: 92rem; }
    .title-row { display: flex; flex-wrap: wrap; gap: .75rem; align-items: center; }
    .title-row h1 { margin: 0; }
    .layout { display: grid; gap: 1.5rem; }
    @media (min-width: 72rem) { .layout { grid-template-columns: minmax(0, 3fr) minmax(0, 2fr); align-items: start; } .side { position: sticky; top: 1rem; } }
    .editor, .sessions, .side { display: grid; gap: 1rem; min-width: 0; }
    .card { border: 1px solid var(--mat-sys-outline-variant, #ccc); border-radius: 16px; padding: 1rem; display: grid; gap: .5rem; min-width: 0; }
    fieldset.card { margin: 0; }
    legend { font: var(--mat-sys-title-medium); padding: 0 .25rem; }
    .dates { display: grid; gap: 0 1rem; grid-template-columns: repeat(auto-fit, minmax(12rem, 1fr)); }
    .grow { flex: 1 1 16rem; min-width: 0; }
    .tools { display: flex; flex-wrap: wrap; }
    .exercises { display: grid; gap: .75rem; }
    .exercise { border-top: 1px solid var(--mat-sys-outline-variant, #e0e0e0); padding-top: .75rem; display: grid; gap: .25rem; }
    .index { font-weight: 700; width: 1.5rem; }
    .params { display: grid; gap: 0 1rem; grid-template-columns: repeat(auto-fit, minmax(9rem, 1fr)); }
    .params .notes { grid-column: 1 / -1; }
    .tutorial-line { margin: 0 0 .25rem 1.5rem; }
    .badge { margin-left: .5rem; padding: .05rem .5rem; border-radius: 10px; font-size: .75rem; border: 1px solid currentColor; color: #8a1c1c; }
    .actions { display: flex; flex-wrap: wrap; gap: .75rem; align-items: center; }
    .status { padding: .15rem .6rem; border-radius: 12px; border: 1px solid currentColor; font-size: .875rem; }
    .status.draft { color: #5f5f5f; } .status.published { color: #1e6b34; } .status.published_with_changes { color: #8a4b00; }
    .versions { margin: 0; padding-left: 1.25rem; display: grid; gap: .35rem; }
    .versions li span { margin-left: .5rem; }
    .field-error { color: #b3261e; margin: 0; font-size: .875rem; }
    h2 { margin: 0; }
  `,
})
export class PlanEditorPage implements OnInit {
  readonly planId = input<string>();
  readonly linkId = input<string>();

  private readonly api = inject(PlanApi);
  private readonly teachers = inject(TeacherApi);
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  private readonly snack = inject(MatSnackBar);
  private readonly confirmDialog = inject(ConfirmService);

  protected readonly loading = signal(true);
  protected readonly busy = signal(false);
  protected readonly preview = signal(false);
  protected readonly loadError = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly detail = signal<PlanDetail | null>(null);
  protected readonly catalog = signal<Exercise[]>([]);
  protected readonly studentName = signal('');
  protected readonly multiWeek = signal(false);
  private readonly link = signal<string | null>(null);
  private readonly revision = signal(0);
  /** Nombres guardados en la fotografía, por si un ejercicio ya no está activo en el catálogo. */
  private readonly savedNames = new Map<string, string>();

  protected readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(120)]],
    description: [''],
    startDate: ['', [Validators.required]],
    endDate: ['', [Validators.required]],
    sessions: this.fb.array<SessionForm>([]),
  });

  protected get sessions(): FormArray<SessionForm> { return this.form.controls.sessions; }
  protected readonly backLink = computed(() => (this.link() ? ['/app/teacher/students', this.link()!] : ['/app/teacher/students']));
  protected readonly datesInverted = computed(() => {
    this.revision();
    const { startDate, endDate } = this.form.getRawValue();
    return !!startDate && !!endDate && endDate < startDate;
  });
  protected readonly previewSnapshot = computed<PlanSnapshot>(() => {
    this.revision();
    return this.toSnapshot();
  });
  protected readonly canPublish = computed(() => {
    this.revision();
    const d = this.detail();
    return !!d && !this.busy() && !this.form.dirty && d.publishedVersion !== d.latestVersion;
  });
  protected readonly publishLabel = computed(() => {
    const d = this.detail();
    if (!d) return 'Publicar';
    return d.publishedVersion === d.latestVersion ? `Versión ${d.latestVersion} publicada` : `Publicar versión ${d.latestVersion}`;
  });

  constructor() {
    this.form.valueChanges.subscribe(() => this.revision.update((n) => n + 1));
  }

  protected statusLabel(d: PlanDetail): string { return PLAN_STATUS_LABEL[d.status]; }

  async ngOnInit(): Promise<void> {
    try {
      this.catalog.set(await firstValueFrom(this.api.exercises()));
      const planId = this.planId();
      if (planId) {
        const d = await firstValueFrom(this.api.detail(planId));
        this.apply(d);
      } else {
        const linkId = this.linkId();
        if (!linkId) throw new Error('missing link');
        this.link.set(linkId);
        this.studentName.set((await firstValueFrom(this.teachers.student(linkId))).displayName);
        this.addSession();
        this.form.markAsPristine();
      }
    } catch (e) {
      this.loadError.set((e as { status?: number }).status === 404 ? 'Esta planificación no está disponible.' : messageFor(e));
    } finally {
      this.loading.set(false);
    }
  }

  private apply(d: PlanDetail): void {
    this.detail.set(d);
    this.link.set(d.linkId);
    this.studentName.set(d.studentDisplayName);
    const c = d.content;
    this.multiWeek.set(c.blocks.length > 1 || c.blocks.some((b) => b.weeks.length > 1));
    this.form.patchValue({ name: c.name, description: c.description ?? '', startDate: c.startDate, endDate: c.endDate });
    this.sessions.clear();
    for (const s of c.blocks[0]?.weeks[0]?.sessions ?? []) {
      s.exercises.forEach((e) => this.savedNames.set(e.exerciseId, e.exerciseName));
      const sf = this.newSession(s.label);
      for (const e of s.exercises) sf.controls.exercises.push(this.newExercise(e.exerciseId, e.prescription, e.notes ?? ''));
      this.sessions.push(sf);
    }
    this.form.markAsPristine();
    this.revision.update((n) => n + 1);
  }

  private newSession(label = ''): SessionForm {
    return this.fb.nonNullable.group({ label: [label, [Validators.required, Validators.maxLength(80)]], exercises: this.fb.array<ExerciseForm>([]) });
  }

  private newExercise(id = '', p: Prescription = {}, notes = ''): ExerciseForm {
    const int = (min: number, max: number) => [Validators.min(min), Validators.max(max), Validators.pattern(INTEGER)];
    const name = this.catalog().find((x) => x.id === id)?.name ?? this.savedNames.get(id) ?? '';
    const group: ExerciseForm = this.fb.group({
      exerciseId: this.fb.nonNullable.control(id, Validators.required),
      search: this.fb.nonNullable.control(name, [Validators.required, chosen]),
      sets: this.fb.control<number | null>(p.sets ?? null, int(1, 20)),
      reps: this.fb.control<number | null>(p.reps ?? null, int(1, 200)),
      duration_s: this.fb.control<number | null>(p.duration_s ?? null, int(5, 10800)),
      load_kg: this.fb.control<number | null>(p.load_kg ?? null, [Validators.min(0), Validators.max(500)]),
      notes: this.fb.nonNullable.control(notes, Validators.maxLength(500)),
    });
    // El validador del buscador depende del ejercicio elegido: se evalúa ya con el grupo completo.
    group.controls.search.updateValueAndValidity({ emitEvent: false });
    return group;
  }

  protected addSession(): void {
    this.sessions.push(this.newSession(`Día ${this.sessions.length + 1}`));
    this.form.markAsDirty();
  }

  protected addExercise(s: SessionForm): void {
    s.controls.exercises.push(this.newExercise());
    this.form.markAsDirty();
  }

  protected move(array: FormArray<SessionForm> | FormArray<ExerciseForm>, index: number, delta: number): void {
    const target = index + delta;
    const list = array as unknown as FormArray<FormGroup>;
    if (target < 0 || target >= list.length) return;
    const item = list.at(index);
    list.removeAt(index);
    list.insert(target, item);
    this.form.markAsDirty();
  }

  /** Repeticiones, tiempo o ambos si el catálogo no lo indica (el archivo de referencia no lo trae). */
  protected kindOf(e: ExerciseForm): string {
    return this.selected(e)?.kind ?? 'UNSPECIFIED';
  }

  protected selected(e: ExerciseForm): Exercise | undefined {
    return this.catalog().find((x) => x.id === e.controls.exerciseId.value);
  }

  protected tutorialOf(x: Exercise): string | null { return safeTutorialUrl(x.tutorialUrl); }

  /** Coincidencias del catálogo para lo escrito (sin distinguir mayúsculas ni tildes). */
  protected matches(e: ExerciseForm): Exercise[] {
    const q = searchKey(e.controls.search.value ?? '');
    const selectedName = this.selected(e)?.name;
    const list = !q || q === searchKey(selectedName ?? '') ? this.catalog() : this.catalog().filter((x) => searchKey(x.name).includes(q));
    return list.slice(0, 80);
  }

  /** Si se edita el texto después de elegir, el ejercicio deja de estar elegido hasta volver a escoger uno de la lista. */
  protected typed(e: ExerciseForm): void {
    const x = this.selected(e);
    if (x && x.name !== e.controls.search.value) e.controls.exerciseId.setValue('');
    e.controls.search.updateValueAndValidity({ emitEvent: false });
  }

  protected choose(e: ExerciseForm, event: MatAutocompleteSelectedEvent): void {
    const id = event.option._getHostElement().getAttribute('data-id') ?? '';
    e.controls.exerciseId.setValue(id);
    e.controls.search.updateValueAndValidity({ emitEvent: false });
    this.form.markAsDirty();
  }

  togglePreview(): void { this.preview.update((v) => !v); }

  private prescription(e: ExerciseForm): Prescription {
    const v = e.getRawValue();
    const p: Prescription = {};
    const num = (x: number | null) => (x === null || x === undefined || (x as unknown) === '' ? null : Number(x));
    if (num(v.sets) !== null) p.sets = num(v.sets)!;
    const kind = this.kindOf(e);
    if (kind !== 'TIME' && num(v.reps) !== null) p.reps = num(v.reps)!;
    if (kind !== 'REPETITIONS' && num(v.duration_s) !== null) p.duration_s = num(v.duration_s)!;
    if (num(v.load_kg) !== null) p.load_kg = num(v.load_kg)!;
    return p;
  }

  private toInput(): PlanContentInput {
    const v = this.form.getRawValue();
    return {
      name: v.name.trim(),
      description: v.description.trim() || null,
      startDate: v.startDate,
      endDate: v.endDate,
      blocks: [{ name: 'Bloque 1', weeks: [{ sessions: this.sessions.controls.map((s) => ({
        label: s.controls.label.value.trim(),
        exercises: s.controls.exercises.controls.map((e) => ({
          exerciseId: e.controls.exerciseId.value, prescription: this.prescription(e), notes: e.controls.notes.value.trim() || null,
        })),
      })) }] }],
    };
  }

  private toSnapshot(): PlanSnapshot {
    if (this.multiWeek() && this.detail()) return this.detail()!.content;
    const i = this.toInput();
    const byId = new Map(this.catalog().map((x) => [x.id, x]));
    return {
      name: i.name || 'Sin nombre', description: i.description ?? null, startDate: i.startDate, endDate: i.endDate,
      blocks: [{ order: 1, name: 'Bloque 1', weeks: [{ number: 1, sessions: i.blocks[0].weeks[0].sessions.map((s, si) => ({
        order: si + 1, label: s.label || `Sesión ${si + 1}`,
        exercises: s.exercises.filter((e) => e.exerciseId).map((e, ei) => ({
          order: ei + 1, exerciseId: e.exerciseId, exerciseName: byId.get(e.exerciseId)?.name ?? '', exerciseKind: byId.get(e.exerciseId)?.kind ?? 'UNSPECIFIED',
          prescription: e.prescription, notes: e.notes ?? null, tutorialUrl: byId.get(e.exerciseId)?.tutorialUrl ?? null,
        })),
      })) }] }],
    };
  }

  async save(): Promise<void> {
    this.error.set(null);
    if (this.form.invalid || this.datesInverted()) {
      this.form.markAllAsTouched();
      this.error.set('Revisa los campos marcados antes de guardar.');
      return;
    }
    this.busy.set(true);
    try {
      const d = this.detail();
      const saved = d ? await firstValueFrom(this.api.save(d.id, d.latestVersion, this.toInput()))
                      : await firstValueFrom(this.api.create(this.link()!, this.toInput()));
      this.apply(saved);
      this.snack.open(`Borrador guardado (versión ${saved.latestVersion}).`, 'Cerrar', { duration: 6000 });
      if (!d) await this.router.navigate(['/app/teacher/plans', saved.id], { replaceUrl: true });
    } catch (e) {
      this.error.set(messageFor(e));
    } finally {
      this.busy.set(false);
    }
  }

  async publish(): Promise<void> {
    const d = this.detail();
    if (!d || this.form.dirty) return;
    const exceeds = d.warnings.includes('structure_exceeds_validity');
    const ok = await this.confirmDialog.ask({
      title: `Publicar versión ${d.latestVersion}`,
      message: `${d.studentDisplayName} podrá consultarla desde el ${calendarDate(d.content.startDate)}.`
        + (d.publishedVersion ? ` Reemplazará a la versión ${d.publishedVersion} publicada.` : '')
        + (exceeds ? ' Atención: las semanas de la planificación no caben en su vigencia.' : ''),
      confirmLabel: 'Publicar',
    });
    if (!ok) return;
    this.busy.set(true);
    this.error.set(null);
    try {
      this.apply(await firstValueFrom(this.api.publish(d.id, d.latestVersion, exceeds)));
      this.snack.open(`Versión ${d.latestVersion} publicada.`, 'Cerrar', { duration: 6000 });
    } catch (e) {
      this.error.set(messageFor(e));
    } finally {
      this.busy.set(false);
    }
  }
}
