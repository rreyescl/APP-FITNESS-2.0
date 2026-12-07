import { HttpClient, HttpContext } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { SKIP_SESSION_EXPIRY } from '../core/http-tokens';
import { Me, RegistrationRequest } from '../core/models';

/** Cuenta y sesión: /api/v1/auth y /api/v1/me. */
@Injectable({ providedIn: 'root' })
export class AuthApi {
  private readonly http = inject(HttpClient);

  me(): Observable<Me> {
    // La restauración de sesión no debe tratar un 401 como sesión vencida.
    return this.http.get<Me>('/api/v1/me', { context: new HttpContext().set(SKIP_SESSION_EXPIRY, true) });
  }

  register(body: RegistrationRequest): Observable<{ status: string }> {
    return this.http.post<{ status: string }>('/api/v1/auth/registrations', body);
  }

  lookupVerification(token: string): Observable<{ requiresNewPassword: boolean }> {
    return this.http.post<{ requiresNewPassword: boolean }>('/api/v1/auth/email-verifications/lookups', { token });
  }

  /** Enlace original: contraseña del registro. Enlace reanudado (D-034): contraseña nueva. */
  verify(token: string, secret: { password: string } | { newPassword: string }): Observable<void> {
    return this.http.post<void>('/api/v1/auth/email-verifications', { token, ...secret });
  }

  login(email: string, password: string): Observable<Me> {
    return this.http.post<Me>('/api/v1/auth/sessions', { email, password });
  }

  logout(): Observable<void> {
    return this.http.delete<void>('/api/v1/auth/sessions/current');
  }

  requestRecovery(email: string): Observable<{ status: string }> {
    return this.http.post<{ status: string }>('/api/v1/auth/password-recoveries', { email });
  }

  confirmRecovery(token: string, newPassword: string): Observable<void> {
    return this.http.post<void>('/api/v1/auth/password-recoveries/confirmations', { token, newPassword });
  }

  activateTeacher(): Observable<{ profiles: string[] }> {
    return this.http.post<{ profiles: string[] }>('/api/v1/me/teacher-profile', { acceptTerms: true });
  }
}
