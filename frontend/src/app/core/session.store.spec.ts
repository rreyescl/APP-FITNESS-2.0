import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { SessionStore } from './session.store';

describe('SessionStore', () => {
  let session: SessionStore;
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    session = TestBed.inject(SessionStore);
    http = TestBed.inject(HttpTestingController);
  });

  it('restaura la sesión con /me y deduce los roles de los perfiles', async () => {
    const p = session.restore();
    http.expectOne('/api/v1/me').flush({ personId: 'p', displayName: 'Dual', profiles: ['TEACHER', 'STUDENT'] });
    await p;
    expect(session.ready()).toBe(true);
    expect(session.hasSeveralRoles()).toBe(true);
    expect(session.isTeacher() && session.isStudent()).toBe(true);
  });

  it('sin sesión (401) queda anónimo y listo, sin marcar sesión vencida', async () => {
    const p = session.restore();
    http.expectOne('/api/v1/me').flush({ code: 'unauthenticated' }, { status: 401, statusText: 'x' });
    await p;
    expect(session.me()).toBeNull();
    expect(session.ready()).toBe(true);
    expect(session.expired()).toBe(false);
  });

  it('cerrar sesión limpia el estado aunque el servidor no responda', async () => {
    session.set({ personId: 'p', displayName: 'A', profiles: ['TEACHER'] });
    const p = session.logout();
    http.expectOne('/api/v1/auth/sessions/current').error(new ProgressEvent('error'));
    await p;
    expect(session.me()).toBeNull();
  });

  it('no guarda nada en el almacenamiento del navegador', () => {
    session.set({ personId: 'p', displayName: 'A', profiles: ['TEACHER'] });
    expect(localStorage.length).toBe(0);
    expect(sessionStorage.length).toBe(0);
  });
});
