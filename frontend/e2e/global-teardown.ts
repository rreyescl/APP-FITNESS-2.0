import { deleteE2eMail } from './mail';
import { resetE2eDatabase } from './db';

/** Limpia lo creado por las E2E: solo la base af_e2e y los correos de dominio de E2E en Mailpit. */
export default async function globalTeardown(): Promise<void> {
  resetE2eDatabase();
  await deleteE2eMail();
}
