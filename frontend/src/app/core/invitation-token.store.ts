import { Injectable, signal } from '@angular/core';

/** Guarda en memoria (nunca en localStorage) el enlace de una invitación mientras la persona inicia sesión o se registra. */
@Injectable({ providedIn: 'root' })
export class InvitationTokenStore {
  readonly token = signal<string | null>(null);
  set(token: string): void { this.token.set(token); }
  clear(): void { this.token.set(null); }
}
