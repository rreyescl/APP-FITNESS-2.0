# Análisis del Frontend — `legacy/index.html`

> Fase: DISCOVERY AND SYSTEM ANALYSIS. Documento de ingeniería inversa.
> Toda la numeración de líneas refiere a `legacy/index.html`.

## 1. Visión general

Aplicación de una sola página (SPA mínima) servida por `HtmlService` con plantilla procesada en servidor (`<?!= ... ?>`). No hay framework propio: HTML + CSS propio + Bootstrap 5.3.3 embebido + JavaScript vanilla en un solo `<script>`.

Estructura del documento:

| Sección | Líneas (aprox.) | Contenido |
|---|---|---|
| `<head>` | 1–420 | Metadatos, `include('bootstrap.min.css')`, CSS embebido (~350 líneas) |
| `<body>` HTML | 421–520 | Cabecera, login, contenedor de resultado, modal de tutorial |
| `<script>` | 521–1185 | Toda la lógica de cliente |
| Bootstrap JS | 1189 | `include('bootstrap.bundle.min.js')` |

## 2. Estructura de la interfaz

La página tiene **una sola pantalla** con tres zonas dinámicas:

1. **Cabecera** (`.app-header`): título "Mi Plan de Entrenamiento por Coach: ..." + subtítulo con instrucción de ingresar el código. **Contiene el nombre del coach en texto plano** (dato semi-personal; no se reproduce aquí).
2. **Login** (`#login`): input `#codigo` (texto, `autocomplete="off"`, `autocapitalize="characters"`, placeholder con formato de código) + botón "CARGAR PLAN".
3. **Resultado** (`#resultado`): contenedor donde se renderiza todo el plan por innerHTML.
4. **Modal de tutorial** (`#tutorialModal`): Bootstrap modal con iframe 16:9 (`#tutorialVideo`) y título (`#tutorialModalTitulo`).

No existen pantallas de administración, historial ni navegación entre vistas: la única "navegación" es login → plan.

### Responsive

- CSS propio: `max-width: none` en móvil, `max-width: 720px` centrado desde 768px (l. ~365), base 17px, botones de 56px de alto (táctil).
- `viewport` configurado. Enfoque mobile-first razonable.

## 3. Formularios y validaciones

- **Un solo campo** (`#codigo`). No es un `<form>`: es input + botón con `onclick`. **No hay validación de formato** (longitud/patrón `XXXX-XXXX`), solo:
  - `trim()` + `toUpperCase()` en cliente (l. 539–544).
  - Rechazo de vacío con mensaje "Ingresa tu código de acceso." (l. 546).
- `autocapitalize="characters"` ayuda en móvil.
- **No hay validación de patrón en el navegador ni en el servidor** (el backend solo compara con la columna `Codigo`).

## 4. Funciones JavaScript del cliente

| Función | Línea | Responsabilidad |
|---|---|---|
| `cargarPlan()` | 536 | Valida el input, guarda `codigoActual`, muestra spinner, llama al backend |
| `mostrarPlan(plan)` | 661 | Renderiza el plan completo por template strings |
| `mostrarError(error)` | 899 | Delega en `mostrarMensaje` con `error.message` |
| `mostrarMensaje(mensaje)` | 916 | Renderiza una tarjeta de mensaje genérica |
| `escapeHtml(texto)` | 943 | Escapa `& < > " '` antes de insertar en HTML |
| `marcarComoRealizado(id, boton)` | 971 | Llama al backend para registrar y anima la remoción de la tarjeta |
| `verTutorial(url, nombreEjercicio)` | 1024 | Abre el modal con el video embebido |
| `convertirYoutubeEmbed(url)` | 1064 | Convierte URLs de YouTube (shorts / watch / youtu.be) a embed |
| Listener `DOMContentLoaded` | 1137 | Autologin: recupera `codigoAlumno` de `localStorage` y recarga |
| Listener `hidden.bs.modal` | 1167 | Limpia el `src` del iframe al cerrar el modal |
| Variable global `codigoActual` | 534 | Código en memoria para `marcarComoRealizado` |

Existe además una **versión anterior completa de `cargarPlan` comentada** (l. 607–659), que no guardaba en `localStorage` ni normalizaba a mayúsculas: evidencia de iteración.

## 5. Llamadas `google.script.run`

### 5.1 `obtenerPlanAlumno(codigo)` — l. 580

- **Envía:** un string (el código en mayúsculas).
- **Éxito:** guarda el código en `localStorage.codigoAlumno` y llama `mostrarPlan(plan)`.
- **Fallo:** `mostrarError(error)`; el backend propaga el `.message` de la excepción (p. ej. "Código de acceso inválido o alumno inactivo").
- **Respuesta esperada (estructura):** `{nombre, spreadsheetId, entrenamientos: [{id, titulo, secciones: [{nombre, ejercicios: [{texto, video}]}]}]}`.

**Contradicción frontend/backend (verificada):** el backend incluye `spreadsheetId` (ID real de la planilla del alumno) en la respuesta. El frontend no lo usa, pero **viaja al navegador de cualquier alumno autenticado**. Riesgo de fuga de identificador sensible (ver `analisis-seguridad.md`).

### 5.2 `marcarComoRealizado(codigo, id)` — l. 978

- **Envía:** `codigoActual` (string en memoria) y el `id` del entrenamiento (interpolado en el `onclick` generado).
- **Éxito:** deshabilita el botón, desvanece y elimina la tarjeta.
- **Fallo:** rehabilita el botón y muestra `error.message`.

## 6. Renderizado del plan (mostrarPlan)

Comprobado estáticamente:

1. Cabecera "Hola, {nombre}" con `escapeHtml`.
2. Si no hay entrenamientos: tarjeta "No hay entrenamientos disponibles." (nota: texto estático, **sin** escape, pero constante).
3. Por cada entrenamiento: tarjeta `.workout-card` con título (encabezado del día), secciones con `.section-title`, ejercicios como `.exercise` con `texto` y botón "🎥 Ver tutorial" si hay `video`.
4. Botón "✓ MARCAR COMO REALIZADO" con `onclick` que interpola `escapeHtml(entrenamiento.id)` **entre comillas simples** dentro de un atributo HTML.

**Riesgo de XSS (comprobado como diseño frágil):** `escapeHtml` escapa las comillas simples como `&#039;`, lo que neutraliza el breakout del atributo. El escape es correcto para los tres contextos (texto, atributo, y argumento JS en onclick — este último escapado con la misma función, que es *insuficiente en general* para un contexto JS, pero al ir dentro de un atributo HTML el escape HTML lo hace seguro). Conclusión: **no se encontró vector de XSS activo**, pero el patrón "onclick con interpolación" es frágil ante cambios futuros.

- **IDs de entrenamiento interpolados:** contienen el `spreadsheetId` del alumno (formato `id_col{c}_fila{f}`). Ver sección 9.

## 7. Estados de carga y mensajes

- **Carga:** spinner Bootstrap + "Cargando tu planificación..." (l. 564–574). Sin timeout ni cancelación.
- **Guardado:** botón → "GUARDANDO..." con `disabled` (l. 974–976).
- **Errores:** texto del `error.message` del backend, sin códigos ni clasificación. El usuario puede ver mensajes internos (p. ej. "El archivo de {nombre} no tiene una hoja llamada 'Hoja 1'", que **expone el nombre del alumno** en el mensaje de error).

## 8. Persistencia local

- `localStorage.codigoAlumno`: se escribe tras un login exitoso (l. 588) y se lee en `DOMContentLoaded` (l. 1137) para autocompletar y **cargar el plan automáticamente** sin reingreso del código.
- No hay logout ni forma de borrar el código desde la UI (solo borrando datos del navegador).
- `localStorage` no es seguro para credenciales: cualquier script en la página (o un familiar con acceso al dispositivo) lo lee.

## 9. Videos tutoriales

- `convertirYoutubeEmbed` soporta tres formatos de URL de YouTube; cualquier otra URL devuelve `''` → el botón no se muestra (porque el backend solo envía `video` si hay match; en realidad si la URL no matchea, `iframe.src` quedaría vacío; el botón solo se muestra si `ejercicio.video` es truthy, y `video` es el URL original del catálogo, no el convertido: si el catálogo tuviera una URL no-YouTube, el botón aparecería y el modal quedaría con `src=''`). Caso límite documentado, no observado en datos.
- El iframe tiene `allow="accelerometer; autoplay; ..."` y `allowfullscreen`.
- Al cerrar el modal se limpia `src` (buena práctica: detiene la reproducción).

## 10. Dependencias externas

| Dependencia | Cómo se carga | Versión |
|---|---|---|
| Bootstrap CSS | `include('bootstrap.min.css')` (archivo local embebido) | 5.3.3 |
| Bootstrap JS + Popper | `include('bootstrap.bundle.min.js')` | 5.3.3 |
| YouTube (embeds) | iframe en runtime | — |

Los `link`/`script` de CDN están comentados (l. 33–38, 1187–1189): se decidió embeber los recursos, presumiblemente por la restricción de `HtmlService` con iframes externos (CSP). No hay CDN externo en ejecución.

## 11. Accesibilidad y detalle

- `lang="es"`, labels asociados, `aria-label` en botón de cierre del modal.
- No hay manejo de foco tras renderizar, ni `aria-live` para mensajes.
- `<base target="_top">` (estándar en web apps de Apps Script).

## 12. Contradicciones frontend/backend detectadas

1. `spreadsheetId` viaja en la respuesta pero no se usa en el frontend (fuga de dato).
2. El frontend asume que "no hay entrenamientos" significa "todos completados" indistintamente de la causa real (alumno sin plan, plan vacío o todo realizado); el backend no distingue.
3. El código por defecto del backend (cuando `codigo` llega vacío) es inalcanzable desde este frontend (valida vacío antes de llamar), pero existiría si se llamara a la API por otro medio.
4. `marcarComoRealizado` del frontend envía `codigoActual`, pero el backend no valida que ese código pertenezca al alumno de la sesión: el frontend es la única "garantía" de consistencia, y es falsificable.

## 13. Preguntas derivadas

1. ¿Se desea que el alumno conserve su sesión (localStorage) o es un requisito de seguridad que no la conserve?
2. ¿El mensaje de error que expone el nombre del alumno en "El archivo de X no tiene una hoja..." fue observado en producción?
3. ¿Existe alguna otra versión del frontend (el archivo tiene bloques comentados que sugieren evolución activa)?
