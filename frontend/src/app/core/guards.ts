import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { ProfileRole } from './models';
import { SessionStore } from './session.store';

/** Ayuda de navegación: lleva a iniciar sesión si no hay sesión. El backend sigue siendo la autoridad. */
export const authGuard: CanActivateFn = (_route, state) => {
  const session = inject(SessionStore);
  const router = inject(Router);
  if (session.me()) return true;
  return router.createUrlTree(['/login'], { queryParams: { returnUrl: state.url } });
};

/** Quien ya tiene sesión no necesita ver el inicio de sesión ni el registro. */
export const guestGuard: CanActivateFn = () => {
  const session = inject(SessionStore);
  const router = inject(Router);
  return session.me() ? router.createUrlTree(['/app']) : true;
};

export function roleGuard(role: ProfileRole): CanActivateFn {
  return () => {
    const session = inject(SessionStore);
    const router = inject(Router);
    if (session.roles().includes(role)) return true;
    return router.createUrlTree(['/app/not-available']);
  };
}

/** Quita de la URL un parámetro que no debe quedar en el historial y lo devuelve (por ejemplo, un token). */
export function takeSafeReturnUrl(value: string | null | undefined): string {
  if (!value || !value.startsWith('/') || value.startsWith('//') || value.includes('://') || value.includes('\\')) return '/app';
  return value;
}
