import { ApiError } from './models';

const MESSAGES: Record<string, string> = {
  invalid_credentials: 'El correo o la contraseña no son correctos.',
  too_many_attempts: 'Hiciste demasiados intentos. Espera un momento antes de volver a intentarlo.',
  token_invalid: 'El enlace no es válido o ya venció. Solicita uno nuevo.',
  new_password_required: 'Elige una contraseña nueva para continuar.',
  password_required: 'Escribe la contraseña que elegiste al crear la cuenta.',
  verification_password_invalid:
    'La contraseña no coincide con la que se usó al crear la cuenta. Si no creaste esta cuenta o no recuerdas la contraseña, ' +
    'regístrate de nuevo con este correo: te enviaremos un enlace para elegir una contraseña nueva.',
  password_too_short: 'La contraseña debe tener al menos 10 caracteres.',
  password_too_long: 'La contraseña es demasiado larga.',
  password_too_common: 'Esa contraseña es demasiado común. Elige otra.',
  email_invalid: 'Revisa el correo electrónico: no parece válido.',
  cannot_invite_self: 'No puedes invitarte a ti mismo.',
  already_linked: 'Ya tienes vinculada a esta persona.',
  invitation_limit_reached: 'Alcanzaste el límite de invitaciones por ahora. Inténtalo más tarde.',
  invitation_invalid: 'La invitación no es válida, ya venció o no corresponde a esta cuenta.',
  invitation_not_cancellable: 'Esta invitación ya fue aceptada y no se puede cancelar.',
  account_exists: 'Ya existe una cuenta con este correo. Inicia sesión para continuar con la invitación.',
  validation_error: 'Revisa los datos ingresados.',
  plan_version_conflict: 'La planificación cambió en otra pestaña o ventana. Vuelve a abrirla para ver la última versión antes de guardar.',
  plan_empty: 'Añade al menos un ejercicio antes de publicar.',
  plan_dates_invalid: 'La fecha de término debe ser igual o posterior a la de inicio.',
  plan_warnings_not_acknowledged: 'Confirma la advertencia para publicar.',
  exercise_unknown: 'Uno de los ejercicios ya no está disponible en el catálogo.',
  prescription_parameter_unknown: 'Uno de los parámetros no es válido.',
  prescription_value_out_of_range: 'Uno de los valores está fuera del rango permitido.',
  prescription_value_not_integer: 'Series, repeticiones y duración van sin decimales.',
  place_name_invalid: 'Escribe un nombre para el lugar (hasta 80 caracteres).',
  place_name_taken: 'Ya tienes un lugar activo con ese nombre. Elige otro.',
  place_limit_reached: 'Alcanzaste el máximo de lugares activos. Archiva alguno para añadir otro.',
  place_version_conflict: 'Este lugar cambió en otra pestaña o ventana. Vuelve a abrirlo antes de guardar.',
  place_archived: 'Este lugar está archivado y ya no se puede modificar.',
  equipment_unknown: 'Uno de los elementos ya no está disponible en el catálogo.',
  custom_equipment_invalid: 'Cada elemento adicional necesita un nombre de hasta 60 caracteres.',
  custom_equipment_duplicate: 'Hay elementos adicionales repetidos.',
  custom_equipment_limit: 'Puedes añadir hasta 30 elementos adicionales por lugar.',
  malformed_request: 'No pudimos procesar los datos enviados.',
  csrf_invalid: 'No pudimos validar tu solicitud. Vuelve a intentarlo.',
  unauthenticated: 'Tu sesión terminó. Inicia sesión de nuevo.',
  forbidden: 'No tienes permiso para hacer esto.',
  not_found: 'No encontramos lo que buscas. Puede que ya no esté disponible.',
  internal_error: 'Algo salió mal de nuestro lado. Inténtalo de nuevo en unos minutos.',
  network: 'No pudimos conectar con el servidor. Revisa tu conexión e inténtalo de nuevo.',
};

const GENERIC = 'No pudimos completar la operación. Inténtalo de nuevo.';

function waitText(seconds: number): string {
  if (seconds < 90) return `${Math.max(1, Math.round(seconds))} segundos`;
  return `${Math.ceil(seconds / 60)} minutos`;
}

/** Texto en español para el usuario. Nunca muestra códigos técnicos ni detalles internos. */
export function messageFor(error: unknown): string {
  if (!(error instanceof ApiError)) return GENERIC;
  const base = MESSAGES[error.code] ?? GENERIC;
  if (error.retryAfterSeconds && (error.code === 'too_many_attempts' || error.code === 'invitation_limit_reached')) {
    return `${base} Podrás volver a intentarlo en unos ${waitText(error.retryAfterSeconds)}.`;
  }
  return base;
}
