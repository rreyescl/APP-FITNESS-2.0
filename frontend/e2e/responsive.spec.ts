import { expect, test } from '@playwright/test';
import { expectNoHorizontalScroll } from './a11y-support';
import { email, freshPage, invite, newStudentAccepts, teacher } from './support';

/** Responsive en un dispositivo móvil real (WebKit, iPhone 13): el alumno usa la aplicación desde el teléfono. */
test('alumno en móvil (WebKit): aceptar invitación, ver profesores y finalizar, sin desplazamiento horizontal', async ({ page, browser }, info) => {
  await teacher(page, email(info, 'mob-prof'), 'Profe Móvil');
  const link = await invite(page, email(info, 'mob-alu'));
  await expectNoHorizontalScroll(page, 'invitaciones en móvil');
  const s = await freshPage(browser, info);
  await newStudentAccepts(s, link, 'Alumna Móvil');
  await expectNoHorizontalScroll(s, 'invitación aceptada');
  await s.goto('/app/student/teachers');
  await expect(s.getByText('Profe Móvil')).toBeVisible();
  await expectNoHorizontalScroll(s, 'mis profesores');
  const end = s.getByRole('button', { name: 'Finalizar vinculación con Profe Móvil' });
  const box = await end.boundingBox();
  expect(box!.height, 'botón táctil de al menos 40 px').toBeGreaterThanOrEqual(40);
  await info.attach('alumno-movil-webkit.png', { body: await s.screenshot({ fullPage: true }), contentType: 'image/png' });
  await end.tap();
  await s.getByRole('dialog').getByRole('button', { name: 'Finalizar vinculación' }).tap();
  await expect(s.getByText(/Todavía no estás vinculado/)).toBeVisible();
  await s.context().close();
});
