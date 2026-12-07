import { registerLocaleData } from '@angular/common';
import localeEs from '@angular/common/locales/es';
import { provideHttpClient, withInterceptors, withXsrfConfiguration } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting, TestRequest } from '@angular/common/http/testing';
import { EnvironmentProviders, LOCALE_ID, Provider, Type, inject, provideAppInitializer } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Routes, provideRouter, withComponentInputBinding } from '@angular/router';
import { MATERIAL_ANIMATIONS } from '@angular/material/core';
import { render, RenderResult } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { apiErrorInterceptor } from '../core/api-error.interceptor';
import { Me } from '../core/models';
import { SessionStore } from '../core/session.store';

registerLocaleData(localeEs);

export const TEACHER: Me = { personId: 'p-1', displayName: 'Profe Ana', profiles: ['TEACHER'] };
export const STUDENT: Me = { personId: 'p-2', displayName: 'Alumna Bea', profiles: ['STUDENT'] };
export const DUAL: Me = { personId: 'p-3', displayName: 'Persona Dual', profiles: ['TEACHER', 'STUDENT'] };

/** Estado de sesión previo a la prueba (lo que el backend habría entregado en /api/v1/me). */
export function withSession(me: Me | null): EnvironmentProviders {
  return provideAppInitializer(() => {
    if (me) inject(SessionStore).set(me);
  });
}

export function problem(status: number, code: string, extra: Record<string, unknown> = {}) {
  return { body: { type: 'about:blank', title: code, status, code, correlationId: 'x', ...extra }, opts: { status, statusText: code, headers: { 'Content-Type': 'application/problem+json' } } };
}

export interface Harness {
  view: RenderResult<unknown>;
  user: ReturnType<typeof userEvent.setup>;
  http: HttpTestingController;
}

/** Monta un componente con HTTP simulado: solo responde lo que la prueba decide, igual que lo haría el backend real. */
export async function mount<T>(
  component: Type<T>,
  options: { session?: Me | null; routes?: Routes; inputs?: Record<string, unknown>; providers?: (Provider | EnvironmentProviders)[] } = {},
): Promise<Harness> {
  TestBed.resetTestingModule(); // permite montar más de una pantalla en la misma prueba
  const view = await render(component, {
    inputs: options.inputs as never,
    providers: [
      provideRouter(options.routes ?? [], withComponentInputBinding()),
      provideHttpClient(withXsrfConfiguration({ cookieName: 'XSRF-TOKEN', headerName: 'X-XSRF-TOKEN' }), withInterceptors([apiErrorInterceptor])),
      provideHttpClientTesting(),
      { provide: LOCALE_ID, useValue: 'es' },
      // Sin animaciones en las pruebas: los diálogos se cierran de inmediato en jsdom.
      { provide: MATERIAL_ANIMATIONS, useValue: { animationsDisabled: true } },
      withSession(options.session ?? null),
      ...(options.providers ?? []),
    ],
  });
  return { view, user: userEvent.setup(), http: TestBed.inject(HttpTestingController) };
}

export function respond(req: TestRequest, body: unknown, status = 200) {
  req.flush(body as never, { status, statusText: String(status) });
}

export function respondProblem(req: TestRequest, status: number, code: string, extra: Record<string, unknown> = {}) {
  const p = problem(status, code, extra);
  req.flush(p.body, p.opts);
}
