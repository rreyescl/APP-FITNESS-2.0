# Estado actual del proyecto — App Fitness 2.0

> **Documento de continuidad. Es un índice y un resumen, no una fuente de decisiones.** Si algo de aquí difiere de los documentos originales, **mandan los documentos originales**. Fecha de corte: 2026-12-05. Cifras de preguntas verificadas con un recuento sobre `preguntas-pendientes.md`.

## 1. Proyecto

**App Fitness 2.0**: plataforma SaaS comercial de gestión deportiva para profesores independientes que gestionan alumnos de forma remota (D-010, D-013). El profesor planifica, adapta al equipamiento del alumno y supervisa. El alumno consulta, entrena y registra resultados reales. Nace de una aplicación de muestra en Google Apps Script (`legacy/`) que solo sirve como referencia funcional y no condiciona la tecnología (D-009).

## 2. Fase actual: IMPLEMENTATION — INCREMENTO 1
**Actualización 2026-12-06 (D-033):** el desarrollador cerró ARCHITECTURE DESIGN para el Incremento 1 y autorizó la implementación acotada. Aprobados: CA-01 a CA-24, mapa de controles de D-014, plan de pruebas, selecciones técnicas y detalles de la opción A. G3a queda por verificar durante la implementación local (obligatorio antes de dar por terminado el incremento). G3b sigue abierto. Detalle en `.kiro/steering/00-project-governance.md` §10.3. **Lo que sigue en esta sección describe la fase de arquitectura ya cerrada y es histórico.**

### Avance de implementación (2026-12-06)
- **Entorno:** Temurin 25.0.5.1 (en `~/.jdks`, checksum verificado), Maven Wrapper 3.9.16, Node 24.23.0, Angular 22.3.2 con TypeScript 6.0, gitleaks. **Provisional:** PostgreSQL 18.7 y Mailpit instalados con Homebrew, porque Docker Desktop nunca se abrió y su primer arranque exige aceptar el acuerdo de licencia, que requiere tu autorización (ADR-T07 sigue vigente: Docker Compose y Testcontainers quedan pendientes). Caddy, OSV-Scanner y `npm audit` no se ejecutaron (consultas externas sin autorizar o sin necesidad todavía).
- **Hecho (backend):** registro, verificación de correo, acceso, `/me` y cierre de sesión con sesiones en servidor (Spring Session JDBC), CSRF, Argon2id, tokens con huella, retardo progresivo, auditoría y correo asíncrono con Thymeleaf. Cubre en parte CA-01 a CA-06, CA-14, CA-17, CA-20 y CA-21. 16 pruebas de integración pasan contra PostgreSQL 18 real. Humo manual contra `af_dev` y Mailpit correcto.
- **R-03 corregido (D-034):** una cuenta pendiente ya no se sustituye. La reanudación exige fijar una contraseña nueva al verificar. Intervalo mínimo y límite diario de enlaces.
- **Recuperación de contraseña implementada (REC-01 a REC-06):** respuesta uniforme, enlace de 1 h de un solo uso con huella, cierre de todas las sesiones, intervalo y límite diario, auditoría. 36 pruebas de integración pasan (cada clase sola ×3 y la suite ×3), incluidas las concurrentes.
- **Bloque 2 implementado (2026-12-06):** perfiles y roles, contexto validado en cada solicitud (sin perfil: 404 uniforme), activación del perfil de profesor con aceptación de condiciones, invitaciones (crear, reenviar, cancelar, consultar, rechazar, aceptar, alta desde el enlace con inicio de sesión automático), vinculaciones (listar, consultar, finalizar por cualquiera de las partes con aviso por correo), límites configurables y auditoría. Migración V4. 73 pruebas de integración pasan (cada clase sola ×3 y la suite ×3). Un cambio deliberado al código de aislamiento hizo fallar `IsolationTest`, así que la prueba detecta fugas.
- **Interpretaciones de implementación (no son decisiones nuevas; confirmar o corregir):** (1) el alta desde el enlace de invitación con un correo que ya tiene cuenta, activa o pendiente, responde 409 `account_exists` solo a quien tiene el enlace y no cambia nada (D-034); (2) un invitado que rechazó aún puede aceptar mientras no venza o se cancele, porque el rechazo es invisible para el profesor; (3) reinvitar una invitación abierta rota el enlace y reutiliza la misma invitación; (4) valores por defecto provisionales y configurables de los límites: 5 min entre reenvíos, 50 envíos por 24 h y 200 pendientes por profesor.
- **Bloque 3 implementado (2026-12-06), frontend Angular 22 + Material:** registro, confirmación y reanudación de correo con contraseña nueva (D-034), inicio y cierre de sesión, recuperación, perfil y roles, activación del perfil de profesor, selector de contexto, navegación por rol, alumnos y detalle de vinculación, invitaciones (crear, reenviar, cancelar, detalle, estados y vencimientos), profesores del alumno, aceptar y rechazar invitaciones, y manejo de 401, 403 (CSRF), 404 y errores de red. Sin cambios en el backend. 100 pruebas Vitest con Angular Testing Library pasan, y `scripts/contract-smoke.py` verificó el contrato real a través del servidor de desarrollo.
- **Bloque 4 (2026-12-06):** Playwright 1.65.2 con Chromium y WebKit: 27 E2E y pruebas de accesibilidad (axe con WCAG 2.1 AA y contraste, teclado, foco, reflujo y responsive) contra el stack real, en modo HTTP y HTTPS. HTTPS local con Caddy 2.11.9 y su CA interna (cookies Secure, HttpOnly y SameSite Lax, CSRF, CSP, HSTS; solo Caddy escucha en la red). Arranque seguro (sin secretos, valores de plantilla u opciones inseguras no arranca). Contrato OpenAPI guardado con prueba de cambios incompatibles. Suites: backend 87, frontend 103, E2E 27, todas en verde. Defectos de accesibilidad corregidos: iconos que mostraban texto, foco poco visible, foco que salía del diálogo, cabecera que desbordaba a 320 px y el foco inicial que saltaba el enlace «Saltar al contenido».
- **Pendiente:** ver «Cierre del Incremento 1» más abajo.

### Demo vertical de planificaciones (2026-12-06)
**Implementado:**
- Catálogo central mínimo: 30 ejercicios genéricos y 4 parámetros con unidad y rango (D-007, D-015), en la migración V7.
- Planificaciones con estructura bloque → semana → sesión → ejercicio (D-004).
- Una versión integral e inmutable por cada guardado, protegida en la base (D-023).
- Borrador privado, publicación explícita y nueva versión en borrador tras publicar; el alumno ve la última publicada y solo desde la fecha de inicio (D-029).
- Advertencia si la estructura excede la vigencia (D-027 B7).
- Auditoría de creación, guardado y publicación.
- Frontend: inicio del profesor, detalle del alumno con sus planificaciones, editor con vista previa e historial, vista de versiones e inicio y detalle del alumno (mobile-first).
- Datos de demo reproducibles con `scripts/demo-seed.py`.

**Pruebas:** backend 105, frontend 126 y E2E 32, todas en verde.

**Detalles técnicos aplicados, dentro de lo aprobado (confirmar o corregir):**
1. Publicar exige al menos un ejercicio.
2. El editor de la demo trabaja con un bloque de una semana. La fotografía conserva la estructura completa de D-004.
3. «Hoy» se calcula con la zona del servidor, configurable en `af.planning.calendar-zone`. OTR-07 sigue abierta.
4. Si la vinculación termina, ni el profesor ni el alumno acceden a la planificación por estas vías, y no se borra nada. REL-05 sigue abierta.
5. Retirar una planificación no está implementado.
6. El registro de ejecución está fuera de alcance. Las versiones inmutables dejan preparado D-017 §4.

### Catálogo real de ejercicios y tutoriales (2026-12-06)
- `scripts/import-catalog.sh` importa `legacy/data/Entrenamientos/SISTEMA/EJERCICIOS.XLSX` (solo lectura) a la base local. Es idempotente. La migración V8 solo añade columnas; el contenido del catálogo no está en el repositorio.
- Resultado: 67 filas, 66 ejercicios (65 con tutorial, 1 sin). El duplicado exacto «russian twist alt» se unificó conservando la URL. Los nombres parecidos no se fusionaron. Los 30 genéricos de V7 quedan inactivos, sin borrarse.
- Fotografía formato 2 con `tutorialUrl`. Las versiones anteriores no cambian (D-023). Solo se aceptan URL HTTPS de `youtube.com`, `www.youtube.com` y `youtu.be`, validadas en backend, base y frontend.
- Editor con buscador y marca «Con tutorial». El alumno ve «Ver tutorial» (pestaña nueva) solo si el ejercicio tiene tutorial.
- Tipo de ejercicio importado `UNSPECIFIED` (el archivo no lo indica): el editor ofrece repeticiones y duración. **Confirmar o corregir.**
- Pruebas: backend 114, frontend 130 y E2E 33, todas en verde.

### P0 #4 — Lugares de entrenamiento e inventario (2026-12-06, fuera del Incremento 1)
Autorizada expresamente fuera del alcance de PR-23. Reglas en D-037 (P-01 a P-10). **No cuenta para el cierre del Incremento 1 ni para G3a.**
- **Implementado:** migración V9 (catálogo central de 6 categorías y 32 elementos de D-005, lugares, inventario y equipamiento adicional; el rol de la aplicación no puede borrar lugares), paquete `places`, 7 endpoints (`/api/v1/equipment-catalog`, `/api/v1/student/places…`, `/api/v1/teacher/students/{linkId}/places`), límites en `af.places.*`, pantallas «Mis lugares» y formulario del alumno (mobile-first) y sección de solo lectura en el detalle del alumno para el profesor.
- **Pruebas (solo las nuevas y las regresiones afectadas):** backend `PlacesTest` 10, más `OpenApiContractTest` 4 y `StartupSafetyTest` 9; una mutación deliberada del filtro del profesor hizo fallar `PlacesTest`. Frontend 55 en las áreas afectadas (incluidas 11 nuevas) y 25 de núcleo y lector de pantalla. E2E nuevos 3 (HTTP, HTTPS y WebKit móvil, con axe) y regresiones 11 (accesibilidad, responsive y planificaciones). Contrato OpenAPI: solo adiciones.
- **Interpretaciones de implementación (confirmar o corregir):** (1) el nombre es único sin distinguir mayúsculas; (2) el límite de 20 cuenta los lugares activos, así que archivar libera cupo; (3) un elemento retirado que el lugar ya tenía se puede conservar o quitar, pero no volver a añadir; (4) el equipamiento adicional repetido se rechaza; (5) un lugar archivado no se edita y no hay desarchivado; (6) el catálogo de equipamiento lo puede leer cualquier persona con sesión; (7) el frontend repite los límites solo para avisar antes de enviar; la fuente es la configuración del backend.
- **Pendiente:** la fotografía del lugar en la ejecución (P-07) se implementa con P0 #10.

### Cierre del Incremento 1: evidencia y pendientes (2026-12-06)
**El Incremento 1 y G3a NO están completos.** Faltan dos comprobaciones físicas (ENV-05 y VoiceOver) y las decisiones de la tabla de abajo.

**ENV-09: escaneo de dependencias (autorizado).** Se ejecutó el 2026-12-06 a las 20:25 UTC.
- `npm audit`: 0 vulnerabilidades sobre 478 paquetes (15 de producción).
- OSV-Scanner 2.7.1 con bases descargadas (npm y Maven) y comparación sin conexión: 0 vulnerabilidades sobre 160 paquetes Maven transitivos y 466 de npm.
- Control positivo: un archivo de bloqueo de prueba con `lodash` 4.17.15 sí produce los avisos esperados, así que la base detecta vulnerabilidades.
- Solo se enviaron coordenadas de paquetes (nombre y versión) para resolver dependencias. No se envió código ni secretos.
- Repetir: `osv-scanner scan source --download-offline-databases --offline-vulnerabilities --data-source native -L backend/pom.xml -L frontend/package-lock.json` y `cd frontend && npm audit`.

**Seguridad revisada en esta etapa.**
- **Carrera entre recuperación e inicio de sesión: vulnerabilidad real, corregida.**
  - La reproduje de forma determinista. Un inicio de sesión que ya había comprobado la contraseña antigua creaba su sesión después de que la recuperación cerrara las demás, y esa sesión seguía válida.
  - Corrección: la credencial tiene una *generación* (migración V5) que aumenta con cada cambio de contraseña, no con un recifrado. La sesión guarda la generación con la que se inició y deja de valer si cambia.
  - No cambia ninguna regla aprobada. Prueba: `SessionRaceTest`.
- **Tiempos de respuesta: diferencia medida y corregida.** Lo mide `scripts/measure-timing.py`, con n=60 por variante y contra el backend local.
  - Antes: la recuperación tardaba 1,9 ms con cuenta activa frente a 1,0 ms sin cuenta, sin solapamiento. El registro tardaba 1,8 ms menos con una cuenta activa.
  - Ahora: registro y recuperación hacen en segundo plano el trabajo que depende de la cuenta. Las diferencias de mediana quedan en 0,3 ms o menos en registro, acceso fallido, recuperación, creación y consulta de invitaciones.
  - Solo se midió en local. Por la red el ruido es mayor, pero no se midió.
- **R-03 con el enlace original: cerrado (D-035, implementado el 2026-12-06).** El enlace original exige la contraseña del registro. Sin ella la cuenta sigue pendiente, y al quinto intento fallido el enlace se invalida. El reanudado sigue pidiendo una contraseña nueva (D-034). Pruebas: `OriginalLinkVerificationTest` (7 casos, incluidos los concurrentes) y E2E-01c.

**Docker y ADR-T07.**
- Docker Desktop no está habilitado: no se aceptó su licencia y no se usó.
- PostgreSQL 18.7 y Mailpit corren con Homebrew de forma **provisional**. No existe ningún archivo Compose y **Docker Compose no está verificado**.
- Las pruebas de integración usan PostgreSQL local (`af_test`) en lugar de Testcontainers.
- Para validar ADR-T07 falta:
  1. Decidir la licencia de Docker Desktop. Es un producto comercial y exige confirmar las condiciones de uso.
  2. Crear el archivo Compose mixto (PostgreSQL 18 y Mailpit escuchando solo en 127.0.0.1) y comprobar que arranca.
  3. Pasar las pruebas de integración a Testcontainers (ADR-T09) o documentar la excepción.
  4. Repetir las suites y `scripts/verify-https.sh` con ese entorno.

**Interpretaciones provisionales del Bloque 2 (implementadas, NO aprobadas).**
| # | Comportamiento implementado | Pruebas | Consecuencias | ¿Contradice D-001 a D-034 o un ADR? |
|---|---|---|---|---|
| 1 | Alta desde el enlace con un correo que ya tiene cuenta (activa o pendiente): `409 account_exists` y ningún cambio | `RolesAndContextTest.invitedRegistrationNeverDuplicatesIdentity`, `InvitationFlowTest.invitationNeverTouchesPendingAccount`, prueba de frontend «409» | Protege D-034 y la identidad única. Revela que el correo tiene cuenta, pero solo a quien tiene el enlace, es decir, a quien controla el buzón. El profesor no ve nada | No. Es compatible con D-020 (el profesor no infiere) y con la opción A de ADR-T10. Matiz: PR-20.2 pide una experiencia «equivalente» para el invitado, y aquí es distinta solo después de que elige «Crear cuenta» |
| 2 | Quien rechazó puede aceptar mientras la invitación siga vigente | `InvitationFlowTest.declineIsInvisible` | El rechazo no es definitivo. Coherente con que el rechazo sea invisible para el profesor. No hay riesgo de seguridad | No. PR-20 no dice que el rechazo sea irreversible |
| 3 | Reenviar una invitación abierta reutiliza la misma y rota el enlace (el anterior deja de servir) | `InvitationFlowTest.resend`, E2E-09 | Una sola invitación por profesor y correo. Un enlace filtrado queda anulado al reenviar | No |
| 4 | Límites: 5 min entre reenvíos, 50 envíos por 24 h y 200 pendientes por profesor, configurables | `InvitationLimitsTest` (con otros valores configurados), `InvitationFlowTest.resend` | Frenan el abuso del correo. Un profesor con muchos alumnos podría alcanzar 50 en un día. El rechazo no revela si hay cuenta | No. PR-20.13 pide límites configurables sin cifras fijas: son valores por defecto, no cifras aprobadas |

**Decisiones que requieren aprobación.**
1. ~~R-03 con el enlace original~~: **decidido (D-035) e implementado.**
2. Aprobar o corregir las cuatro interpretaciones de la tabla.
3. Licencia de Docker Desktop, o mantener la desviación provisional de ADR-T07.

**Comprobaciones que requieren al usuario.** ENV-05 (dispositivo físico) y CA-24 (VoiceOver). Los procedimientos están en `README.md` §5 y §6.
- Comandos y requisitos: `README.md` en la raíz.

### Historial: ARCHITECTURE DESIGN

Autorizada el 2026-12-05. Fuente: `.kiro/steering/00-project-governance.md` (§2, §3, §8, §10).

| Permitido | Prohibido |
|---|---|
| Leer el proyecto y documentar en `docs/` (incluida `docs/arquitectura/`) | Escribir código; crear componentes, servicios o APIs |
| Diseñar y comparar alternativas de arquitectura, con diagramas y modelos descritos como documentación | Prototipos, pruebas de concepto o spikes ejecutables |
| Describir modelos de datos, contratos y esquemas solo como texto o Mermaid y como propuesta | Instalar dependencias; inicializar frameworks o repositorios de aplicación |
| Comparar tecnologías con información pública | Scripts SQL, migraciones, infraestructura como código, CI/CD, contenedores |
| Registrar ADR **solo tras aprobación expresa** | Elegir tecnología o cerrar una decisión arquitectónica sin aprobación |
| Actualizar `decisiones-producto.md` y `preguntas-pendientes.md` | Modificar `legacy/` o los cinco análisis históricos del sistema de muestra |

Cambiar de fase o iniciar implementación exige autorización expresa del desarrollador. El criterio de salida limitado al Incremento 1 (D-032 PR-24) está aprobado, pero no autoriza programar ni cambia la fase.

## 3. Última decisión registrada: D-037
**D-037 — Lugares de entrenamiento e inventario (P-01 a P-10)** (2026-12-06). Implementada como P0 #4, fuera del Incremento 1. Detalle en §2.

Anterior: D-036.
**D-036 — Marcas de fuerza del alumno (1RM manual) y prescripción porcentual** (2026-12-06, actualizada el mismo día). Definición funcional registrada, **sin implementación**. El alumno autoriza a cada profesor; solo él ve quién modificó cada marca. Se incorpora «Peso muerto convencional» al catálogo central. RM-06 y RM-07 resueltas. Prioridad propuesta: P1, como funcionalidad nueva #33, **pendiente de aprobación** (`alcance-mvp.md`).

Anterior en este resumen: D-032.

**D-032 — Aprobación de PR-20 a PR-24.** Reglas de invitación (el profesor no puede inferir si existe una cuenta; estados Pendiente, Aceptada, Vencida y Cancelada; rechazo sin revelación; aceptación idempotente con correo verificado; límites configurables sin cifras). Auditoría mínima para el Incremento 1 (REG-03 parcial). Valores iniciales provisionales y revisables. Alcance del Incremento 1: identidad, autenticación, seguridad, invitaciones y vinculaciones, con correo probable en local sin proveedor externo. Criterio de salida de arquitectura limitado a ese incremento, con G3a (local, datos ficticios) y G3b (producción) separados. El remoto contiene solo el producto y su documentación, sin `legacy/` ni datos reales. No autoriza programar ni cambia la fase.

Notas: el 2026-12-05 se registraron además complementos **dentro de decisiones existentes**: D-001 (seguridad de cuentas, USR-05), D-003 (métricas y series omitidas, parciales o sustituidas, REG-04 y REG-06), D-004 (bloques, PLA-05), D-005 (lugar por sesión, GYM-04), D-006 (sustituciones, EJE-06), D-007 (catálogo de parámetros, EJE-09), D-014 (privacidad y retención, SEG-05 parcial) y D-019 (roles múltiples, USR-07). D-027 sigue con siete aclaraciones. La decisión anterior a D-031 fue D-030 (finalización de la vinculación profesor–alumno). D-031 registró las decisiones arquitectónicas PR-01 a PR-19 (monolito modular, base compartida con aislamiento lógico, identidad propia, frontend y backend separados, desarrollo local primero), sin ADR ni tecnologías.

## 4. Decisiones aprobadas (D-001 a D-037), por tema

Detalle y texto completo: `docs/decisiones-producto.md`.

| Tema | Decisiones |
|---|---|
| **Producto, alcance y entrega** | D-009 (GAS fuera del producto), D-010 (profesores independientes), D-011 (MVP deportivo, sin gestión comercial), D-012 (alcance MVP aprobado: P0 13, P1 10, P2 9; ver `alcance-mvp.md`), D-013 (SaaS comercial), D-018 (web responsive: alumno móvil primero, profesor y administrador escritorio primero) |
| **Identidad, roles y perfiles** | D-001 (cuentas por correo, alta de alumnos por invitación), D-019 (una identidad con roles profesor y alumno), D-020 (invitar sin revelar si el correo tiene cuenta), D-015 (perfiles administrador, profesor, alumno), D-021 (privilegios mínimos del administrador) |
| **Relaciones, seguridad y privacidad** | D-002 (independencia entre profesores; compartición solo autorizada por el alumno), D-030 (finalización de la vinculación), D-014 (ocho principios de seguridad y privacidad), D-022 (información privada del profesor) |
| **Planificación y ejecución** | D-003 (registro de resultados reales), D-004 (bloques, semanas, sesiones), D-007 (prescripción flexible), D-017 y D-023 (versionado integral y protección de ejecuciones), D-024 (fechas y registro automático), D-025 (etiquetas descriptivas de sesión), D-026 (orden sugerido), D-027 (vigencia mensual y sesiones pendientes, con sus aclaraciones), D-029 (borrador y publicación), D-036 (marcas de 1RM manuales y prescripción porcentual; prioridad pendiente) |
| **Ejercicios y equipamiento** | D-005 (inventario por lugar), D-037 (reglas de lugares e inventario, P0 #4), D-006 (alternativas y sustitución), D-015 (catálogo híbrido), D-016 (requisitos de equipamiento por ejercicio) |
| **Modelo comercial** | D-008 (servicio, vigencia y pago independientes), D-011, D-027, D-028 |
| **Arquitectura base del MVP** | D-031 (PR-01 a PR-19: monolito modular, base compartida con aislamiento lógico, autorización centralizada, identidad propia, frontend y backend separados, desarrollo local primero) |
| **Incremento 1 y criterio de salida** | D-032 (reglas de invitación, auditoría mínima, valores provisionales, alcance del Incremento 1, criterio de salida limitado) |

## 5. Preguntas pendientes

Fuente: `docs/preguntas-pendientes.md`. **54 pendientes**.

| Grupo | Cantidad | Significado |
|---|---|---|
| A1 | 0 | Bloquean iniciar el diseño. No queda ninguna |
| A2 | 1 | Condicionan una decisión concreta; permiten empezar el diseño general |
| B | 27 | Se resuelven durante el diseño de arquitectura |
| C | 26 | Especificación o implementación, comercial post-MVP, evolución, sistema de muestra |

Por prioridad: **0 críticas, 19 altas, 21 medias, 14 bajas.**

**Preguntas A2 y gates** (`docs/arquitectura/plan-trabajo.md` §2 y §4):

| Gate | Preguntas A2 | Habilita |
|---|---|---|
| G1 | Resuelto el 2026-12-05: EJE-09, REG-04, PLA-05, REG-06, GYM-04 | Modelo conceptual y ADR de persistencia (habilitados) |
| G2 | Resuelto el 2026-12-05: REL-03, USR-05, USR-07 (siguen REL-07, USR-08 y USR-10, de Grupo B) | ADR de autenticación y autorización (habilitado) |
| G3 | **G3a** (desarrollo y demostración local): capacidad de desarrollar y demostrar el producto localmente con datos ficticios, incluidos los controles de privacidad, autenticación, autorización y aislamiento de ese entorno; **por verificar**, no satisfecho. **G3b** (preparación para producción): condiciones adicionales de infraestructura, operación, seguridad, privacidad y cumplimiento; **abierto**, no satisfecho (SEG-05 parcial, revisión legal, plazos, jurisdicciones, edad mínima) | ADR de infraestructura cloud y de persistencia (retención), y la producción |
| G4 | Resuelto el 2026-12-05: EJE-06 | Contratos de API de la adaptación (habilitado) |
| G5 | Retirado: MUL-02 (uso sin conexión) es P2 | — |
| G6 | OTR-04 (Grupo B) | Diseño de despliegue y migración |

**Requisitos arquitectónicos** (`docs/arquitectura/requisitos-arquitectonicos.md`): 125 requisitos (115 MVP, 10 evolución), 19 valores por definir (VPD): 4 con valor inicial provisional aprobado (VPD-04, 05, 13, 14), 2 parciales (VPD-15, VPD-18) y 13 sin valor, y ambigüedades A-08 a A-13 con seguimiento.

## 6. Restricciones fundamentales

- **Cero código, dependencias, prototipos y ADR sin aprobación** en esta fase. Las únicas tecnologías seleccionadas son las de los once ADR aprobados el 2026-12-06 (T01 a T11, excepto T12) y las decisiones complementarias de construcción.
- **`legacy/` es solo lectura.** Los análisis históricos (`analisis-backend`, `analisis-frontend`, `flujos-funcionales`, `analisis-seguridad`, `analisis-rendimiento`) no se alteran.
- **No inventar reglas de negocio.** Las dudas se registran como preguntas. Una pregunta se marca resuelta solo por decisión aprobada del usuario.
- **Las decisiones aprobadas no se modifican** salvo instrucción expresa. Cada cambio mantiene trazabilidad.
- **Privacidad:** no exponer datos personales, credenciales ni códigos reales en la documentación.
- **Ningún dato del proyecto se envía a servicios externos** sin autorización.
- Los modelos de monetización, tarifas, comisiones y pasarelas siguen sin decidirse (D-028).

## 7. Próximo paso recomendado
> **Histórico (fase de arquitectura).** El estado vigente está en §2, en «Cierre del Incremento 1».


**Estado:** ARCHITECTURE DESIGN, sin cambio de fase. Aprobados PR-01 a PR-19 (D-031), PR-20 a PR-24 (D-032) y los once ADR T01 a T11, excepto T12 (2026-12-06). Siguen 54 preguntas pendientes. G1, G2 y G4 habilitados. G3a por verificar y G3b abierto. **Criterio de salida (D-032, 8 condiciones):** cumplidas en parte las 1 (alcance aprobado), 2 (once ADR aprobados; quedan selecciones de detalle; T12 sin preparar), 6 (G3b documentado) y 7 (áreas diferidas); pendientes 3, 4, 5, 8 y los criterios de aceptación.
- **SEG-05 (pendiente):** base legal y consentimiento por jurisdicción, plazos de retención y eliminación, jurisdicciones, **si el MVP se limita a personas adultas (sin decidir)**, y efecto de eliminar la cuenta. La validación legal por jurisdicción es requisito previo al lanzamiento en cada mercado.
- **Pendientes derivados ya registrados:** OTR-02 (unidades y conversión), EJE-07 y EJE-08 (equivalencia y causa de sustitución), EJE-10 y EJE-11, GYM-06, REL-04 y REL-05 (datos compartibles y conservación tras el cierre), MUL-03 (avisos), PLA-09 y PLA-10, REL-07, USR-08 y USR-10, OTR-07 (con A-14), y los valores VPD-15 y VPD-16. Los aspectos comerciales siguen fuera del MVP (COM-04, COM-08, COM-09).

**ADR aprobados (2026-12-06):** `arquitectura/adr/README.md` (índice vigente) registra como **Aprobados** los once ADR T01 a T11, excepto T12: T01 (Java 25 LTS y Spring Boot 4.x), T02 (PostgreSQL 18.x), T03 (JPA/Hibernate con SQL explícito y Flyway), T04 (Angular 22.x, TypeScript y Node.js 24 LTS), T05 (Angular Material y CDK con tema propio), T06 (REST con JSON, errores estándar y OpenAPI), T07 (entorno local: HTTP con cookies no seguras solo en el propio MacBook; HTTPS y cookies seguras para cualquier otro dispositivo), T08 (correo transaccional con captura local), T09 (estrategia de pruebas), T10 (Spring Security con sesiones en servidor) y T11 (secretos y configuración). La aprobación no autoriza la implementación. **Decisiones complementarias aprobadas** (`arquitectura/plan-trabajo.md` §11.1, no asignadas a ADR-T12): Maven 3.x con Maven Wrapper, npm 11.x y Node.js 24 LTS fijado; no se instalaron herramientas ni se crearon wrappers. ADR-T12 no está preparado y no es imprescindible para comenzar. Pendiente dentro de lo aprobado: distribución OpenJDK, versiones menores y parches y los detalles que cada ADR declara abiertos (ver el índice). **Entorno:** Node.js v24.23.0 y npm v11.21.3 con nvm (alias predeterminado en Node 22: se fija Node 24 para el proyecto al crear el esqueleto). Docker Desktop presente. No hay JDK utilizable. No se instala nada.
**Documentos de cierre preparados el 2026-12-06 como propuesta, sin aprobar:** `arquitectura/criterios-aceptacion-incremento-1.md` (CA-01 a CA-24), `mapa-controles-d014-incremento-1.md`, `plan-pruebas-incremento-1.md`, `selecciones-tecnicas-incremento-1.md` y `cierre-arquitectura-incremento-1.md` (G3a verificado solo documentalmente, con brechas, y matriz de riesgos). La fase sigue siendo ARCHITECTURE DESIGN y la implementación no está autorizada.

**Pendiente para cerrar ARCHITECTURE DESIGN del Incremento 1 (requiere tu autorización para cada paso):** aprobar los criterios de aceptación CA-01 a CA-24, el plan de pruebas y el mapa de controles de D-014; verificar G3a; revisar riesgos; cerrar las selecciones de detalle (distribución OpenJDK, versiones menores y parches, producto de proxy y herramienta de la autoridad local, motor de plantillas, escáneres); y tu autorización expresa para iniciar la implementación, con la actualización de la gobernanza. Detalle en `arquitectura/plan-trabajo.md` §11.3. SEG-05 y G3b siguen su curso legal en paralelo.
- **Sin decidir:** distribución OpenJDK, versiones menores y parches, ADR-T12, proveedores cloud y de correo, producto de proxy y herramienta de la autoridad local, intervalos del retardo, sesiones administrativas, REL-05, OTR-07 y condiciones de producción.

## 8. Cómo iniciar una nueva sesión

1. **Leer** `.kiro/steering/00-project-governance.md` (fase y límites). Confirmar la fase vigente.
2. **Leer este documento** para orientarse.
3. **Consultar con búsquedas dirigidas, sin cargar archivos enteros**:
   - `decisiones-producto.md`: los títulos `## D-0xx` y, solo si hace falta, la decisión concreta.
   - `preguntas-pendientes.md`: la sección de clasificación del inicio y la entrada de la pregunta en curso (por ejemplo, PLA-04).
   - `arquitectura/plan-trabajo.md`: §2 (preguntas A2) y §4 (gates).
   - `arquitectura/requisitos-arquitectonicos.md`: solo las secciones o los IDs `RA-` afectados.
4. **Verificar las cifras** recontando las preguntas abiertas y sus prioridades en `preguntas-pendientes.md`. No fiarse de los encabezados internos ni de este resumen.
5. **Trabajar de forma atómica**: preparar todos los cambios de una tarea y verificarlos antes de escribir, para no dejar documentos a medias.
6. **Al registrar una decisión**, actualizar `decisiones-producto.md`, `preguntas-pendientes.md` y, donde corresponda, los dos documentos de arquitectura. Después, recontar y actualizar este documento si cambian la última decisión, las cifras o el próximo paso.
7. **Ante dudas de producto, preguntar al desarrollador.** No resolver preguntas pendientes por cuenta propia.
