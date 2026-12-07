import { defineConfig, devices } from '@playwright/test';
import { execSync } from 'node:child_process';
import { resolve } from 'node:path';

/**
 * E2E contra el stack real (backend Spring Boot, PostgreSQL 18, Mailpit y frontend Angular), con una base propia
 * (af_e2e) para no tocar af_dev ni af_test. Dos modos, como en ADR-T07:
 *  - http: solo este equipo (localhost), ng serve con proxy a un backend en el perfil local.
 *  - https: frontend compilado detrás de Caddy (CA local) y backend en el perfil https, cookies seguras.
 * Los intervalos de reenvío se acortan por configuración (son provisionales y configurables) para no esperar en las pruebas.
 */
const ROOT = resolve(__dirname, '..');
const JAVA = `${process.env['JAVA_HOME'] ?? `${process.env['HOME']}/.jdks/jdk-25.0.5.1+2/Contents/Home`}/bin/java`;
const JAR = `${ROOT}/backend/target/app-fitness-backend-0.1.0-SNAPSHOT.jar`;
const LAN_IP = (() => { try { return execSync('ipconfig getifaddr en0').toString().trim() || '10.255.255.1'; } catch { return '10.255.255.1'; } })();
const E2E_DB = { ...process.env, AF_DB_URL: 'jdbc:postgresql://localhost:5432/af_e2e' } as Record<string, string>;
const FAST = '--af.tokens.resend-cooldown=1s --af.invitations.resend-cooldown=1s';

export const HTTP_URL = 'http://localhost:4300';
export const HTTPS_URL = 'https://localhost:18443';

export default defineConfig({
  testDir: './e2e',
  fullyParallel: true,
  workers: 3,
  retries: 0,
  timeout: 60_000,
  expect: { timeout: 10_000 },
  reporter: [['list'], ['html', { open: 'never', outputFolder: 'e2e-report' }]],
  globalSetup: './e2e/global-setup.ts',
  globalTeardown: './e2e/global-teardown.ts',
  use: { locale: 'es-ES', timezoneId: 'America/Montevideo', trace: 'retain-on-failure', screenshot: 'only-on-failure' },
  projects: [
    { name: 'http-chromium', testMatch: /(flows|isolation|a11y|plans|places)\.spec\.ts/, use: { ...devices['Desktop Chrome'], baseURL: HTTP_URL } },
    {
      name: 'https-chromium',
      testMatch: /(flows|isolation|https|plans|places)\.spec\.ts/,
      // El certificado lo emite la CA local de Caddy; su validez se verifica de forma estricta con scripts/verify-https.sh.
      use: { ...devices['Desktop Chrome'], baseURL: HTTPS_URL, ignoreHTTPSErrors: true },
    },
    { name: 'responsive-webkit', testMatch: /(responsive|plans-mobile|places-mobile)\.spec\.ts/, use: { ...devices['iPhone 13'], baseURL: HTTP_URL } },
  ],
  webServer: [
    {
      name: 'backend-http',
      command: `"${JAVA}" -jar "${JAR}" --spring.profiles.active=local --server.port=18080 --af.public-base-url=${HTTP_URL} ${FAST}`,
      url: 'http://127.0.0.1:18080/api/v1/auth/csrf',
      env: E2E_DB, reuseExistingServer: false, timeout: 120_000, stdout: 'ignore',
    },
    {
      name: 'backend-https',
      command: `"${JAVA}" -jar "${JAR}" --spring.profiles.active=https --server.port=18090 --af.public-base-url=${HTTPS_URL} ${FAST}`,
      url: 'http://127.0.0.1:18090/api/v1/auth/csrf',
      env: E2E_DB, reuseExistingServer: false, timeout: 120_000, stdout: 'ignore',
    },
    {
      name: 'frontend-http',
      command: 'npx ng serve --host 127.0.0.1 --port 4300 --proxy-config proxy.e2e.json',
      url: HTTP_URL, reuseExistingServer: false, timeout: 180_000, stdout: 'ignore',
    },
    {
      name: 'caddy-https',
      command: `npx ng build --output-path dist-e2e >/dev/null && caddy run --config "${ROOT}/local/Caddyfile" --adapter caddyfile`,
      url: `${HTTPS_URL}/`, ignoreHTTPSErrors: true, reuseExistingServer: false, timeout: 240_000, stdout: 'ignore',
      env: {
        ...process.env,
        AF_HTTPS_PORT: '18443', AF_BACKEND_PORT: '18090', AF_FRONTEND_DIST: `${ROOT}/frontend/dist-e2e/browser`,
        AF_LAN_IP: LAN_IP, AF_LAN_HOST: 'af-e2e.invalid', XDG_DATA_HOME: `${process.env['HOME']}/.local/share/app-fitness`,
      } as Record<string, string>,
    },
  ],
});
