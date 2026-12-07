import { expect, test } from '@playwright/test';
import { RECOVERY_LINK, RESUMED_LINK, VERIFY_LINK, inbox, waitForLink, waitForSubject } from './mail';
import { PASSWORD, confirmDialog, openLink, email, freshPage, invite, login, logout, newStudentAccepts, registerTeacher, teacher, verifyFromMail } from './support';

test.describe('flujos del Incremento 1 (stack real, datos ficticios)', () => {
  test('E2E-01 un profesor se registra, verifica su correo y accede; sin verificar no accede', async ({ page }, info) => {
    const me = email(info, 'prof01');
    await registerTeacher(page, me, 'Profe Uno');
    await page.goto('/login');
    await page.getByLabel('Correo electrónico').fill(me);
    await page.getByLabel('Contraseña').fill(PASSWORD);
    await page.getByRole('button', { name: 'Iniciar sesión' }).click();
    await expect(page.getByRole('alert')).toContainText('El correo o la contraseña no son correctos.');
    await verifyFromMail(page, me);
    await login(page, me);
    await expect(page.getByRole('heading', { name: 'Hola, Profe Uno' })).toBeVisible();
    await page.getByRole('link', { name: 'Alumnos', exact: true }).click();
    await expect(page.getByRole('heading', { name: 'Mis alumnos' })).toBeVisible();
    await expect(page.getByText('Todavía no tienes alumnos vinculados.')).toBeVisible();
    await page.getByRole('link', { name: 'Mi perfil' }).click();
    await expect(page.getByRole('list', { name: 'Roles' })).toContainText('Profesor');
    await logout(page);
    await page.goto('/app/teacher/students');
    await expect(page).toHaveURL(/\/login\?returnUrl=/);
  });

  test('E2E-01c R-03: el enlace original exige la contraseña del registro; con otra no activa la cuenta', async ({ page }, info) => {
    const me = email(info, 'original');
    await registerTeacher(page, me, 'Titular Original', 'clave-del-registro-real');
    await openLink(page, await waitForLink(me, VERIFY_LINK));
    await page.getByLabel('Contraseña de la cuenta').fill('una-clave-que-no-es');
    await page.getByRole('button', { name: 'Confirmar correo' }).click();
    await expect(page.getByRole('alert')).toContainText('La contraseña no coincide');
    await expect(page.getByText('Tu correo quedó confirmado')).toHaveCount(0);
    await page.goto('/login');
    await page.getByLabel('Correo electrónico').fill(me);
    await page.getByLabel('Contraseña').fill('clave-del-registro-real');
    await page.getByRole('button', { name: 'Iniciar sesión' }).click();
    await expect(page.getByRole('alert')).toContainText('no son correctos'); // sigue pendiente
    await verifyFromMail(page, me, 'clave-del-registro-real');
    await login(page, me, 'clave-del-registro-real');
  });

  test('E2E-01b verificación reanudada (D-034): el segundo registro no cambia nada y el titular elige una contraseña nueva', async ({ page }, info) => {
    const me = email(info, 'reanuda');
    await registerTeacher(page, me, 'Titular Real', 'clave-original-del-registro');
    const original = await waitForLink(me, VERIFY_LINK);
    await page.waitForTimeout(1_100); // intervalo mínimo de reenvío configurado para E2E
    await registerTeacher(page, me, 'Impostor', 'clave-del-segundo-intento');
    const resumed = await waitForLink(me, RESUMED_LINK);
    // El enlace original quedó revocado.
    await openLink(page, original);
    await expect(page.getByRole('alert')).toContainText('no es válido o ya venció');
    await openLink(page, resumed);
    await expect(page.getByText('La contraseña anterior de esta cuenta dejará de funcionar')).toBeVisible();
    await page.getByLabel(/^Contraseña nueva/).fill('clave-nueva-del-titular-e2e');
    await page.getByLabel('Repite la contraseña').fill('clave-nueva-del-titular-e2e');
    await page.getByRole('button', { name: 'Confirmar y guardar contraseña' }).click();
    await expect(page.getByText('Tu correo quedó confirmado')).toBeVisible();
    for (const old of ['clave-original-del-registro', 'clave-del-segundo-intento']) {
      await page.goto('/login');
      await page.getByLabel('Correo electrónico').fill(me);
      await page.getByLabel('Contraseña').fill(old);
      await page.getByRole('button', { name: 'Iniciar sesión' }).click();
      await expect(page.getByRole('alert')).toContainText('no son correctos');
    }
    await login(page, me, 'clave-nueva-del-titular-e2e');
    await page.getByRole('link', { name: 'Mi perfil' }).click();
    await expect(page.getByRole('heading', { name: 'Titular Real' })).toBeVisible();
  });

  test('E2E-02 recuperar la contraseña cierra las sesiones anteriores', async ({ page, browser }, info) => {
    const me = email(info, 'recupera');
    await teacher(page, me, 'Profe Recupera');
    const other = await freshPage(browser, info);
    await other.goto('/forgot-password');
    await other.getByLabel('Correo electrónico').fill(me);
    await other.getByRole('button', { name: 'Enviar enlace' }).click();
    await expect(other.getByRole('status')).toContainText('Si existe una cuenta con ese correo');
    await openLink(other, await waitForLink(me, RECOVERY_LINK));
    await other.getByLabel(/^Contraseña nueva/).fill('clave-recuperada-e2e-123');
    await other.getByLabel('Repite la contraseña').fill('clave-recuperada-e2e-123');
    await other.getByRole('button', { name: 'Guardar contraseña' }).click();
    await expect(other.getByText('cerramos tus sesiones abiertas')).toBeVisible();
    // La sesión abierta antes quedó cerrada.
    await page.reload();
    await expect(page).toHaveURL(/\/login/);
    await page.getByLabel('Correo electrónico').fill(me);
    await page.getByLabel('Contraseña').fill(PASSWORD);
    await page.getByRole('button', { name: 'Iniciar sesión' }).click();
    await expect(page.getByRole('alert')).toContainText('no son correctos');
    await login(page, me, 'clave-recuperada-e2e-123');
    await other.context().close();
  });

  test('E2E-03 / E2E-04 el profesor invita, el nuevo alumno se registra desde el enlace y acepta; el profesor finaliza y el alumno es avisado', async ({ page, browser }, info) => {
    const prof = email(info, 'prof03');
    const alu = email(info, 'alu03');
    await teacher(page, prof, 'Profe Tres');
    const link = await invite(page, alu);
    await expect(page.getByRole('row', { name: new RegExp(alu) })).toContainText('Pendiente');
    const student = await freshPage(browser, info);
    await newStudentAccepts(student, link, 'Alumna Tres');
    await student.getByRole('link', { name: 'Ver mis profesores' }).click();
    await expect(student.getByRole('heading', { name: 'Mis profesores' })).toBeVisible();
    await expect(student.getByText('Profe Tres')).toBeVisible();

    await page.goto('/app/teacher/invitations');
    await expect(page.getByRole('row', { name: new RegExp(alu) })).toContainText('Aceptada');
    await page.goto('/app/teacher/students');
    await page.getByRole('link', { name: 'Alumna Tres' }).click();
    await expect(page.getByRole('heading', { name: 'Alumna Tres' })).toBeVisible();
    const detail = page.url();
    await page.getByRole('button', { name: 'Finalizar vinculación' }).click();
    await confirmDialog(page, 'Finalizar vinculación');
    await expect(page.getByText('Todavía no tienes alumnos vinculados.')).toBeVisible();
    await page.goto(detail);
    await expect(page.getByRole('heading', { name: 'Vinculación no disponible' })).toBeVisible();
    expect(await waitForSubject(alu, /Vinculación finalizada/)).toContain('Profe Tres');
    await student.reload();
    await expect(student.getByText(/Todavía no estás vinculado/)).toBeVisible();
    await student.context().close();
  });

  test('E2E-05 / E2E-06 un alumno con cuenta acepta otra invitación; el alumno finaliza y el profesor es avisado', async ({ page, browser }, info) => {
    const prof = email(info, 'prof05');
    const alu = email(info, 'alu05');
    await teacher(page, prof, 'Profe Cinco');
    const student = await freshPage(browser, info);
    await teacher(student, alu, 'Alumno Con Cuenta'); // ya tiene cuenta (de profesor)
    const link = await invite(page, alu);
    await logout(student);
    await openLink(student, link);
    await student.getByRole('button', { name: 'Ya tengo cuenta' }).click();
    await student.getByLabel('Correo electrónico').fill(alu);
    await student.getByLabel('Contraseña').fill(PASSWORD);
    await student.getByRole('button', { name: 'Iniciar sesión' }).click();
    await expect(student).toHaveURL(/accept-invitation/);
    await student.getByRole('button', { name: 'Aceptar invitación' }).click();
    await expect(student.getByText('Quedaste vinculado con Profe Cinco.')).toBeVisible();
    await student.getByRole('link', { name: 'Ver mis profesores' }).click();
    await student.getByRole('button', { name: 'Finalizar vinculación con Profe Cinco' }).click();
    await confirmDialog(student, 'Finalizar vinculación');
    await expect(student.getByText(/Todavía no estás vinculado/)).toBeVisible();
    expect(await waitForSubject(prof, /Vinculación finalizada/)).toContain('Alumno Con Cuenta');
    await page.goto('/app/teacher/students');
    await expect(page.getByText('Todavía no tienes alumnos vinculados.')).toBeVisible();
    await student.context().close();
  });

  test('E2E-07 una alumna activa su perfil de profesor y cambia de contexto sin volver a iniciar sesión', async ({ page, browser }, info) => {
    const prof = email(info, 'prof07');
    const dual = email(info, 'dual07');
    await teacher(page, prof, 'Profe Siete');
    const link = await invite(page, dual);
    const d = await freshPage(browser, info);
    await newStudentAccepts(d, link, 'Persona Dual');
    await d.goto('/app');
    await expect(d.getByRole('heading', { name: 'Mis planificaciones' })).toBeVisible();
    await expect(d.getByRole('radiogroup', { name: 'Cambiar de contexto' })).toHaveCount(0);
    await d.getByRole('link', { name: 'Mi perfil' }).click();
    await d.getByRole('link', { name: 'Activar perfil de profesor' }).click();
    await d.getByRole('checkbox', { name: /Acepto las condiciones/ }).check();
    await d.getByRole('button', { name: 'Activar perfil de profesor' }).click();
    await expect(d.getByRole('heading', { name: 'Mis alumnos' })).toBeVisible();
    const selector = d.getByRole('radiogroup', { name: 'Cambiar de contexto' });
    await expect(selector).toBeVisible();
    await expect(selector.getByRole('radio', { name: 'Profesor' })).toBeChecked();
    const cookiesBefore = (await d.context().cookies()).find((c) => c.name === 'SESSION')?.value;
    await selector.getByRole('radio', { name: 'Alumno' }).click();
    await expect(d.getByRole('heading', { name: 'Mis planificaciones' })).toBeVisible();
    await d.getByRole('link', { name: 'Mis profesores' }).click();
    await expect(d.getByText('Profe Siete')).toBeVisible();
    await expect(d.getByRole('link', { name: 'Invitaciones' })).toHaveCount(0);
    await selector.getByRole('radio', { name: 'Profesor' }).click();
    await expect(d.getByRole('link', { name: 'Invitaciones' })).toBeVisible();
    expect((await d.context().cookies()).find((c) => c.name === 'SESSION')?.value).toBe(cookiesBefore);
    await d.context().close();
  });

  test('E2E-08 si falla la red al guardar, la interfaz lo dice y no aparenta haber guardado', async ({ page }, info) => {
    await teacher(page, email(info, 'prof08'), 'Profe Ocho');
    await page.goto('/app/teacher/invitations');
    await expect(page.getByText('Todavía no enviaste invitaciones.')).toBeVisible();
    await page.route('**/api/v1/teacher/invitations', (route) =>
      route.request().method() === 'POST' ? route.abort('internetdisconnected') : route.continue());
    await page.getByLabel('Correo del alumno').fill(email(info, 'nadie08'));
    await page.getByRole('button', { name: 'Enviar invitación' }).click();
    await expect(page.getByRole('alert')).toContainText('No pudimos conectar con el servidor');
    await expect(page.getByText('Enviamos la invitación.')).toHaveCount(0);
    await expect(page.getByText('Todavía no enviaste invitaciones.')).toBeVisible();
    await page.unroute('**/api/v1/teacher/invitations');
    await page.getByRole('button', { name: 'Enviar invitación' }).click();
    await expect(page.getByText('Enviamos la invitación.')).toBeVisible();
  });

  test('E2E-09 recorrido completo de demostración con datos ficticios', async ({ page, browser }, info) => {
    const prof = email(info, 'demo-prof');
    const alu = email(info, 'demo-alu');
    await teacher(page, prof, 'Profe Demo');
    // Rechazo invisible para el profesor (sigue Pendiente) y reenvío con enlace nuevo.
    const first = await invite(page, alu);
    const s = await freshPage(browser, info);
    await openLink(s, first);
    await s.getByRole('button', { name: 'Rechazar' }).click();
    await expect(s.getByText('Rechazaste la invitación.')).toBeVisible();
    await page.reload();
    await expect(page.getByRole('row', { name: new RegExp(alu) })).toContainText('Pendiente');
    await page.waitForTimeout(1_100);
    await page.getByRole('button', { name: `Reenviar a ${alu}` }).click();
    await expect(page.getByText('Reenviamos la invitación con un enlace nuevo.')).toBeVisible();
    const second = await waitForLink(alu, /https?:\/\/\S+\/accept-invitation#token=[\w-]+/, [first]);
    await openLink(s, first);
    await expect(s.getByRole('alert')).toContainText('no es válida');
    await newStudentAccepts(s, second, 'Alumna Demo');
    // Invitación cancelada: el enlace deja de servir.
    const third = email(info, 'demo-cancel');
    const cancelled = await invite(page, third);
    await page.getByRole('button', { name: `Cancelar invitación a ${third}` }).click();
    await confirmDialog(page, 'Cancelar invitación');
    await expect(page.getByRole('row', { name: new RegExp(third) })).toContainText('Cancelada');
    const c = await freshPage(browser, info);
    await openLink(c, cancelled);
    await expect(c.getByRole('alert')).toContainText('no es válida');
    // El profesor ve a su alumna y el detalle.
    await page.getByRole('link', { name: 'Alumnos' }).click();
    await page.getByRole('link', { name: 'Alumna Demo' }).click();
    await expect(page.getByText('Vinculado desde')).toBeVisible();
    // Los correos del recorrido llegaron todos a la captura local.
    expect((await inbox(prof)).length).toBeGreaterThanOrEqual(1);
    expect((await inbox(alu)).length).toBe(2);
    await s.context().close();
    await c.context().close();
  });
});
