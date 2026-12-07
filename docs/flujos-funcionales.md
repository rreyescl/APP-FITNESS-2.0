# Flujos Funcionales Reconstruidos

> Fase: DISCOVERY AND SYSTEM ANALYSIS. Reconstrucción estática a partir de `legacy/Código.gs` y `legacy/index.html`.
> Convención: [FE] = función del frontend (index.html), [BE] = función del backend (Código.gs). Se indica línea entre paréntesis.

## A. Acceso de un alumno mediante código

**Origen:** usuario abre la URL del web app.

```mermaid
sequenceDiagram
    participant U as Alumno (navegador)
    participant FE as index.html
    participant BE as Apps Script
    participant S as Google Sheets

    U->>BE: GET (URL del web app)
    BE->>BE: doGet (Código.gs:13)
    BE->>FE: HTML compilado (doGet + include)
    U->>FE: escribe código / o ya está en localStorage
    FE->>FE: cargarPlan (index:536) — trim + toUpperCase
    FE->>FE: guarda codigoActual, muestra spinner
    FE->>BE: google.script.run.obtenerPlanAlumno(codigo)
```

- Si hay `localStorage.codigoAlumno`, el `DOMContentLoaded` (index:1137) autocompleta el input y dispara `cargarPlan` automáticamente (autologin).
- El código se persiste en `localStorage` **solo tras una respuesta exitosa** (index:588).

## B. Validación del código y estado del alumno

**[BE] `obtenerPlanAlumno` (Código.gs:212) → [BE] `buscarAlumnoPorCodigo` (Código.gs:150)**

```mermaid
flowchart TD
    codigo[Codigo recibido] --> trim[trim + String]
    trim --> buscar[buscarAlumnoPorCodigo]
    buscar --> openConfig[Abrir CONFIG_ALUMNOS por ID hardcoded]
    openConfig --> hoja{Existe hoja ALUMNOS?}
    hoja -- No --> error1[Excepción]
    hoja -- Sí --> columnas{Columnas Codigo, Nombre, Spreadsheet ID, Activo presentes?}
    columnas -- No --> error2[Excepción]
    columnas -- Sí --> scan[Leer getDataRange completo y recorrer filas]
    scan --> match{Codigo de fila == codigo?}
    match -- No (fin de tabla) --> nulo[return null]
    match -- Sí --> activo{Activo == true o 'TRUE'?}
    activo -- No --> nulo
    activo -- Sí --> alumno[return codigo, nombre, spreadsheetId]
    nulo --> error3[Excepción: 'Código de acceso inválido o alumno inactivo']
```

Datos consultados: hoja `ALUMNOS` completa (todas las columnas). Datos modificados: ninguno.
Validaciones del servidor: existencia de hoja, existencia de columnas, coincidencia de código, estado activo. **No** hay: límite de intentos, normalización de mayúsculas (el código se compara tal cual tras `trim`), expiración por tiempo.

## C. Recuperación de la planificación individual

Continuación de `obtenerPlanAlumno` (Código.gs:212):

1. [BE] `obtenerEntrenamientosRealizados(codigo)` (Código.gs:656): lee REGISTRO_ENTRENAMIENTOS (cols 1–3, desde fila 2) y devuelve los IDs ya completados.
2. [BE] `obtenerBaseEjercicios()` (Código.gs:26): lee el catálogo EJERCICIOS (cols A–B) completo.
3. Abre la planilla individual por `alumno.spreadsheetId` y su hoja **`Hoja 1`** (nombre fijo).
4. Lee `getDataRange().getValues()` **y** `.getBackgrounds()` de todo el rango.
5. Convierte valores a texto (fechas → dd/MM/yyyy según zona horaria del script).

Datos consultados: 3 spreadsheets + la planilla del alumno. Nada se modifica.

## D. Interpretación de semanas y días

Algoritmo del parseo (Código.gs, líneas ~400–595). **Cada columna de la hoja del alumno es potencialmente un día**:

```mermaid
flowchart TD
    col[Por cada columna] --> fila[Por cada fila de la columna]
    fila --> vacio{Celda vacía?}
    vacio -- Sí --> fila
    vacio -- No --> fondo{Fondo no blanco? esFondoNoBlanco:621}
    fondo -- Sí --> nuevo[Nuevo entrenamiento: título = texto, id = spreadsheetId_col{c}_fila{f}, crea sección inicial sin nombre]
    fondo -- No --> hayEnt{¿Ya hay encabezado abierto?}
    hayEnt -- No --> fila
    hayEnt -- Sí --> seccion{Texto normalizado ∈ warm up, strength, core, skill, wod, partner metabolic, partner core, partner wod? normalizarTexto:642}
    seccion -- Sí --> nuevaSec[Nueva sección con ese nombre]
    seccion -- No --> ejercicio[Agrega {texto, video} a la sección actual. video = buscarTutorialEjercicio:79]
    nuevo --> fila
    nuevaSec --> fila
    ejercicio --> fila
```

- El "encabezado de día" se detecta **exclusivamente por color de fondo** (cualquier color ≠ blanco).
- El orden final de los entrenamientos es por **posición física** (fila, luego columna), no por fecha ni por semántica de "semana".
- El sistema **no tiene concepto explícito de semana**: la vigencia "Desde/Hasta" que aparece como columna en CONFIG_ALUMNOS y como textos en las planillas de alumnos ("Vigencia desde/hasta") no es interpretada por el código.

**Hipótesis (no comprobable estáticamente):** las planillas se organizan por bloques semanales donde cada bloque tiene un encabezado con fondo de color; el profesor agrega nuevas columnas con el tiempo. Confirmar con el desarrollador.

## E. Identificación de entrenamientos disponibles

- Tras ordenar, `obtenerPlanAlumno` filtra: `entrenamientos.filter(e => !realizados.includes(e.id))` (Código.gs:~585).
- El ID incluye la posición (`_col{c}_fila{f}`): si el profesor **inserta o reordena filas/columnas** en la planilla del alumno, los IDs de entrenamientos ya registrados **dejan de coincidir** y un entrenamiento completado puede volver a aparecer como disponible (y viceversa). Riesgo estructural comprobado por diseño del ID.
- "Disponible" = no está en el registro; no hay control de vigencia temporal en el servidor.

## F. Catálogo de ejercicios y videos tutoriales

- [BE] `obtenerBaseEjercicios` (Código.gs:26) lee el catálogo una vez por carga de plan.
- [BE] `buscarTutorialEjercicio` (Código.gs:79): match exacto (case-insensitive) o por prefijo (nombre del catálogo al inicio del texto del plan).
- El video viaja con cada ejercicio en la respuesta al frontend.
- [FE] `verTutorial` (index:1024) + `convertirYoutubeEmbed` (index:1064) convierten la URL a embed y abren el modal.
- Cadena completa: planilla alumno → texto del ejercicio → catálogo → URL de YouTube → iframe.

**Limitación comprobada:** el match es O(n·m) y sensible a variantes de nombre (tildes, abreviaturas); los ejercicios sin match muestran la rutina sin botón de tutorial.

## G. Marcado de un entrenamiento como completado

```mermaid
sequenceDiagram
    participant U as Alumno
    participant FE as index.html
    participant BE as Código.gs
    participant R as REGISTRO_ENTRENAMIENTOS

    U->>FE: clic en '✓ MARCAR COMO REALIZADO'
    FE->>FE: marcarComoRealizado(id, boton) — index:971, deshabilita botón 'GUARDANDO...'
    FE->>BE: google.script.run.marcarComoRealizado(codigoActual, id)
    BE->>BE: trim de ambos parámetros (Código.gs:695)
    BE->>BE: obtenerEntrenamientosRealizados(codigo) — Código.gs:656
    BE->>R: leer hoja completa (cols 1-3)
    BE->>BE: ¿id ya registrado para el código?
    alt No registrado
        BE->>R: appendRow([codigo, entrenamientoId, new Date()])
    end
    BE-->>FE: true
    FE->>FE: desvanece y elimina la tarjeta
```

Datos modificados: **una fila nueva** en REGISTRO_ENTRENAMIENTOS. Fecha = `new Date()` (hora del servidor Apps Script).
**Sin validación de que el ID pertenezca al alumno del código** (ver `analisis-seguridad.md`).

## H. Registro de la actividad del alumno

- Única tabla de actividad: `REGISTRO_ENTRENAMIENTOS` (columnas: Codigo, EntrenamientoID, Fecha).
- La actividad se registra solo al marcar completado. No hay log de accesos, intentos fallidos, ni consultas.
- La "historia" del alumno solo es reconstruible cruzando REGISTRO con las planillas (IDs posicionales).
- La actividad de administración (alta de alumnos, generación de códigos) no se registra en ningún lado salvo los `console.log` del backend (visibles en Cloud Logging del proyecto Apps Script).

## I. Gestión de alumnos y códigos de acceso

**No existe interfaz de administración.** La gestión se hace **editando manualmente la hoja `ALUMNOS`** de CONFIG_ALUMNOS (el profesor escribe el Nombre en columna B y, opcionalmente, completa `Spreadsheet ID` y `Activo`).

```mermaid
flowchart TD
    prof[Profesor edita CONFIG_ALUMNOS: escribe Nombre en col B] --> trig[Se dispara onEdit simple (Código.gs:750) y/u onEditAlumnos instalable (Código.gs:965)]
    trig --> checks{Hoja ALUMNOS, fila>=2, hay Nombre, col A vacía?}
    checks -- No --> fin[return]
    checks -- Sí --> gen[generarCodigoAlumno — Código.gs:840: código AAAA-BBBB sin caracteres ambiguos]
    gen --> unico{codigoExiste — Código.gs:893: relee col A completa}
    unico -- Existe --> gen
    unico -- No --> write[Escribe el código en columna A]
    write -.onEditAlumnos pone 'GENERANDO...' primero.-> write
```

- La creación del alumno requiere además: crear la planilla individual en Drive, y cargar su ID en la columna `Spreadsheet ID` de la fila, y marcar `Activo`.
- **Nada de esto está automatizado**: crear la planilla con la hoja `Hoja 1`, copiar su ID y activar al alumno son pasos manuales; el sistema no valida que el `Spreadsheet ID` exista hasta que el alumno intenta cargar su plan (y el error se muestra al alumno, no al profesor).
- Desactivar = poner `Activo` en falso (manual).

## J. Automatizaciones y triggers

| Trigger | Tipo | Handler | Verificación de origen | Efecto |
|---|---|---|---|---|
| `onEdit` | Simple (native) | `onEdit` (Código.gs:750) | Nombre de hoja `ALUMNOS` (cualquier spreadsheet del proyecto) | Genera código si falta |
| Instalable | `forSpreadsheet(CONFIG_ALUMNOS).onEdit()` | `onEditAlumnos` (Código.gs:965) | ID de spreadsheet + hoja `ALUMNOS` + columna B | Genera código si falta, con marcador `GENERANDO...` |

- El instalable se crea manualmente ejecutando `crearTriggerAlumnos` (Código.gs:928), que antes borra triggers previos de `onEditAlumnos` (idempotente).
- **Coexistencia de ambos triggers sobre la misma spreadsheet = doble vía de generación** con marcadores intermedios que la otra función puede interpretar como "código ya existente". La interacción exacta no es verificable estáticamente (depende del orden de ejecución de los triggers, que Apps Script no garantiza).
- No hay triggers temporales (no hay limpieza, ni vigencias automáticas, ni refresh).

## Resumen de datos por flujo

| Flujo | Lee | Escribe |
|---|---|---|
| A/B/C (carga de plan) | CONFIG_ALUMNOS, REGISTRO, EJERCICIOS, planilla alumno | — |
| G (completar) | REGISTRO (verif. duplicado) | REGISTRO (appendRow) |
| I (gestión) | CONFIG_ALUMNOS (col A) | CONFIG_ALUMNOS (código en col A) |

## Supuestos que deben confirmarse

1. El nombre de la hoja del alumno siempre es `Hoja 1` (está hardcodeado).
2. Los encabezados de día siempre tienen fondo no blanco y ninguna otra celda informativa lo tiene (falsos positivos posibles).
3. Los códigos se escriben en mayúsculas (el backend no normaliza).
4. Un alumno tiene una única planilla activa; la historia antigua se conserva en la misma hoja (impacto de rendimiento).
