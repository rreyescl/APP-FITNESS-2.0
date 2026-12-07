import { execFileSync } from 'node:child_process';

const PSQL = '/opt/homebrew/opt/postgresql@18/bin/psql';

/** Ejecuta SQL en la base de E2E (af_e2e) con la cuenta de migraciones. Nunca toca af_dev ni af_test. */
export function e2eSql(sql: string): string {
  const user = process.env['AF_DB_MIGRATOR_USER'];
  const password = process.env['AF_DB_MIGRATOR_PASSWORD'];
  if (!user || !password) throw new Error('Cargue .env.local antes de ejecutar las E2E (ver README).');
  return execFileSync(PSQL, ['-h', 'localhost', '-U', user, '-d', 'af_e2e', '-Atqc', sql], {
    env: { ...process.env, PGPASSWORD: password },
  }).toString().trim();
}

export function resetE2eDatabase(): void {
  e2eSql('TRUNCATE person, audit_event, login_throttle, spring_session CASCADE');
}
