import { execFileSync } from 'node:child_process';
import { resolve } from 'node:path';
import { deleteE2eMail } from './mail';
import { resetE2eDatabase } from './db';

/**
 * Parte de una base y un buzón limpios, y carga en af_e2e el catálogo real de ejercicios (idempotente) con el mismo
 * importador que el entorno local: las pruebas no dependen de restos de otras ejecuciones.
 */
export default async function globalSetup(): Promise<void> {
  execFileSync(resolve(__dirname, '../../scripts/import-catalog.sh'), {
    env: { ...process.env, AF_CATALOG_DB_URL: 'jdbc:postgresql://localhost:5432/af_e2e' }, stdio: 'ignore',
  });
  resetE2eDatabase();
  await deleteE2eMail();
}
