import { expect, test } from '@playwright/test';
import { email, teacher } from './support';

/** ENV-04 / ENV-05 en navegador real a través de Caddy: cookies seguras, CSRF, cabeceras y origen único. */
test('HTTPS: cookies de sesión seguras y no legibles por la página, CSRF y cabeceras de seguridad', async ({ page }, info) => {
  expect(new URL(info.project.use.baseURL!).protocol).toBe('https:');
  await teacher(page, email(info, 'https'), 'Profe HTTPS');

  const cookies = await page.context().cookies();
  const session = cookies.find((c) => c.name === 'SESSION');
  const xsrf = cookies.find((c) => c.name === 'XSRF-TOKEN');
  expect(session).toMatchObject({ httpOnly: true, secure: true, sameSite: 'Lax', path: '/' });
  expect(xsrf).toMatchObject({ httpOnly: false, secure: true });
  // La página no puede leer la cookie de sesión.
  expect(await page.evaluate(() => document.cookie)).not.toContain('SESSION=');
  // Nada sensible en el almacenamiento del navegador.
  expect(await page.evaluate(() => localStorage.length + sessionStorage.length)).toBe(0);

  // Una solicitud que cambia datos sin la cabecera anti-CSRF se rechaza aun con la cookie de sesión.
  const noCsrf = await page.evaluate(async () => (await fetch('/api/v1/me/teacher-profile', {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: '{"acceptTerms":true}' })).status);
  expect(noCsrf).toBe(403);

  // Cabeceras del frontend servido por Caddy y de la API.
  const front = await page.request.get('/');
  expect(front.headers()['content-security-policy']).toContain("script-src 'self'");
  expect(front.headers()['strict-transport-security']).toBeTruthy();
  expect(front.headers()['x-frame-options']).toBe('DENY');
  const api = await page.request.get('/api/v1/me');
  expect(api.status()).toBe(200);
  expect(api.headers()['strict-transport-security']).toBeTruthy();
  expect((await page.request.get('/v3/api-docs')).status()).toBe(404);
});

test('HTTPS: un correo de verificación lleva al mismo origen HTTPS', async ({ page }, info) => {
  const me = email(info, 'https-link');
  await teacher(page, me, 'Profe Origen');
  expect(page.url().startsWith(info.project.use.baseURL!)).toBe(true);
});
