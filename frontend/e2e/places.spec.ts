import { expect, test } from '@playwright/test';
import { expectNoAxeViolations } from './a11y-support';
import { confirmDialog, email, freshPage, invite, newStudentAccepts, teacher } from './support';

/**
 * P0 #4: el alumno registra sus lugares e inventario; los profesores con vinculación vigente solo consultan (P-02, P-03);
 * otro profesor no accede; al terminar la vinculación el acceso se pierde de inmediato (D-030).
 */
test('lugares: el alumno crea, edita y archiva; su profesor los consulta sin editar; otro profesor no; fin del vínculo revoca el acceso', async ({ page, browser }, info) => {
  const alu = email(info, 'lug-alu');
  await teacher(page, email(info, 'lug-prof'), 'Laura Lugares');
  const link = await invite(page, alu);
  const s = await freshPage(browser, info);
  await newStudentAccepts(s, link, 'Tomás Lugares');

  // Alumno: sin lugares, crea uno con inventario y equipamiento adicional, y otro vacío.
  await s.goto('/app/student/places');
  await expect(s.getByRole('heading', { name: 'Mis lugares' })).toBeVisible();
  await expect(s.getByText('Todavía no registraste ningún lugar.')).toBeVisible();
  await s.getByRole('link', { name: 'Añadir lugar' }).click();
  await expect(s.getByRole('heading', { name: 'Nuevo lugar' })).toBeVisible();
  await s.getByRole('textbox', { name: /Nombre del lugar/ }).fill('Gimnasio del barrio');
  await s.locator('summary', { hasText: 'Pesos libres' }).click();
  await s.getByRole('checkbox', { name: 'Mancuernas' }).check();
  await s.getByRole('checkbox', { name: 'Kettlebells' }).check();
  await s.locator('summary', { hasText: 'Estructuras y bancos' }).click();
  await s.getByRole('checkbox', { name: 'Rack o jaula de potencia' }).check();
  await s.getByRole('textbox', { name: 'Elemento adicional' }).fill('Barra hexagonal');
  await s.getByRole('button', { name: 'Añadir', exact: true }).click();
  await expectNoAxeViolations(s, info, 'formulario-de-lugar');
  await s.getByRole('button', { name: 'Guardar lugar' }).click();
  await expect(s.getByRole('link', { name: 'Gimnasio del barrio' })).toBeVisible();
  await expect(s.getByText('Gimnasio · 4 elementos')).toBeVisible();
  await s.getByRole('link', { name: 'Añadir lugar' }).click();
  await s.getByRole('textbox', { name: /Nombre del lugar/ }).fill('Casa');
  await s.getByRole('radio', { name: 'Domicilio' }).check();
  await s.getByRole('button', { name: 'Guardar lugar' }).click();
  await expect(s.getByText('Domicilio · Sin equipamiento registrado')).toBeVisible();
  await expectNoAxeViolations(s, info, 'mis-lugares');

  // Nombre repetido entre lugares activos: error en español, sin crear nada.
  await s.getByRole('link', { name: 'Añadir lugar' }).click();
  await s.getByRole('textbox', { name: /Nombre del lugar/ }).fill('casa');
  await s.getByRole('button', { name: 'Guardar lugar' }).click();
  await expect(s.getByRole('alert')).toContainText('Ya tienes un lugar activo con ese nombre');
  await s.getByRole('link', { name: 'Cancelar' }).click();

  // Profesor: consulta de solo lectura en el detalle del alumno.
  await page.goto('/app/teacher/students');
  await page.getByRole('link', { name: 'Tomás Lugares' }).click();
  await expect(page).toHaveURL(/\/app\/teacher\/students\/[0-9a-f-]{36}$/);
  const linkUrl = page.url();
  const places = page.getByRole('list', { name: 'Lugares de Tomás Lugares' });
  await expect(places.getByRole('heading', { name: 'Gimnasio del barrio' })).toBeVisible();
  await expect(places).toContainText('Mancuernas');
  await expect(places).toContainText('Rack o jaula de potencia');
  await expect(places).toContainText('Barra hexagonal');
  await expect(places.getByRole('button')).toHaveCount(0);
  await expect(places.getByRole('checkbox')).toHaveCount(0);
  await expectNoAxeViolations(page, info, 'lugares-del-alumno-profesor');

  // El alumno edita (los cambios se aplican de inmediato) y archiva «Casa».
  await s.getByRole('link', { name: 'Gimnasio del barrio' }).click();
  await expect(s.getByRole('heading', { name: 'Editar lugar' })).toBeVisible();
  await s.getByRole('checkbox', { name: 'Kettlebells' }).uncheck();
  await s.getByRole('button', { name: 'Guardar cambios' }).click();
  await expect(s.getByText('Gimnasio · 3 elementos')).toBeVisible();
  await s.getByRole('link', { name: 'Casa' }).click();
  await s.getByRole('button', { name: 'Archivar lugar' }).click();
  await confirmDialog(s, 'Archivar');
  await expect(s.getByRole('link', { name: 'Casa' })).toHaveCount(0);
  await s.getByRole('checkbox', { name: 'Mostrar lugares archivados' }).check();
  await expect(s.getByRole('link', { name: 'Casa' })).toBeVisible();
  await page.reload();
  await expect(places.getByRole('heading', { name: 'Gimnasio del barrio' })).toBeVisible();
  await expect(places.getByRole('heading', { name: 'Casa' })).toHaveCount(0);
  await expect(places).not.toContainText('Kettlebells');

  // Otro profesor no accede a la vinculación ni a sus lugares.
  const other = await freshPage(browser, info);
  await teacher(other, email(info, 'lug-otro'), 'Otro Profe');
  const apiPath = new URL(linkUrl).pathname.replace('/app/teacher/students/', '/api/v1/teacher/students/') + '/places';
  expect((await page.request.get(apiPath)).headers()['content-type']).toContain('application/json');
  expect((await other.request.get(apiPath)).status()).toBe(404);
  await other.goto(new URL(linkUrl).pathname);
  await expect(other.getByRole('heading', { name: 'Vinculación no disponible' })).toBeVisible();

  // El alumno finaliza la vinculación: el profesor pierde el acceso de inmediato.
  expect((await page.request.get(apiPath)).status()).toBe(200);
  await s.goto('/app/student/teachers');
  await s.getByRole('button', { name: 'Finalizar vinculación con Laura Lugares' }).click();
  await confirmDialog(s, 'Finalizar vinculación');
  await expect(s.getByText('Todavía no estás vinculado con ningún profesor.')).toBeVisible();
  expect((await page.request.get(apiPath)).status()).toBe(404);
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Vinculación no disponible' })).toBeVisible();
  // El alumno conserva sus lugares.
  await s.goto('/app/student/places');
  await expect(s.getByRole('link', { name: 'Gimnasio del barrio' })).toBeVisible();
});
