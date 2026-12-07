import { ApplicationConfig, LOCALE_ID, inject, provideAppInitializer, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideHttpClient, withInterceptors, withXsrfConfiguration } from '@angular/common/http';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { routes } from './app.routes';
import { apiErrorInterceptor } from './core/api-error.interceptor';
import { SessionStore } from './core/session.store';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes, withComponentInputBinding()),
    // Sesión por cookie HttpOnly del servidor y protección CSRF con el token de la cookie XSRF-TOKEN (ADR-T06, ADR-T10).
    provideHttpClient(withXsrfConfiguration({ cookieName: 'XSRF-TOKEN', headerName: 'X-XSRF-TOKEN' }), withInterceptors([apiErrorInterceptor])),
    { provide: LOCALE_ID, useValue: 'es' },
    // Restaura la sesión (si la cookie sigue vigente) antes de decidir a qué pantalla ir.
    provideAppInitializer(() => inject(SessionStore).restore()),
  ],
};
