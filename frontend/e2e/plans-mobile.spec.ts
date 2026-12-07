import { expect, test } from '@playwright/test';
import { expectNoHorizontalScroll } from './a11y-support';
import { DEMO_SESSIONS, fillPlan, publish, saveDraft } from './plan-support';
import { email, freshPage, invite, newStudentAccepts, teacher } from './support';

/** El alumno consulta su planificación desde el teléfono (WebKit, iPhone 13). El profesor la prepara en escritorio. */
test('alumno en móvil: ve la planificación publicada con sesiones y ejercicios, sin desplazamiento horizontal', async ({ browser }, info) => {
  const desk = await browser.newContext({ baseURL: info.project.use.baseURL, viewport: { width: 1440, height: 900 }, locale: 'es-ES' });
  const page = await desk.newPage();
  const alu = email(info, 'mob-plan-alu');
  await teacher(page, email(info, 'mob-plan-prof'), 'Laura Móvil');
  const link = await invite(page, alu);
  const s = await freshPage(browser, info);
  await newStudentAccepts(s, link, 'Tomás Móvil');
  await page.goto('/app/teacher/students');
  await page.getByRole('link', { name: 'Tomás Móvil' }).click();
  await page.getByRole('link', { name: 'Nueva planificación' }).click();
  await fillPlan(page, 'Plan para el teléfono', DEMO_SESSIONS);
  await saveDraft(page, 1);
  await publish(page, 1);

  await s.goto('/app');
  await expect(s.getByRole('heading', { name: 'Mis planificaciones' })).toBeVisible();
  await expectNoHorizontalScroll(s, 'lista de planificaciones en móvil');
  await s.getByRole('link', { name: /Plan para el teléfono/ }).tap();
  await expect(s.getByRole('heading', { level: 1, name: 'Plan para el teléfono' })).toBeVisible();
  await expect(s.getByText('3 series × 45 s')).toBeVisible();
  const tutorial = s.getByRole('link', { name: /Ver tutorial de back squat/ });
  await expect(tutorial).toBeVisible();
  const box = await tutorial.boundingBox();
  expect(box!.height, 'botón táctil de al menos 44 px').toBeGreaterThanOrEqual(44);
  await expectNoHorizontalScroll(s, 'detalle de planificación en móvil');
  await info.attach('alumno-planificacion-movil.png', { body: await s.screenshot({ fullPage: true }), contentType: 'image/png' });
  await s.context().close();
  await desk.close();
});
