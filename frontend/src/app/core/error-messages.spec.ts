import { messageFor } from './error-messages';
import { ApiError } from './models';

describe('messageFor', () => {
  it('traduce códigos estables a textos en español sin exponer el código', () => {
    const text = messageFor(new ApiError(401, 'invalid_credentials'));
    expect(text).toBe('El correo o la contraseña no son correctos.');
    expect(text).not.toContain('invalid_credentials');
  });

  it('usa un texto genérico ante códigos desconocidos o errores que no son de la API', () => {
    expect(messageFor(new ApiError(500, 'algo_raro'))).toContain('No pudimos completar');
    expect(messageFor(new Error('boom: stack interno'))).not.toContain('boom');
  });

  it('indica cuánto esperar cuando hay límite de intentos', () => {
    expect(messageFor(new ApiError(429, 'too_many_attempts', 20))).toContain('20 segundos');
    expect(messageFor(new ApiError(429, 'invitation_limit_reached', 300))).toContain('5 minutos');
  });

  it('cubre todos los errores del contrato con texto propio', () => {
    for (const code of ['token_invalid', 'password_too_short', 'password_too_common', 'cannot_invite_self', 'already_linked',
      'invitation_invalid', 'invitation_not_cancellable', 'account_exists', 'not_found', 'network', 'csrf_invalid']) {
      expect(messageFor(new ApiError(400, code))).not.toContain('No pudimos completar la operación');
    }
  });
});
