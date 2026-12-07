import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { screen, within } from '@testing-library/angular';
import { PlanDetail, PlanSnapshot } from '../../core/models';
import { prescriptionText, safeTutorialUrl } from '../../shared/plan-format';
import { PlanViewComponent } from '../../shared/plan-view.component';
import { STUDENT, TEACHER, mount, respond, respondProblem } from '../../testing/test-utils';
import { PlanEditorPage } from './plan-editor.page';
import { StudentPlanPage } from './student-plan.page';
import { StudentPlansPage } from './student-plans.page';
import { TeacherHomePage } from './teacher-home.page';

const CATALOG = [
  { id: 'ex-squat', name: 'Sentadilla con barra', kind: 'REPETITIONS', tutorialUrl: 'https://www.youtube.com/shorts/AbC123def45' },
  { id: 'ex-plank', name: 'Plancha abdominal', kind: 'TIME', tutorialUrl: null },
  { id: 'ex-twist', name: 'Russian twist alternado', kind: 'UNSPECIFIED', tutorialUrl: 'https://www.youtube.com/watch?v=Xyz_987-abc' },
];

const SNAP: PlanSnapshot = {
  name: 'Fuerza diciembre', description: 'Tres días por semana', startDate: '2026-12-01', endDate: '2026-12-31',
  blocks: [{ order: 1, name: 'Bloque 1', weeks: [{ number: 1, sessions: [
    { order: 1, label: 'Día 1 — Piernas', exercises: [{ order: 1, exerciseId: 'ex-squat', exerciseName: 'Sentadilla con barra', exerciseKind: 'REPETITIONS', prescription: { sets: 4, reps: 8, load_kg: 60 }, notes: 'Bajar controlado', tutorialUrl: 'https://www.youtube.com/shorts/AbC123def45' }] },
    { order: 2, label: 'Día 2 — Core', exercises: [{ order: 1, exerciseId: 'ex-plank', exerciseName: 'Plancha abdominal', exerciseKind: 'TIME', prescription: { sets: 3, duration_s: 45 }, notes: null }] },
  ] }] }],
};

function detail(over: Partial<PlanDetail> = {}): PlanDetail {
  return { id: 'p-1', linkId: 'l-1', studentDisplayName: 'Alumna Bea', latestVersion: 1, publishedVersion: null, status: 'DRAFT',
    content: SNAP, versions: [{ version: 1, name: SNAP.name, startDate: SNAP.startDate, endDate: SNAP.endDate, createdAt: '2026-12-06T10:00:00Z', publishedAt: null }],
    warnings: [], ...over };
}

describe('safeTutorialUrl', () => {
  it('acepta solo HTTPS de youtube.com, www.youtube.com y youtu.be con forma de video', () => {
    for (const ok of ['https://www.youtube.com/shorts/-zbesyTNztQ', 'https://youtube.com/watch?v=dQw4w9WgXcQ&t=3', 'https://youtu.be/dQw4w9WgXcQ']) {
      expect(safeTutorialUrl(ok)).toBe(ok);
    }
    for (const bad of ['http://www.youtube.com/shorts/-zbesyTNztQ', 'javascript:alert(1)', 'https://www.youtube.com.evil.example/shorts/abcdefg',
      'https://m.youtube.com/watch?v=dQw4w9WgXcQ', 'https://www.youtube.com/channel/abcdefgh', 'https://u:p@youtu.be/dQw4w9WgXcQ', null, '']) {
      expect(safeTutorialUrl(bad)).toBeNull();
    }
  });
});

describe('formato de prescripción', () => {
  it('muestra series, repeticiones, duración y carga en español', () => {
    expect(prescriptionText({ sets: 4, reps: 8, load_kg: 60 })).toBe('4 series × 8 repeticiones · 60 kg');
    expect(prescriptionText({ sets: 3, duration_s: 45 })).toBe('3 series × 45 s');
    expect(prescriptionText({ sets: 1, duration_s: 600 })).toBe('1 serie × 10 min');
    expect(prescriptionText({ load_kg: 22.5 })).toBe('22,5 kg');
    expect(prescriptionText({})).toBe('Sin prescripción');
  });
});

describe('PlanViewComponent', () => {
  it('ordena sesiones y ejercicios, muestra vigencia sin desfase de zona horaria e indicaciones', async () => {
    await mount(PlanViewComponent, { inputs: { plan: SNAP } });
    expect(screen.getByRole('heading', { name: 'Fuerza diciembre' })).toBeTruthy();
    expect(screen.getByText('Del 01/12/2026 al 31/12/2026')).toBeTruthy();
    const sessions = within(screen.getByRole('list', { name: 'Sesiones' })).getAllByRole('listitem').filter((li) => li.classList.contains('session'));
    expect(sessions[0].textContent).toContain('Sesión 1');
    expect(sessions[0].textContent).toContain('4 series × 8 repeticiones · 60 kg');
    expect(sessions[0].textContent).toContain('Bajar controlado');
    expect(sessions[1].textContent).toContain('3 series × 45 s');
    const link = within(sessions[0]).getByRole('link', { name: 'Ver tutorial de Sentadilla con barra en YouTube (se abre en una pestaña nueva)' });
    expect(link.getAttribute('href')).toBe('https://www.youtube.com/shorts/AbC123def45');
    expect(link.getAttribute('target')).toBe('_blank');
    expect(link.getAttribute('rel')).toBe('noopener noreferrer');
    expect(link.textContent).toContain('Ver tutorial');
    expect(within(sessions[1]).queryByRole('link')).toBeNull();
  });

  it('nunca muestra un enlace a un dominio o esquema no permitido', async () => {
    const bad = structuredClone(SNAP);
    bad.blocks[0].weeks[0].sessions[0].exercises[0].tutorialUrl = 'javascript:alert(1)';
    bad.blocks[0].weeks[0].sessions[1].exercises[0].tutorialUrl = 'https://evil.example/shorts/AbC123def45';
    await mount(PlanViewComponent, { inputs: { plan: bad } });
    expect(screen.queryAllByRole('link')).toHaveLength(0);
  });
});

describe('PlanEditorPage', () => {
  async function newPlan() {
    const h = await mount(PlanEditorPage, { session: TEACHER, inputs: { linkId: 'l-1' } });
    respond(h.http.expectOne((r) => r.url === '/api/v1/teacher/exercises'), CATALOG);
    respond(await vi.waitFor(() => h.http.expectOne('/api/v1/teacher/students/l-1')), { linkId: 'l-1', displayName: 'Alumna Bea', since: '2026-12-01T10:00:00Z' });
    await screen.findByRole('heading', { name: 'Nueva planificación' });
    return h;
  }

  it('valida antes de guardar y no llama al servidor si faltan datos', async () => {
    const { user, http } = await newPlan();
    await user.click(screen.getByRole('button', { name: 'Guardar borrador' }));
    expect((await screen.findByRole('alert')).textContent).toContain('Revisa los campos');
    expect(screen.getByText('Escribe un nombre.')).toBeTruthy();
    http.expectNone((r) => r.method === 'POST');
    // Publicar no está disponible hasta guardar.
    expect((screen.getByRole('button', { name: 'Publicar' }) as HTMLButtonElement).disabled).toBe(true);
  });

  it('crea el borrador con sesiones y ejercicios del catálogo y la estructura bloque → semana → sesión', async () => {
    const { user, http } = await newPlan();
    await user.type(screen.getByLabelText(/Nombre de la planificación/), 'Fuerza diciembre');
    await user.type(screen.getByLabelText(/Inicio de la vigencia/), '2026-12-01');
    await user.type(screen.getByLabelText(/Término de la vigencia/), '2026-12-31');
    const label = screen.getByLabelText(/Nombre o día de la sesión/) as HTMLInputElement;
    await user.clear(label);
    await user.type(label, 'Día 1 — Piernas');
    await user.click(screen.getByRole('button', { name: 'Añadir ejercicio a la sesión 1' }));
    await user.type(screen.getByRole('combobox', { name: /Ejercicio/ }), 'sentadílla');
    await user.click(await screen.findByRole('option', { name: /Sentadilla con barra/ }));
    expect(screen.getByRole('link', { name: /Ver tutorial de Sentadilla con barra/ }).getAttribute('href')).toBe('https://www.youtube.com/shorts/AbC123def45');
    await user.type(screen.getByLabelText(/^Series/), '4');
    await user.type(screen.getByLabelText(/^Repeticiones/), '8');
    await user.type(screen.getByLabelText(/Carga en kg/), '60');
    await user.type(screen.getByLabelText(/Indicaciones/), 'Bajar controlado');
    await user.click(screen.getByRole('button', { name: 'Guardar borrador' }));
    const req = http.expectOne('/api/v1/teacher/students/l-1/plans');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({
      name: 'Fuerza diciembre', description: null, startDate: '2026-12-01', endDate: '2026-12-31',
      blocks: [{ name: 'Bloque 1', weeks: [{ sessions: [{ label: 'Día 1 — Piernas', exercises: [
        { exerciseId: 'ex-squat', prescription: { sets: 4, reps: 8, load_kg: 60 }, notes: 'Bajar controlado' }] }] }] }],
    });
    const nav = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    respond(req, detail(), 201);
    await vi.waitFor(() => expect(nav).toHaveBeenCalledWith(['/app/teacher/plans', 'p-1'], { replaceUrl: true }));
    expect(await screen.findByText('Borrador', { selector: '.status' })).toBeTruthy();
  });

  it('un ejercicio por tiempo pide duración en vez de repeticiones', async () => {
    const { user } = await newPlan();
    await user.click(screen.getByRole('button', { name: 'Añadir ejercicio a la sesión 1' }));
    await user.type(screen.getByRole('combobox', { name: /Ejercicio/ }), 'plancha');
    await user.click(await screen.findByRole('option', { name: /Plancha abdominal/ }));
    expect(screen.getByLabelText(/Duración \(segundos\)/)).toBeTruthy();
    expect(screen.queryByLabelText(/^Repeticiones/)).toBeNull();
    expect(screen.getByText('Este ejercicio no tiene tutorial.')).toBeTruthy();
    expect(screen.queryByRole('link', { name: /Ver tutorial/ })).toBeNull();
  });

  it('el buscador marca los ejercicios con tutorial; sin tipo conocido ofrece repeticiones y duración', async () => {
    const { user } = await newPlan();
    await user.click(screen.getByRole('button', { name: 'Añadir ejercicio a la sesión 1' }));
    const input = screen.getByRole('combobox', { name: /Ejercicio/ });
    await user.type(input, 'a');
    const options = await screen.findAllByRole('option');
    expect(options.find((o) => o.textContent?.includes('Sentadilla'))?.textContent).toContain('Con tutorial');
    expect(options.find((o) => o.textContent?.includes('Plancha'))?.textContent).not.toContain('Con tutorial');
    expect(screen.getByRole('option', { name: /^Sentadilla.*, con tutorial$/ })).toBeTruthy();
    await user.click(options.find((o) => o.textContent?.includes('Russian'))!);
    expect(screen.getByLabelText(/^Repeticiones/)).toBeTruthy();
    expect(screen.getByLabelText(/Duración \(segundos\)/)).toBeTruthy();
    // Escribir otra cosa después de elegir deja el ejercicio sin elegir: no se guarda un nombre suelto.
    await user.type(input, 'x');
    await user.click(screen.getByRole('button', { name: 'Guardar borrador' }));
    expect(await screen.findByText('Elige un ejercicio de la lista.')).toBeTruthy();
  });

  it('busca sin coincidencias y lo dice', async () => {
    const { user } = await newPlan();
    await user.click(screen.getByRole('button', { name: 'Añadir ejercicio a la sesión 1' }));
    await user.type(screen.getByRole('combobox', { name: /Ejercicio/ }), 'zzz');
    expect(await screen.findByText('No hay ejercicios con ese nombre')).toBeTruthy();
  });

  async function existing(d = detail()) {
    const h = await mount(PlanEditorPage, { session: TEACHER, inputs: { planId: 'p-1' } });
    respond(h.http.expectOne((r) => r.url === '/api/v1/teacher/exercises'), CATALOG);
    respond(await vi.waitFor(() => h.http.expectOne('/api/v1/teacher/plans/p-1')), d);
    await screen.findByRole('heading', { name: 'Editar planificación' });
    return h;
  }

  it('editar guarda una versión nueva con la versión base y luego permite publicar con confirmación', async () => {
    const { user, http } = await existing();
    expect((screen.getByLabelText(/Nombre de la planificación/) as HTMLInputElement).value).toBe('Fuerza diciembre');
    expect(screen.getAllByRole('group', { name: /^Ejercicio 1 de la sesión/ }).length).toBe(2);
    const publish = screen.getByRole('button', { name: 'Publicar versión 1' }) as HTMLButtonElement;
    expect(publish.disabled).toBe(false);
    await user.type(screen.getByLabelText(/Descripción/), 'Tres días por semana');
    expect(publish.disabled).toBe(true);
    expect(screen.getByText('Guarda los cambios antes de publicar.')).toBeTruthy();
    await user.click(screen.getByRole('button', { name: 'Guardar borrador' }));
    const save = http.expectOne('/api/v1/teacher/plans/p-1/draft');
    expect(save.request.body.baseVersion).toBe(1);
    respond(save, detail({ latestVersion: 2, versions: [{ version: 2, name: 'x', startDate: SNAP.startDate, endDate: SNAP.endDate, createdAt: '', publishedAt: null }, ...detail().versions] }));
    const p2 = await screen.findByRole('button', { name: 'Publicar versión 2' });
    await user.click(p2);
    const dialog = await screen.findByRole('dialog');
    expect(dialog.textContent).toContain('Alumna Bea podrá consultarla desde el 01/12/2026');
    await user.click(within(dialog).getByRole('button', { name: 'Publicar' }));
    const pub = http.expectOne('/api/v1/teacher/plans/p-1/publication');
    expect(pub.request.body).toEqual({ version: 2, acknowledgeWarnings: false });
    respond(pub, detail({ latestVersion: 2, publishedVersion: 2, status: 'PUBLISHED' }));
    expect(await screen.findByRole('button', { name: 'Versión 2 publicada' })).toBeTruthy();
    expect(screen.getByText('Publicada', { selector: '.status' })).toBeTruthy();
  });

  it('cancelar la confirmación no publica', async () => {
    const { user, http } = await existing();
    await user.click(screen.getByRole('button', { name: 'Publicar versión 1' }));
    await user.click(within(await screen.findByRole('dialog')).getByRole('button', { name: 'Cancelar' }));
    http.expectNone('/api/v1/teacher/plans/p-1/publication');
  });

  it('con advertencia de vigencia la avisa en la confirmación y publica reconociéndola', async () => {
    const { user, http } = await existing(detail({ warnings: ['structure_exceeds_validity'] }));
    await user.click(screen.getByRole('button', { name: 'Publicar versión 1' }));
    const dialog = await screen.findByRole('dialog');
    expect(dialog.textContent).toContain('no caben en su vigencia');
    await user.click(within(dialog).getByRole('button', { name: 'Publicar' }));
    expect(http.expectOne('/api/v1/teacher/plans/p-1/publication').request.body).toEqual({ version: 1, acknowledgeWarnings: true });
  });

  it('un conflicto de versión (otra pestaña) se explica y no se da por guardado', async () => {
    const { user, http } = await existing();
    await user.type(screen.getByLabelText(/Descripción/), 'x');
    await user.click(screen.getByRole('button', { name: 'Guardar borrador' }));
    respondProblem(http.expectOne('/api/v1/teacher/plans/p-1/draft'), 409, 'plan_version_conflict');
    expect((await screen.findByRole('alert')).textContent).toContain('otra pestaña');
    expect(screen.queryByText(/Borrador guardado/)).toBeNull();
  });

  it('reordena y quita sesiones; la vista previa refleja el formulario', async () => {
    const { user } = await existing();
    await user.click(screen.getByRole('button', { name: 'Bajar sesión 1' }));
    const labels = screen.getAllByLabelText(/Nombre o día de la sesión/) as HTMLInputElement[];
    expect(labels.map((l) => l.value)).toEqual(['Día 2 — Core', 'Día 1 — Piernas']);
    await user.click(screen.getByRole('button', { name: 'Vista previa' }));
    const preview = screen.getByRole('region', { name: /Vista previa/ });
    expect(within(preview).getAllByRole('heading', { level: 3 })[0].textContent).toContain('Día 2 — Core');
    await user.click(screen.getByRole('button', { name: 'Quitar sesión 1' }));
    expect(screen.getAllByLabelText(/Nombre o día de la sesión/).length).toBe(1);
  });

  it('una planificación ajena o inexistente (404) se muestra como no disponible', async () => {
    const h = await mount(PlanEditorPage, { session: TEACHER, inputs: { planId: 'ajena' } });
    respond(h.http.expectOne((r) => r.url === '/api/v1/teacher/exercises'), CATALOG);
    respondProblem(await vi.waitFor(() => h.http.expectOne('/api/v1/teacher/plans/ajena')), 404, 'not_found');
    expect(await screen.findByText('Esta planificación no está disponible.')).toBeTruthy();
    expect(screen.queryByRole('button', { name: 'Guardar borrador' })).toBeNull();
  });
});

describe('pantallas del alumno', () => {
  it('lista las planificaciones disponibles con vigencia y profesor', async () => {
    const { http } = await mount(StudentPlansPage, { session: STUDENT });
    respond(http.expectOne('/api/v1/student/plans'), [{ id: 'p-1', name: 'Fuerza diciembre', description: null, startDate: '2026-12-01', endDate: '2026-12-31', teacherDisplayName: 'Profe Ana', version: 2 }]);
    const link = await screen.findByRole('link', { name: /Fuerza diciembre/ });
    expect(link.getAttribute('href')).toBe('/app/student/plans/p-1');
    expect(link.textContent).toContain('Del 01/12/2026 al 31/12/2026');
    expect(link.textContent).toContain('Con Profe Ana');
  });

  it('sin planificaciones explica cuándo aparecerán', async () => {
    const { http } = await mount(StudentPlansPage, { session: STUDENT });
    respond(http.expectOne('/api/v1/student/plans'), []);
    expect(await screen.findByText(/a partir de su fecha de inicio/)).toBeTruthy();
  });

  it('muestra la planificación con sus sesiones y ejercicios; si no es visible, «no disponible»', async () => {
    const { http } = await mount(StudentPlanPage, { session: STUDENT, inputs: { planId: 'p-1' } });
    respond(http.expectOne('/api/v1/student/plans/p-1'), { id: 'p-1', teacherDisplayName: 'Profe Ana', version: 2, content: SNAP });
    expect(await screen.findByRole('heading', { level: 1, name: 'Fuerza diciembre' })).toBeTruthy();
    expect(screen.getByText('Preparada por Profe Ana')).toBeTruthy();
    expect(screen.getByText('4 series × 8 repeticiones · 60 kg')).toBeTruthy();
    expect(screen.queryAllByRole('heading', { name: 'Fuerza diciembre' }).length).toBe(1);
    expect(screen.getAllByRole('link', { name: /Ver tutorial de/ })).toHaveLength(1);

    const other = await mount(StudentPlanPage, { session: STUDENT, inputs: { planId: 'borrador' } });
    respondProblem(other.http.expectOne('/api/v1/student/plans/borrador'), 404, 'not_found');
    expect(await screen.findByRole('heading', { name: 'Planificación no disponible' })).toBeTruthy();
  });
});

describe('TeacherHomePage', () => {
  it('resume alumnos y planificaciones con enlaces a las recientes', async () => {
    const { http } = await mount(TeacherHomePage, { session: TEACHER });
    respond(http.expectOne('/api/v1/teacher/overview'), { activeStudents: 2, publishedPlans: 1, plansWithDrafts: 1,
      recentPlans: [{ id: 'p-1', linkId: 'l-1', studentDisplayName: 'Alumna Bea', name: 'Fuerza diciembre', startDate: '2026-12-01', endDate: '2026-12-31', latestVersion: 3, publishedVersion: 2, status: 'PUBLISHED_WITH_CHANGES', updatedAt: '' }] });
    const stats = await screen.findByRole('list', { name: 'Resumen' });
    expect(stats.textContent).toContain('2 alumnos vinculados');
    expect(stats.textContent).toContain('1 planificación publicada');
    expect(screen.getByRole('link', { name: 'Fuerza diciembre' }).getAttribute('href')).toBe('/app/teacher/plans/p-1');
    expect(screen.getByText('Publicada · cambios sin publicar')).toBeTruthy();
  });
});
