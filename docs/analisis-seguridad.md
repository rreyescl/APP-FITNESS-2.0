# Análisis de Seguridad

> Fase: DISCOVERY AND SYSTEM ANALYSIS. Evaluación estática.
> Se distinguen **vulnerabilidades comprobadas** (verificables en el código) de **riesgos potenciales** (dependen del despliegue o del uso).
> No se reproducen códigos, nombres ni IDs reales.

## 1. Modelo de autenticación

- Autenticación por **código de acceso compartido** (8 caracteres, alfabeto de 32 símbolos, formato `AAAA-BBBB`), sin usuario/contraseña, sin sesión, sin MFA, sin expiración.
- Espacio de claves: 32⁸ ≈ 1,1 × 10¹² combinaciones; con el alfabeto reducido (sin I, O, 0, 1) sigue siendo alto para fuerza bruta manual, pero:
  - No hay **límite de intentos** ni bloqueo (riesgo potencial de fuerza bruta contra el web app, mitigado solo por la lentitud de Apps Script).
  - El código viaja en cada request RPC y se guarda en `localStorage` en texto plano.
- La "sesión" es meramente el código recordado por el navegador.

## 2. Vulnerabilidades comprobadas

### V1. Omisión de autorización en `marcarComoRealizado` (Código.gs:695)

La función recibe `codigo` y `entrenamientoId` **ambos desde el cliente** y los escribe sin verificar que el ID pertenezca a la planilla de ese alumno. Un usuario con un código válido puede registrar entrenamientos con IDs arbitrarios (incluidos IDs de la planilla de **otro alumno**, ya que el formato `spreadsheetId_col{c}_fila{f}` es predecible y el `spreadsheetId` se entrega en la respuesta del plan). Efectos: contaminar el registro de otro alumno, "completar" entrenamientos inexistentes, desincronizar el estado de un tercero.

**Impacto:** integridad de datos, acoso/ataque dirigido. **Comprobado por lectura de código.**

### V2. Fuga del `spreadsheetId` del alumno en la respuesta del plan (Código.gs: retorno de `obtenerPlanAlumno`)

El frontend no lo usa, pero el navegador de cada alumno lo recibe. Combinado con V1 permite fabricar IDs de entrenamientos ajenos. Además, cualquier ID de spreadsheet de Google es una referencia directa al recurso si el atacante tiene permisos de Drive o si la planilla es pública por enlace (no verificable estáticamente → la fuga está comprobada, el acceso posterior es potencial).

### V3. Código de alumno embebido como valor por defecto en el backend (Código.gs:151, 213, 657)

Tres funciones sustituyen un código vacío por **el código real de un alumno**. Si el frontend validara el vacío (lo hace hoy), la puerta se abre con cualquier cliente directo del API (p. ej. llamadas desde Apps Script de terceros si el web app está desplegado con acceso "cualquiera"). Un atacante que llame a `obtenerPlanAlumno('')` obtendría el plan de ese alumno. La explotabilidad depende de la configuración de despliegue (ver R1), pero el código es **comprobado**.

### V4. Mensajes de error que exponen información interna

- `error.message` del backend se muestra tal cual al usuario final (index.html `mostrarError`).
- El mensaje `"El archivo de {nombre del alumno} no tiene una hoja llamada 'Hoja 1'"` filtra el **nombre real del alumno**.
- `console.log` del backend registran código recibido, nombre del alumno y spreadsheet ID (Código.gs:219, 241–247, 615) → quedan en Cloud Logging del proyecto.

### V5. Sin validación server-side del formato y estado en `marcarComoRealizado`

Además de V1: no se verifica que el alumno esté **activo** al registrar (solo al cargar el plan). Un alumno desactivado puede seguir registrando entrenamientos si conserva su código.

## 3. Riesgos potenciales (dependen del despliegue, no verificables estáticamente)

### R1. Modelo de despliegue del web app

No hay manifiesto (`appsscript.json`) ni configuración de despliegue en el repositorio. Si el web app está publicado como **"Execute as: Me" / "Anyone"**, el endpoint es anónimo y la superficie de V1/V3 es total. Si es "Anyone with Google account", la autenticación de Google mitiga parcialmente. **Pregunta prioritaria para el desarrollador.**

### R2. Permisos de las planillas

Los IDs embebidos en el código apuntan a planillas reales. Su confidencialidad depende de la configuración de Drive (compartidas por enlace, dominio, etc.). No verificable sin acceso.

### R3. `Math.random()` para la generación de códigos

No es criptográficamente seguro. Riesgo bajo dado el espacio de claves, pero si un observador conoce el alfabeto y el momento aproximado de generación, la búsqueda de candidatos es factible computacionalmente. Riesgo residual.

### R4. `localStorage` como almacén de credencial

El código queda legible en el dispositivo (navegadores compartidos, equipo del gimnasio). Sin logout.

### R5. iframe de YouTube

El iframe carga URLs del catálogo. Si alguien con acceso a EJERCICIOS introduce una URL maliciosa que pase las regex, `convertirYoutubeEmbed` devuelve `''` (safe) salvo patrones `youtube.com/watch?v=` controlados. Riesgo bajo, pero el catálogo es editable por humanos sin validación.

## 4. Protección contra solicitudes manipuladas

- **No existe.** No hay token de sesión, nonce, ni verificación de contexto en `google.script.run` (el propio modelo de Apps Script confía en el canal). Cualquier código válido otorga las dos operaciones (`obtenerPlanAlumno`, `marcarComoRealizado`) sin distinción.
- El único control de duplicados en el registro es read-then-append (no atómico).

## 5. Riesgos de concurrencia

- **Lectura-escritura no atómica en `marcarComoRealizado`:** dos peticiones simultáneas del mismo alumno pueden leer `realizados` antes de que cualquiera escriba y duplicar la fila (duplicación; la lógica del plan la tolera porque `includes` en el filtro, pero la tabla acumula filas).
- **Generación de códigos bajo trigger:** `codigoExiste` relee la columna A; si el profesor pega varios nombres de golpe (edición masiva), cada fila dispara un trigger que puede leer un estado parcial. `GENERANDO...` mitiga parcialmente (una celda en curso es "no vacía" para el otro trigger), a costa de introducir un estado intermedio que un `onEdit` concurrente interpretaría como código existente.
- **Apps Script no garantiza orden ni unicidad de ejecución de triggers.**

## 6. Manejo de errores y exposición de información

- Excepciones de backend llegan al cliente con su mensaje original (V4).
- No hay logging estructurado, ni auditoría, ni métricas.
- `console.log` con datos sensibles (V4) es el único rastro de ejecución.

## 7. Matriz de riesgos

| ID | Hallazgo | Tipo | Severidad | Verificado |
|---|---|---|---|---|
| V1 | Falta de autorización en `marcarComoRealizado` | Vulnerabilidad | Alta | Sí (código) |
| V2 | Fuga de `spreadsheetId` al cliente | Vulnerabilidad | Media-Alta | Sí (código) |
| V3 | Código de alumno como default en backend | Vulnerabilidad | Media (según R1) | Sí (código) |
| V4 | Errores/logs que exponen nombre, código, IDs | Vulnerabilidad | Media | Sí (código) |
| V5 | Registro sin verificar estado activo | Vulnerabilidad | Media | Sí (código) |
| R1 | Modelo de despliegue desconocido | Riesgo | Crítico para calificar V1/V3 | No (falta `appsscript.json`) |
| R2 | Permisos Drive de planillas | Riesgo | Desconocida | No |
| R3 | `Math.random()` en códigos | Riesgo | Baja | Sí |
| R4 | Credencial en `localStorage` | Riesgo | Baja-Media | Sí |
| R5 | URLs del catálogo en iframe | Riesgo | Baja | Sí |

## 8. Preguntas que condicionan la evaluación

1. ¿Cómo está desplegado el web app (quién puede ejecutarlo: cualquiera / con cuenta Google / solo dominio)?
2. ¿Los IDs de las planillas están compartidos por enlace fuera del proyecto?
3. ¿Ha habido incidentes de códigos filtrados o registro anómalo en REGISTRO_ENTRENAMIENTOS?
4. ¿Quién más tiene rol de editor en el proyecto Apps Script (acceso a los logs con códigos y nombres)?
