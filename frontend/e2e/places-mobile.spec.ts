import { expect, test } from '@playwright/test';
import { expectNoHorizontalScroll } from './a11y-support';
import { email, freshPage, invite, newStudentAccepts, teacher } from './support';

/** El alumno registra un lugar desde el teléfono (WebKit, iPhone 13): sin desplazamiento horizontal y con objetivos táctiles suficientes. */
test('alumno en móvil: registra un lugar con inventario sin desplazamiento horizontal', async ({ browser }, info) => {
  const desk = await browser.newContext({ baseURL: info.project.use.baseURL, viewport: { width: 1440, height: 900 }, locale: 'es-ES' });
  const page = await desk.newPage();
  const alu = email(info, 'mob-lug-alu');
  await teacher(page, email(info, 'mob-lug-prof'), 'Laura Móvil');
  const link = await invite(page, alu);
  const s = await freshPage(browser, info);
  await newStudentAccepts(s, link, 'Tomás Móvil');
  await s.goto('/app/student/places');
  await expectNoHorizontalScroll(s, 'mis lugares en móvil');
  await s.getByRole('link', { name: 'Añadir lugar' }).tap();
  await s.getByRole('textbox', { name: /Nombre del lugar/ }).fill('Gimnasio Madrid');
  const summary = s.locator('summary', { hasText: 'Equipamiento cardiovascular' });
  expect((await summary.boundingBox())!.height).toBeGreaterThanOrEqual(44);
  await summary.tap();
  await s.getByRole('checkbox', { name: 'Cinta de correr' }).check();
  await s.getByRole('textbox', { name: 'Elemento adicional' }).fill('Esterilla de yoga con un nombre bastante largo');
  await s.getByRole('button', { name: 'Añadir', exact: true }).tap();
  await expectNoHorizontalScroll(s, 'formulario de lugar en móvil');
  await s.getByRole('button', { name: 'Guardar lugar' }).tap();
  await expect(s.getByRole('link', { name: 'Gimnasio Madrid' })).toBeVisible();
  await expect(s.getByText('Gimnasio · 2 elementos')).toBeVisible();
  await expectNoHorizontalScroll(s, 'lista de lugares en móvil');
});
