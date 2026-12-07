import { expect, test } from '@playwright/test';
import { DEMO_SESSIONS, fillPlan, publish, saveDraft } from './plan-support';
import { email, freshPage, invite, login, logout, newStudentAccepts, teacher } from './support';
import { PASSWORD } from './support';

test('demo: el profesor crea, guarda y publica una planificación; el alumno la consulta; una nueva versión conserva la anterior; nadie más accede', async ({ page, browser }, info) => {
  const prof = email(info, 'plan-prof');
  const alu = email(info, 'plan-alu');
  // 1-2. Profesor con un alumno vinculado.
  await teacher(page, prof, 'Laura Demo');
  const link = await invite(page, alu);
  const s = await freshPage(browser, info);
  await newStudentAccepts(s, link, 'Tomás Demo');
  await page.getByRole('link', { name: 'Alumnos' }).click();
  await page.getByRole('link', { name: 'Tomás Demo' }).click();
  await expect(page.getByRole('heading', { name: 'Tomás Demo' })).toBeVisible();
  await expect(page.getByText('Todavía no hay planificaciones para Tomás Demo.')).toBeVisible();

  // 3-5. Crear la planificación con tres sesiones y varios ejercicios, guardar el borrador.
  await page.getByRole('link', { name: 'Nueva planificación' }).click();
  await expect(page.getByRole('heading', { name: 'Nueva planificación' })).toBeVisible();
  await fillPlan(page, 'Fuerza demo', DEMO_SESSIONS);
  await page.getByRole('button', { name: 'Vista previa' }).click();
  const preview = page.getByRole('region', { name: /Vista previa/ });
  await expect(preview).toContainText('4 series × 8 repeticiones · 50 kg');
  await expect(preview).toContainText('3 series × 45 s');
  // Tutoriales: el profesor los ve en el editor y en la vista previa; un ejercicio sin tutorial no muestra enlace.
  await expect(page.getByRole('link', { name: 'Ver tutorial de back squat en YouTube (se abre en una pestaña nueva)' }).first()).toHaveAttribute('href', /^https:\/\/www\.youtube\.com\//);
  await expect(page.getByText('Este ejercicio no tiene tutorial.')).toHaveCount(1);
  await expect(preview.getByRole('link', { name: /Ver tutorial de/ })).toHaveCount(5);
  await expect(preview.getByRole('link', { name: /Ver tutorial de side plank rotation/ })).toHaveCount(0);
  await saveDraft(page, 1);
  await expect(page).toHaveURL(/\/app\/teacher\/plans\/[0-9a-f-]{36}$/);
  await expect(page.locator('.status')).toHaveText('Borrador');
  const planUrl = new URL(page.url()).pathname;
  const planId = planUrl.split('/').pop()!;

  // 6. El alumno no ve el borrador, ni en la lista ni por su dirección.
  await s.goto('/app/student/plans');
  await expect(s.getByText('Todavía no tienes planificaciones disponibles.')).toBeVisible();
  await s.goto(`/app/student/plans/${planId}`);
  await expect(s.getByRole('heading', { name: 'Planificación no disponible' })).toBeVisible();

  // 7. Publicar explícitamente.
  await publish(page, 1);
  await expect(page.locator('.status')).toHaveText('Publicada');

  // 8-10. El profesor cierra sesión; el alumno inicia sesión y consulta la planificación.
  await logout(page);
  await logout(s);
  await login(s, alu, PASSWORD);
  await expect(s.getByRole('heading', { name: 'Mis planificaciones' })).toBeVisible();
  await s.getByRole('link', { name: /Fuerza demo/ }).click();
  await expect(s.getByRole('heading', { level: 1, name: 'Fuerza demo' })).toBeVisible();
  await expect(s.getByText('Preparada por Laura Demo')).toBeVisible();
  // «Ver tutorial»: enlace a YouTube en pestaña nueva, solo en los ejercicios que lo tienen (no se abre: sin tráfico a YouTube).
  const tutorials = s.getByRole('link', { name: /^Ver tutorial de .* en YouTube/ });
  await expect(tutorials).toHaveCount(5);
  for (const a of await tutorials.all()) {
    await expect(a).toHaveAttribute('target', '_blank');
    await expect(a).toHaveAttribute('rel', 'noopener noreferrer');
    await expect(a).toHaveAttribute('href', /^https:\/\/www\.youtube\.com\/(shorts\/|watch\?v=)/);
    await expect(a).toContainText('Ver tutorial');
  }
  await expect(s.getByRole('link', { name: /Ver tutorial de side plank rotation/ })).toHaveCount(0);
  for (const label of ['Día 1 — Piernas', 'Día 2 — Empuje', 'Día 3 — Core']) {
    await expect(s.getByRole('heading', { level: 3, name: new RegExp(label) })).toBeVisible();
  }
  for (const text of ['back squat', '4 series × 8 repeticiones · 50 kg', 'Baja controlado', '3 series × 45 s', 'side plank rotation']) {
    await expect(s.getByText(text, { exact: true }).first()).toBeVisible();
  }

  // 11-12. El profesor modifica: queda en borrador (el alumno sigue viendo la versión 1) y publica la versión 2.
  await login(page, prof);
  await page.goto(planUrl);
  const firstLoad = page.getByRole('group', { name: 'Ejercicio 1 de la sesión 1', exact: true }).getByLabel('Carga en kg (opcional)');
  await firstLoad.fill('55');
  await saveDraft(page, 2);
  await expect(page.locator('.status')).toHaveText('Publicada · cambios sin publicar');
  await s.reload();
  await expect(s.getByText('4 series × 8 repeticiones · 50 kg')).toBeVisible();
  await publish(page, 2);
  await s.reload();
  await expect(s.getByText('4 series × 8 repeticiones · 55 kg')).toBeVisible();

  // 13. La versión anterior se conserva en el historial, intacta.
  const history = page.getByRole('region', { name: 'Historial de versiones' }).or(page.locator('section', { has: page.getByRole('heading', { name: 'Historial de versiones' }) }));
  await expect(history).toContainText('Versión 2');
  await expect(history).toContainText('Versión 1');
  await page.getByRole('link', { name: 'Versión 1' }).click();
  await expect(page.getByRole('heading', { name: 'Versión 1' })).toBeVisible();
  await expect(page.getByText('4 series × 8 repeticiones · 50 kg')).toBeVisible();

  // 14. Otro profesor y otro alumno no acceden: misma respuesta que algo inexistente.
  const other = await freshPage(browser, info);
  await teacher(other, email(info, 'plan-otro'), 'Otro Profe');
  await other.goto(planUrl);
  await expect(other.getByText('Esta planificación no está disponible.')).toBeVisible();
  const otherLink = await invite(other, email(info, 'plan-otro-alu'));
  const os = await freshPage(browser, info);
  await newStudentAccepts(os, otherLink, 'Otra Alumna');
  await os.goto(`/app/student/plans/${planId}`);
  await expect(os.getByRole('heading', { name: 'Planificación no disponible' })).toBeVisible();
  await os.goto('/app/student/plans');
  await expect(os.getByText('Todavía no tienes planificaciones disponibles.')).toBeVisible();
  const api = await other.evaluate(async (id) => {
    const xsrf = document.cookie.split('; ').find((c) => c.startsWith('XSRF-TOKEN='))?.split('=')[1] ?? '';
    const h = { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': xsrf };
    return [
      (await fetch(`/api/v1/teacher/plans/${id}`)).status,
      (await fetch(`/api/v1/teacher/plans/${id}/versions/1`)).status,
      (await fetch(`/api/v1/teacher/plans/${id}/publication`, { method: 'POST', headers: h, body: '{"version":2,"acknowledgeWarnings":true}' })).status,
      (await fetch(`/api/v1/student/plans/${id}`)).status,
    ];
  }, planId);
  expect(api).toEqual([404, 404, 404, 404]);
  for (const p of [s, other, os]) await p.context().close();
});
