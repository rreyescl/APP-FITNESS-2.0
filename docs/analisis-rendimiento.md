# Análisis de Rendimiento y Limitaciones

> Fase: DISCOVERY AND SYSTEM ANALYSIS. Evaluación estática; los tiempos se estiman a partir del comportamiento documentado de Google Apps Script, no de mediciones.

## 1. Costo de una carga de plan (`obtenerPlanAlumno`)

Una única invocación del frontend abre y lee **cuatro spreadsheets**:

| Paso | Código.gs | Operación | Volumen leído |
|---|---|---|---|
| 1 | `buscarAlumnoPorCodigo` (l. 150) | `openById` + `getDataRange().getValues()` de CONFIG_ALUMNOS | Toda la hoja (≈ 24 filas hoy, crece 1 por alumno) |
| 2 | `obtenerEntrenamientosRealizados` (l. 656) | `openById` + columnas 1–3 | Toda la tabla (≈ 29 filas hoy, crece 1 por entrenamiento completado) |
| 3 | `obtenerBaseEjercicios` (l. 26) | `openById` + columnas A–B | Catálogo completo (≈ 67 ejercicios) |
| 4 | Planilla del alumno | `openById` + `getDataRange().getValues()` **y** `.getBackgrounds()` | **Rango completo de la hoja del alumno, incluida toda la historia de semanas anteriores** |

- `getBackgrounds()` sobre el rango completo es la llamada más costosa del flujo: recupera el formato de cada celda. La historia acumulada de planificaciones (que nunca se borra según la estructura observada) hace que el rango crezca **sin límite**.
- `buscarTutorialEjercicios` se ejecuta por cada línea de ejercicio: O(ejercicios × catálogo) con normalización (`trim`/`toLowerCase`/`replace`) repetida por comparación, en lugar de preindexar el catálogo en un mapa.
- Latencia esperada: Apps Script impone ~30 s de ejecución máxima y cada `openById`/`getValues` cuesta decenas a cientos de ms. Con planillas de alumnos que crezcan, el tiempo de carga del plan degrada linealmente.

## 2. Consultas repetitivas e innecesarias

- **Por cada `marcarComoRealizado`:** se relee **toda** la tabla REGISTRO (cols 1–3) solo para verificar un duplicado (l. 717). Con N alumnos × M entrenamientos, cada marca lee O(total) filas.
- **Por cada carga de plan:** el catálogo completo de ejercicios se transfiere al cliente aunque muchos no se usen (el frontend recibe `video` ya resuelto por ejercicio, correcto, pero el backend igual carga el catálogo entero).
- `buscarAlumnoPorCodigo` lee todas las columnas (`getDataRange`) cuando solo usa 4; y `console.log(datos)` en `obtenerEntrenamientosRealizados` (l. 676) serializa la tabla completa al log en cada carga.
- No hay caché (CacheService) ni uso de rangos acotados por posición conocida.

## 3. Operaciones costosas bajo trigger

- `onEditAlumnos`: por cada edición de la columna Nombre, `generarCodigoAlumno` → `codigoExiste` relee la columna A completa; el bucle `do...while` puede repetir la lectura. Además `SpreadsheetApp.flush()` fuerza sincronización.
- Coexistencia `onEdit` + `onEditAlumnos` (si ambos están activos) duplica el trabajo de cada edición en CONFIG_ALUMNOS.

## 4. Dependencias de Google Apps Script (restricciones estructurales)

| Limitación | Impacto en este sistema |
|---|---|
| Cuotas de servicio (tiempo/día, llamadas a SpreadsheetApp) | Con muchos alumnos cargando el plan a la misma hora (p. ej. fin de semana), las cuotas pueden degradar o fallar |
| Ejecución única por request, sin concurrencia real | No hay transacciones: appendRow puede duplicarse (ver `analisis-seguridad.md` §5) |
| `google.script.run` serializa todo en JSON | Respuestas grandes (plan completo con videos) pesan en móvil |
| Zona horaria del script determina el formato de fechas | `Session.getScriptTimeZone()` depende de la configuración del proyecto, no del alumno |
| `HtmlService` con sandbox de iframe | Restringe recursos externos (por eso Bootstrap está embebido) |
| IDs posicionales como claves (`_col{c}_fila{f}`) | Insertar/reordenar filas o columnas en la planilla del alumno invalida el historial de completados (ver `flujos-funcionales.md` §E) |

## 5. Múltiples usuarios simultáneos

- Cada request es independiente; no hay estado compartido ni locks. Las escrituras son `appendRow` (append atómico por fila, pero la verificación de duplicado no lo es) y `setValue` de celdas puntuales en CONFIG_ALUMNOS.
- **Pérdida de registros:** no se observa un mecanismo que borre filas, pero un error de cuota a mitad de `appendRow` deja la operación sin efecto y el frontend muestra error (el alumno reintenta; aceptable).
- **Duplicación:** dos marcas simultáneas del mismo entrenamiento pueden insertar dos filas (read-then-write). El efecto funcional es nulo (el filtro usa `includes`), pero la tabla se contamina.
- **Corrupción de referencia:** editar la planilla del alumno mientras otro carga el plan produce IDs distintos entre la versión registrada y la actual (entrenamientos "reviven").

## 6. Limitaciones para ampliar el sistema

1. **Sin escalabilidad horizontal real:** todo pasa por las cuotas de un solo proyecto Apps Script.
2. **Esquema de datos implícito:** las planillas de alumnos son formatos visuales (colores, posiciones); cualquier mejora (nuevas secciones, semanas, multimedia) exige reeducar a los profesores y ajustar el parser heurístico.
3. **Sin concepto de semana/vigencia en el código:** no se puede filtrar por período sin reescribir el parseo.
4. **Una sola hoja por alumno, nombre fijo `Hoja 1`** con historia acumulada: el rendimiento degrada con el tiempo de vida del alumno.
5. **Gestión manual de altas:** crear planilla, copiar ID, activar; propenso a error humano (el error lo ve el alumno, no el administrador).
6. **Sin API pública, sin exportación, sin reporting:** cualquier análisis de asistencia requiere leer las planillas a mano.

## 7. Medición pendiente (no realizable en esta fase)

- Tiempo real de carga de plan con la planilla más grande.
- Porcentaje de ejercicios con match de tutorial (calidad del matching por prefijo).
- Volumen real de REGISTRO_ENTRENAMIENTOS en producción (la copia local tiene ~27 filas de datos; la real puede ser mucho mayor).

## 8. Síntesis

El sistema funciona para un volumen bajo de alumnos (decenas) con uso esporádico. Los costos dominantes hoy son `getBackgrounds()` sobre el rango completo de la planilla del alumno y la relectura completa del registro en cada marcado. Ambos crecen linealmente con el uso acumulado, no con el número de alumnos activos: la degradación es **temporal** (el sistema se vuelve más lento cada semana), lo cual es el patrón de falla más importante a documentar para la futura arquitectura.
