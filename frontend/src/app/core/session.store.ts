import { Injectable, computed, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { AuthApi } from '../api/auth-api.service';
import { Me, ProfileRole } from './models';

/**
 * Estado de la sesión en memoria. Solo guarda el nombre y los perfiles que entrega el backend.
 * No guarda contraseñas ni tokens, y nada va a localStorage: la sesión vive en la cookie HttpOnly.
 * Los perfiles ayudan a mostrar la navegación; el backend decide siempre qué se puede hacer.
 */
@Injectable({ providedIn: 'root' })
export class SessionStore {
  private readonly auth = inject(AuthApi);
  private readonly state = signal<Me | null>(null);

  readonly me = this.state.asReadonly();
  readonly ready = signal(false);
  /** Verdadero si la sesión terminó mientras la persona usaba la aplicación. */
  readonly expired = signal(false);
  readonly roles = computed<ProfileRole[]>(() => this.state()?.profiles ?? []);
  readonly isTeacher = computed(() => this.roles().includes('TEACHER'));
  readonly isStudent = computed(() => this.roles().includes('STUDENT'));
  readonly hasSeveralRoles = computed(() => this.roles().length > 1);

  async restore(): Promise<void> {
    try {
      this.state.set(await firstValueFrom(this.auth.me()));
    } catch {
      this.state.set(null);
    } finally {
      this.ready.set(true);
    }
  }

  /** Cierra la sesión en el servidor. Si el servidor no responde, igual se limpia el estado local. */
  async logout(): Promise<void> {
    try {
      await firstValueFrom(this.auth.logout());
    } catch {
      // La sesión puede haber vencido ya; el resultado visible es el mismo.
    } finally {
      this.state.set(null);
    }
  }

  async refresh(): Promise<void> {
    this.state.set(await firstValueFrom(this.auth.me()));
  }

  set(me: Me): void {
    this.expired.set(false);
    this.state.set(me);
  }

  clear(): void {
    this.state.set(null);
  }

  markExpired(): void {
    this.state.set(null);
    this.expired.set(true);
  }

  acknowledgeExpired(): void {
    this.expired.set(false);
  }
}
