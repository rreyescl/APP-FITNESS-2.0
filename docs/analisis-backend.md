# Análisis del Backend — `legacy/Código.gs`

> Fase: DISCOVERY AND SYSTEM ANALYSIS. Documento de ingeniería inversa.
> Toda la numeración de líneas refiere a `legacy/Código.gs`.

## 1. Visión general

El backend es un único archivo de Google Apps Script (V8, ~18.6 KB, 1.078 líneas) que combina:

- Un servidor web mínimo (`doGet`) que sirve una única página HTML.
- Una capa de "API" invocada desde el frontend mediante `google.script.run` (RPC de HtmlService).
- Automatizaciones de hoja de cálculo (`onEdit`, `onEditAlumnos`).
- Utilidades de parseo de planillas de entrenamiento.

No hay separación de capas, módulos ni inyección de dependencias: todas las funciones leen/escriben directamente sobre `SpreadsheetApp`.

## 2. Constantes globales (líneas 5–9)

| Constante | Línea | Valor (tipo) | Propósito |
|---|---|---|---|
| `CONFIG_ALUMNOS_ID` | 5 | ID de spreadsheet (hardcoded) | Planilla central de alumnos |
| `REGISTRO_ENTRENAMIENTOS_ID` | 6 | ID de spreadsheet (hardcoded) | Registro de entrenamientos completados |
| `REGISTRO_ENTRENAMIENTOS_HOJA` | 7 | `'REGISTRO_ENTRENAMIENTOS'` | Nombre de hoja dentro del registro |
| `EJERCICIOS_ID` | 8 | ID de spreadsheet (hardcoded) | Catálogo de ejercicios |
| `EJERCICIOS_HOJA` | 9 | `'EJERCICIOS'` | Nombre de hoja del catálogo |

**Observación:** los IDs de producción están embebidos en el código fuente. No existen variables de entorno ni configuración externalizada en Apps Script.

**Hallazgo sensible:** las funciones `buscarAlumnoPorCodigo` (l. 151), `obtenerPlanAlumno` (l. 213) y `obtenerEntrenamientosRealizados` (l. 657) contienen un **valor por defecto hardcoded de un código de acceso real de un alumno** (`if (!codigo) { codigo = 'XXXX-XXXX' }`). El código se omite aquí intencionalmente; ver `analisis-seguridad.md`.

## 3. Inventario de funciones

### 3.1 `doGet()` — línea 13

| Aspecto | Detalle |
|---|---|
| Responsabilidad | Punto de entrada web. Compila la plantilla `index` y la devuelve como página |
| Parámetros | Ninguno |
| Consulta | Ninguna |
| Modifica | Nada |
| Invoca | `HtmlService.createTemplateFromFile`, `evaluate` |
| Devuelve | `HtmlOutput` con título "Planificaciones de entrenamiento" |
| Invocada por | Plataforma Apps Script (navegación a la URL del web app) |
| Errores | Falla si no existe el archivo HTML `index` en el proyecto |

### 3.2 `include(filename)` — línea 20

| Aspecto | Detalle |
|---|---|
| Responsabilidad | Helper de plantilla: inserta el contenido de otro archivo HTML (usado para CSS/JS de Bootstrap) |
| Parámetros | `filename` (string) |
| Consulta | Archivos del proyecto Apps Script |
| Devuelve | Contenido HTML como string imprimible |
| Invocada por | Plantilla `index.html` (`<?!= include('bootstrap.min.css') ?>`, `include('bootstrap.bundle.min.js')`) |
| Errores | Falla si el archivo no existe |
| Nota | Apps Script busca `<nombre>.html`; por eso los archivos de Bootstrap tienen extensión `.html` |

### 3.3 `obtenerBaseEjercicios()` — línea 26

| Aspecto | Detalle |
|---|---|
| Responsabilidad | Cargar el catálogo completo de ejercicios (nombre + URL de video tutorial) |
| Parámetros | Ninguno |
| Consulta | Hoja `EJERCICIOS` (columnas A y B, desde fila 2) |
| Modifica | Nada |
| Invoca | `SpreadsheetApp.openById` |
| Devuelve | Array de `{ejercicio, video}` filtrando filas con ambas celdas no vacías |
| Invocada por | `obtenerPlanAlumno` (l. 248) |
| Errores | Lanza excepción si no existe la hoja `EJERCICIOS` |
| Detalle | Lee exactamente 2 columnas aunque la hoja pueda tener más (rango acotado, correcto) |

### 3.4 `buscarTutorialEjercicio(nombreEjercicio, baseEjercicios)` — línea 79

| Aspecto | Detalle |
|---|---|
| Responsabilidad | Buscar el video tutorial de un ejercicio por nombre |
| Parámetros | `nombreEjercicio` (texto de la planilla del alumno), `baseEjercicios` (array de 3.3) |
| Consulta | Solo el array en memoria |
| Devuelve | URL del video o `''` |
| Invocada por | `obtenerPlanAlumno` (l. 534) |
| Lógica de match | (1) coincidencia exacta en minúsculas; (2) el nombre base aparece **al comienzo** del texto del plan (para soportar sufijos tipo "2x15 5 K / 4x12 15 K") |
| Limitaciones | Búsqueda lineal O(n) por ejercicio; no maneja tildes ni variantes de nombre; un match por prefijo puede asociar un video incorrecto si dos ejercicios comparten prefijo (el primero en el catálogo gana) |

### 3.5 `buscarAlumnoPorCodigo(codigo)` — línea 150

| Aspecto | Detalle |
|---|---|
| Responsabilidad | Autenticación: localizar al alumno por código y verificar que esté activo |
| Parámetros | `codigo` (string). **Con fallback hardcoded a un código real si llega vacío** |
| Consulta | Hoja `ALUMNOS` de CONFIG_ALUMNOS, **rango completo** `getDataRange()` (también lee columna `Nombre` y cualquier otra columna) |
| Modifica | Nada |
| Devuelve | `{codigo, nombre, spreadsheetId}` o `null` |
| Invocada por | `obtenerPlanAlumno` (l. 235) |
| Errores | Lanza excepción si falta la hoja o alguna columna requerida (`Codigo`, `Nombre`, `Spreadsheet ID`, `Activo`) |
| Validación de estado | `Activo` debe ser booleano `true` o texto `'TRUE'` (comparación no estricta, sensible a mayúsculas en texto) |
| Observación | No hay límite de intentos ni normalización de formato del código más allá de `trim()` |

### 3.6 `obtenerPlanAlumno(codigo)` — línea 212

Función central del sistema (≈ 400 líneas). Es la **única invocada directamente desde el frontend** junto con `marcarComoRealizado`.

| Aspecto | Detalle |
|---|---|
| Responsabilidad | Validar código, abrir la planilla individual del alumno, parsear los entrenamientos, adjuntar videos y filtrar los ya realizados |
| Parámetros | `codigo`. Fallback hardcoded igual que 3.5 |
| Invoca | `buscarAlumnoPorCodigo`, `obtenerEntrenamientosRealizados`, `obtenerBaseEjercicios`, `esFondoNoBlanco`, `normalizarTexto`, `buscarTutorialEjercicio` |
| Consulta | CONFIG_ALUMNOS (vía 3.5), REGISTRO_ENTRENAMIENTOS (vía 3.8), EJERCICIOS (vía 3.3), y la planilla individual del alumno: `getDataRange().getValues()` + `getBackgrounds()` de todo el rango |
| Modifica | Nada (solo lectura) |
| Devuelve | `{nombre, spreadsheetId, entrenamientos[]}` donde cada entrenamiento es `{id, titulo, secciones[], fila, columna}` y cada sección `{nombre, ejercicios: [{texto, video}]}` |
| Errores | Lanza excepción si el código es inválido/alumno inactivo, o si la planilla del alumno no tiene la hoja `'Hoja 1'` (nombre hardcodeado) |

#### Algoritmo de parseo (comprobado estáticamente)

1. Convierte todos los valores a texto (fechas → `dd/MM/yyyy` con `Utilities.formatDate` y `Session.getScriptTimeZone()`), líneas 300–340.
2. Recorre la hoja **columna por columna**, y dentro de cada columna, fila por fila.
3. Una celda con texto y **fondo distinto de blanco** (`esFondoNoBlanco`, l. 621) inicia un nuevo "entrenamiento" (encabezado de día). El ID se genera como `spreadsheetId + '_col' + columna + '_fila' + fila`.
4. Al crear un entrenamiento se crea además una **sección inicial con nombre vacío** (l. 477–481) que acumula cualquier contenido previo a la primera sección con nombre.
5. Un texto que normalizado (`normalizarTexto`, l. 642) sea uno de: `warm up`, `strength`, `core`, `skill`, `wod`, `partner metabolic`, `partner core`, `partner wod` (l. 502–512) abre una **nueva sección** con ese nombre.
6. Cualquier otro texto bajo el encabezado se agrega como ejercicio de la sección actual, con su video si `buscarTutorialEjercicio` lo encuentra.
7. Los entrenamientos se ordenan por **fila y luego columna** (posición física en la hoja, l. 556–572), y se filtran los ya realizados por ID (l. 585–590).

#### Supuestos embebidos en el código (restricciones de facto)

- Cada día de entrenamiento es una **columna**; el encabezado del día se reconoce **solo por color de fondo**, no por patrón de texto.
- La hoja del alumno debe llamarse exactamente `Hoja 1`.
- La semántica de los entrenamientos depende del formato visual de la planilla (colores), no de una estructura de datos explícita.
- La lista de secciones reconocidas es fija; cualquier otra sección (p. ej. `cool down`, `metcon`) caería en la sección anterior como texto de ejercicio.

### 3.7 `esFondoNoBlanco(fondo)` — línea 621

Devuelve `true` si el color de fondo no es `#ffffff` ni `white` (case-insensitive). **No reconoce** `#ffffffff` (formato de 8 dígitos que puede devolver `getBackgrounds()`), `#fff` ni blancos con canal alfa; un encabezado con fondo blanco-en-formato-largo sería detectado como entrenamiento. Comportamiento no verificado contra datos reales; marcado como hipótesis.

### 3.8 `obtenerEntrenamientosRealizados(codigo)` — línea 656

| Aspecto | Detalle |
|---|---|
| Responsabilidad | Listar los IDs de entrenamiento ya completados por el alumno |
| Consulta | Hoja `REGISTRO_ENTRENAMIENTOS`, columnas 1–3 desde fila 2 |
| Devuelve | Array de strings (columna 2, `EntrenamientoID`) filtrado por código en columna 1 |
| Invocada por | `obtenerPlanAlumno`, `marcarComoRealizado` |
| Errores | Devuelve `[]` si no hay hoja o no hay datos (silencioso) |
| Nota | Fallback hardcoded de código igual que 3.5 |

### 3.9 `marcarComoRealizado(codigo, entrenamientoId)` — línea 695

| Aspecto | Detalle |
|---|---|
| Responsabilidad | Registrar un entrenamiento como completado |
| Parámetros | `codigo`, `entrenamientoId` (ambos desde el frontend) |
| Invoca | `obtenerEntrenamientosRealizados` (verificación de duplicados) |
| Modifica | `appendRow([codigo, entrenamientoId, new Date()])` en REGISTRO_ENTRENAMIENTOS |
| Devuelve | `true` (siempre, tanto si insertó como si ya existía) |
| Invocada por | Frontend (`google.script.run.marcarComoRealizado`, index.html l. 978) |
| Errores | Lanza excepción si código o ID vienen vacíos o no existe la hoja |
| **Crítico** | **No valida que `codigo` corresponda a un alumno activo, ni que `entrenamientoId` pertenezca a la planilla de ese alumno.** Cualquier par código/ID se acepta (ver `analisis-seguridad.md`) |
| Condiciones | La validación anti-duplicado es "leer todo y verificar"; no es atómica (carrera posible entre lectura y `appendRow`) |

### 3.10 `onEdit(e)` — línea 750 (trigger simple)

| Aspecto | Detalle |
|---|---|
| Responsabilidad | Generar código de alumno al escribir un Nombre |
| Disparador | Trigger **simple** `onEdit` (se ejecuta en toda edición de cualquier spreadsheet vinculado al proyecto; el propio filtro por nombre de hoja `'ALUMNOS'` (l. 796) limita el efecto) |
| Lógica | Si la hoja es `ALUMNOS`, fila ≥ 2, hay nombre (col. B) y no hay código (col. A) → genera código y lo escribe en A |
| Invoca | `generarCodigoAlumno` |
| Errores | Silenciosos; cualquier excepción aborta sin reintento |
| Conflicto | **Duplica la lógica de `onEditAlumnos`** (ver 3.12); además un trigger simple `onEdit` solo se dispara si el script está *bound* a la spreadsheet, lo cual no es verificable estáticamente |

### 3.11 `generarCodigoAlumno(hoja)` / `generarParteCodigo(caracteres, longitud)` / `codigoExiste(codigo, hoja)` — líneas 840 / 867 / 893

- Genera un código `AAAA-BBBB` con alfabeto sin caracteres ambiguos (`ABCDEFGHJKLMNPQRSTUVWXYZ23456789`, sin I, O, 0, 1).
- Unicidad verificada contra la columna A de la hoja (relectura completa por intento).
- Usa `Math.random()` (no criptográficamente seguro; aceptable para códigos de 8 caracteres sin registro de intentos, pero es un factor en el análisis de seguridad).
- Invocadas por `onEdit` y `onEditAlumnos`.

### 3.12 `crearTriggerAlumnos()` — línea 928 (trigger instalable)

- Elimina cualquier trigger existente cuya handler sea `onEditAlumnos` y crea uno nuevo `forSpreadsheet(CONFIG_ALUMNOS).onEdit()`.
- **Debe ejecutarse manualmente** (desde el editor o un menú); no hay evidencia de que se haya ejecutado en producción (ver `preguntas-pendientes`).
- No hay protección contra que un usuario lo ejecute repetidas veces más allá del borrado previo (que la hace idempotente).

### 3.13 `onEditAlumnos(e)` — línea 965 (handler del trigger instalable)

- Igual propósito que `onEdit` pero con verificación explícita del **ID** de la spreadsheet (debe ser CONFIG_ALUMNOS) y de la hoja (`ALUMNOS`), y filtro por columna B (Nombre).
- Antes de generar, escribe `'GENERANDO...'` en la celda del código y hace `flush()`, luego escribe el código definitivo.
- **Interacción peligrosa con `onEdit` (contradicción verificada):** si ambos triggers están activos sobre la misma spreadsheet, la secuencia es: (1) `onEditAlumnos` escribe `GENERANDO...` en columna A; (2) esa escritura dispara `onEdit`/`onEditAlumnos` de nuevo; (3) `onEdit` ve `codigoActual = 'GENERANDO...'` (no vacío) y no actúa; pero si `onEdit` se dispara entre la escritura del nombre y la del `GENERANDO...` (condición de carrera), **ambos generan y escriben códigos**, quedando uno. El resultado neto probable es un solo código, pero la doble vía de generación es innecesaria y no determinista. Marcado como contradicción interna.

## 4. Mapa de invocaciones

```mermaid
graph TD
    doGet -->|sirve| indexHtml[index.html]
    front[index.html / google.script.run] --> obtenerPlanAlumno
    front --> marcarComoRealizado
    obtenerPlanAlumno --> buscarAlumnoPorCodigo
    obtenerPlanAlumno --> obtenerEntrenamientosRealizados
    obtenerPlanAlumno --> obtenerBaseEjercicios
    obtenerPlanAlumno --> esFondoNoBlanco
    obtenerPlanAlumno --> normalizarTexto
    obtenerPlanAlumno --> buscarTutorialEjercicio
    marcarComoRealizado --> obtenerEntrenamientosRealizados
    onEdit --> generarCodigoAlumno
    onEditAlumnos --> generarCodigoAlumno
    generarCodigoAlumno --> generarParteCodigo
    generarCodigoAlumno --> codigoExiste
    crearTriggerAlumnos -.crea.-> onEditAlumnos
```

## 5. Funciones por origen de invocación

| Origen | Funciones |
|---|---|
| Frontend (`google.script.run`) | `obtenerPlanAlumno`, `marcarComoRealizado` |
| Trigger simple | `onEdit` |
| Trigger instalable | `onEditAlumnos` (creado por `crearTriggerAlumnos`) |
| Manual (editor) | `crearTriggerAlumnos` |
| Plataforma web | `doGet` |
| Internas | `include`, `obtenerBaseEjercicios`, `buscarTutorialEjercicio`, `buscarAlumnoPorCodigo`, `esFondoNoBlanco`, `normalizarTexto`, `obtenerEntrenamientosRealizados`, `generarCodigoAlumno`, `generarParteCodigo`, `codigoExiste` |

## 6. Funciones obsoletas o redundantes

- **`onEdit` (l. 750) vs `onEditAlumnos` (l. 965):** duplican la generación de códigos con criterios distintos (nombre de hoja vs ID de spreadsheet). El propio código contiene el comentario "Solo trabajar sobre CONFIG_ALUMNOS" en ambas, con enfoques diferentes. Es probable que `onEdit` sea la versión antigua y `onEditAlumnos` la vigente (hipótesis; confirmar con el desarrollador).
- Bloques de código comentados extensos dentro de `obtenerPlanAlumno` (versiones previas del parseo, l. 452–476, 516–530) y en `onEditAlumnos` (l. 1041–1047): evidencia de iteración por ensayo, sin limpieza.
- `console.log` de depuración dispersos, incluyendo logs que exponen el código recibido y el nombre del alumno (l. 219, 241, 244, 615): en Apps Script estos van a Stackdriver/Cloud Logging y son visibles para cualquier editor del proyecto.

## 7. Estado del arte del archivo

- Formato vertical ultra-espaciado (una sentencia por línea con saltos) que multiplica el tamaño sin aportar valor.
- Mezcla de español/inglés en identificadores.
- Sin pruebas, sin control de versiones local, sin documentación de despliegue.

## 8. Preguntas derivadas (ver `preguntas-pendientes.md` cuando se genere)

1. ¿Está el script *bound* a alguna spreadsheet o es un proyecto standalone? (determina si `onEdit` simple funciona).
2. ¿Se ejecutó alguna vez `crearTriggerAlumnos`?
3. ¿Cuántas planillas de alumnos existen en producción (solo hay 2 en `legacy/`)?
4. ¿Quién edita CONFIG_ALUMNOS (entrenador) y con qué frecuencia?
