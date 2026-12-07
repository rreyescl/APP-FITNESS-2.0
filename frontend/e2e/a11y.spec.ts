import { Page, expect, test } from '@playwright/test';
import { expectNoAxeViolations, expectNoHorizontalScroll, expectVisibleFocus } from './a11y-support';
import { RECOVERY_LINK, RESUMED_LINK, VERIFY_LINK, waitForLink } from './mail';
import { PASSWORD, email, freshPage, invite, login, newStudentAccepts, openLink, registerTeacher, teacher } from './support';

test.describe('A11Y-03 / A11Y-04 / A11Y-05 axe (WCAG 2.1 AA, contraste incluido) en navegador real', () => {
  test('pantallas públicas, con y sin errores de formulario', async ({ page }, info) => {
    await page.goto('/login');
    await expectNoAxeViolations(page, info, 'login');
    await page.getByRole('button', { name: 'Iniciar sesión' }).click();
    await expect(page.getByText('Ingresa tu correo electrónico.')).toBeVisible();
    await expectNoAxeViolations(page, info, 'login-errores');
    await page.getByLabel('Correo electrónico').fill(email(info, 'nadie'));
    await page.getByLabel('Contraseña').fill('una-clave-cualquiera');
    await page.getByRole('button', { name: 'Iniciar sesión' }).click();
    await expect(page.getByRole('alert')).toBeVisible();
    await expectNoAxeViolations(page, info, 'login-rechazo');

    await page.goto('/register');
    await expectNoAxeViolations(page, info, 'registro');
    await page.getByRole('button', { name: 'Crear cuenta' }).click();
    await expectNoAxeViolations(page, info, 'registro-errores');

    await page.goto('/forgot-password');
    await expectNoAxeViolations(page, info, 'recuperar');
    await page.goto('/reset-password');
    await expectNoAxeViolations(page, info, 'contraseña-nueva-sin-enlace');
    await page.goto('/verify-email');
    await expectNoAxeViolations(page, info, 'verificar-sin-enlace');
    await page.goto('/accept-invitation');
    await expectNoAxeViolations(page, info, 'invitacion-sin-enlace');
    await page.goto('/no-existe');
    await expectNoAxeViolations(page, info, 'no-encontrada');
  });

  test('verificación normal y reanudada, recuperación con enlace', async ({ page }, info) => {
    const me = email(info, 'a11y-verif');
    await registerTeacher(page, me, 'Profe A11y');
    await expectNoAxeViolations(page, info, 'registro-enviado');
    const first = await waitForLink(me, VERIFY_LINK);
    await openLink(page, first);
    await expect(page.getByRole('button', { name: 'Confirmar correo' })).toBeVisible();
    await expectNoAxeViolations(page, info, 'verificar');
    await page.waitForTimeout(1_100);
    await registerTeacher(page, me, 'Profe A11y');
    await openLink(page, await waitForLink(me, RESUMED_LINK));
    await expect(page.getByLabel(/^Contraseña nueva/)).toBeVisible();
    await expectNoAxeViolations(page, info, 'verificar-reanudada');
    await page.getByRole('button', { name: 'Confirmar y guardar contraseña' }).click();
    await expectNoAxeViolations(page, info, 'verificar-reanudada-errores');
    await page.getByLabel(/^Contraseña nueva/).fill(PASSWORD);
    await page.getByLabel('Repite la contraseña').fill(PASSWORD);
    await page.getByRole('button', { name: 'Confirmar y guardar contraseña' }).click();
    await expect(page.getByText('Tu correo quedó confirmado')).toBeVisible();
    await expectNoAxeViolations(page, info, 'verificado');
    await page.goto('/forgot-password');
    await page.getByLabel('Correo electrónico').fill(me);
    await page.getByRole('button', { name: 'Enviar enlace' }).click();
    await expectNoAxeViolations(page, info, 'recuperar-enviado');
    await openLink(page, await waitForLink(me, RECOVERY_LINK));
    await expectNoAxeViolations(page, info, 'contraseña-nueva');
  });

  test('pantallas de profesor, alumno, invitación, diálogo y selector de contexto', async ({ page, browser }, info) => {
    await teacher(page, email(info, 'a11y-prof'), 'Profe Contraste');
    await expectNoAxeViolations(page, info, 'profesor-sin-alumnos');
    const alu = email(info, 'a11y-alu');
    const link = await invite(page, alu);
    const cancelled = email(info, 'a11y-cancel');
    await invite(page, cancelled);
    await page.getByRole('button', { name: `Cancelar invitación a ${cancelled}` }).click();
    await expect(page.getByRole('dialog')).toBeVisible();
    await expectNoAxeViolations(page, info, 'dialogo-cancelar');
    await page.getByRole('dialog').getByRole('button', { name: 'Cancelar invitación' }).click();
    await expect(page.getByRole('row', { name: new RegExp(cancelled) })).toContainText('Cancelada');
    await page.getByRole('button', { name: `Ver detalle de ${alu}` }).click();
    await expectNoAxeViolations(page, info, 'invitaciones-estados-y-detalle');

    const s = await freshPage(browser, info);
    await openLink(s, link);
    await expectNoAxeViolations(s, info, 'invitacion-publica');
    await s.getByRole('button', { name: 'Crear cuenta' }).click();
    await expectNoAxeViolations(s, info, 'invitacion-alta');
    await newStudentAccepts(s, link, 'Alumna Contraste');
    await expectNoAxeViolations(s, info, 'invitacion-aceptada');
    await s.goto('/app/student/teachers');
    await expect(s.getByText('Profe Contraste')).toBeVisible();
    await expectNoAxeViolations(s, info, 'alumno-profesores');
    await s.goto('/app/teacher/students');
    await expectNoAxeViolations(s, info, 'no-disponible');
    await s.goto('/app/profile');
    await expectNoAxeViolations(s, info, 'perfil-alumno');
    await s.getByRole('link', { name: 'Activar perfil de profesor' }).click();
    await expectNoAxeViolations(s, info, 'activar-profesor');
    await s.getByRole('checkbox', { name: /Acepto las condiciones/ }).check();
    await s.getByRole('button', { name: 'Activar perfil de profesor' }).click();
    await expect(s.getByRole('radiogroup', { name: 'Cambiar de contexto' })).toBeVisible();
    await expectNoAxeViolations(s, info, 'selector-de-contexto');

    await page.goto('/app/teacher/students');
    await page.getByRole('link', { name: 'Alumna Contraste' }).click();
    await expect(page.getByRole('heading', { name: 'Alumna Contraste' })).toBeVisible();
    await expectNoAxeViolations(page, info, 'detalle-vinculacion');
    await page.getByRole('button', { name: 'Finalizar vinculación' }).click();
    await expectNoAxeViolations(page, info, 'dialogo-finalizar');
    await s.context().close();
  });
});

async function tabTo(page: Page, matcher: (label: string) => boolean, max = 30): Promise<void> {
  for (let i = 0; i < max; i++) {
    await page.keyboard.press('Tab');
    const label = await page.evaluate(() => {
      const el = document.activeElement as HTMLElement | null;
      return (el?.getAttribute('aria-label') ?? el?.textContent ?? '').trim();
    });
    if (matcher(label)) return;
  }
  throw new Error('no se alcanzó el elemento con el teclado');
}

test('A11Y-01 / A11Y-02 recorrido completo solo con teclado, con foco visible en cada paso', async ({ page }, info) => {
  const me = email(info, 'teclado');
  await registerTeacher(page, me, 'Profe Teclado');
  await openLink(page, await waitForLink(me, VERIFY_LINK));
  await page.getByLabel('Contraseña de la cuenta').focus();
  await expectVisibleFocus(page);
  await page.keyboard.type(PASSWORD);
  await page.keyboard.press('Enter');
  await expect(page.getByText('Tu correo quedó confirmado')).toBeVisible();

  await page.goto('/login');
  await page.keyboard.press('Tab');
  await expectVisibleFocus(page);
  await page.keyboard.type(me);
  await page.keyboard.press('Tab');
  await expectVisibleFocus(page);
  await page.keyboard.type(PASSWORD);
  await page.keyboard.press('Tab');
  expect(await expectVisibleFocus(page)).toContain('Iniciar sesión');
  await page.keyboard.press('Enter');
  await expect(page.getByRole('heading', { name: 'Hola, Profe Teclado' })).toBeVisible();
  // El foco pasa al título de la pantalla nueva.
  await expect(page.getByRole('heading', { name: 'Hola, Profe Teclado' })).toBeFocused();

  // Saltar al contenido y navegación.
  // Al cargar la página, el primer Tab lleva al enlace para saltar al contenido, que aparece al recibir el foco.
  await page.goto('/app/teacher/students');
  await expect(page.getByRole('heading', { name: 'Mis alumnos' })).toBeVisible();
  await page.keyboard.press('Tab');
  expect(await expectVisibleFocus(page)).toContain('Saltar al contenido');
  expect(await page.getByRole('link', { name: 'Saltar al contenido' }).evaluate((e) => e.getBoundingClientRect().left)).toBeGreaterThanOrEqual(0);
  await tabTo(page, (l) => l === 'Invitaciones');
  await expectVisibleFocus(page);
  await page.keyboard.press('Enter');
  await expect(page.getByRole('heading', { name: 'Invitaciones', exact: true })).toBeFocused();

  // Crear una invitación con teclado.
  const alu = email(info, 'teclado-alu');
  await tabTo(page, (l) => l.startsWith('Correo del alumno') || l === '');
  await page.getByLabel('Correo del alumno').focus();
  await page.keyboard.type(alu);
  await page.keyboard.press('Enter');
  await expect(page.getByText('Enviamos la invitación.')).toBeVisible();
  await expect(page.getByRole('rowheader', { name: alu })).toBeVisible();

  // Detalle y cancelación con teclado; el diálogo atrapa el foco y lo devuelve al cerrar.
  await page.getByRole('button', { name: `Ver detalle de ${alu}` }).focus();
  await expectVisibleFocus(page);
  await page.keyboard.press('Enter');
  await expect(page.getByText('La invitación sigue vigente')).toBeVisible();
  const trigger = page.getByRole('button', { name: `Cancelar invitación a ${alu}` });
  await trigger.focus();
  await expectVisibleFocus(page);
  await page.keyboard.press('Enter');
  const dialog = page.getByRole('dialog');
  await expect(dialog).toBeVisible();
  for (let i = 0; i < 6; i++) {
    await page.keyboard.press('Tab');
    const where = await dialog.evaluate((d) => ({ inside: d.contains(document.activeElement), el: document.activeElement?.outerHTML.slice(0, 120) }));
    expect(where.inside, `foco fuera del diálogo: ${where.el}`).toBe(true);
    await expectVisibleFocus(page);
  }
  await page.keyboard.press('Escape');
  await expect(dialog).toBeHidden();
  await expect(trigger).toBeFocused();
  await page.keyboard.press('Enter');
  await expect(dialog).toBeVisible();
  await dialog.getByRole('button', { name: 'Cancelar invitación' }).focus();
  await page.keyboard.press('Enter');
  await expect(page.getByRole('row').filter({ has: page.getByRole('rowheader', { name: alu }) })).toContainText('Cancelada');

  // Cerrar sesión con teclado.
  await page.getByRole('button', { name: 'Cerrar sesión' }).focus();
  await expectVisibleFocus(page);
  await page.keyboard.press('Enter');
  await expect(page).toHaveURL(/\/login/);
});

test('A11Y-02 el selector de contexto y las casillas se usan con teclado y muestran el foco', async ({ page, browser }, info) => {
  await teacher(page, email(info, 'kb-prof'), 'Profe Selector');
  const link = await invite(page, email(info, 'kb-dual'));
  const d = await freshPage(browser, info);
  await newStudentAccepts(d, link, 'Dual Teclado');
  await d.goto('/app/activate-teacher');
  await d.getByRole('checkbox', { name: /Acepto las condiciones/ }).focus();
  await expectVisibleFocus(d);
  await d.keyboard.press('Space');
  await expect(d.getByRole('checkbox', { name: /Acepto las condiciones/ })).toBeChecked();
  await d.getByRole('button', { name: 'Activar perfil de profesor' }).focus();
  await d.keyboard.press('Enter');
  const group = d.getByRole('radiogroup', { name: 'Cambiar de contexto' });
  await expect(group).toBeVisible();
  await group.getByRole('radio', { name: 'Profesor' }).focus();
  await expectVisibleFocus(d);
  await d.keyboard.press('ArrowRight');
  await d.keyboard.press('Space');
  await expect(d.getByRole('heading', { name: 'Mis planificaciones' })).toBeVisible();
  await d.context().close();
});

test.describe('A11Y-06 reflujo y diseño responsive', () => {
  const sizes = [
    { name: 'movil-320', width: 320, height: 640 },
    { name: 'movil-375', width: 375, height: 812 },
    { name: 'tablet-768', width: 768, height: 1024 },
    { name: 'escritorio-1440', width: 1440, height: 900 },
  ];

  test('sin desplazamiento horizontal en móvil, tablet y escritorio, y con texto al 200 %', async ({ page, browser }, info) => {
    await teacher(page, email(info, 'resp-prof'), 'Profesora Con Un Nombre Bastante Largo');
    const alu = email(info, 'resp-alumna-con-correo-muy-largo');
    const link = await invite(page, alu);
    const s = await freshPage(browser, info);
    await newStudentAccepts(s, link, 'Alumna Con Nombre Largo Para Probar');
    const teacherPages = ['/app/teacher/students', '/app/teacher/invitations', '/app/profile'];
    for (const size of sizes) {
      await page.setViewportSize(size);
      await s.setViewportSize(size);
      for (const url of teacherPages) {
        await page.goto(url);
        await expect(page.locator('main h1')).toBeVisible();
        await expectNoHorizontalScroll(page, `${size.name} ${url}`);
      }
      for (const url of ['/app/student/teachers', '/login', '/register']) {
        if (url !== '/app/student/teachers') await s.context().clearCookies();
        await s.goto(url);
        await expect(s.locator('main h1')).toBeVisible();
        await expectNoHorizontalScroll(s, `${size.name} ${url}`);
      }
      await s.goto('/login');
      await login(s, alu);
      await page.goto('/app/teacher/invitations');
      await info.attach(`invitaciones-${size.name}.png`, { body: await page.screenshot({ fullPage: true }), contentType: 'image/png' });
      await s.goto('/app/student/teachers');
      await info.attach(`alumno-${size.name}.png`, { body: await s.screenshot({ fullPage: true }), contentType: 'image/png' });
    }
    // Texto al 200 % con 1280 px de ancho (equivalente a zoom de texto).
    await page.setViewportSize({ width: 1280, height: 800 });
    for (const url of teacherPages) {
      await page.goto(url);
      await page.addStyleTag({ content: 'html { font-size: 200% !important; } body { font-size: 200% !important; }' });
      await expectNoHorizontalScroll(page, `texto-200 ${url}`);
    }
    // Las invitaciones en tablas: la tabla se desplaza dentro de su contenedor, no la página.
    await page.setViewportSize({ width: 320, height: 640 });
    await page.goto('/app/teacher/invitations');
    expect(await page.locator('.table-wrap').evaluate((e) => getComputedStyle(e).overflowX)).toBe('auto');
    await s.context().close();
  });
});


test('A11Y planificaciones: inicio del profesor, editor con vista previa, historial y pantallas del alumno', async ({ page, browser }, info) => {
  const { DEMO_SESSIONS, fillPlan, publish, saveDraft } = await import('./plan-support');
  await teacher(page, email(info, 'a11y-plan-prof'), 'Profe Planes A11y');
  await expectNoAxeViolations(page, info, 'inicio-profesor-vacio');
  const link = await invite(page, email(info, 'a11y-plan-alu'));
  const s = await freshPage(browser, info);
  await newStudentAccepts(s, link, 'Alumno Planes A11y');
  await s.goto('/app/student/plans');
  await expectNoAxeViolations(s, info, 'alumno-sin-planificaciones');
  await page.goto('/app/teacher/students');
  await page.getByRole('link', { name: 'Alumno Planes A11y' }).click();
  await expectNoAxeViolations(page, info, 'detalle-alumno-sin-planes');
  await page.getByRole('link', { name: 'Nueva planificación' }).click();
  await expectNoAxeViolations(page, info, 'editor-nuevo');
  await page.getByRole('button', { name: 'Guardar borrador' }).click();
  await expectNoAxeViolations(page, info, 'editor-errores');
  await fillPlan(page, 'Plan accesible', DEMO_SESSIONS);
  await page.getByRole('button', { name: 'Vista previa' }).click();
  await expectNoAxeViolations(page, info, 'editor-con-vista-previa');
  await saveDraft(page, 1);
  await publish(page, 1);
  await expectNoAxeViolations(page, info, 'editor-publicado');
  await page.getByRole('link', { name: 'Versión 1' }).click();
  await expectNoAxeViolations(page, info, 'version-historial');
  await page.goto('/app/teacher/home');
  await expect(page.getByRole('link', { name: 'Plan accesible' })).toBeVisible();
  await expectNoAxeViolations(page, info, 'inicio-profesor-con-planes');
  await s.goto('/app/student/plans');
  await expectNoAxeViolations(s, info, 'alumno-lista');
  await s.getByRole('link', { name: /Plan accesible/ }).click();
  await expect(s.getByRole('heading', { level: 1, name: 'Plan accesible' })).toBeVisible();
  await expectNoAxeViolations(s, info, 'alumno-detalle');
  await s.setViewportSize({ width: 320, height: 640 });
  await expectNoHorizontalScroll(s, 'alumno-detalle-320');
  await page.setViewportSize({ width: 768, height: 1024 });
  await page.getByRole('link', { name: 'Plan accesible' }).click();
  await expect(page.getByRole('heading', { name: 'Editar planificación' })).toBeVisible();
  await expectNoHorizontalScroll(page, 'editor-tablet-768');
  await s.context().close();
});
