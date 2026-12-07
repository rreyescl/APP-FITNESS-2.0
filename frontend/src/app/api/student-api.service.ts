import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { TeacherLink } from '../core/models';

/** Contexto de alumno: /api/v1/student. */
@Injectable({ providedIn: 'root' })
export class StudentApi {
  private readonly http = inject(HttpClient);

  teachers(): Observable<TeacherLink[]> {
    return this.http.get<TeacherLink[]>('/api/v1/student/teachers');
  }

  endLink(linkId: string): Observable<void> {
    return this.http.post<void>(`/api/v1/student/teachers/${encodeURIComponent(linkId)}/termination`, {});
  }
}
