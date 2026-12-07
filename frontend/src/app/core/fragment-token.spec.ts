import { takeFragmentParam } from './fragment-token';

describe('takeFragmentParam', () => {
  afterEach(() => history.replaceState(null, '', '/'));

  it('lee el valor y lo quita de la barra de direcciones', () => {
    history.replaceState(null, '', '/verify-email?x=1#token=abc-123&resume=1');
    expect(takeFragmentParam('token')).toBe('abc-123');
    expect(location.hash).toBe('');
    expect(location.pathname + location.search).toBe('/verify-email?x=1');
  });

  it('devuelve null si no hay fragmento o falta el parámetro, sin tocar la URL', () => {
    history.replaceState(null, '', '/verify-email');
    expect(takeFragmentParam('token')).toBeNull();
    history.replaceState(null, '', '/verify-email#otro=1');
    expect(takeFragmentParam('token')).toBeNull();
    expect(location.hash).toBe('#otro=1');
  });
});
