import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Exercise, PlanContentInput, PlanDetail, PlanSummary, PrescriptionParameter, StudentPlanSummary, StudentPlanView,
  TeacherOverview, VersionView,
} from '../core/models';

/** Planificaciones: contexto de profesor (/api/v1/teacher) y de alumno (/api/v1/student/plans). */
@Injectable({ providedIn: 'root' })
export class PlanApi {
  private readonly http = inject(HttpClient);

  overview(): Observable<TeacherOverview> { return this.http.get<TeacherOverview>('/api/v1/teacher/overview'); }
  plansForStudent(linkId: string): Observable<PlanSummary[]> {
    return this.http.get<PlanSummary[]>(`/api/v1/teacher/students/${encodeURIComponent(linkId)}/plans`);
  }
  create(linkId: string, content: PlanContentInput): Observable<PlanDetail> {
    return this.http.post<PlanDetail>(`/api/v1/teacher/students/${encodeURIComponent(linkId)}/plans`, content);
  }
  detail(planId: string): Observable<PlanDetail> { return this.http.get<PlanDetail>(`/api/v1/teacher/plans/${encodeURIComponent(planId)}`); }
  save(planId: string, baseVersion: number, content: PlanContentInput): Observable<PlanDetail> {
    return this.http.put<PlanDetail>(`/api/v1/teacher/plans/${encodeURIComponent(planId)}/draft`, { baseVersion, content });
  }
  publish(planId: string, version: number, acknowledgeWarnings: boolean): Observable<PlanDetail> {
    return this.http.post<PlanDetail>(`/api/v1/teacher/plans/${encodeURIComponent(planId)}/publication`, { version, acknowledgeWarnings });
  }
  version(planId: string, version: number): Observable<VersionView> {
    return this.http.get<VersionView>(`/api/v1/teacher/plans/${encodeURIComponent(planId)}/versions/${version}`);
  }
  exercises(query = ''): Observable<Exercise[]> {
    return this.http.get<Exercise[]>('/api/v1/teacher/exercises', { params: new HttpParams().set('query', query) });
  }
  parameters(): Observable<PrescriptionParameter[]> { return this.http.get<PrescriptionParameter[]>('/api/v1/teacher/prescription-parameters'); }

  studentPlans(): Observable<StudentPlanSummary[]> { return this.http.get<StudentPlanSummary[]>('/api/v1/student/plans'); }
  studentPlan(planId: string): Observable<StudentPlanView> {
    return this.http.get<StudentPlanView>(`/api/v1/student/plans/${encodeURIComponent(planId)}`);
  }
}
