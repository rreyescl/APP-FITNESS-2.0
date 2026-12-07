import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { HttpClient } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';
import { CSRF_RETRIED, SKIP_SESSION_EXPIRY } from './http-tokens';
import { ApiError } from './models';
import { SessionStore } from './session.store';

export function toApiError(err: HttpErrorResponse): ApiError {
  if (err.status === 0) return new ApiError(0, 'network');
  const body = err.error && typeof err.error === 'object' ? (err.error as Record<string, unknown>) : {};
  const code = typeof body['code'] === 'string' ? (body['code'] as string) : fallbackCode(err.status);
  const retry = typeof body['retryAfterSeconds'] === 'number' ? (body['retryAfterSeconds'] as number) : undefined;
  const errors = Array.isArray(body['errors']) ? (body['errors'] as { field: string; code: string }[]) : [];
  return new ApiError(err.status, code, retry, errors);
}

function fallbackCode(status: number): string {
  switch (status) {
    case 401: return 'unauthenticated';
    case 403: return 'forbidden';
    case 404: return 'not_found';
    default: return status >= 500 ? 'internal_error' : 'validation_error';
  }
}

/**
 * Normaliza los errores del backend en ApiError, reintenta una vez si el token CSRF venció y, si la sesión
 * vence mientras se usa la aplicación, limpia el estado y lleva a iniciar sesión. Es una ayuda de navegación:
 * la autorización siempre la decide el backend.
 */
export const apiErrorInterceptor: HttpInterceptorFn = (req, next) => {
  const http = inject(HttpClient);
  const session = inject(SessionStore);
  const router = inject(Router);

  return next(req).pipe(
    catchError((err: unknown) => {
      if (!(err instanceof HttpErrorResponse)) return throwError(() => err);
      const apiError = toApiError(err);

      if (apiError.status === 403 && apiError.code === 'csrf_invalid' && !req.context.get(CSRF_RETRIED)) {
        // El token anti-CSRF venció: se pide uno nuevo y se reintenta una sola vez.
        return http.get('/api/v1/auth/csrf', { responseType: 'text' }).pipe(
          switchMap(() => http.request(req.clone({ context: req.context.set(CSRF_RETRIED, true) }))),
        ) as never;
      }

      if (apiError.status === 401 && !req.context.get(SKIP_SESSION_EXPIRY) && session.me() !== null) {
        const returnUrl = router.url;
        session.markExpired();
        void router.navigate(['/login'], { queryParams: { returnUrl, expired: 1 } });
      }
      return throwError(() => apiError);
    }),
  );
};
