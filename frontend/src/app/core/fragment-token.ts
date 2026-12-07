/**
 * Lee un valor del fragmento de la URL (#token=...) y lo quita de la barra de direcciones. Los enlaces de los
 * correos llevan el token en el fragmento para que no llegue a registros de servidor ni a cabeceras Referer.
 * El valor solo se conserva en memoria mientras la pantalla lo necesita.
 */
export function takeFragmentParam(name: string, win: Window = window): string | null {
  const raw = win.location.hash.startsWith('#') ? win.location.hash.slice(1) : '';
  if (!raw) return null;
  const params = new URLSearchParams(raw);
  const value = params.get(name);
  if (value === null) return null;
  win.history.replaceState(win.history.state, '', win.location.pathname + win.location.search);
  return value;
}
