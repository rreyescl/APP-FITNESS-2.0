import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Invitation, StudentLink } from '../core/models';

/** Contexto de profesor: /api/v1/teacher. */
@Injectable({ providedIn: 'root' })
export class TeacherApi {
  private readonly http = inject(HttpClient);

  invitations(page = 0, size = 50): Observable<Invitation[]> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<Invitation[]>('/api/v1/teacher/invitations', { params });
  }

  /** Crear y reenviar usan el mismo endpoint: reenviar una invitación abierta reutiliza la misma y rota el enlace. */
  invite(email: string): Observable<Invitation> {
    return this.http.post<Invitation>('/api/v1/teacher/invitations', { email });
  }

  cancelInvitation(id: string): Observable<void> {
    return this.http.post<void>(`/api/v1/teacher/invitations/${encodeURIComponent(id)}/cancellation`, {});
  }

  students(): Observable<StudentLink[]> {
    return this.http.get<StudentLink[]>('/api/v1/teacher/students');
  }

  student(linkId: string): Observable<StudentLink> {
    return this.http.get<StudentLink>(`/api/v1/teacher/students/${encodeURIComponent(linkId)}`);
  }

  endLink(linkId: string): Observable<void> {
    return this.http.post<void>(`/api/v1/teacher/students/${encodeURIComponent(linkId)}/termination`, {});
  }
}
