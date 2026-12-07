import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { EquipmentCategory, Place, PlaceInput, TeacherPlace } from '../core/models';

/** Lugares de entrenamiento: catálogo central, administración del alumno y consulta del profesor (solo lectura). */
@Injectable({ providedIn: 'root' })
export class PlaceApi {
  private readonly http = inject(HttpClient);
  catalog(): Observable<EquipmentCategory[]> { return this.http.get<EquipmentCategory[]>('/api/v1/equipment-catalog'); }
  list(includeArchived = false): Observable<Place[]> {
    return this.http.get<Place[]>('/api/v1/student/places', { params: new HttpParams().set('includeArchived', includeArchived) });
  }
  get(placeId: string): Observable<Place> { return this.http.get<Place>(`/api/v1/student/places/${encodeURIComponent(placeId)}`); }
  create(input: PlaceInput): Observable<Place> { return this.http.post<Place>('/api/v1/student/places', input); }
  update(placeId: string, version: number, input: PlaceInput): Observable<Place> {
    return this.http.put<Place>(`/api/v1/student/places/${encodeURIComponent(placeId)}`, { version, ...input });
  }
  archive(placeId: string): Observable<Place> {
    return this.http.post<Place>(`/api/v1/student/places/${encodeURIComponent(placeId)}/archive`, {});
  }
  forStudent(linkId: string): Observable<TeacherPlace[]> {
    return this.http.get<TeacherPlace[]>(`/api/v1/teacher/students/${encodeURIComponent(linkId)}/places`);
  }
}
