import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Acceptance, InvitedRegistrationRequest, Me, PublicInvitation } from '../core/models';

/** Lado del invitado: /api/v1/invitations. El enlace viaja siempre por POST, nunca en la URL. */
@Injectable({ providedIn: 'root' })
export class InvitationApi {
  private readonly http = inject(HttpClient);

  lookup(token: string): Observable<PublicInvitation> {
    return this.http.post<PublicInvitation>('/api/v1/invitations/lookups', { token });
  }

  decline(token: string): Observable<void> {
    return this.http.post<void>('/api/v1/invitations/declinations', { token });
  }

  register(body: InvitedRegistrationRequest): Observable<{ personId: string; profiles: string[] }> {
    return this.http.post<{ personId: string; profiles: string[] }>('/api/v1/invitations/registrations', body);
  }

  accept(token: string): Observable<Acceptance> {
    return this.http.post<Acceptance>('/api/v1/invitations/acceptances', { token });
  }
}

export type { Me };
