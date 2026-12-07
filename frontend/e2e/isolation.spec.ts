import { expect, test } from '@playwright/test';
import { email, freshPage, invite, newStudentAccepts, teacher } from './support';

test('aislamiento entre profesores: ni la interfaz ni la API dejan ver o modificar lo de otro profesor', async ({ page, browser }, info) => {
  const a = email(info, 'iso-a');
  const b = email(info, 'iso-b');
  await teacher(page, a, 'Profe Ana Iso');
  const link = await invite(page, email(info, 'iso-alu'));
  const pending = email(info, 'iso-pend');
  await invite(page, pending);
  const s = await freshPage(browser, info);
  await newStudentAccepts(s, link, 'Alumno de Ana');
  await page.goto('/app/teacher/students');
  await page.getByRole('link', { name: 'Alumno de Ana' }).click();
  await expect(page).toHaveURL(/\/app\/teacher\/students\/[0-9a-f-]{36}$/);
  await expect(page.getByRole('heading', { name: 'Alumno de Ana' })).toBeVisible();
  const detail = new URL(page.url()).pathname;
  const linkId = detail.split('/').pop()!;
  const invitationId = await page.evaluate(async (p) => {
    const r = await fetch('/api/v1/teacher/invitations');
    return ((await r.json()) as { id: string; email: string }[]).find((i) => i.email === p)!.id;
  }, pending);

  const pb = await freshPage(browser, info);
  await teacher(pb, b, 'Profe Beto Iso');
  await pb.goto('/app/teacher/students');
  await expect(pb.getByText('Todavía no tienes alumnos vinculados.')).toBeVisible();
  await expect(pb.getByText('Alumno de Ana')).toHaveCount(0);
  await pb.goto('/app/teacher/invitations');
  await expect(pb.getByText(pending)).toHaveCount(0);
  // URL directa a la vinculación de Ana.
  await pb.goto(detail);
  await expect(pb.getByRole('heading', { name: 'Vinculación no disponible' })).toBeVisible();
  await expect(pb.getByText('Alumno de Ana')).toHaveCount(0);
  // API directa con la sesión de Beto: misma respuesta que un recurso inexistente; nada cambia.
  const results = await pb.evaluate(async ({ linkId, invitationId }) => {
    const xsrf = document.cookie.split('; ').find((c) => c.startsWith('XSRF-TOKEN='))?.split('=')[1] ?? '';
    const call = async (m: string, u: string) => {
      const r = await fetch(u, { method: m, headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': xsrf }, body: m === 'POST' ? '{}' : undefined });
      return { status: r.status, code: ((await r.json().catch(() => ({}))) as { code?: string }).code };
    };
    return {
      read: await call('GET', `/api/v1/teacher/students/${linkId}`),
      end: await call('POST', `/api/v1/teacher/students/${linkId}/termination`),
      cancel: await call('POST', `/api/v1/teacher/invitations/${invitationId}/cancellation`),
      missing: await call('GET', `/api/v1/teacher/students/${crypto.randomUUID()}`),
      asStudent: await call('GET', '/api/v1/student/teachers'),
    };
  }, { linkId, invitationId });
  for (const r of [results.read, results.end, results.cancel, results.asStudent]) expect(r).toEqual(results.missing);
  expect(results.missing).toEqual({ status: 404, code: 'not_found' });
  // Para Ana todo sigue igual.
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Alumno de Ana' })).toBeVisible();
  await page.goto('/app/teacher/invitations');
  await expect(page.getByRole('row', { name: new RegExp(pending) })).toContainText('Pendiente');
  // El alumno no entra al contexto de profesor.
  await s.goto('/app/teacher/students');
  await expect(s.getByRole('heading', { name: 'Sección no disponible' })).toBeVisible();
  await s.context().close();
  await pb.context().close();
});
