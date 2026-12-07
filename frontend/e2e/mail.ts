import { expect } from '@playwright/test';

const MAILPIT = 'http://127.0.0.1:8025';
/** Todos los correos ficticios de E2E usan este dominio reservado, para poder limpiarlos sin tocar otros. */
export const E2E_DOMAIN = 'e2e.example.test';

interface Summary { ID: string; Subject: string; Created: string; To: { Address: string }[] }

async function search(to: string): Promise<Summary[]> {
  const r = await fetch(`${MAILPIT}/api/v1/search?query=${encodeURIComponent(`to:"${to}"`)}&limit=50`);
  return ((await r.json()) as { messages: Summary[] }).messages ?? [];
}

async function text(id: string): Promise<string> {
  const r = await fetch(`${MAILPIT}/api/v1/message/${id}`);
  return ((await r.json()) as { Text: string }).Text;
}

/** Correos recibidos por esa dirección, del más reciente al más antiguo, con su texto. */
export async function inbox(to: string): Promise<{ subject: string; text: string }[]> {
  const list = (await search(to)).sort((a, b) => b.Created.localeCompare(a.Created));
  return Promise.all(list.map(async (m) => ({ subject: m.Subject, text: await text(m.ID) })));
}

/** Espera un correo cuyo texto contiene un enlace que cumple el patrón y devuelve ese enlace. */
export async function waitForLink(to: string, pattern: RegExp, skip: string[] = []): Promise<string> {
  let link = '';
  await expect
    .poll(async () => {
      for (const m of await inbox(to)) {
        const found = m.text.match(pattern);
        if (found && !skip.includes(found[0])) {
          link = found[0];
          return true;
        }
      }
      return false;
    }, { timeout: 15_000, message: `correo con enlace ${pattern} para ${to}` })
    .toBe(true);
  return link;
}

export async function waitForSubject(to: string, subject: RegExp): Promise<string> {
  let body = '';
  await expect
    .poll(async () => {
      const m = (await inbox(to)).find((x) => subject.test(x.subject));
      body = m?.text ?? '';
      return Boolean(m);
    }, { timeout: 15_000, message: `correo «${subject}» para ${to}` })
    .toBe(true);
  return body;
}

export const VERIFY_LINK = /https?:\/\/\S+\/verify-email#token=[\w-]+/;
export const RESUMED_LINK = /https?:\/\/\S+\/verify-email#token=[\w-]+&resume=1/;
export const RECOVERY_LINK = /https?:\/\/\S+\/reset-password#token=[\w-]+/;
export const INVITATION_LINK = /https?:\/\/\S+\/accept-invitation#token=[\w-]+/;

export async function deleteE2eMail(): Promise<void> {
  await fetch(`${MAILPIT}/api/v1/search?query=${encodeURIComponent(`to:"@${E2E_DOMAIN}"`)}`, { method: 'DELETE' });
}
