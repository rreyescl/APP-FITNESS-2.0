# ADR-T09 — Estrategia de pruebas
## 1. Estado
**Aprobado.**
Este ADR fue **aprobado expresamente por el usuario el 2026-12-06**. Las secciones que se titulan o redactan como «propuesta» o «recomendación» describen la decisión aprobada. Lo que el ADR declara abierto, las verificaciones técnicas y las selecciones de detalle **siguen pendientes**. La aprobación no autoriza por sí misma la implementación. **No es el plan de pruebas del incremento**, que es un documento aparte exigido por D-032 (condición 4) y sigue pendiente.
- **Fecha de preparación:** 2026-12-06.
- **Aprobación:** aprobado expresamente por el usuario. **Fecha efectiva: 2026-12-06.** Estado final: **Aprobado**.
- **Ajustes y precisiones aprobados:**
  - Se aprueba tal como estaba propuesto: pirámide de pruebas, PostgreSQL real con Testcontainers, matriz de aislamiento con pruebas negativas de IDOR y acceso cruzado, Vitest, Playwright, axe-core más revisión manual, y automatización local sin CI/CD.
  - **Siguen pendientes:** el plan de pruebas del incremento y los criterios de aceptación CA-01 a CA-16, compatibilidad de Testcontainers 2.x con los módulos de PostgreSQL, elección entre ArchUnit y Spring Modulith, herramientas de análisis de dependencias y de secretos, verificación de axe-core (licencia MPL-2.0) con Playwright. CI/CD no se prepara.
- **Fase:** ARCHITECTURE DESIGN.
- **Restricciones aprobadas:** D-031 (PR-14), D-032 (PR-22, PR-23, PR-24), ADR-T01, T02, T03, T04, T05, T06 y T10; ADR-T07 y T08 (aprobados el 2026-12-06).
## 2. Problema
Hay que verificar de forma repetible las reglas críticas: autenticación, autorización, aislamiento entre profesores y alumnos, invitaciones, vínculos, auditoría y accesibilidad (RA-MAN-05, PR-14). Se necesita una estrategia sencilla, con herramientas compatibles con el stack aprobado, que se automatice razonablemente **sin construir todavía una infraestructura de CI/CD** (no aprobada).
**Versiones verificadas el 2026-12-06:** las gestionadas por Spring Boot 4.2.0 son JUnit 6.1.3, AssertJ 3.27.7, Mockito 5.24.0 y Testcontainers 2.0.5. Spring Security Test 7.2.0. ArchUnit 1.5.1 y Spring Modulith 2.2.0. En el frontend: Vitest 5.1.2 (admitido por el compilador de Angular 22), Testing Library para Angular 19.6.0 (requiere Angular 21 o superior), Playwright 1.65.2 (Apache-2.0) y axe-core 4.14.1 con su integración para Playwright (MPL-2.0).
## 3. Recomendación
1. **Pirámide de pruebas:**

| Nivel | Qué cubre | Herramientas recomendadas |
|---|---|---|
| Unitarias del backend | Reglas de dominio, estados de invitación y vínculo, expiraciones | JUnit, AssertJ, Mockito |
| Integración del backend | Persistencia, restricciones, migraciones, transacciones, idempotencia | Spring Boot Test con **PostgreSQL 18 real** mediante Testcontainers. Las pruebas aplican las mismas migraciones (ADR-T03) |
| API | Contrato, códigos de estado, errores estándar, CSRF, cookies | Pruebas de la capa web de Spring y de la aplicación levantada. Comprobación del contrato OpenAPI guardado (ADR-T06) |
| Seguridad, autorización y aislamiento | Ver punto 2 | Spring Security Test y la misma base real |
| Arquitectura | Límites entre módulos. Todo endpoint con política | ArchUnit como mínimo (orientación de ADR-T01). Spring Modulith opcional |
| Unitarias y de componentes del frontend | Lógica y componentes | Vitest y Testing Library para Angular |
| Extremo a extremo | Registro, verificación, acceso, recuperación, invitación, aceptación, finalización, cambio de contexto | Playwright, con el correo capturado leído por la API de Mailpit (ADR-T08) |
| Accesibilidad | WCAG 2.1 AA (D-032 PR-22) | axe-core dentro de Playwright, más **revisión manual obligatoria** de teclado y lector de pantalla |

2. **Pruebas de aislamiento y acceso indebido (núcleo de PR-14).** Una matriz con personas ficticias: dos profesores sin relación, un alumno vinculado a uno, un alumno vinculado a ambos y un alumno sin vínculos. Para cada recurso y operación se comprueba: acceso a recursos por identificador ajeno (**IDOR**), acceso cruzado entre profesores y alumnos, ruta de otro contexto (`teacher` frente a `student`) sin tener ese perfil, operaciones sobre vínculos o invitaciones ajenos, vínculo finalizado, invitación vencida, usada o de otro correo, y sesión revocada. **Resultado esperado: respuesta uniforme de recurso inexistente** (T06). Se comprueba también que ningún endpoint queda sin política.
3. **Pruebas de seguridad de cuentas (T10):** igualdad de respuestas para cuentas existentes e inexistentes en registro, acceso, recuperación e invitación (estado, contenido y cabeceras, sin exigir tiempos exactos), tokens reutilizados o vencidos, cierre de sesiones al recuperar contraseña, fijación de sesión, duración absoluta, falta de token anti-CSRF, marcas de la cookie, retardo progresivo, ausencia de datos sensibles en registros y en la auditoría.
4. **Tiempo controlado.** El reloj se inyecta para probar vencimientos y retardos sin esperas.
5. **Datos.** Solo ficticios y generados de forma repetible, con dominios de correo reservados. Una comprobación impide datos reales.
6. **Automatización local.** Todo se ejecuta con tareas de las herramientas de construcción, con un comando por módulo y uno que ejecuta todo. Es la **puerta de calidad local** del incremento. CI/CD queda diferido y sin aprobar (D-032).
7. **Análisis de dependencias y de secretos** se ejecutan localmente (T11). Las herramientas se eligen al implementar.
8. **No se fija un porcentaje de cobertura.** El criterio es que cada requisito de seguridad y aislamiento del incremento tenga pruebas.
## 4. Alternativas viables
| Alternativa | Motivo |
|---|---|
| H2 o una base en memoria en lugar de PostgreSQL | Rechazada por ADR-T02: oculta errores de unicidad y de aislamiento |
| Instancia de PostgreSQL local dedicada en lugar de Testcontainers | **Viable** si el motor de contenedores diera problemas. Menos aislamiento entre pruebas |
| Cypress en lugar de Playwright | Viable y conocido. Playwright cubre varios navegadores y se integra bien con axe |
| Karma en el frontend | Heredado. Vitest es la opción coherente con Angular 22 |
| REST Assured en lugar de las pruebas de Spring | Viable. No aporta lo bastante para añadir una dependencia |
| Pruebas de contrato con herramientas dedicadas | Excesivas con un solo cliente. Se reevalúan con clientes nativos |
| Solo pruebas manuales de accesibilidad | Insuficiente: se pierde la detección automática temprana |
| Solo pruebas automáticas de accesibilidad | Insuficiente: detectan solo una parte de los problemas |
## 5. Consecuencias
**Positivas:** las reglas críticas se verifican de forma repetible contra el motor real y con el flujo completo. El aislamiento y la ausencia de enumeración dejan de depender de la revisión manual.
**Negativas:** las pruebas de integración y de extremo a extremo son más lentas y necesitan contenedores y correo capturado. La matriz de aislamiento crece con cada recurso y hay que mantenerla.
## 6. Riesgos y mitigaciones
| Riesgo | Mitigación |
|---|---|
| Suite lenta que se deja de ejecutar | Pirámide con muchas pruebas unitarias. Un comando rápido y otro completo |
| Pruebas inestables por tiempos | Reloj inyectado, sin esperas fijas ni comparación exacta de tiempos |
| Dependencia del motor de contenedores | Alternativa de instancia local dedicada |
| Accesibilidad automática da falsa seguridad | Revisión manual obligatoria |
| Matriz de aislamiento incompleta | Prueba que exige política en cada endpoint y revisión al añadir recursos |
| Pruebas con datos reales por error | Generación ficticia y comprobación de datos |
| Versiones recién publicadas de las herramientas | Usar las gestionadas por Spring Boot y confirmar al iniciar |
## 7. Pendientes y verificaciones
- **Plan de pruebas del incremento** (documento aparte, D-032 condición 4) y criterios de aceptación CA-01 a CA-16: pendientes de aprobación.
- Mecanismo de contenedores para pruebas: depende de ADR-T07.
- Compatibilidad de Testcontainers 2.x con la versión elegida y nombres de sus módulos de PostgreSQL.
- Elección entre ArchUnit y Spring Modulith (ADR-T01). Herramientas de análisis de dependencias y de secretos.
- Verificar la integración de axe con la versión de Playwright y la licencia (MPL-2.0) para uso como dependencia de desarrollo.
- CI/CD: no se prepara aquí.
## 8. Dependencias
| ADR | Relación |
|---|---|
| ADR-T01, T02, T03 | Herramientas del backend y base real |
| ADR-T04, T05 | Pruebas de interfaz y accesibilidad |
| ADR-T06 | Contrato y errores uniformes |
| ADR-T10 | Reglas de seguridad de cuentas que se verifican |
| ADR-T07, T08 | Contenedores y correo capturado |
| ADR-T11 | Escaneo de secretos y datos sensibles en registros |
