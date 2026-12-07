import { Browser, Page, TestInfo, expect } from '@playwright/test';
import { E2E_DOMAIN, INVITATION_LINK, VERIFY_LINK, waitForLink } from './mail';

export const PASSWORD = 'clave-e2e-de-demo-larga'; // gitleaks:allow (contraseña ficticia de prueba)

/** Correo ficticio único por prueba y proyecto: las pruebas no comparten datos. */
export function email(info: TestInfo, who: string): string {
  const slug = `${who}.${info.project.name}.${info.workerIndex}.${Date.now().toString(36)}${Math.random().toString(36).slice(2, 6)}`;
  return `${slug}@${E2E_DOMAIN}`.toLowerCase();
}

/**
 * Abre un enlace de correo como lo haría la persona (documento nuevo). Sin pasar por about:blank, dos enlaces que solo
 * difieren en el fragmento (#token=...) serían una navegación dentro del mismo documento.
 */
export async function openLink(page: Page, link: string): Promise<void> {
  await page.goto('about:blank');
  await page.goto(link);
}

export async function registerTeacher(page: Page, address: string, name: string, password = PASSWORD): Promise<void> {
  await page.goto('/register');
  await page.getByLabel('Nombre').fill(name);
  await page.getByLabel('Correo electrónico').fill(address);
  await page.getByLabel(/^Contraseña/).fill(password);
  await page.getByLabel('Repite la contraseña').fill(password);
  await page.getByRole('checkbox', { name: /Acepto las condiciones/ }).check();
  await page.getByRole('button', { name: 'Crear cuenta' }).click();
  await expect(page.getByRole('status')).toContainText('Si el correo puede usarse');
}

/** Enlace original: pide la contraseña con la que se registró la cuenta (R-03). */
export async function verifyFromMail(page: Page, address: string, password = PASSWORD, skip: string[] = []): Promise<string> {
  const link = await waitForLink(address, VERIFY_LINK, skip);
  await openLink(page, link);
  await page.getByLabel('Contraseña de la cuenta').fill(password);
  await page.getByRole('button', { name: 'Confirmar correo' }).click();
  await expect(page.getByText('Tu correo quedó confirmado')).toBeVisible();
  return link;
}

export async function login(page: Page, address: string, password = PASSWORD): Promise<void> {
  await page.goto('/login');
  await page.getByLabel('Correo electrónico').fill(address);
  await page.getByLabel('Contraseña').fill(password);
  await page.getByRole('button', { name: 'Iniciar sesión' }).click();
  await expect(page).toHaveURL(/\/app\//);
}

export async function logout(page: Page): Promise<void> {
  await page.getByRole('button', { name: 'Cerrar sesión' }).first().click();
  await expect(page).toHaveURL(/\/login/);
}

/** Profesor verificado y con sesión iniciada. */
export async function teacher(page: Page, address: string, name: string): Promise<void> {
  await registerTeacher(page, address, name);
  await verifyFromMail(page, address);
  await login(page, address);
  await expect(page.getByRole('heading', { name: `Hola, ${name}` })).toBeVisible();
}

export async function invite(page: Page, address: string): Promise<string> {
  await page.goto('/app/teacher/invitations');
  await page.getByLabel('Correo del alumno').fill(address);
  await page.getByRole('button', { name: 'Enviar invitación' }).click();
  await expect(page.getByText('Enviamos la invitación.')).toBeVisible();
  await expect(page.getByRole('rowheader', { name: address })).toBeVisible();
  return waitForLink(address, INVITATION_LINK);
}

/** Persona sin cuenta que se registra desde el enlace y acepta de forma explícita. */
export async function newStudentAccepts(page: Page, link: string, name: string, password = PASSWORD): Promise<void> {
  await openLink(page, link);
  await expect(page.getByText(/te invita a ser su alumno/)).toBeVisible();
  await page.getByRole('button', { name: 'Crear cuenta' }).click();
  await page.getByLabel('Nombre').fill(name);
  await page.getByLabel(/^Contraseña/).fill(password);
  await page.getByLabel('Repite la contraseña').fill(password);
  await page.getByRole('checkbox', { name: /Acepto las condiciones/ }).check();
  await page.getByRole('button', { name: 'Crear cuenta' }).last().click();
  await page.getByRole('button', { name: 'Aceptar invitación' }).click();
  await expect(page.getByText(/Quedaste vinculado con/)).toBeVisible();
}

export async function confirmDialog(page: Page, button: string): Promise<void> {
  const dialog = page.getByRole('dialog');
  await expect(dialog).toBeVisible();
  await dialog.getByRole('button', { name: button }).click();
  await expect(dialog).toBeHidden();
}

/** Otra persona en otro navegador (contexto aislado, sin cookies compartidas), con el mismo origen del proyecto. */
export async function freshPage(browser: Browser, info: TestInfo): Promise<Page> {
  const ctx = await browser.newContext({ ...info.project.use, baseURL: info.project.use.baseURL } as Parameters<Browser['newContext']>[0]);
  return ctx.newPage();
}
