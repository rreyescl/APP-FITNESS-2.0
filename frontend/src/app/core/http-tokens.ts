import { HttpContextToken } from '@angular/common/http';

/** Peticiones cuyo 401 no significa «sesión vencida» (por ejemplo, restaurar la sesión al iniciar). */
export const SKIP_SESSION_EXPIRY = new HttpContextToken<boolean>(() => false);
export const CSRF_RETRIED = new HttpContextToken<boolean>(() => false);
