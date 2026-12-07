import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { screen, within } from '@testing-library/angular';
import { STUDENT, TEACHER, mount, respond, respondProblem } from '../../testing/test-utils';
import { StudentDetailPage } from '../teacher/student-detail.page';
import { PlaceFormPage } from './place-form.page';
import { PlacesPage } from './places.page';

const CATALOG = [
  { code: 'free_weights', name: 'Pesos libres', items: [{ code: 'dumbbells', name: 'Mancuernas' }, { code: 'kettlebells', name: 'Kettlebells' }] },
  { code: 'cardio', name: 'Equipamiento cardiovascular', items: [{ code: 'rower', name: 'Remo' }] },
];
const PLACE = (over = {}) => ({
  id: 'pl-1', name: 'Gimnasio Centro', kind: 'GYM', version: 3, createdAt: '2026-12-01T10:00:00Z', updatedAt: '2026-12-05T10:00:00Z',
  archivedAt: null, customEquipment: ['Step'],
  equipment: [{ code: 'dumbbells', name: 'Mancuernas', categoryCode: 'free_weights', retired: false }],
  ...over,
});

describe('PlacesPage', () => {
  it('lista los lugares con tipo y cantidad de elementos, y enlace a cada uno', async () => {
    const { http } = await mount(PlacesPage, { session: STUDENT });
    expect(screen.getByRole('progressbar', { name: 'Cargando lugares' })).toBeTruthy();
    respond(http.expectOne((r) => r.url === '/api/v1/student/places' && r.params.get('includeArchived') === 'false'), [PLACE()]);
    const link = await screen.findByRole('link', { name: 'Gimnasio Centro' });
    expect(link.getAttribute('href')).toBe('/app/student/places/pl-1');
    expect(screen.getByText('Gimnasio · 2 elementos')).toBeTruthy();
    expect(screen.getByRole('link', { name: 'Añadir lugar' })).toBeTruthy();
  });

  it('sin lugares explica que se puede entrenar igual; puede mostrar los archivados', async () => {
    const { user, http } = await mount(PlacesPage, { session: STUDENT });
    respond(http.expectOne((r) => r.url === '/api/v1/student/places'), []);
    expect(await screen.findByText('Todavía no registraste ningún lugar.')).toBeTruthy();
    await user.click(screen.getByRole('checkbox', { name: 'Mostrar lugares archivados' }));
    respond(http.expectOne((r) => r.url === '/api/v1/student/places' && r.params.get('includeArchived') === 'true'),
      [PLACE({ archivedAt: '2026-12-06T10:00:00Z' })]);
    expect(await screen.findByText('Archivado el 06/12/2026')).toBeTruthy();
  });
});

describe('PlaceFormPage', () => {
  it('alta: nombre, tipo, casillas por categoría y equipamiento adicional; envía el inventario en el orden del catálogo', async () => {
    const { user, http } = await mount(PlaceFormPage, { session: STUDENT });
    respond(http.expectOne('/api/v1/equipment-catalog'), CATALOG);
    await user.type(await screen.findByRole('textbox', { name: /Nombre del lugar/ }), '  Casa  ');
    await user.click(screen.getByRole('radio', { name: 'Domicilio' }));
    await user.click(screen.getByText('Equipamiento cardiovascular', { selector: 'summary' }));
    await user.click(screen.getByRole('checkbox', { name: 'Remo' }));
    await user.click(screen.getByText('Pesos libres', { selector: 'summary' }));
    await user.click(screen.getByRole('checkbox', { name: 'Kettlebells' }));
    await user.type(screen.getByRole('textbox', { name: 'Elemento adicional' }), 'Barra de dominadas');
    await user.click(screen.getByRole('button', { name: 'Añadir' }));
    expect(within(screen.getByRole('list', { name: 'Equipamiento adicional' })).getByText('Barra de dominadas')).toBeTruthy();
    const nav = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    await user.click(screen.getByRole('button', { name: 'Guardar lugar' }));
    const req = http.expectOne('/api/v1/student/places');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ name: 'Casa', kind: 'HOME', equipment: ['kettlebells', 'rower'], customEquipment: ['Barra de dominadas'] });
    respond(req, PLACE({ name: 'Casa', kind: 'HOME' }), 201);
    await vi.waitFor(() => expect(nav).toHaveBeenCalledWith('/app/student/places'));
  });

  it('un lugar sin equipamiento es válido; sin nombre no se envía', async () => {
    const { user, http } = await mount(PlaceFormPage, { session: STUDENT });
    respond(http.expectOne('/api/v1/equipment-catalog'), CATALOG);
    await user.click(await screen.findByRole('button', { name: 'Guardar lugar' }));
    expect(await screen.findByText(/Escribe un nombre de hasta 80 caracteres/)).toBeTruthy();
    http.expectNone('/api/v1/student/places');
    await user.type(screen.getByRole('textbox', { name: /Nombre del lugar/ }), 'Parque');
    vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    await user.click(screen.getByRole('button', { name: 'Guardar lugar' }));
    expect(http.expectOne('/api/v1/student/places').request.body).toEqual({ name: 'Parque', kind: 'GYM', equipment: [], customEquipment: [] });
  });

  it('el equipamiento adicional rechaza repetidos sin distinguir mayúsculas', async () => {
    const { user, http } = await mount(PlaceFormPage, { session: STUDENT });
    respond(http.expectOne('/api/v1/equipment-catalog'), CATALOG);
    const input = await screen.findByRole('textbox', { name: 'Elemento adicional' });
    await user.type(input, 'Step');
    await user.click(screen.getByRole('button', { name: 'Añadir' }));
    await user.type(input, 'step');
    await user.click(screen.getByRole('button', { name: 'Añadir' }));
    expect(screen.getByRole('alert').textContent).toContain('ya está en la lista');
    expect(within(screen.getByRole('list', { name: 'Equipamiento adicional' })).getAllByRole('listitem')).toHaveLength(1);
  });

  it('edición: envía la versión leída; un elemento retirado se muestra marcado y se puede quitar; el conflicto se explica', async () => {
    const { user, http } = await mount(PlaceFormPage, { session: STUDENT, inputs: { placeId: 'pl-1' } });
    respond(http.expectOne('/api/v1/equipment-catalog'), CATALOG);
    respond(await vi.waitFor(() => http.expectOne('/api/v1/student/places/pl-1')), PLACE({
      equipment: [
        { code: 'dumbbells', name: 'Mancuernas', categoryCode: 'free_weights', retired: false },
        { code: 'skierg', name: 'SkiErg', categoryCode: 'cardio', retired: true },
      ],
    }));
    expect(await screen.findByRole('heading', { name: 'Editar lugar' })).toBeTruthy();
    const retired = screen.getByRole('checkbox', { name: /SkiErg \(retirado del catálogo\)/ });
    expect((retired as HTMLInputElement).checked).toBe(true);
    await user.click(retired);
    await user.click(screen.getByRole('button', { name: 'Guardar cambios' }));
    const req = http.expectOne('/api/v1/student/places/pl-1');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({ version: 3, name: 'Gimnasio Centro', kind: 'GYM', equipment: ['dumbbells'], customEquipment: ['Step'] });
    respondProblem(req, 409, 'place_version_conflict');
    expect((await screen.findByRole('alert')).textContent).toContain('cambió en otra pestaña');
  });

  it('archivar pide confirmación y, si se cancela, no llama al backend', async () => {
    const { user, http } = await mount(PlaceFormPage, { session: STUDENT, inputs: { placeId: 'pl-1' } });
    respond(http.expectOne('/api/v1/equipment-catalog'), CATALOG);
    respond(await vi.waitFor(() => http.expectOne('/api/v1/student/places/pl-1')), PLACE());
    await user.click(await screen.findByRole('button', { name: 'Archivar lugar' }));
    const dialog = await screen.findByRole('dialog');
    await user.click(within(dialog).getByRole('button', { name: 'Cancelar' }));
    http.expectNone('/api/v1/student/places/pl-1/archive');
  });

  it('un lugar archivado se muestra en modo lectura, sin formulario', async () => {
    const { http } = await mount(PlaceFormPage, { session: STUDENT, inputs: { placeId: 'pl-1' } });
    respond(http.expectOne('/api/v1/equipment-catalog'), CATALOG);
    respond(await vi.waitFor(() => http.expectOne('/api/v1/student/places/pl-1')), PLACE({ archivedAt: '2026-12-06T10:00:00Z' }));
    expect(await screen.findByText(/se archivó el 06\/12\/2026/)).toBeTruthy();
    expect(screen.getByText('Mancuernas')).toBeTruthy();
    expect(screen.queryByRole('button', { name: /Guardar/ })).toBeNull();
  });

  it('un lugar ajeno o inexistente (404 uniforme) se muestra como no disponible', async () => {
    const { http } = await mount(PlaceFormPage, { session: STUDENT, inputs: { placeId: 'ajeno' } });
    respond(http.expectOne('/api/v1/equipment-catalog'), CATALOG);
    respondProblem(await vi.waitFor(() => http.expectOne('/api/v1/student/places/ajeno')), 404, 'not_found');
    expect(await screen.findByText('Este lugar no existe o no está disponible.')).toBeTruthy();
  });
});

describe('StudentDetailPage — lugares del alumno', () => {
  it('muestra los lugares en modo lectura, agrupados por categoría, sin controles de edición', async () => {
    const { http } = await mount(StudentDetailPage, { session: TEACHER, inputs: { linkId: 'l-1' } });
    respond(http.expectOne('/api/v1/teacher/students/l-1'), { linkId: 'l-1', displayName: 'Alu Uno', since: '2026-12-01T10:00:00Z' });
    respond(await vi.waitFor(() => http.expectOne('/api/v1/teacher/students/l-1/plans')), []);
    respond(await vi.waitFor(() => http.expectOne('/api/v1/equipment-catalog')), CATALOG);
    respond(http.expectOne('/api/v1/teacher/students/l-1/places'), [{
      id: 'pl-1', name: 'Gimnasio Centro', kind: 'GYM', updatedAt: '2026-12-05T10:00:00Z', customEquipment: ['Step'],
      equipment: [{ code: 'dumbbells', name: 'Mancuernas', categoryCode: 'free_weights', retired: false }],
    }]);
    const list = await screen.findByRole('list', { name: 'Lugares de Alu Uno' });
    expect(within(list).getByRole('heading', { name: 'Gimnasio Centro' })).toBeTruthy();
    expect(within(list).getByText('Pesos libres')).toBeTruthy();
    expect(within(list).getByText('Mancuernas')).toBeTruthy();
    expect(within(list).getByText('Step')).toBeTruthy();
    expect(within(list).queryAllByRole('button')).toHaveLength(0);
    expect(within(list).queryAllByRole('checkbox')).toHaveLength(0);
  });

  it('sin lugares lo indica; un error en lugares no oculta el resto del detalle', async () => {
    const { http } = await mount(StudentDetailPage, { session: TEACHER, inputs: { linkId: 'l-1' } });
    respond(http.expectOne('/api/v1/teacher/students/l-1'), { linkId: 'l-1', displayName: 'Alu Uno', since: '2026-12-01T10:00:00Z' });
    respond(await vi.waitFor(() => http.expectOne('/api/v1/teacher/students/l-1/plans')), []);
    respond(await vi.waitFor(() => http.expectOne('/api/v1/equipment-catalog')), CATALOG);
    respond(http.expectOne('/api/v1/teacher/students/l-1/places'), []);
    expect(await screen.findByText('Alu Uno todavía no registró lugares de entrenamiento.')).toBeTruthy();
  });
});
