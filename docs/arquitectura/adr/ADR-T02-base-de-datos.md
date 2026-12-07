# ADR-T02 — Base de datos: PostgreSQL 18.x
## 1. Identificador y título
**ADR-T02 — Base de datos: PostgreSQL 18.x.** Primera ronda de ADR tecnológicos de App Fitness 2.0.
## 2. Estado
**Aprobado.**
Este ADR fue **aprobado expresamente por el usuario el 2026-12-06**, en las decisiones y límites documentados en esta versión revisada. Las secciones que se titulan o redactan como «propuesta» describen la decisión aprobada. La aprobación no autoriza por sí misma la implementación.
- **Fecha de preparación:** 2026-12-05.
- **Revisión:** ajustes de la revisión del usuario incorporados el 2026-12-05 (el estado en ese momento era Propuesto).
- **Aprobación:** aprobado expresamente por el usuario. **Fecha efectiva: 2026-12-06.** Estado final: **Aprobado**.
- **Condiciones y precisiones aprobadas:**
  - PostgreSQL 18.x se mantiene como decisión, **sin diseñar todavía el esquema físico**.
  - Propiedad, relación y autorización permanecen como conceptos diferenciados.
  - La versión menor y el parche se eligen al iniciar la implementación. RLS sigue siendo una defensa adicional posible, no obligatoria en el Incremento 1.
  - Las decisiones aprobadas no autorizan por sí mismas la implementación.
- **Fase:** ARCHITECTURE DESIGN.
- **Documentos de apoyo:** `comparacion-tecnologica-incremento-1.md` (§3 y §6), `decisiones-producto.md` (D-031, D-032) y `requisitos-arquitectonicos.md`.
## 3. Contexto y problema
D-031 aprueba una persistencia relacional con soporte semiestructurado (PR-05) en una base compartida con aislamiento lógico (PR-02) y migraciones versionadas y reproducibles (PR-18), pero **no selecciona el motor**. Hay que elegirlo antes de modelar el esquema del Incremento 1 y de diseñar las pruebas de integración.
Necesidades que condicionan la elección:
- Integridad de identidades, vinculaciones e invitaciones, con unicidad y operaciones idempotentes ante solicitudes simultáneas (RA-INT-09, RA-INT-38).
- Fotografías completas e inmutables de cada versión de planificación (D-017, D-023) y parámetros flexibles (D-007).
- Ejecuciones consultables con independencia de la planificación vigente (PR-05, RA-INT-11).
- Aislamiento lógico entre profesores y alumnos (PR-02, D-014).
- Datos personales localizables, exportables y eliminables (RA-PRI-04, G3a).
- Ejecución local desde el MacBook (D-031).
## 4. Decisión propuesta
1. **Motor:** PostgreSQL, línea mayor **18.x**, con el último parche estable disponible al iniciar la implementación. La versión menor y el parche no se fijan aquí.
2. **Modelo:** relacional, con columnas semiestructuradas solo donde haga falta (versiones inmutables de planificación y valores de parámetros flexibles). El resto del modelo es relacional con restricciones.
3. **Aislamiento multi-tenant (PR-02):** base compartida con aislamiento lógico. La barrera principal es la **autorización del backend** (ADR-T01). Para evitar interpretaciones demasiado rígidas, se distinguen tres conceptos:

| Concepto | Qué es |
|---|---|
| **Propiedad** | Quién es responsable o dueño de un registro según su naturaleza funcional |
| **Relación** | Los vínculos existentes entre profesores y alumnos |
| **Autorización** | Quién puede consultar o modificar un registro, según el rol, el contexto, el vínculo y los permisos vigentes |

   **No se asume que todo registro pertenezca exclusivamente a un profesor o a un único alumno.** Algunos registros pertenecen a una persona, otros a una relación entre dos personas y otros a la plataforma. Ejemplos **conceptuales** (no son un modelo físico ni una decisión de tablas):
   - Una planificación creada por un profesor **pertenece a ese profesor**.
   - Una ejecución registrada por un alumno **pertenece al historial de ese alumno**.
   - El alumno puede consultar una planificación **mediante el vínculo y los permisos correspondientes, sin convertirse en su propietario**.
   - Un alumno puede mantener **vínculos con varios profesores**.
   - Una vinculación representa una relación entre dos personas y no pertenece de forma exclusiva a ninguna de ellas.
   - Los datos de la plataforma (por ejemplo, el catálogo oficial, D-015) no pertenecen a un profesor ni a un alumno.
4. **Integridad:** se usan las capacidades del motor para proteger los datos:
   - Restricciones de unicidad y de referencia (por ejemplo, una sola vinculación vigente por par profesor-alumno). PostgreSQL admite índices únicos parciales para esto.
   - Transacciones para que la aceptación de una invitación y la creación de la vinculación sean atómicas e idempotentes.
   - Normalización del correo electrónico para la unicidad (la forma concreta se decide al diseñar el esquema).
5. **Versiones de planificación:** cada versión se conserva como una **fotografía completa e inmutable**, con referencia a la anterior. Una versión no se modifica una vez creada. La protección de la inmutabilidad se refuerza con mecanismos del motor (permisos, restricciones o disparadores), a evaluar en el diseño del esquema.
6. **Ejecuciones:** cada ejecución referencia la versión con la que se inició la sesión (D-017) y no la planificación vigente. Así se consulta con independencia de cambios posteriores.
7. **Pruebas de integración:** se ejecutan contra el **mismo motor** (PostgreSQL 18), no contra una base sustituta. La herramienta concreta se decide en ADR-T09.
8. **Migraciones:** el motor debe admitir una estrategia de migraciones versionadas y reproducibles (PR-18). La herramienta se decide en ADR-T03 (Flyway es un candidato, sin aprobar).
9. **Seguridad a nivel de fila (RLS):** se evalúa **solo como defensa adicional posible**. **No sustituye** la autenticación, la autorización ni la validación de permisos del backend. **No se establece como obligatoria en el Incremento 1** sin una justificación adicional (ver §8).
### Qué no decide este ADR
Esquemas, tablas, índices concretos, scripts SQL y migraciones (no se crean). Acceso a datos y herramienta de migraciones (ADR-T03), entorno local y contenedores (ADR-T07), herramientas de pruebas (ADR-T09), secretos (ADR-T11), política de versiones (ADR-T12), y todo lo relativo a producción (copias, recuperación, alojamiento: G3b).
## 5. Alternativas consideradas
| Alternativa | Motivo para no elegirla |
|---|---|
| PostgreSQL 17 | Válida y más veterana (soporte hasta 2029-11-08). PostgreSQL 18 tiene soporte más largo (hasta 2030-11-14) y es la línea estable más reciente. 17 es el respaldo conservador |
| PostgreSQL 19 | Publicada el 2026-11-19. Una versión mayor tan reciente conviene dejarla madurar antes de usarla |
| MySQL o MariaDB | Motores relacionales maduros y viables para este producto. **Tienen capacidades diferentes**, no necesariamente ausentes: según nuestra información general (**no verificada en fuentes oficiales para las versiones vigentes**), no ofrecen de forma nativa la misma seguridad a nivel de fila ni los mismos índices únicos parciales que PostgreSQL, y esos efectos se suelen conseguir con alternativas como vistas con privilegios, columnas generadas o índices sobre expresiones. Suponen más trabajo de diseño y menos garantías declaradas en el propio motor. El soporte de datos JSON existe con diferencias entre ambos. PostgreSQL se mantiene como recomendación por ofrecer esas capacidades de forma directa, sin reabrir la comparación |
| SQL Server | En MacBook solo corre en contenedor y con restricciones. Licencia en producción |
| H2 o SQLite | Las diferencias de dialecto ocultan errores de unicidad y de aislamiento. No se aceptan como base de pruebas de seguridad |
| Base documental | Más débil para integridad entre entidades, unicidad y consultas relacionales |
## 6. Ventajas y desventajas
| Ventajas | Desventajas |
|---|---|
| Transacciones, restricciones e índices sólidos para vínculos, invitaciones y unicidad | Requiere disciplina para no abusar de las columnas semiestructuradas |
| Datos semiestructurados nativos para versiones inmutables y parámetros | El esquema debe diseñarse con cuidado para las versiones y el crecimiento de almacenamiento (RA-ESC-03) |
| Seguridad a nivel de fila disponible como defensa adicional | RLS añade complejidad si se usa (ver §8) |
| Licencia permisiva y sin costo. Ejecutable localmente en MacBook ARM | El motor es una pieza más que operar en producción (G3b) |
| Mismo motor en desarrollo, pruebas y producción | Una nueva versión mayor al año exige planificar actualizaciones |
## 7. Consecuencias
**Positivas:** integridad de datos protegida por el motor, no solo por el código. Pruebas de integración fieles a producción. Camino claro para versiones inmutables y exportación o eliminación de datos personales por persona.
**Negativas:** la medición del crecimiento de almacenamiento de las versiones integrales (D-023) queda para el Incremento 2. Hay que decidir cómo se ejecuta el motor localmente (ADR-T07). Cambiar de familia de base de datos más adelante sería costoso, por eso se decide ahora.
## 8. Impacto en seguridad, privacidad y aislamiento multi-tenant
- **Aislamiento:** la base compartida depende de que la autorización del backend sea correcta y esté probada (PR-03, PR-14). Esa autorización combina propiedad, relación, rol, contexto y permisos vigentes (ver §4). Las restricciones de referencia reducen el riesgo de relacionar datos de forma incoherente.
- **Seguridad a nivel de fila (RLS), evaluación:**
  - **Qué aporta:** una segunda barrera si una consulta del backend omitiera un filtro de acceso.
  - **Qué cuesta:** hay que transmitir el contexto del actor a cada conexión o transacción, interactúa con los grupos de conexiones, complica las pruebas y el diagnóstico y puede afectar al rendimiento.
  - **Qué no hace:** no autentica ni autoriza. No sustituye la validación de roles, contexto, vínculos y permisos del backend. No resuelve por sí sola la lógica de «vínculo vigente», que combina propiedad, relación y autorización.
  - **Postura propuesta:** no obligatoria en el Incremento 1. Se reconsidera si aparece una justificación, por ejemplo, que otro componente acceda a la base fuera del backend, que existan consultas escritas a mano en cantidad significativa, o que lo exija una revisión de seguridad o legal (G3b). Se decide con un ajuste de este ADR, no de forma implícita.
- **Datos personales (RA-PRI-04):** una sola base facilita localizar, exportar y eliminar o anonimizar los datos de una persona. Los plazos y la retención no se definen aquí (SEG-05, REL-05).
- **Cifrado (RA-SEG-14):** el motor admite conexiones cifradas. El cifrado en reposo depende del almacenamiento y de la plataforma de alojamiento, que se decide en G3b.
- **Datos de prueba:** solo datos ficticios en cualquier entorno (RA-PRI-08).
- **Privilegios mínimos:** la aplicación usa una cuenta de base de datos con permisos limitados. Las migraciones usan otra con permisos de esquema (detalle en ADR-T03 y ADR-T11).
## 9. Impacto en mantenimiento y actualizaciones
Datos verificados el 2026-12-05:

| Línea | Soporte hasta |
|---|---|
| PostgreSQL 18 (última 18.7) | 2030-11-14 |
| PostgreSQL 17 (última 17.12) | 2029-11-08 |
| PostgreSQL 19 (19.0, publicada el 2026-11-19) | 2031-11-19 |

Cada línea mayor recibe soporte unos cinco años y aparece una cada año. Los parches menores se aplican con regularidad. Las actualizaciones de versión mayor requieren una estrategia de migración de datos, a definir en ADR-T12 y, para producción, en G3b.
## 10. Impacto en el desarrollo local desde el MacBook
- PostgreSQL 18 está disponible para macOS ARM, tanto como instalación directa como en contenedor. La forma elegida se decide en ADR-T07.
- Las pruebas de integración con el mismo motor requieren un motor de contenedores o una instancia local dedicada (ADR-T09).
- La base local contiene solo datos ficticios (D-031).
- El consumo de memoria es moderado y compatible con un MacBook.
## 11. Compatibilidad con requisitos y decisiones
| Referencia | Compatibilidad |
|---|---|
| D-031 PR-02 (base compartida con aislamiento lógico) | Cumple, con autorización en el backend |
| D-031 PR-05 (relacional con soporte semiestructurado, fotografías inmutables, ejecuciones independientes) | Cumple |
| D-031 PR-18 (migraciones versionadas y reproducibles) | Compatible. Herramienta en ADR-T03 |
| D-031 PR-15 (alojamiento futuro, sin proveedores) | Compatible. No se elige proveedor |
| D-017, D-023 (versionado integral) | Cumple con fotografías inmutables |
| D-014 (aislamiento, minimización) | Cumple como base. No es la única barrera |
| D-032 PR-23 (alcance), PR-24 (condición 2) | Cubre el Incremento 1 |
| RA-INT-09, RA-INT-11, RA-INT-37, RA-INT-38, RA-PRI-04, RA-PRI-08, RA-SEG-14, RA-ESC-03 | Compatibles |
No contradice D-001 a D-032.
## 12. Riesgos y mitigaciones
| Riesgo | Mitigación |
|---|---|
| Crecimiento de almacenamiento por versiones integrales | Medir con datos ficticios antes del Incremento 2 (RA-ESC-03) |
| Mal uso de columnas semiestructuradas | Limitar su uso a versiones y parámetros. Revisiones de diseño del esquema |
| Aislamiento depende solo del backend | Pruebas de aislamiento contra la base real (PR-14). RLS como defensa adicional opcional |
| Versión 18 muy nueva para producción | Soporte hasta 2030. Se elige el último parche estable al iniciar |
| Versión mayor anual | Política de actualización (ADR-T12) |
| Región y proveedor de producción sin definir | G3b. Mientras tanto, desarrollo local con datos ficticios |
## 13. Versiones pendientes de confirmar
- **Versión menor y parche de PostgreSQL 18:** pendiente. Se elige al iniciar la implementación, con el último parche estable.
- **Verificado:** la línea 18 tiene soporte hasta 2030-11-14.
- **Pendiente de verificar:** disponibilidad de funciones de PostgreSQL 18 que pudieran aprovecharse, como generación de identificadores no adivinables. No se asumen.
- **No verificado:** las capacidades concretas de MySQL y MariaDB en sus versiones vigentes (§5). No cambian la recomendación.
- Compatibilidad del controlador de acceso a datos y del ORM con PostgreSQL 18 (depende de ADR-T01 y ADR-T03).
- Si se usan extensiones, cuáles: ninguna se propone para el Incremento 1.
## 14. Dependencias con otros ADR
| ADR | Relación |
|---|---|
| ADR-T01 (backend) | El backend debe soportar PostgreSQL 18. La autorización del backend es la barrera principal |
| ADR-T03 (acceso a datos y migraciones) | Depende de este ADR. JPA, SQL explícito y Flyway siguen como recomendaciones pendientes |
| ADR-T07 (entorno local) | Cómo se ejecuta el motor localmente |
| ADR-T09 (pruebas) | Pruebas de integración contra el mismo motor (Testcontainers sigue como recomendación pendiente) |
| ADR-T10 (identidad) | Almacenamiento de credenciales y sesiones |
| ADR-T11 (secretos) | Credenciales de la base de datos por entorno |
| ADR-T12 (versiones) | Cadencia de actualización del motor |
## 15. Criterios que deben verificarse antes de implementar
- [x] El usuario aprueba expresamente este ADR (D-032, PR-24, condición 2). Aprobado el 2026-12-06.
- [ ] Se confirma el último parche estable de PostgreSQL 18.
- [ ] Se comprueba la compatibilidad de PostgreSQL 18 con la versión elegida de Spring Boot y del acceso a datos.
- [ ] Se aprueba ADR-T03 antes de diseñar el esquema y las migraciones.
- [ ] Se define cómo se ejecuta el motor localmente (ADR-T07).
- [ ] Se decide si RLS se incorporará, con la justificación documentada. Por defecto no se usa en el Incremento 1.
- [ ] Se prueba el aislamiento contra la base real, con datos ficticios, combinando propiedad, relación y autorización (no solo un propietario único).
- [ ] Se mide el crecimiento de versiones integrales antes de implementar planificaciones.
- [ ] G3a verificado para el entorno local. G3b sigue abierto.
