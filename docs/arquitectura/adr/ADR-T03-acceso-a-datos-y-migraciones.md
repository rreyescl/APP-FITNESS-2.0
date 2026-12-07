# ADR-T03 — Acceso a datos, persistencia y migraciones
## 1. Identificador y título
**ADR-T03 — Acceso a datos, persistencia y migraciones: JPA/Hibernate con SQL explícito y Flyway.** Segunda ronda de ADR tecnológicos de App Fitness 2.0.
## 2. Estado
**Aprobado.**
Este ADR fue **aprobado expresamente por el usuario el 2026-12-06**, con los ajustes registrados abajo. Las secciones que se titulan o redactan como «propuesta» describen la decisión aprobada. Lo que el ADR declara abierto, las verificaciones técnicas y las decisiones complementarias no aprobadas **siguen pendientes**. La aprobación no autoriza por sí misma la implementación.
- **Fecha de preparación:** 2026-12-06.
- **Aprobación:** aprobado expresamente por el usuario. **Fecha efectiva: 2026-12-06.** Estado final: **Aprobado**.
- **Ajustes y precisiones aprobados:**
  - Se aprueba tal como estaba propuesto: JPA/Hibernate con SQL explícito y Flyway.
  - **Siguen pendientes:** versiones menores y parches, verificación del mapeo JSONB con Jackson 3 antes del Incremento 2, elección entre la versión de Flyway gestionada por Spring Boot y una posterior, herramienta de construcción del backend (decisión complementaria, no ADR-T12), cómo se ejecuta la base local (ADR-T07), herramienta de pruebas con PostgreSQL real (ADR-T09) y credenciales (ADR-T11).
- **Fase:** ARCHITECTURE DESIGN.
- **Aprobados que lo condicionan:** ADR-T01 (Java 25 LTS y Spring Boot 4.x), ADR-T02 (PostgreSQL 18.x), D-031 (PR-02, PR-05, PR-14, PR-18) y D-032.
## 3. Contexto y problema
ADR-T02 aprobó PostgreSQL 18.x, una base relacional compartida con aislamiento lógico, fotografías inmutables de versiones, ejecuciones independientes de la planificación y pruebas contra el mismo motor. **No decidió cómo accede el código a los datos ni cómo evoluciona el esquema.** PR-18 exige migraciones versionadas y reproducibles que protejan contra la pérdida accidental de datos.
Decisiones que este ADR debe cerrar:
- Cómo se leen y escriben los datos (ORM, SQL explícito o ambos).
- Qué herramienta versiona y aplica los cambios del esquema.
- Reglas de transacciones e integridad para que la aceptación de invitaciones y la finalización de vínculos sean seguras ante solicitudes simultáneas (RA-INT-09, RA-INT-38).
- Cómo se persisten las fotografías inmutables y las ejecuciones, y cómo se prueba todo contra PostgreSQL real.
El Incremento 1 solo usa la parte relacional (identidad, invitaciones, vínculos, auditoría). Las fotografías de versiones y las ejecuciones llegan en incrementos posteriores, pero la decisión debe permitirlas.
## 4. Decisión propuesta
1. **Acceso a datos combinado.** JPA con Hibernate (a través de Spring Data JPA) para guardar y recuperar agregados en las operaciones habituales, y **SQL explícito** (Spring JDBC) para las consultas de lectura complejas (supervisión, comparación prescrito y ejecutado, listados con filtros). Las dos vías conviven en el mismo módulo y usan la misma conexión y las mismas transacciones.
2. **Reglas para mantenerlo simple y seguro:**
   - Las entidades JPA son internas de su módulo. **Nunca se exponen en la API**: la API usa objetos de transferencia explícitos (ADR-T06).
   - Entre módulos se referencia por identificador, no por relaciones de entidad (apoya la verificación de límites de ADR-T01).
   - El esquema es la fuente de verdad. Hibernate **no genera ni modifica** el esquema: solo lo valida.
   - Las transacciones se abren en la capa de servicios de aplicación, no en los controladores.
   - No se confía en la carga diferida fuera de la transacción. La vista abierta durante la solicitud queda desactivada.
   - Las consultas de lectura que cruzan varias tablas se escriben como SQL explícito o proyecciones, para evitar el problema de las N consultas.
   - Se usa bloqueo optimista donde dos personas puedan editar el mismo registro.
3. **Integridad y concurrencia.** La integridad se apoya primero en el motor: restricciones de unicidad (incluidos índices únicos parciales de PostgreSQL), claves foráneas y transacciones. La aceptación de una invitación y la creación del vínculo ocurren en **una sola transacción**. Una solicitud repetida o simultánea se resuelve por la restricción del motor y se traduce en una respuesta idempotente, no en un duplicado. Aislamiento por defecto del motor (lectura confirmada), sin elevar el nivel salvo justificación.
4. **Fotografías inmutables y ejecuciones (a futuro, PR-05).**
   - Cada versión de planificación se guarda como una **fotografía completa en una columna semiestructurada (JSONB)**, con un número de versión del formato de la fotografía para poder leer versiones antiguas.
   - La inmutabilidad se protege en la aplicación (sin operaciones de modificación) y, si el diseño del esquema lo justifica, también en el motor (permisos o disparadores).
   - Cada ejecución referencia **la versión de inicio**, no la planificación vigente. Las consultas de lectura usan SQL explícito.
5. **Migraciones con Flyway.** Scripts SQL versionados en el repositorio, aplicados en orden, **solo hacia adelante** (un error se corrige con otra migración), nunca editados una vez aplicados. Cambios destructivos en dos pasos (agregar, migrar, retirar). Los datos de demostración son ficticios, viven aparte y **no forman parte de las migraciones de producción**. La aplicación y las migraciones usan credenciales distintas, con privilegios mínimos (coordinado con ADR-T11). No se crean scripts en esta fase.
6. **Pruebas contra PostgreSQL real.** Las pruebas de integración usan PostgreSQL 18 y **aplican las mismas migraciones**. No se usan bases sustitutas. El mecanismo recomendado es Testcontainers, pero la herramienta se decide en ADR-T09.
### Versiones de referencia
Las versiones exactas se confirman al iniciar la implementación. Spring Boot 4.2.0 gestiona (verificado el 2026-12-06 en su lista de versiones): Spring Framework 7.1.0, Hibernate ORM 7.4.15, Flyway 12.11.0, HikariCP 7.1.0, controlador JDBC de PostgreSQL 42.7.14, Testcontainers 2.0.5.
### Qué no decide este ADR
Esquema físico, tablas, índices concretos y migraciones (no se crean). Herramientas de pruebas (ADR-T09). Cómo se ejecuta la base localmente (ADR-T07). Credenciales (ADR-T11). Política de versiones (ADR-T12). Herramienta de construcción del backend (decisión complementaria pendiente).
## 5. Alternativas consideradas
| Alternativa | Motivo para no elegirla |
|---|---|
| Solo JPA/Hibernate | Útil, pero las consultas de comparación y supervisión se vuelven difíciles de leer y de optimizar. Se complementa con SQL explícito |
| Solo SQL explícito (Spring JDBC) | Máximo control y poca magia, pero más código repetitivo para operaciones habituales y más riesgo de olvidar un filtro. Es la alternativa viable si se prefiere cero ORM |
| Spring Data JDBC | Más simple que JPA (sin carga diferida ni estado de sesión) y buena para agregados. Menos conocida por ti y con menos soporte para mapeos complejos. Viable. Se descarta por menor recorrido con JSONB y por tu experiencia con JPA |
| jOOQ (SQL tipado) | Excelente con PostgreSQL (licencia Apache 2.0 para bases de código abierto, verificado), pero exige generar clases a partir del esquema durante la construcción, lo que añade una etapa y una dependencia de la base. Excesivo para un equipo pequeño |
| MyBatis | Sin ventaja concreta frente a Spring JDBC más JPA |
| Liquibase (5.0.4) | Funciona, pero su núcleo usa la licencia Functional Source License 1.1 (verificado en su descriptor), que **no es una licencia de código abierto tradicional** y tiene restricciones de uso. Flyway mantiene scripts SQL simples, que es lo que PR-18 pide |
| Migraciones manuales o generación automática del esquema por el ORM | No reproducibles ni revisables. Riesgo de pérdida de datos. Incumplen PR-18 |
## 6. Ventajas y desventajas
| Ventajas | Desventajas |
|---|---|
| Familiar para tu experiencia con Java y Spring | JPA requiere disciplina: carga diferida, estado de sesión, consultas generadas |
| JPA para lo habitual y SQL para lo complejo, sin forzar una sola herramienta | Dos formas de acceder a los datos que mantener coherentes |
| Integridad apoyada en el motor (restricciones, transacciones) | El mapeo de JSONB y Jackson 3 debe verificarse (ver §12) |
| Migraciones en SQL puro, revisables y reproducibles | Flyway solo avanza: no hay marcha atrás automática |
| Pruebas contra el motor real | Requieren un motor de contenedores o una base local dedicada |
## 7. Consecuencias
**Positivas:** esquema bajo control del equipo, migraciones auditables y pruebas fieles a producción. Las reglas de uso mantienen las entidades dentro de sus módulos y evitan filtrar el modelo de datos a la API.
**Negativas:** más disciplina que con un solo enfoque. Cada cambio de esquema es una migración revisada. El diseño del esquema físico queda para el diseño detallado de cada incremento.
## 8. Impacto en seguridad, privacidad y aislamiento multi-tenant
- **Aislamiento (PR-02):** la autorización vive en el backend (ADR-T01). El acceso a datos **no decide permisos**. Cada consulta recibe el contexto del actor y aplica el filtro de acceso que corresponda a propiedad, relación y autorización (ADR-T02). Las consultas de lectura en SQL explícito son el punto de mayor riesgo de olvidar un filtro: se cubren con las pruebas de aislamiento (PR-14).
- **Inyección de SQL:** solo consultas parametrizadas. Nunca se concatenan valores en el SQL.
- **Privilegios mínimos:** la aplicación usa una cuenta de base de datos sin permisos de esquema. Las migraciones usan otra cuenta. Las credenciales no están en el repositorio (PR-13).
- **Datos personales (RA-PRI-04):** el modelo debe permitir localizar los datos de una persona. Los registros técnicos y de auditoría no guardan credenciales ni datos privados innecesarios.
- **Inmutabilidad:** la protección en el motor refuerza la integridad de versiones y de auditoría (RA-AUD-05).
- **Datos de prueba:** solo ficticios.
- **RLS:** sigue como defensa adicional posible, no obligatoria (ADR-T02). Este ADR no la incorpora.
## 9. Impacto en mantenimiento y actualizaciones
- Hibernate, Flyway y el controlador JDBC siguen la versión de Spring Boot. Se actualizan con ella.
- **Hallazgo:** Spring Boot 4.2.0 gestiona Flyway 12.11.0, mientras que existe una versión más reciente publicada (13.13.0 en el repositorio central, verificado el 2026-12-06). Se decide al iniciar si se usa la versión gestionada, que es lo más simple, o una posterior.
- Flyway necesita un módulo específico por motor de base de datos. Para PostgreSQL existe como artefacto aparte (verificado).
- Cada migración queda en el repositorio para siempre. El número de migraciones crece con el producto.
- La política de actualización la fija ADR-T12.
## 10. Impacto en el desarrollo local desde el MacBook
- La base se ejecuta localmente (ADR-T07). Las migraciones se aplican al arrancar en local.
- Las pruebas de integración con PostgreSQL real requieren un motor de contenedores o una instancia dedicada. Eso afecta a la memoria del MacBook.
- Los datos de demostración se cargan de forma separada y son ficticios.
- No se crea ningún script en esta fase.
## 11. Compatibilidad con requisitos y decisiones
| Referencia | Compatibilidad |
|---|---|
| ADR-T01 (Java 25 y Spring Boot 4.x) | Cumple. Usa el ecosistema Spring gestionado por Spring Boot |
| ADR-T02 (PostgreSQL 18.x) | Cumple. Usa índices únicos parciales y datos semiestructurados del motor, sin diseñar el esquema |
| D-031 PR-02, PR-05, PR-14, PR-18 | Cumple. Pruebas de aislamiento sobre la base real. Migraciones versionadas |
| D-017, D-023 (versionado integral) | Cumple con fotografías inmutables |
| RA-INT-09, RA-INT-11, RA-INT-37, RA-INT-38, RA-AUD-05, RA-PRI-04, RA-PRI-08 | Compatibles |
| D-032 PR-23 (alcance) | Cubre el Incremento 1 con la parte relacional |
No contradice D-001 a D-032 ni los ADR aprobados.
## 12. Riesgos y mitigaciones
| Riesgo | Mitigación |
|---|---|
| Complejidad de JPA (carga diferida, N consultas, estado de sesión) | Reglas de §4, proyecciones y SQL explícito para lecturas. Revisión de código |
| Olvidar un filtro de acceso en SQL explícito | Pruebas de aislamiento contra PostgreSQL real. Consultas siempre con contexto del actor |
| El mapeo JSONB de Hibernate con Jackson 3 (Spring Boot 4 usa Jackson 3 por defecto) no está verificado | Verificar antes de implementar versiones inmutables (Incremento 2). El Incremento 1 no usa JSON |
| Flyway gestionado por Spring Boot por detrás de la última versión | Decidir al iniciar. Registrar la elección |
| Migración errónea en producción | Copia previa, cambios en dos pasos, pruebas sobre una base con datos ficticios |
| Crecimiento de almacenamiento de las versiones integrales | Medir con datos ficticios antes del Incremento 2 (RA-ESC-03) |
| Dependencia de un motor de contenedores en las pruebas | Se resuelve en ADR-T07 y ADR-T09 |
## 13. Versiones y decisiones pendientes
- **Versión menor y parche** de Spring Boot, Hibernate, Flyway, controlador JDBC y Testcontainers: pendientes, se confirman al iniciar la implementación.
- **No verificado:** compatibilidad del mapeo JSONB de Hibernate con Jackson 3, y nombres exactos de los módulos de Testcontainers para PostgreSQL en la versión 2.x.
- **Herramienta de construcción del backend (Maven o Gradle):** decisión complementaria pendiente, que no pertenece a este ADR ni a ADR-T12. Conviene resolverla **antes de crear el esqueleto del proyecto**, porque determina cómo se integran Flyway, las pruebas y la verificación de límites entre módulos.
- Cómo se ejecuta la base localmente: ADR-T07.
## 14. Dependencias con otros ADR
| ADR | Relación |
|---|---|
| ADR-T01, ADR-T02 | Aprobados. Condicionan este ADR |
| ADR-T06 (contrato API) | Las entidades no se exponen. Paginación y filtros se traducen a consultas |
| ADR-T07 (entorno local) | Cómo se ejecuta PostgreSQL. Motor de contenedores |
| ADR-T09 (pruebas) | Herramienta para PostgreSQL real en las pruebas |
| ADR-T10 (identidad) | Las sesiones de servidor, la seguridad y el registro de intentos necesitan tablas gestionadas por migraciones |
| ADR-T11 (secretos) | Credenciales de aplicación y de migraciones |
| ADR-T12 (versiones) | Cadencia de actualización |
| Decisión complementaria: herramientas de construcción del backend | Integración de Flyway y de las pruebas |
## 15. Criterios que deben verificarse antes de implementar
- [x] El usuario aprueba expresamente este ADR. Aprobado el 2026-12-06.
- [ ] Se confirman las versiones de Hibernate, Flyway y del controlador con la versión elegida de Spring Boot.
- [ ] Se verifica el mapeo JSONB con la versión de Jackson que use Spring Boot, antes del Incremento 2.
- [ ] Se resuelve la herramienta de construcción del backend.
- [ ] Se define cómo se ejecutan las migraciones en local y en las pruebas.
- [ ] Se acuerda cómo se pasan las credenciales de aplicación y de migraciones (ADR-T11).
- [ ] Se confirma que las pruebas de aislamiento cubren las consultas en SQL explícito.
- [ ] G3a verificado para el entorno local con datos ficticios. G3b sigue abierto.
