# Preguntas Pendientes — App Fitness 2.0

> Fase vigente: ARCHITECTURE DESIGN. Documento consolidado, creado durante DISCOVERY AND SYSTEM ANALYSIS.
> Ninguna pregunta está respondida aquí; ninguna sugerencia se eleva a requisito.
> Convención de estados: **[Confirmado]** = verificado en código/datos; **[Hipótesis]** = inferencia no confirmada.

## Clasificación por urgencia para la etapa de arquitectura (D-012)

> El alcance del MVP está aprobado (D-012). Esta clasificación agrupa las 54 preguntas pendientes (cifra vigente; ver la tabla de totales al final) según cuándo deben resolverse en la fase de arquitectura.

### Grupo A — resolver ANTES de diseñar la arquitectura (revisión crítica 2026-12-05)

> Revisión crítica del Grupo A original (22 preguntas). Subdividido en **A1** (bloquea el inicio del diseño) y **A2** (condiciona decisiones específicas pero permite comenzar el diseño general). Cinco preguntas reclasificadas a Grupo B. Clasificación anterior conservada al final de cada entrada para trazabilidad.

#### A1 — bloquean el inicio del diseño de arquitectura (0)

> **Todas las preguntas A1 están resueltas.** OTR-03 (D-013), SEG-07 (D-014), EJE-02 (D-015), EJE-04 (D-016), PLA-06 (D-017) y MUL-01 (D-018) resueltas y retiradas de este grupo. Clasificación original conservada en el historial del documento.

| Pregunta | Decisión que representa | Decisión arquitectónica condicionada | Riesgo si se pospone |
|---|---|---|---|
| ~~OTR-03~~ | ~~Modelo de negocio~~ **RESUELTA (D-013)**: SaaS comercial | Marco de tenancy fijado | — |
| EJE-02 | ~~Gobernanza del catálogo~~ **RESUELTA (D-015)**: modelo híbrido (catálogo oficial del administrador + personalizados por profesor + propuestas); inmutabilidad referencial de lo usado en planificaciones | Modelo de contenido resuelto | — |
| ~~EJE-04~~ | ~~Requisitos de equipamiento por ejercicio~~ **RESUELTA (D-016)**: obligatorios, opcionales, alternativas, múltiples implementos | Vínculo ejercicio↔inventario resuelto | — |
| ~~PLA-06~~ | ~~Edición de plan en ejecución~~ **RESUELTA (D-017)**: versionado por modificación; ejecuciones ligadas a su versión | Integridad prescripción↔ejecución resuelta a nivel de producto | — |
| ~~SEG-07~~ | ~~Requisitos de seguridad~~ **RESUELTA (D-014)**: ocho principios obligatorios | Criterio de validación del diseño | — |
| ~~MUL-01~~ | ~~Plataforma prioritaria~~ **RESUELTA (D-018)**: web responsive; alumno mobile-first, profesor/administrador desktop-first | Canal del MVP fijado sin elegir tecnología | — |

#### A2 — condicionan decisiones específicas; permiten comenzar el diseño general (1)

| Pregunta | Condiciona | Por qué no bloquea | Riesgo si se pospone |
|---|---|---|---|
| ~~USR-02~~ | **RESUELTA (D-015)**: el alumno administra sus datos personales, lugares y equipamiento | — | — |
| ~~USR-05~~ | **RESUELTA (D-001, complemento):** verificación de correo, recuperación, límites de intentos, sesiones de acceso y segundo factor del administrador | — | — |
| ~~USR-07~~ | **RESUELTA (D-019, complemento):** activación de roles, selector de contexto, auto-vinculación rechazada y administrador exclusivo | — | — |
| ~~REL-06~~ | **RESUELTA (D-020):** invitación a cualquier correo sin revelar si tiene cuenta; vínculo solo tras aceptación explícita. Reclasificada de Grupo B a A2 por su impacto en identidad, privacidad y autorización | — | — |
| ~~REL-03~~ | **RESUELTA (D-030):** finalización unilateral e inmediata de la vinculación y sus efectos | — | — |
| ~~GYM-04~~ | **RESUELTA (D-005, complemento):** el lugar se elige al iniciar y la ejecución lo conserva | — | — |
| ~~EJE-05~~ | **RESUELTA (D-016, definición general)**: multi-implemento con obligatorios/opcionales/alternativas | — | — |
| ~~EJE-06~~ | **RESUELTA (D-006, complemento):** sustitución directa solo entre alternativas del profesor; temporal en el MVP | — | — |
| ~~EJE-09~~ | **RESUELTA (D-007, complemento):** catálogo central de parámetros, ampliable y con vocabulario común | — | — |
| ~~PLA-05~~ | **RESUELTA (D-004, complemento):** orden sugerido, sin solapamiento ni vigencias propias | — | — |
| ~~PLA-12~~ | **RESUELTA (D-029, consolidación):** borrador, publicación, visibilidad y retiro | — | — |
| ~~PLA-04~~ | **RESUELTA (D-027 con sus seis aclaraciones, D-028, D-029):** vigencias, fechas, renovación y sesiones iniciadas. Lo comercial queda en COM-04, COM-08, COM-09 | — | — |
| ~~REG-04~~ | **RESUELTA (D-003, complemento):** captura P0 de repeticiones, carga, duración y distancia; RPE, RIR, tempo y ritmo en P1 | — | — |
| ~~REG-06~~ | **RESUELTA (D-003, complemento):** omitidos, sustituidos y parciales; efecto en estadísticas | — | — |
| SEG-05 | Retención/privacidad/cumplimiento. **Parcialmente decidida (D-014, complemento):** principios aprobados; faltan base legal, plazos, jurisdicciones y edad mínima | Transversal; el diseño puede reservar ganchos de ciclo de vida de datos | Medio: si llega tarde, migraciones de purga complejas |

#### Reclasificadas de A a B (5) — resolubles durante el diseño

| Pregunta | Motivo de la reclasificación |
|---|---|
| GYM-06 | Ciclo de vida del inventario: la entidad existe (D-005); sus reglas de modificación no alteran la estructura |
| REG-02 | Alcance de la vista del profesor: funcional/presentacional; los datos de ejecución ya existen con estructura decidida (D-003) |
| REG-05 | Obligatoriedad y retroactividad: reglas de flujo, no de estructura |
| OTR-02 | Unidades: el soporte multi-unidad es una decisión de diseño con conversión; los campos no cambian de forma |
| OTR-04 | Convivencia con el sistema actual: decisión de despliegue/línea de tiempo, no de estructura del nuevo producto |

> Clasificación anterior (Grupo A original, para comparación): USR-02, USR-05, REL-03, GYM-04, GYM-06, EJE-02, EJE-04, EJE-05, EJE-06, EJE-09, PLA-05, PLA-06, REG-02, REG-04, REG-05, REG-06, SEG-05, SEG-07, MUL-01, OTR-02, OTR-03, OTR-04.

### Grupo B — resolver DURANTE el diseño de arquitectura (27)

Preguntas que moldean módulos P1, propiedades transversales o reglas de ciclo de vida, negociables dentro del diseño. *(Ampliado en la revisión crítica del Grupo A con GYM-06, REG-02, REG-05, OTR-02 y OTR-04.)*

| Pregunta | Justificación |
|---|---|
| PLA-02 | Reutilización de bloques: biblioteca y plantillas (P1) |
| PLA-03 | Reglas del motor de progresión (P1) |
| PLA-09 | Representación de progresiones: campos del motor (P1) |
| REL-04 | Compartición selectiva: modelo de autorizaciones (P1) |
| REL-05 | Conservación post-relación: ciclo de vida de datos |
| EJE-07 | Equivalencias y cargas: motor de sugerencias (P1) |
| PLA-10 | Restauración, eliminación y granularidad de los cambios históricos (la unidad de versión quedó resuelta por D-023). PLA-11 quedó resuelta por D-027 |
| EJE-11 | Atributos de clasificación del ejercicio (nueva, desglose de EJE-04/D-016: grupos musculares, patrón, finalidad) |
| REL-07 | Estados visibles de la invitación y protección contra abuso (nueva, desglose de D-020) |
| USR-08 | Alta del primer administrador y de otros (nueva, ambigüedad A-04) |
| USR-10 | Información operativa, accesos excepcionales y límites de gestión del administrador (nueva, desglose de D-021) |
| PLA-13 | Compartición por el profesor de su información de trabajo (nueva, desglose de D-022) |
| REG-07 | Notas, observaciones y evaluaciones privadas sobre alumnos (nueva, desglose de D-022) |
| OTR-07 | Fecha de calendario de una ejecución y fecha de referencia entre países (ambigüedad A-07, parcialmente decidida por D-024 y D-027) |
| EJE-10 | Flujo de propuestas al catálogo oficial (nueva, desglose de D-015: el modelo de gobernanza está decidido; falta el proceso) |
| EJE-08 | Causas y cadenas de sustitución (P1) |
| GYM-07 | Atributos avanzados de equipamiento (P2/P1) |
| GYM-06 | Ciclo de vida del inventario (reclasificada desde A) |
| REG-03 | Auditoría y registro de actividad: diseño transversal de logging |
| REG-02 | Vista del profesor: alcance funcional de datos ya estructurados (reclasificada desde A) |
| RM-01, RM-02, RM-03, RM-05 | Fórmulas, momento de cálculo, marcas y cálculos derivados (P1). Parcialmente respondidas por D-036 (RM-02, RM-03, RM-05) |
| MUL-02 | Offline: decisión de plataforma diferida |
| OTR-02 | Unidades multi-unidad con conversión (reclasificada desde A) |
| OTR-04 | Convivencia con el sistema actual: despliegue y línea de tiempo (reclasificada desde A) |

### Grupo C — resolver durante la especificación/implementación de cada funcionalidad (26)

Preguntas locales a módulos concretos, de fases posteriores o del sistema de muestra.

- **Comercial (post-MVP, D-011):** COM-02, COM-03, COM-04, COM-05, COM-06, COM-07, COM-08, COM-09, REL-02.
- **Evolución:** USR-04 (proveedores de autenticación), GYM-08, RM-04, MUL-03, OTR-01, OTR-05, OTR-06 (planes, precios, límites y soporte del SaaS, desglose de D-013; monetización no decidida, D-028), OTR-08 (efectos del incumplimiento comercial del profesor frente a la plataforma, desglose de D-028).
- **Sistema de muestra y migración:** SEG-02, SEG-03, SEG-04, SEG-06, LEG-01, LEG-02, LEG-03, LEG-04, LEG-05.

---

## 1. Usuarios, perfiles y permisos

### USR-01 — Administrador de organización y administrador de plataforma ✅ RESUELTA (alcance MVP)
- **Resolución:** Decisión **D-010** (`decisiones-producto.md`, aprobada 2026-12-05). El MVP se orienta a profesores independientes y alumnos, sin pertenencia a organizaciones: el perfil "administrador de organización" queda fuera del alcance inicial. La administración interna de la plataforma es una cuestión operativa de fases posteriores, ligada al modelo de negocio (OTR-03).
- **Aspecto derivado:** OTR-05 (roadmap de organizaciones y gimnasios como entidades, post-MVP).

### USR-02 — Alcance de self-service del alumno ✅ RESUELTA
- **Resolución:** Decisión **D-015** (perfiles principales, 2026-12-05): el alumno consulta planificaciones, registra entrenamientos y **administra sus datos personales, lugares y equipamiento**. Las vistas comerciales propias (historial de pagos) quedan para la etapa post-MVP (D-011).

### USR-03 — Autenticación del alumno en el nuevo producto ✅ RESUELTA (modelo general)
- **Resolución:** Decisión **D-001** (`decisiones-producto.md`, aprobada 2026-12-05). Cuentas individuales para profesores y alumnos; el correo electrónico es el identificador de acceso con contraseña personal y recuperación; profesores se registran libremente; alumnos solo mediante invitación de un profesor, con aceptación explícita para vincularse; la cuenta del alumno es independiente de la relación y sobrevive a su finalización.
- **Aspectos no resueltos** (desglosados en preguntas independientes): USR-04 (proveedores externos de autenticación) y USR-05 (verificación de correo y políticas de recuperación/seguridad).
- **Preguntas conexas que siguen abiertas:** USR-01, USR-02, REL-01, REL-03.

### USR-04 — Proveedores externos de autenticación
- **Pregunta:** ¿Se contempla acceso con proveedores externos (Google, Apple, etc.), solo correo/contraseña, o ambos?
- **Por qué:** el alcance de D-001 define correo+contraseña; los proveedores externos quedaron explícitamente pendientes.
- **Afecta:** identidad, alta de usuarios, experiencia de acceso.
- **Referencia D-031 (PR-09):** la identidad es propia, con correo y contraseña. La decisión no impide incorporar proveedores externos más adelante (RA-EVO-05). La pregunta sigue abierta.
- **Prioridad:** Baja (primera versión funciona sin ello).
- **Origen:** desglose de D-001 (`decisiones-producto.md`).
- **Respuesta:** propietario del proyecto.

### USR-05 — Verificación de correo y políticas de recuperación y seguridad de cuentas ✅ RESUELTA
- **Resolución:** Decisión **D-001** (complemento, 2026-12-05), que concreta D-014 §7. Verificación obligatoria del correo. Recuperación mediante enlace temporal de un solo uso, sin revelar si una dirección está registrada, y con cierre de las sesiones de acceso existentes. Límites progresivos a los intentos automatizados, sin bloqueo permanente. Sesiones de acceso con expiración por inactividad y por duración máxima. Contraseñas de calidad adecuada que rechazan las comprometidas, sin rotación periódica obligatoria. Segundo factor obligatorio para los administradores de plataforma y no exigido a profesores y alumnos en el MVP.
- **Cobertura de las subpreguntas originales:** verificación, recuperación, bloqueo, expiración de sesión y seguridad de credenciales. Los valores numéricos (límites, expiración, vigencia de enlaces, reglas de contraseña) siguen como VPD-15, que no es una pregunta de producto.
- **Lecturas a confirmar:** cómo se cumple la verificación para el alumno que crea su cuenta desde una invitación se resuelve en el flujo de invitación; cerrar sesiones de acceso no finaliza una sesión de entrenamiento abierta.
- **Sigue pendiente (en otras preguntas):** USR-04 (proveedores externos); REL-07 (invitación); VPD-15; mecanismo y recuperación del segundo factor (no definidos).
- **Afecta:** identidad, seguridad, soporte a usuarios, RA-SEG-19 a RA-SEG-21.
- **Origen:** desglose de D-001.

### USR-06 — Una persona con roles de profesor y alumno ✅ RESUELTA
- **Resolución:** Decisión **D-019** (`decisiones-producto.md`, aprobada 2026-12-05; origen: ambigüedad A-01 de `arquitectura/requisitos-arquitectonicos.md`). Una persona puede ser profesor y alumno a la vez, con una única cuenta e identidad asociada a un solo correo, sin cuentas duplicadas. Los permisos se mantienen diferenciados por rol y contexto, y no hay acceso automático a información protegida ni excepciones a la autorización.
- **Pendientes derivados:** USR-07.

### USR-07 — Incorporación de roles, cambio de contexto y combinaciones de roles ✅ RESUELTA
- **Resolución:** Decisión **D-019** (complemento, 2026-12-05). Un profesor se convierte en alumno aceptando una invitación. Un alumno activa explícitamente su perfil de profesor sin crear otra cuenta. El rol de alumno solo se obtiene por invitación. Selector visible de contexto que muestra siempre el rol activo. El servidor valida permisos y rol en cada operación. Cambiar de contexto no exige volver a autenticarse. Se rechaza la auto-vinculación. El rol de administrador de plataforma es exclusivo y no se combina con profesor o alumno.
- **Cobertura de las subpreguntas originales:** incorporación del segundo rol, cambio de contexto y visibilidad del rol activo, auto-vinculación y combinación con el administrador.
- **Lecturas a confirmar:** quien necesite ser administrador y profesor o alumno usa otra cuenta con otro correo (consecuencia de D-019).
- **Sigue pendiente (en otras preguntas):** USR-08 (alta de administradores); USR-10 (alcance operativo del administrador); REL-07; efecto de desactivar un rol sobre las vinculaciones (no definido).
- **Afecta:** módulo de identidad, autorización por rol y contexto, flujo de invitación, RA-SEG-22.
- **Origen:** desglose de D-019.

### USR-08 — Alta del primer administrador y creación de otros administradores
- **Pregunta:** D-015 define el rol de administrador de plataforma, pero no cómo se crea el primer administrador ni quién puede crear otros administradores. ¿Cómo se otorga y se retira el rol, y con qué controles y registro?
- **Por qué:** afecta al modelo de cuentas administrativas y a la seguridad de su creación. Un rol con alcance global es un punto de riesgo si su alta no está controlada. **Referencia D-021:** el alcance del rol ya está acotado por privilegios mínimos; aquí queda cómo se otorga y se retira.
- **Afecta:** módulo de identidad y autorización, auditoría (RA-AUD-01, RA-AUD-03), requisitos RA-OPE-03 y RA-SEG-07. Relacionada con USR-07 (combinación del rol administrador con otros roles).
- **Prioridad:** Media (Grupo B: se resuelve durante el diseño de autenticación y autorización).
- **Origen:** ambigüedad A-04 de `arquitectura/requisitos-arquitectonicos.md` §5. Descripción original: "Alta del primer administrador. D-015 define el rol, pero no cómo se crea el primer administrador ni quién puede crear otros."
- **Respuesta:** propietario del proyecto.

### USR-09 — Alcance de los privilegios del administrador de plataforma ✅ RESUELTA
- **Resolución:** Decisión **D-021** (`decisiones-producto.md`, aprobada 2026-12-05; origen: ambigüedad A-02 de `arquitectura/requisitos-arquitectonicos.md` §5). Privilegios mínimos: el administrador gestiona cuentas, estados, roles y vinculaciones y consulta la información operativa necesaria para administrar y dar soporte. No tiene acceso automático a planificaciones, entrenamientos, resultados ni contenido privado. Los accesos excepcionales requieren justificación y auditoría. El rol global no implica acceso irrestricto a los datos de los usuarios.
- **Pendientes derivados:** USR-10.

### USR-10 — Información operativa, accesos excepcionales y límites de gestión del administrador
- **Pregunta:** ¿Qué datos concretos constituyen la "información operativa necesaria" que el administrador puede consultar? ¿Qué se entiende por justificación de un acceso excepcional, quién puede autorizarlo, por cuánto tiempo es válido y se informa al titular de los datos? ¿Qué alcance tiene "gestionar vinculaciones" (por ejemplo, ¿puede finalizar una vinculación? D-020 exige aceptación explícita del alumno para crearla) y "gestionar roles" frente a D-019?
- **Por qué:** D-021 fija el principio pero no define el contenido de la información operativa, el procedimiento de acceso excepcional ni los límites de las acciones sobre vinculaciones y roles.
- **Afecta:** modelo de autorización del rol administrativo, auditoría (RA-AUD-03), privacidad, requisitos RA-SEG-07, RA-SEG-16 y RA-OPE-03. Relacionada con USR-07, USR-08, REL-03 y REG-03.
- **Prioridad:** Alta (Grupo B: se resuelve durante el diseño de autenticación y autorización).
- **Origen:** desglose de D-021 (aspectos no decididos).
- **Respuesta:** propietario del proyecto.

---

## 2. Relación entre profesores y alumnos

### REL-01 — Reglas de alumno con varios profesores ✅ RESUELTA (definición general)
- **Resolución:** Decisión **D-002** (`decisiones-producto.md`, aprobada 2026-12-05). Varios profesores simultáneos permitidos; cada profesor administra sus relaciones y planificaciones, con propiedad sobre las que crea; sin visibilidad automática entre profesores; el alumno consulta las planificaciones de todas sus vinculaciones vigentes; el alumno autoriza explícitamente qué datos se comparten, y ese acceso se limita a lo autorizado.
- **Aspectos no resueltos** (desglosados en preguntas independientes): REL-04 (datos compartibles y mecánica de la autorización) y REL-05 (conservación de información de relaciones finalizadas).

### REL-02 — Vista comercial consolidada del alumno
- **Pregunta:** D-002 §1 confirma que cada profesor gestiona sus relaciones (y por extensión sus servicios) de forma independiente. Queda pendiente: ¿necesita el alumno una vista consolidada de sus servicios/pagos con todos sus profesores, o solo ve lo que cada profesor le presenta?
- **Por qué:** cierra el diseño del módulo comercial desde la perspectiva del alumno.
- **Afecta:** módulo comercial, portal del alumno.
- **Prioridad:** Baja (post-MVP: módulo comercial excluido del MVP por D-011).
- **Origen:** `definicion-producto.md` §6, actualizada por D-002.
- **Respuesta:** propietario del proyecto.

### REL-03 — Finalización de la vinculación: detalle operativo ✅ RESUELTA
- **Resolución:** Decisión **D-030** (2026-12-05). Cualquiera de las partes finaliza unilateralmente, con efecto inmediato y sin preaviso ni motivo obligatorio. La otra parte recibe un aviso básico. El profesor pierde el acceso a los datos privados del alumno y conserva sus propias planificaciones y plantillas, sin datos de ejecución ni inventario privado. No se inician sesiones nuevas de ese profesor, pero una sesión ya iniciada puede terminarse. El alumno conserva cuenta, historial y acceso a lo que ya podía consultar. Los borradores siguen privados del profesor. El servicio termina hacia el futuro sin alterar registros ni pagos ya registrados. Las sesiones pendientes pasan a no ejecutables. Una nueva invitación crea una vinculación nueva.
- **Cobertura de las subpreguntas originales:** quién inicia el cierre, aviso, y qué ocurre con planificaciones vigentes (no se inician sesiones nuevas), borradores, publicadas, retiradas, servicios, cobros y sesión activa. El efecto de un período finalizado sobre una vinculación vigente ya estaba definido por D-027 (no la finaliza).
- **Lecturas a confirmar:** «lo que ya podía consultar» = lo que el alumno ya tenía derecho a ver; la sesión terminada tras el cierre queda en el historial del alumno.
- **Sigue pendiente (en otras preguntas):** REL-05 (plazos y lo que el profesor puede conservar); REL-04 (datos compartibles); MUL-03 (canal y contenido del aviso).
- **Afecta:** onboarding, vigencias, retención de datos, RA-INT-37.
- **Origen:** consolidación de `flujos-funcionales.md` §I, `definicion-producto.md` §2, D-001 y D-002.

### REL-04 — Datos compartibles y mecánica de la autorización
- **Pregunta:** ¿Qué datos concretos puede el alumno autorizar a compartir entre profesores (historial de ejecución, marcas personales, RM estimada, datos de salud/lesiones, notas)? ¿La autorización es por dato, por profesor-par, total o parcial? ¿Tiene vigencia y revocación, y con qué efectos retroactivos?
- **Referencia D-036:** las marcas de 1RM ya tienen su regla: autorización individual del alumno a cada profesor (RM-06 resuelta). Sigue abierto para los demás datos.
- **Por qué:** D-002 establece el principio (autorización explícita y limitada) pero no el catálogo de datos ni la mecánica; sin ello no se puede diseñar el modelo de visibilidad ni el de datos personales.
- **Afecta:** modelo de datos, visibilidad, privacidad, portal del alumno.
- **Prioridad:** Alta.
- **Origen:** desglose de D-002 §3.
- **Respuesta:** propietario del proyecto.

### REL-05 — Conservación de la información de una relación finalizada
- **Pregunta:** ¿Qué información de la relación (planificaciones entregadas, ejecuciones, notas) se conserva, quién puede seguirla consultando (alumno siempre; profesor solo con autorización), y por cuánto tiempo?
- **Por qué:** D-002 §4 remite a "políticas que se definirán posteriormente"; esta es esa política. **Referencia D-022:** queda por definir qué ocurre al finalizar la vinculación con la información privada del profesor sobre ese alumno (planificaciones entregadas, notas y evaluaciones). **Referencia D-029:** idem para los borradores y las planificaciones publicadas. **Referencia D-029:** idem para las planificaciones retiradas y su consulta por el alumno.
- **Afecta:** retención de datos, histórico, privacidad, cierre de relación.
- **Prioridad:** Alta.
- **Origen:** desglose de D-002 §4.
- **Respuesta:** propietario del proyecto (conecta con SEG-05).

### REL-06 — Invitación a un correo que ya tiene cuenta ✅ RESUELTA
- **Resolución:** Decisión **D-020** (`decisiones-producto.md`, aprobada 2026-12-05). El profesor puede invitar cualquier correo, esté registrado o no; el sistema no revela al profesor si existe una cuenta. Si existe, su titular recibe la invitación y la acepta o rechaza autenticándose; si no existe, recibe una invitación para registrarse y luego aceptar. En ambos casos el vínculo solo se crea tras la aceptación explícita del alumno, y no se crean cuentas duplicadas.
- **Clasificación:** reclasificada de Grupo B a **A2** por su impacto en identidad, privacidad y autorización. Al estar resuelta, ya no cuenta entre las pendientes de ningún grupo. Origen: ambigüedad A-03 de `arquitectura/requisitos-arquitectonicos.md` §5. Descripción original: "Invitación a un correo que ya tiene cuenta. D-001 dice que el alumno crea su cuenta desde la invitación, pero no dice qué ocurre si ya existe una cuenta con ese correo, o si ya es alumno de otro profesor."
- **Pendientes derivados:** REL-07 (estados visibles de la invitación y protección contra abuso). **USR-07 sigue pendiente:** D-020 no resuelve la administración de múltiples roles.

### REL-07 — Estados visibles de la invitación y protección contra abuso (parcialmente decidida por D-032 para el Incremento 1)
- **Pregunta:** ¿Qué estados de la invitación ve el profesor (pendiente, aceptada, rechazada, vencida), de modo que no se revele indirectamente si el correo tiene cuenta? Por ejemplo, ¿mostrar "rechazada" revela que existe una cuenta? ¿Qué información del profesor ve el invitado antes de aceptar? ¿Qué límites evitan el uso abusivo de las invitaciones (envíos masivos o repetidos a un mismo correo)? ¿Se puede reinvitar tras un rechazo?
- **Por qué:** D-020 prohíbe revelar si existe una cuenta, pero los estados de la invitación y su visibilidad pueden hacerlo de forma indirecta. Tampoco define límites de uso ni el contenido de la invitación.
- **Afecta:** flujo de invitación, privacidad (D-014 §5 y §8), protección contra intentos automatizados (D-014 §7), notificaciones, requisito RA-PRI-09.
- **Prioridad:** Alta (Grupo B: se resuelve durante el diseño de autenticación y autorización).
- **Origen:** desglose de D-020.
- **Decidido (D-032, PR-20) para el Incremento 1:** el profesor no puede determinar si el correo tiene cuenta y la experiencia del invitado es equivalente. Estados visibles Pendiente, Aceptada, Vencida y Cancelada, sin estado Rechazada (un rechazo permanece pendiente para el profesor hasta el vencimiento o la cancelación). El invitado conoce quién lo invita y qué acepta. Acepta con una cuenta de correo verificado que coincide con el invitado, de forma explícita e idempotente. Invitar al propio correo se rechaza. Si ya hay una vinculación vigente con ese profesor, se le informa. Los límites de invitaciones y reinvitaciones son configurables, sin cifras aprobadas.
- **Sigue pendiente:** bloqueo de un profesor por el invitado (fuera del Incremento 1), cifras de límites y cuotas, y cualquier otro aspecto no cubierto. REL-07 **no** queda completamente resuelta.
- **Respuesta:** propietario del proyecto.

---

## 3. Gimnasios, lugares de entrenamiento y equipamiento

### GYM-01 — Quién registra el equipamiento de un lugar ✅ RESUELTA
- **Resolución:** Decisión **D-005** (`decisiones-producto.md`, aprobada 2026-12-05). El alumno registra sus lugares de entrenamiento y configura el inventario de cada uno mediante el catálogo estándar por categorías, con selección múltiple y alternativa de equipamiento adicional. Funciona sin pertenecer a organización alguna.
- **Aspecto no resuelto** (desglosado): GYM-06 (si el profesor puede administrar o sugerir cambios en el inventario).

### GYM-02 — Gimnasios como entidades de plataforma ✅ RESUELTA (alcance MVP)
- **Resolución:** Decisión **D-010**: el MVP no depende de integraciones con gimnasios ni de organizaciones. Los lugares de entrenamiento existen como datos del alumno (D-005: nombre, tipo, inventario), sin perfil de gimnasio en la plataforma. La posible evolución hacia entidades organizacionales queda registrada como roadmap (OTR-05), fuera del alcance inicial.
- **Nota:** el catálogo estándar de equipamiento (D-005) y los lugares del alumno son suficientes para todas las funcionalidades principales del MVP.

### GYM-03 — Granularidad del equipamiento ✅ RESUELTA (granularidad base)
- **Resolución:** Decisión **D-005**: catálogo estándar por categorías (máquinas, pesos libres, estructuras, funcional, cardiovascular, accesorios) con selección múltiple, más campo para equipamiento adicional fuera de catálogo. La lista es referencia inicial, no definitiva.
- **Aspectos no resueltos** (desglosados en GYM-07): cantidades, marcas, modelos, capacidades y rangos de carga.

### GYM-04 — Selección de lugar por sesión y re-adaptación ✅ RESUELTA
- **Resolución:** Decisión **D-005** (complemento, 2026-12-05). El alumno elige el lugar al iniciar el entrenamiento. Si no tiene lugares registrados, puede iniciar sin seleccionar uno. La ejecución conserva el lugar elegido. En el MVP se informan las incompatibilidades de equipamiento y se muestran las alternativas definidas por el profesor. No se modifica ni adapta automáticamente la planificación durante la sesión. No se contempla el cambio de lugar a mitad de sesión.
- **Cobertura de las subpreguntas originales:** cómo se elige el lugar (al iniciar), si la planificación se adapta en caliente (no; solo se informa) y si se registra el lugar real (sí).
- **Lecturas a confirmar:** cada sesión tiene un solo lugar; el profesor vinculado ve el lugar como parte de la ejecución.
- **Sigue pendiente (en otras preguntas):** GYM-06 (qué ocurre con el inventario histórico si el lugar cambia); GYM-07 y GYM-08; EJE-07.
- **Afecta:** ejecución de entrenamientos, alternativas (EJE-01), registro, RA-INT-34.
- **Origen:** `definicion-producto.md` §4, actualizada por D-005; relacionada con PLA-08.

### GYM-06 — Administración y modificación del inventario
- **Pregunta:** ¿Quién y cómo se modifican los inventarios de los lugares (alta/baja de ítems, vigencia del cambio)? ¿El profesor puede administrar o sugerir cambios en el inventario del alumno, y con qué flujo de aceptación? ¿El catálogo estándar lo amplía la plataforma y con qué gobernanza?
- **Por qué:** D-005 define el registro inicial por el alumno pero no el ciclo de vida del inventario ni la intervención del profesor.
- **Afecta:** inventarios, permisos, gobernanza del catálogo, adaptación de planificaciones.
- **Referencia D-037 (parcial):** el profesor solo consulta (P-02); los cambios se aplican al momento (P-06); el catálogo inicial se carga por migración y los elementos retirados se desactivan (P-01); los lugares se archivan (P-05). Sigue abierto: sugerencias del profesor y gobernanza administrativa del catálogo cuando exista administración.
- **Prioridad:** Alta.
- **Origen:** desglose de D-005.
- **Respuesta:** propietario del proyecto.

### GYM-07 — Cantidad, marcas, modelos y capacidades del equipamiento
- **Pregunta:** ¿Se registran cantidades (n.º de unidades), marcas, modelos, capacidades o rangos de carga por ítem del inventario (p. ej. mancuernas hasta 50 kg)? ¿Es opcional por ítem?
- **Por qué:** la utilidad para adaptar planificaciones y sugerir cargas puede depender de estos atributos; D-005 no los define.
- **Afecta:** inventarios, compatibilidad ejercicio↔equipamiento (EJE-04), prescripción.
- **Prioridad:** Media.
- **Origen:** desglose de D-005.
- **Respuesta:** propietario del proyecto.

### GYM-08 — Disponibilidad temporal del equipamiento
- **Pregunta:** ¿Se representa cuándo está disponible un equipamiento (horarios, mantenimiento, uso compartido en el domicilio)?
- **Por qué:** D-005 lo deja expresamente fuera; puede ser irrelevante en la primera versión.
- **Afecta:** inventarios, adaptación en caliente.
- **Prioridad:** Baja.
- **Origen:** desglose de D-005.
- **Respuesta:** propietario del proyecto.

### GYM-05 — Visibilidad del gimnasio sobre la actividad ✅ RESUELTA (alcance MVP)
- **Resolución:** Decisión **D-010**: el gimnasio no es entidad de la plataforma en el MVP; el lugar de entrenamiento es un dato del alumno (D-005) sin visibilidad alguna sobre la actividad. Coherente con el principio de D-002 (sin visibilidad automática entre partes). Si en el futuro se introducen entidades organizacionales (OTR-05), la visibilidad deberá definirse explícitamente en esa fase.

---

## 4. Planificaciones y sobrecarga progresiva

### PLA-01 — Unidad temporal de la planificación ✅ RESUELTA
- **Resolución:** Decisión **D-004** (`decisiones-producto.md`, aprobada 2026-12-05). Bloques de duración flexible estructurados por semanas; cada bloque con duración definida por el profesor, semanas, una o varias sesiones por semana, ejercicios/prescripciones por sesión y métodos de progresión.
- **Aspectos no resueltos** (desglosados en preguntas independientes): PLA-05 (relación entre bloques), PLA-06 (edición en ejecución), PLA-08 (semanas incompletas/pausas), PLA-09 (representación estructurada de progresiones).

### PLA-02 — Plantillas y reutilización de bloques
- **Pregunta:** ¿El profesor crea programas tipo y los instancia por alumno? ¿Puede reutilizar o duplicar bloques entre alumnos y entre planificaciones (manteniendo D-002: la copia pertenece al profesor que la crea)? ¿Se requieren plantillas de progresión reutilizables?
- **Por qué:** define reuso, productividad del profesor y complejidad del editor. **Referencia D-027:** el profesor decide si incorpora sesiones pendientes a otra planificación; la mecánica y su relación con la reutilización no están definidas (PLA-16). **Referencia D-027 (séptima aclaración):** el profesor selecciona manualmente las sesiones pendientes que incorpora a una nueva planificación; la incorporación forma parte de esa planificación y sigue su versionado. La relación con la reutilización general de planificaciones queda aquí.
- **Afecta:** editor de planificaciones, biblioteca de programas, progresión.
- **Prioridad:** Alta.
- **Origen:** `definicion-producto.md` §3, reformulada por D-004.
- **Respuesta:** propietario del proyecto.

### PLA-03 — Semántica de la sobrecarga progresiva
- **Pregunta:** D-004 define los métodos a soportar (cargas, repeticiones, RPE, %RM, descargas, combinaciones) **sin sus reglas matemáticas ni implementación**. Pendiente: cómo se especifica un método en un bloque (parámetros, tabla de progresión, cálculo automático vs. sugerencia) y qué hace la plataforma con los datos de ejecución (D-003) para sugerir o ajustar la progresión.
- **Por qué:** es la funcionalidad diferencial declarada; sin esta definición no hay motor de progresión. **Referencia D-026:** la ejecución en un orden distinto al sugerido no es incumplimiento; las reglas de progresión deberán definir cómo la tratan. **Referencia D-027:** ninguna planificación avanza por el simple paso del tiempo.
- **Afecta:** motor de progresión, registro de ejecución, RM, editor de bloques.
- **Prioridad:** Alta.
- **Origen:** `definicion-producto.md` §3, acotada por D-004 (el desglose estructural pasó a PLA-09).
- **Respuesta:** propietario del proyecto.

### PLA-05 — Relación entre bloques ✅ RESUELTA
- **Resolución:** Decisión **D-004** (complemento, 2026-12-05). Los bloques tienen un orden sugerido, no obligatorio. No se solapan temporalmente ni tienen vigencias propias: la vigencia pertenece a la planificación (D-027). No hay reglas automáticas de transición. «Bloque actual» no se convierte en regla de negocio compleja ni en condición basada solo en el calendario. Reordenar bloques genera una nueva versión integral (D-023).
- **Cobertura de las subpreguntas originales:** encadenamiento (orden sugerido), solapamiento (no), transición (sin reglas automáticas), «bloque actual» (sin regla de negocio) y convivencia con el versionado (nueva versión al reordenar).
- **Lecturas a confirmar:** «no se solapan» significa que los bloques no tienen fechas propias; el alumno puede ejecutar sesiones de cualquier bloque (D-025, D-026).
- **Sigue pendiente (en otras preguntas):** PLA-09 (progresión entre semanas y bloques); PLA-10 (versión publicada al volver a publicar); PLA-03.
- **Afecta:** editor, navegación del alumno, análisis de evolución, RA-INT-36.
- **Origen:** desglose de D-004.

### PLA-06 — Edición de una planificación en ejecución ✅ RESUELTA
- **Resolución:** Decisión **D-017** (`decisiones-producto.md`, aprobada 2026-12-05). Cada modificación del profesor genera una nueva versión; cada entrenamiento ejecutado conserva la referencia a la versión usada; lo completado no se modifica retroactivamente; una sesión iniciada conserva su versión; las sesiones no iniciadas usan la versión vigente más reciente; se conserva historial de modificaciones.
- **Pendientes derivados:** PLA-10 (granularidad, restauración y eliminación de versiones); PLA-11 (modificaciones con sesión parcialmente ejecutada y comunicación de cambios al alumno).
### PLA-14 — Unidad que se versiona en una planificación ✅ RESUELTA
- **Resolución:** Decisión **D-023** (`decisiones-producto.md`, aprobada 2026-12-05; origen: ambigüedad A-06 de `arquitectura/requisitos-arquitectonicos.md` §5). Cada modificación de una planificación genera una nueva versión completa que conserva una fotografía integral de su contenido. Las sesiones iniciadas mantienen la versión con la que comenzaron, las no iniciadas usan la más reciente, y el historial permite identificar los cambios entre versiones.
- **Sigue pendiente:** PLA-10 (restauración, eliminación y granularidad de los cambios históricos) y PLA-11 (series parcialmente ejecutadas cuando cambia la versión). PLA-12 también sigue abierta.

### PLA-10 — Restauración, eliminación y granularidad de los cambios históricos
- **Pregunta:** **Decidido por D-023:** la unidad de versión es la planificación completa. Pendiente: ¿puede el profesor restaurar una versión anterior? ¿Pueden eliminarse versiones o planes con ejecuciones asociadas, y qué ocurre con el historial del alumno (D-001/D-002)? ¿Con qué nivel de detalle muestra el historial los cambios entre versiones (por ejercicio, por parámetro, por semana)?
- **Por qué:** D-017 y D-023 fijan el versionado y la unidad de versión, y dejan expresamente fuera las políticas de restauración y eliminación y el detalle de los cambios históricos. **Referencia D-025:** mostrar los cambios entre versiones exige identificar la misma sesión en versiones sucesivas. Esa identificación entre versiones no está definida. **Referencia D-029:** al volver a publicar una planificación retirada, qué versión queda publicada (la última publicada antes del retiro o una versión posterior en borrador) no está definido.
- **Afecta:** editor de planificaciones, historial de modificaciones (RA-AUD-04), retención de datos (SEG-05, REL-05).
- **Prioridad:** Media (Grupo B).
- **Origen:** desglose de D-017 (límites), acotada por D-023.
- **Respuesta:** propietario del proyecto.
### PLA-11 — Modificaciones durante una sesión parcialmente ejecutada ✅ RESUELTA
- **Resolución:** Decisión **D-027** (sexta aclaración, C y B6) con D-017, D-023 y D-029. Una sesión se inicia con la acción «Iniciar entrenamiento» y queda asociada a la versión de la planificación en ese momento. Las modificaciones posteriores no cambian la versión de una sesión ya iniciada, de modo que sus series aún no realizadas siguen con esa versión. La sesión iniciada puede terminarse aunque venza una vigencia, sin plazo automático, y puede completarse y registrarse después. Modificar una planificación publicada genera una nueva versión en borrador que requiere nueva publicación (D-029).
- **Sigue pendiente (en otras preguntas):** aviso al alumno de una nueva versión publicada (MUL-03); acción que termina una sesión y sesiones abiertas simultáneas (REG-05, resuelta por D-027).
### PLA-12 — Borrador, planificación destinada al alumno y versionado ✅ RESUELTA
- **Resolución:** Decisión **D-029** con su corrección y sus definiciones consolidadas (`decisiones-producto.md`, 2026-12-05). El borrador solo lo ve y modifica el profesor propietario, y sus modificaciones generan versiones (D-023). Publicar es una acción explícita y puede hacerse antes de la fecha de inicio. Antes de esa fecha el alumno no ve ni el título ni el contenido; desde ella puede consultar el contenido sin depender de que el servicio esté vigente, y si se publica después de la fecha de inicio, desde la publicación. Publicar no habilita la ejecución. Modificar una planificación publicada genera una versión en borrador que requiere nueva publicación. El profesor puede retirar una planificación publicada: se impiden nuevas ejecuciones y se conservan versiones, ejecuciones e historial.
- **Sigue pendiente (en otras preguntas):** PLA-17 (planificación retirada); MUL-03 (avisos); REL-03 y REL-05 (borradores y planificaciones publicadas al finalizar la vinculación).
### PLA-17 — Planificación retirada: sesiones iniciadas, consulta del alumno y nueva publicación ✅ RESUELTA
- **Resolución:** Decisión **D-029** («Retiro y re-publicación de planificaciones», `decisiones-producto.md`, 2026-12-05). Retirar una planificación impide iniciar sesiones nuevas basadas en ella. Una sesión iniciada antes del retiro puede terminarse y registrarse normalmente. El retiro no elimina la planificación, sus versiones, sesiones ni registros históricos. El alumno conserva la consulta de la planificación retirada y de sus resultados históricos mientras mantenga los permisos. El profesor puede volver a publicarla con una acción explícita, que respeta las reglas de publicación y vigencia, no reactiva automáticamente sesiones ni altera registros. D-029 incluye una tabla de diferencias entre retirar, finalizar la vigencia y volver a publicar.
- **Lecturas a confirmar:** "no reactiva automáticamente sesiones" = no se reabren sesiones finalizadas ni se alteran registros; una planificación retirada antes de su fecha de inicio nunca fue visible para el alumno.
- **Sigue pendiente (en otras preguntas):** MUL-03 (avisos al alumno del retiro y de la re-publicación); PLA-10 (qué versión queda publicada al volver a publicar si hubo modificaciones durante el retiro); REL-03 y REL-05 (planificaciones retiradas al finalizar la vinculación).
### PLA-15 — Asociación de sesiones a días y fechas ✅ RESUELTA
- **Resolución:** Decisión **D-025** (`decisiones-producto.md`, aprobada 2026-12-05). Las etiquetas de sesión («Martes 29», «Miércoles 30», «Jueves 1») son títulos o referencias descriptivas del profesor, no fechas obligatorias, vencimientos, turnos ni compromisos de calendario. El alumno puede realizar una sesión en cualquier otro día. La identidad de la sesión planificada es independiente del día de ejecución. La fecha real de ejecución la registra el sistema (D-024) y se mantiene separada de la etiqueta.
- **Sigue pendiente (no se amplía la decisión):** OTR-07 (zona horaria que define la fecha de ejecución); PLA-08 (resuelta por D-026: orden sugerido) y PLA-16 (representación de una sesión no ejecutada); PLA-10 (identificar una misma sesión entre versiones, para mostrar los cambios).
### PLA-13 — Compartición por el profesor de su información de trabajo
- **Pregunta:** D-022 menciona información de trabajo "que el profesor no haya decidido compartir". ¿Puede el profesor compartir plantillas, borradores o ejercicios personalizados con otros profesores o con alumnos? ¿Con qué mecánica, alcance y posibilidad de retirarla? ¿Cómo se relaciona con la propuesta de ejercicios al catálogo oficial (D-015)?
- **Por qué:** D-002 regula la compartición de datos del alumno. La compartición de contenido propio del profesor no está definida. **Referencia D-029:** el borrador solo lo consulta y modifica el profesor propietario, de modo que no se comparte mientras sea borrador (lectura a confirmar). La compartición de plantillas y ejercicios personalizados sigue pendiente.
- **Afecta:** plantillas y reutilización (PLA-02, P1-19), catálogo (EJE-10), aislamiento (RA-SEG-04).
- **Prioridad:** Media (Grupo B).
- **Origen:** desglose de D-022.
- **Respuesta:** propietario del proyecto.

### PLA-08 — Semanas incompletas y períodos sin entrenamiento ✅ RESUELTA
- **Resolución:** Decisión **D-026** (`decisiones-producto.md`, aprobada 2026-12-05). El profesor puede establecer un orden sugerido para las sesiones; el alumno puede ejecutarlas en otro orden; alterar el orden no es incumplimiento ni bloquea la consulta o ejecución; la planificación conserva el orden original; el historial refleja el orden y las fechas reales sin confundirlos con el orden sugerido.
- **Lectura a confirmar (indicada en D-026):** con D-024, D-025 y D-026 la planificación no está atada a fechas ni a un orden obligatorio, de modo que una pausa o una semana incompleta aparece como un período sin ejecuciones y el plan no se desplaza ni se congela. No se añaden reglas.
- **Sigue pendiente (no se amplía la decisión):** PLA-16 (sesiones no ejecutadas y avance del alumno); PLA-03 y PLA-09 (cómo trata la progresión una ejecución en otro orden); PLA-04 (pausas y vigencia); OTR-07 (zona horaria de la fecha). REG-06 sigue siendo una pregunta independiente.
### PLA-16 — Sesiones no ejecutadas y avance del alumno en la planificación ✅ RESUELTA
- **Resolución:** Decisión **D-027** (séptima aclaración, `decisiones-producto.md`, 2026-12-05). Las sesiones pendientes al finalizar o retirar una planificación no se trasladan automáticamente. El profesor selecciona manualmente cuáles incorpora a una nueva planificación; la incorporación forma parte de esa planificación y sigue su propio versionado. No se confunde una sesión pendiente con una completada ni con una que ya no puede ejecutarse. El seguimiento del progreso distingue como mínimo: sesiones completadas; pendientes todavía ejecutables; pendientes que ya no pueden ejecutarse por vencimiento o retiro. Se conserva la trazabilidad de las sesiones originales aunque se incorporen a otra planificación, y incorporar no equivale a completar la original.
- **Lecturas a confirmar:** "completada" es la sesión finalizada explícitamente; los estados ejecutable y no ejecutable se derivan de la situación actual y no son permanentes.
- **Sigue pendiente (en otras preguntas):** REG-06 (estado de una sesión finalizada con series sin realizar); PLA-02 (reutilización de planificaciones, relación con la incorporación). La presentación visual del progreso es una cuestión de diseño de la interfaz y no queda como pregunta de producto.
### PLA-09 — Representación estructurada de progresiones y descargas
- **Pregunta:** ¿Cómo se declara la progresión de forma estructurada en un bloque (tabla semana a semana, reglas por ejercicio, bandera de descarga)? ¿Cómo se combinan métodos distintos dentro del mismo bloque (D-004 admite combinaciones)? ¿Cómo se vincula con los %RM (RM-01/02) y el RPE (RM-04)?
- **Por qué:** es el desglose estructural de los métodos de D-004; define los campos de progresión que el editor y el análisis necesitan. **Referencia D-026:** el profesor define un orden sugerido y el alumno puede ejecutar en otro orden; falta definir cómo trata una progresión semana a semana una ejecución en orden distinto al sugerido. **Referencia D-027:** no se debe avanzar, extender ni reanudar una planificación por el simple paso del tiempo; las progresiones automáticas (P1) no pueden avanzar solo por el calendario.
- **Afecta:** editor de bloques, motor de progresión, RM, ejecución.
- **Prioridad:** Alta.
- **Origen:** desglose de D-004.
- **Respuesta:** propietario del proyecto.

### PLA-04 — Vigencia, bloque y servicio ✅ RESUELTA (alcance MVP)
- **Resolución:** Decisión **D-027** con sus seis aclaraciones, junto con **D-028** y **D-029** (`decisiones-producto.md`, 2026-12-05).
  - El servicio es el período contratado entre profesor y alumno, de duración configurable (normalmente mensual), con vigencia propia, independiente de la de cada planificación y del estado de pago. La renovación es una acción explícita del profesor que extiende la vigencia, conserva quién la hizo y las fechas anteriores y nuevas, y no exige registrar un pago en el MVP.
  - Cada planificación tiene fechas de inicio y término definidas por el profesor: fechas de calendario inclusivas, sin horas obligatorias y sin zona horaria. La duración de los bloques es independiente. Si la estructura excede el período, la plataforma advierte y permite publicar con confirmación expresa. Modificar las fechas genera una nueva versión integral (en borrador, D-029) sin alterar ejecuciones ni sesiones iniciadas.
  - Una sesión se inicia con la acción «Iniciar entrenamiento». Para iniciar una nueva deben estar vigentes el servicio y la planificación. Una sesión iniciada puede terminarse y registrarse después aunque venza alguna vigencia, sin plazo automático. No se registra retroactivamente como iniciada una sesión que nunca se inició.
  - Las sesiones pendientes no se trasladan ni se completan automáticamente. El profesor decide si las incorpora a otra planificación.
  - La sesión de acceso a la aplicación es distinta de la sesión de entrenamiento: las vigencias no afectan el acceso.
- **Tensión con D-008:** resuelta. No hay contradicción. D-008 no se modifica.
- **Lecturas a confirmar:** "mantener" y "renovar" el servicio se hacen con la misma acción explícita; modificar fechas de una planificación publicada genera una versión en borrador y, hasta publicarla, siguen vigentes las de la última versión publicada.
- **Sigue pendiente fuera del alcance de esta pregunta:** OTR-07 (fecha de referencia entre países y fechas de vigencia del servicio); PLA-16 (presentación del avance, mecánica de incorporar pendientes); REG-05 (acción que termina una sesión, sesiones simultáneas); MUL-03 (avisos); PLA-17 (planificación retirada). **Aspectos comerciales fuera del MVP, no resueltos:** registro comercial de renovaciones, pagos parciales y asociación del servicio con tarifas y paquetes (COM-04, COM-08, COM-09); acciones manuales del cierre comercial (COM-02).
---

## 5. Ejercicios y alternativas

### EJE-01 — Mecánica de los ejercicios alternativos ✅ RESUELTA (definición general)
- **Resolución:** Decisión **D-006** (`decisiones-producto.md`, aprobada 2026-12-05). Mecanismo combinado: alternativas definidas por el profesor (una o varias por ejercicio prescrito) + sugerencias automáticas de la plataforma (por grupos musculares, patrón de movimiento, equipamiento requerido/disponible y finalidad). Las sugerencias no modifican silenciosamente la planificación. Trazabilidad prescrito → seleccionado → ejecutado. La planificación original nunca se sobrescribe.
- **Aspectos no resueltos** (desglosados en preguntas independientes): EJE-06 (autorización y notificaciones), EJE-07 (equivalencia y cargas), EJE-08 (causas y cadenas de alternativas). Resuelta con referencia a D-005 y al antecedente `EJERCICIOS.xlsx` (`definicion-producto.md` §4).

### EJE-06 — Control de la sustitución ✅ RESUELTA
- **Resolución:** Decisión **D-006** (complemento, 2026-12-05). El alumno sustituye directamente, sin autorización adicional, solo entre las alternativas definidas previamente por el profesor. En el MVP la sustitución es temporal y de una sola sesión. Las sustituciones permanentes las hace el profesor modificando la planificación, con una nueva versión. El profesor consulta la trazabilidad. Las notificaciones activas quedan para P1. Sin alternativa definida, el alumno no puede sustituir y puede omitir el ejercicio.
- **Cobertura de las subpreguntas originales:** quién decide (el alumno, entre alternativas del profesor), alcance temporal (temporal en el MVP; permanente por el profesor) y notificaciones al profesor (consulta de la trazabilidad; notificación activa en P1).
- **Lecturas a confirmar:** la sustitución permanente iniciada por el alumno, la causa y la notificación al profesor corresponden a P1-21 y no se definen aquí.
- **Sigue pendiente (en otras preguntas):** EJE-07; EJE-08 (causa de la sustitución); MUL-03 (notificaciones).
- **Afecta:** ejecución, permisos, trazabilidad de sustituciones, RA-INT-35.
- **Origen:** desglose de D-006.

### EJE-07 — Equivalencia entre ejercicios y diferencias de carga
- **Pregunta:** ¿Cómo se determina la equivalencia entre dos ejercicios? ¿Cómo se ponderan grupos musculares, patrones de movimiento y finalidad en las sugerencias (D-006 §2)? ¿Cómo se gestionan las diferencias de carga entre original y alternativa (p. ej. mancuernas vs. máquina) para no distorsionar la progresión (PLA-03) y las estadísticas de RM?
- **Por qué:** es el corazón del motor de sugerencias y afecta la comparabilidad de la ejecución (D-003) entre ejercicios distintos.
- **Afecta:** sugerencias, progresión, RM/estadísticas, comparación planificación–ejecución.
- **Prioridad:** Alta.
- **Origen:** desglose de D-006 (aspectos no decididos).
- **Respuesta:** propietario del proyecto.

### EJE-08 — Causas de sustitución y cadenas de alternativas
- **Pregunta:** ¿Cómo se registra y clasifica la causa de una sustitución (lesión, dolor, preferencia, falta de equipamiento)? ¿Una alternativa puede tener a su vez otras alternativas (cadena de sustitución) y con qué límite?
- **Por qué:** la causa condiciona la interpretación del dato (una sustitución por lesión no es una adaptación por equipamiento); las cadenas afectan la trazabilidad prescrito→seleccionado→ejecutado.
- **Afecta:** registro de ejecución, trazabilidad, sugerencias, salud del alumno.
- **Prioridad:** Media.
- **Origen:** desglose de D-006 (aspectos no decididos).
- **Respuesta:** propietario del proyecto.

### EJE-02 — Catálogo de ejercicios: global, por profesor o híbrido ✅ RESUELTA
- **Resolución:** Decisión **D-015** (`decisiones-producto.md`, aprobada 2026-12-05). Modelo **híbrido**: catálogo oficial compartido mantenido por el administrador de plataforma + ejercicios personalizados por profesor + flujo de propuestas (solo administradores aprueban, incorporan o modifican el catálogo oficial). Los ejercicios referenciados en planificaciones e historiales conservan identidad y trazabilidad aunque el catálogo cambie.
- **Pendientes derivados:** EJE-10 (flujo de propuestas: estados, criterios y proceso de aprobación). Los atributos por ejercicio (grupos musculares, patrón, equipamiento, finalidad) siguen en EJE-04.
- **Antecedente:** `EJERCICIOS.xlsx` como posible semilla del catálogo oficial (`definicion-producto.md` §4).

### EJE-10 — Flujo de propuestas al catálogo oficial
- **Pregunta:** ¿Cómo funciona el flujo de una propuesta del profesor (estados, notificaciones, criterios de aceptación, tiempo de revisión)? ¿Qué pasa con las propuestas rechazadas (ejercicio queda como personalizado)? ¿Los ejercicios personalizados pueden compartirse entre profesores (coherente con D-002: solo mediante autorización explícita)?
- **Por qué:** D-015 define quién aprueba pero no el proceso; el detalle se necesita al diseñar el módulo de catálogo. **Referencias D-022 y A-08:** los ejercicios personalizados son información privada del profesor mientras no sean oficiales. Falta definir qué ocurre con las planificaciones que ya usan un ejercicio personalizado cuando este pasa al catálogo oficial (ambigüedad A-08 de `arquitectura/requisitos-arquitectonicos.md`).
- **Afecta:** catálogo oficial, portal del profesor, administración.
- **Prioridad:** Media (Grupo B).
- **Origen:** desglose de D-015 §2.
- **Respuesta:** propietario del proyecto.

### EJE-04 — Relación catálogo de equipamiento ↔ catálogo de ejercicios ✅ RESUELTA
- **Resolución:** Decisión **D-016** (`decisiones-producto.md`, aprobada 2026-12-05). Cada ejercicio declara requisitos de equipamiento estructurados (múltiples implementos; obligatorios; opcionales; alternativas de equipamiento). La plataforma compara esos requisitos con el inventario del lugar seleccionado por el alumno, identifica incompatibilidades cuando falta equipamiento obligatorio y facilita la selección de alternativas definidas por el profesor (D-006, D-015).
- **Pendientes derivados:** EJE-11 (atributos de clasificación del ejercicio: grupos musculares, patrón de movimiento, finalidad, no cubiertos por D-016); EJE-07 (algoritmo de equivalencias y ponderaciones); GYM-07 (cantidades, marcas, capacidades).
### EJE-05 — Ejercicios multi-implemento ✅ RESUELTA (definición general)
- **Resolución:** Decisión **D-016**: un ejercicio puede requerir varios implementos simultáneamente; la compatibilidad exige los elementos **obligatorios**, no los **opcionales**, y las **alternativas de equipamiento** definen variantes válidas del ejercicio. La sustitución por ejercicio alternativo sigue el mecanismo de D-006.
- **Residual:** las reglas avanzadas de sustitución y las ponderaciones de similitud quedan expresamente fuera de D-016 y permanecen en EJE-07.
### EJE-11 — Atributos de clasificación del ejercicio
- **Pregunta:** ¿Qué atributos de clasificación tendrá cada ejercicio además de los requisitos de equipamiento (grupos musculares, patrón de movimiento, finalidad, nivel, tipo de ejercicio)? ¿Con qué vocabulario controlado (mantenido por el administrador, D-015)?
- **Por qué:** D-006 enumera estos atributos como base de las sugerencias; D-016 cubre solo el equipamiento. Sin vocabulario no hay búsqueda ni filtros en el catálogo, ni sugerencias (P1).
- **Afecta:** catálogo oficial, búsqueda y filtros, sugerencias automáticas (P1-14), EJE-07.
- **Prioridad:** Media (Grupo B).
- **Origen:** desglose de EJE-04 / D-006 §2.
- **Respuesta:** propietario del proyecto.

### EJE-03 — Estructura de la prescripción del ejercicio ✅ RESUELTA
- **Resolución:** Decisión **D-007** (`decisiones-producto.md`, aprobada 2026-12-05). Prescripción flexible: el profesor selecciona los parámetros necesarios según la naturaleza del ejercicio y el método, sin estructura fija obligatoria. Parámetros de referencia: series, repeticiones, carga, descanso, RPE, RIR, %RM, tempo, duración, distancia, ritmo objetivo e indicaciones (lista no cerrada). Los parámetros pueden variar entre semanas dentro del bloque.
- **Aspectos no resueltos** (desglosados en EJE-09): taxonomía por tipo de ejercicio/disciplina, combinaciones válidas y validaciones.
- **Referencia:** sustituye el texto libre del sistema actual; habilita la comparación planificación–ejecución de D-003 en ambos lados.

### EJE-09 — Taxonomía y validación de parámetros de prescripción ✅ RESUELTA
- **Resolución:** Decisión **D-007** (complemento, 2026-12-05). Catálogo centralizado de parámetros administrado por la plataforma y ampliable centralmente mediante administración controlada. Vocabulario común para todos los profesores. Cada parámetro define magnitud y unidad. Las validaciones consideran tipos y rangos; las combinaciones inusuales se advierten sin bloquear automáticamente. Cada tipo de ejercicio puede sugerir parámetros por defecto, ninguno obligatorio, y las indicaciones libres son un campo complementario (análisis aprobado).
- **Cobertura de las subpreguntas originales:** qué parámetros aplican (catálogo común con sugerencias por tipo), cómo se declara la lista (central y ampliable, no por profesor), qué combinaciones se validan (tipo y rango, advertencias) y cómo se representan las indicaciones libres (campo complementario). Las unidades concretas se resuelven en OTR-02.
- **Lecturas a confirmar:** el contenido inicial del catálogo parte de la lista de referencia de D-007 y es contenido administrado; el proceso para proponer parámetros nuevos no se define.
- **Sigue pendiente (en otras preguntas):** OTR-02 (unidades y conversión); EJE-10 y EJE-11 (propuestas y atributos del catálogo); PLA-09; RM-05.
- **Afecta:** editor de prescripciones, ejecución (REG-04), progresión (PLA-09), cálculos derivados (RM-05), RA-INT-31.
- **Origen:** desglose de D-007.

---

## 6. Registro de entrenamientos y seguimiento

### REG-01 — Registro del alumno: solo completado vs. valores ejecutados ✅ RESUELTA
- **Resolución:** Decisión **D-003** (`decisiones-producto.md`, aprobada 2026-12-05). El alumno registra los resultados reales de ejecución (ejercicio, carga cuando corresponde, repeticiones, resultado por serie; admite ejercicios sin carga externa) y el resultado puede divergir de la planificación. Se distingue formalmente planificación vs. ejecución.
- **Aspectos no resueltos** (desglosados en preguntas independientes): REG-04 (métricas y unidades), REG-05 (obligatoriedad y granularidad mínima; resuelta por D-027), REG-06 (series incompletas, omitidos y sustituidos).

### REG-02 — Visibilidad y validación del profesor sobre la ejecución
- **Pregunta:** ¿Qué información de ejecución puede consultar el profesor, con qué agregación (por serie, resumen, gráficos)? ¿Puede corregir o validar registros del alumno? **Referencia D-003:** la ejecución pertenece al historial personal del alumno; el acceso del profesor se rige por la vinculación y las autorizaciones explícitas de D-002. ¿El alumno puede registrar retroactivamente (olvidó registrar en el momento)?
- **Por qué:** afecta confianza del dato, correcciones y diseño del registro. **Referencia D-017:** la vista y la comparación del profesor se hacen contra la versión de la planificación utilizada en cada sesión, con historial de modificaciones consultable.
- **Afecta:** registro, permisos, notificaciones, panel del profesor.
- **Prioridad:** Alta (elevada desde Media: con registro de ejecución aprobado, define el flujo de datos profesor↔alumno).
- **Origen:** `definicion-producto.md` §3, `flujos-funcionales.md` §G, decisiones D-002 y D-003.
- **Respuesta:** propietario del proyecto.

### REG-04 — Métricas registrables por tipo de ejercicio y unidades ✅ RESUELTA
- **Resolución:** Decisión **D-003** (complemento, 2026-12-05). El registro de ejecución refleja los parámetros de prescripción. Captura P0: repeticiones, carga, duración y distancia. RPE, RIR, tempo y ritmo pueden prescribirse, y su captura efectiva es de P1 (P1-23). Cada registro conserva las unidades utilizadas. No se impiden ampliaciones futuras del catálogo.
- **Cobertura de las subpreguntas originales:** métricas registrables (P0: cuatro; P1: RPE, RIR, tempo y ritmo) y unidades de cada registro (se conservan). La preferencia de unidad por alumno y la conversión se resuelven en OTR-02. Las métricas no listadas (por ejemplo altura, repeticiones al fallo o rounds) no forman parte de la captura P0 y podrían incorporarse ampliando el catálogo, sin decisión aquí.
- **Lecturas a confirmar:** no se define si una carga distinta de la prescrita cuenta como serie parcial (véase REG-06).
- **Sigue pendiente (en otras preguntas):** OTR-02 (preferencia de unidad y conversión); RM-01 a RM-04.
- **Afecta:** registro de ejecución, catálogo de ejercicios (EJE-02), RM y estadísticas, RA-INT-32.
- **Origen:** desglose de D-003.

### REG-05 — Obligatoriedad y granularidad del registro ✅ RESUELTA
- **Resolución:** Decisión **D-027** (séptima aclaración, `decisiones-producto.md`, 2026-12-05), con D-003, D-017 y D-023.
  - El alumno inicia con «Iniciar entrenamiento» y finaliza con «Finalizar entrenamiento». Un entrenamiento no se completa por cerrar la aplicación, abandonar la pantalla ni por el paso del tiempo; si se abandona, la sesión permanece abierta. Como máximo hay una sesión activa por alumno. Una sesión iniciada puede terminarse aunque venza el servicio o la planificación, o se retire esta (D-029), y conserva la versión de inicio. No se registra retroactivamente una sesión que nunca se inició.
  - **Obligatoriedad del registro:** el alumno puede finalizar aunque no haya registrado el detalle de todas las series prescritas. No se exige que todas tengan datos.
  - **Granularidad:** el sistema conserva la diferencia entre series ejecutadas y registradas, series parcialmente ejecutadas, y series no ejecutadas o sin registro. La ausencia de datos nunca se interpreta como serie completada. Finalizar cierra la sesión, pero no convierte las series prescritas en ejecutadas. Los registros ingresados se conservan y permiten distinguir la ejecución real de la planificación original.
  - En el MVP no se exige justificación por cada serie omitida (no hay decisión que lo exija).
- **Cobertura de las subpreguntas originales:** obligatoriedad del registro por serie (cubierta: no se exige completo), qué se exige para finalizar (cubierta: nada por serie, solo la acción explícita), registro de un entrenamiento sin detalle por serie (cubierta: permitido), acción que termina la sesión, sesiones simultáneas y registro retroactivo (cubiertas).
- **Interpretaciones confirmadas:** "completada" = finalizada explícitamente (se refiere a la sesión, no implica que todas sus series estén ejecutadas); sesión activa única por alumno entre todos sus profesores, con bloqueo informado solo al alumno; sesión iniciada sin caducidad automática.
- **Sigue pendiente (en otras preguntas):** REG-06 (representación de ejercicios omitidos y sustituidos, y su tratamiento en la comparación y en las estadísticas); REG-04 (métricas que definen qué es una serie "parcialmente ejecutada"); OTR-07 / A-14 (fecha de ejecución de una sesión que cruza días). Ninguna bloquea esta resolución.
- **Afecta:** ejecución de entrenamientos, UX del alumno, calidad de datos para RM/estadísticas, RA-INT-28, RA-INT-29 y RA-INT-30.
- **Origen:** desglose de D-003, acotada por D-027.
### REG-06 — Series incompletas, ejercicios omitidos y sustituidos ✅ RESUELTA
- **Resolución:** Decisión **D-003** (complemento, 2026-12-05). Se compara siempre contra la versión con la que se inició la sesión. Un ejercicio sin series registradas al finalizar se considera omitido. Un ejercicio sustituido conserva la trazabilidad prescrito → seleccionado → ejecutado y el prescrito queda identificado como sustituido, no omitido. Una serie parcial es una ejecución inferior a lo prescrito en algún parámetro cuantificable, o una marca explícita del alumno. Las series sin registro y los ejercicios omitidos no suman volumen, RM ni marcas. Las series parciales cuentan solo los valores registrados. No se mezclan las estadísticas del ejercicio sustituido con las del prescrito. La justificación de omisiones queda fuera del MVP.
- **Cobertura de las subpreguntas originales:** series incompletas (serie parcial y sin registro), ejercicios omitidos, ejercicios sustituidos y su tratamiento en la comparación y en las estadísticas. REG-05 ya había fijado que la ausencia de datos no es serie completada.
- **Lecturas a confirmar:** «omitido» se determina al finalizar la sesión; no se define si una carga menor que la prescrita se clasifica como parcial o solo como divergencia.
- **Sigue pendiente (en otras preguntas):** EJE-07 (equivalencia y diferencias de carga); EJE-08 (causa de la sustitución, P1-21); REG-02 (presentación de la comparación).
- **Afecta:** registro, comparación planificación–ejecución, alternativas (EJE-01), estadísticas, RA-INT-33.
- **Origen:** desglose de D-003.

### REG-07 — Notas, observaciones y evaluaciones privadas sobre alumnos
- **Pregunta:** D-022 las clasifica como información privada del profesor, pero ninguna decisión ni el alcance del MVP (`alcance-mvp.md`) las incluye como funcionalidad. ¿Forman parte del MVP? ¿Qué contienen y qué estructura tienen? ¿Qué ocurre con ellas al finalizar la vinculación? ¿Qué derechos de acceso tiene el alumno sobre datos que lo describen, según la jurisdicción?
- **Por qué:** sin esta definición no se sabe si hay que diseñarlas ni cómo tratarlas al terminar la relación.
- **Afecta:** alcance del MVP, retención (REL-05, SEG-05), privacidad, aislamiento (RA-SEG-04, RA-SEG-17).
- **Prioridad:** Media (Grupo B).
- **Origen:** desglose de D-022.
- **Respuesta:** propietario del proyecto, con revisión legal (SEG-05).

### REG-03 — Registro de acceso/actividad y auditoría (parcialmente resuelta por D-031 y D-032 para el Incremento 1)
- **Pregunta:** ¿Qué actividad se audita (accesos, marcas, pagos) y quién la consulta? Hoy no existe registro de accesos [Confirmado en `flujos-funcionales.md` §H].
- **Por qué:** requisito de trazabilidad para el módulo comercial y para diagnóstico. **Referencias D-015 y D-021:** los accesos excepcionales del administrador a contenido privado deben ser justificados y auditados; falta definir qué actividad administrativa se audita y quién consulta esa auditoría (USR-10).
- **Afecta:** auditoría, logs, privacidad.
- **Referencia D-031 (PR-12):** quedan aprobados como eventos auditables el inicio y cierre de sesión, los cambios de contraseña, las invitaciones, la aceptación y finalización de vínculos, los cambios de roles y permisos y las operaciones administrativas. Siguen abiertos quién consulta la auditoría, la retención y el detalle administrativo.
- **Decidido (D-032, PR-21) para el Incremento 1:** cada evento contempla actor e identidad, rol o contexto activo, acción, recurso afectado, resultado y fecha y hora. Los intentos fallidos y otros registros técnicos pueden almacenarse separados de la auditoría de negocio, sin secretos ni información privada innecesaria. No se incluyen direcciones de red en la auditoría de negocio. No hay plazo definitivo de retención de los registros técnicos.
- **Sigue pendiente:** quién consulta la auditoría, retención de la auditoría de negocio y de los registros técnicos, y el detalle administrativo (USR-10). REG-03 **no** se declara resuelta en su totalidad.
- **Prioridad:** Media.
- **Origen:** `flujos-funcionales.md` §H, `analisis-seguridad.md` §6.
- **Respuesta:** propietario del proyecto.

---

## 7. RM, estadísticas y análisis

### RM-01 — Fórmulas de 1RM estimada
- **Pregunta:** ¿Qué fórmulas (Epley, Brzycki, Lander, promedio de varias)? ¿Configurable por profesor, por ejercicio, o fija por plataforma? **Referencia D-007:** los cálculos y fórmulas quedan expresamente pendientes.
- **Por qué:** los %RM y las cargas relativas dependen de la fórmula elegida.
- **Afecta:** motor de cálculo, prescripción.
- **Prioridad:** Alta (elevada desde Media por D-007: habilita cargas derivadas por %RM).
- **Origen:** `definicion-producto.md` §5, actualizada por D-007.
- **Respuesta:** propietario del proyecto.

### RM-02 — Momento de cálculo de RM y %RM
- **Pregunta:** ¿Se calcula al prescribir (para sugerir cargas), al registrar la ejecución, o en ambos momentos? Si la RM estimada cambia, ¿se recalculan las cargas derivadas de prescripciones vigentes?
- **Por qué:** define la dirección del flujo prescripción↔ejecución; D-007 introduce cargas derivadas (p. ej. 75% RM) que pueden quedar desactualizadas.
- **Afecta:** motor de progresión, editor de planificación, registro.
- **Referencia D-036 (parcial):** para la prescripción porcentual sobre 1RM manual, el peso se calcula con la marca vigente; los borradores recalculan y cada publicación conserva en su fotografía el 1RM y el peso usados. Un cambio posterior no altera versiones publicadas. Sigue abierto para RM estimada y cálculos al registrar la ejecución.
- **Prioridad:** Alta (elevada desde Media por D-007).
- **Origen:** `definicion-producto.md` §5.
- **Respuesta:** propietario del proyecto.

### RM-03 — Marcas personales: manuales o derivadas
- **Pregunta:** ¿El alumno carga sus marcas o se derivan automáticamente de la ejecución registrada? ¿Se distinguen marcas de referencia iniciales (test de entrada)?
- **Por qué:** afecta la fidelidad de la línea base de progresión.
- **Afecta:** historial de marcas, gráficos.
- **Referencia D-036 (parcial):** las marcas de 1RM (peso muerto convencional y back squat) se ingresan manualmente, sin derivarse de ejecuciones, y conservan historial. Sigue abierto: marcas de referencia iniciales y marcas derivadas de la ejecución (P1 #18).
- **Prioridad:** Media.
- **Origen:** `definicion-producto.md` §5.
- **Respuesta:** propietario del proyecto.

### RM-04 — Métricas adicionales: RPE/RIR
- **Pregunta:** ¿Se contempla esfuerzo percibido (RPE) o repeticiones en reserva (RIR) además de volumen y cargas? **Referencia D-004:** RPE figura como método de intensidad a soportar, lo que hace esta pregunta directamente dependiente de REG-04 (métricas registrables) y PLA-09 (representación de progresiones).
- **Por qué:** amplía el modelo de registro de ejecución y de prescripción.
- **Afecta:** registro, estadísticas, progresión.
- **Prioridad:** Media (elevada desde Baja por D-004).
- **Origen:** `definicion-producto.md` §5, actualizada por D-004 y D-007.
- **Respuesta:** propietario del proyecto.

### RM-05 — Cálculos derivados de la prescripción
- **Pregunta:** ¿Qué cálculos derivados soporta la plataforma (carga por %RM, cargas equivalentes entre implementos, conversiones de unidades)? ¿Reglas de redondeo, valores por defecto y advertencias cuando falta la RM del alumno? ¿Quién define el porcentaje y con qué base?
- **Por qué:** D-007 declara la capacidad de calcular valores derivados pero deja expresamente pendientes fórmulas y reglas; sin ellas la funcionalidad no existe.
- **Afecta:** editor de prescripciones, RM, progresión (PLA-09), ejecución.
- **Referencia D-036 (parcial):** carga por %1RM con peso = 1RM × % / 100; el porcentaje lo define el profesor, es único para todas las series y está en (0, 100]; sin redondeo; kg sin mezcla de unidades; sin marca no se calcula peso y se avisa al alumno. Se puede publicar sin marca; si se registra después, hace falta una versión nueva. Carga fija y porcentaje son excluyentes por ejercicio. Se conservan los decimales necesarios, sin ceros finales. **Sigue abierto:** cargas equivalentes entre implementos y otros cálculos derivados.
- **Prioridad:** Alta.
- **Origen:** desglose de D-007.
- **Respuesta:** propietario del proyecto.

### RM-06 — Marcas compartidas entre profesores y control del alumno ✅ RESUELTA
- **Resolución:** D-036 (actualización 2026-12-06). El alumno autoriza individualmente a cada profesor a consultar y modificar sus marcas. El historial es visible para el alumno y los profesores autorizados. Solo el alumno ve la identidad de cada responsable; los profesores ven fechas y valores.

### RM-07 — Ejercicios compatibles con prescripción porcentual en el catálogo actual ✅ RESUELTA
- **Resolución:** D-036 (actualización 2026-12-06). Se incorpora «Peso muerto convencional» al catálogo central. Back squat y peso muerto convencional son inicialmente los únicos habilitados. La compatibilidad se administra explícitamente en el catálogo centralizado.

---

## 8. Servicios, vigencias, cobros e ingresos

### COM-01 — Combinaciones válidas de los tres estados ✅ RESUELTA (principio)
- **Resolución:** Decisión **D-008** (`decisiones-producto.md`, aprobada 2026-12-05). Las tres dimensiones (servicio contratado, vigencia de planificación, estado de pago) son independientes: ninguna modifica automáticamente el estado de las otras. Un pago pendiente/vencido no suspende ni condiciona el acceso al entrenamiento; el sistema informa al profesor, quien conserva el control de suspender, modificar, renovar o finalizar. Se incluyen seis combinaciones de ejemplo (no exhaustivas).
- **Aspectos no resueltos** (desglosados en preguntas independientes): COM-07 (catálogo definitivo de estados y matriz de combinaciones), COM-08 (asociación de pagos, saldos y criterio de vencimiento), COM-09 (renovaciones, prórrogas, varios servicios).

### COM-02 — Efectos del fin natural de un servicio (parcialmente decidida por D-027)
- **Pregunta:** **Decidido por D-008:** ningún estado de pago condiciona automáticamente el acceso; las decisiones son del profesor. Pendiente: ¿qué ocurre operativamente cuando un servicio llega a su fin natural (finalización pactada, no impago)? ¿El profesor ejecuta una acción manual que afecta accesos/planificaciones, y con qué pasos? ¿Existe período de gracia? **Referencia D-027:** parcialmente decidida en el efecto sobre el acceso: al finalizar el período la planificación queda como registro histórico y no se puede continuar ejecutando sin renovar, sin extensión automática. Siguen abiertos el período de gracia y las acciones manuales del cierre comercial.
- **Por qué:** la mecánica manual del cierre comercial no está definida. **Aclaración D-027:** no existe un período de gracia obligatorio ni un límite temporal impuesto por la plataforma; el profesor decide durante cuánto tiempo mantiene vigente el servicio. Esa parte de la pregunta queda resuelta.
- **Afecta:** estados, acceso, renovaciones, flujo del profesor.
- **Prioridad:** Baja (post-MVP: mecánica de cierre comercial fuera del MVP por D-011; el principio de no-condicionamiento de D-008 ya está decidido).
- **Origen:** `definicion-producto.md` §6, reformulada por D-008.
- **Respuesta:** propietario del proyecto.

### COM-03 — Ámbito de la moneda y conversión
- **Pregunta:** ¿Moneda por profesor, por servicio, o por transacción? ¿Se requieren reportes consolidados multi-moneda (conversión)? ¿Cuál es la fuente de tipo de cambio si aplica?
- **Por qué:** profesores y alumnos pueden estar en países distintos (requisito declarado). **Referencia D-008:** los ingresos por período y resúmenes históricos son funcionalidad declarada; su consolidación multi-moneda depende de esta respuesta. **Referencia D-028:** existen dos relaciones comerciales (alumno–profesor y profesor–plataforma); cada una puede tener su propia moneda.
- **Afecta:** modelo comercial, reportes.
- **Prioridad:** Media (post-MVP: D-011; la moneda solo aplica al diseñar la etapa comercial).
- **Origen:** `definicion-producto.md` §6.
- **Respuesta:** propietario del proyecto.

### COM-04 — Pagos parciales y periodicidad
- **Pregunta:** ¿Un servicio puede pagarse en cuotas? ¿Los períodos son siempre mensuales o arbitrarios?
- **Por qué:** determina la granularidad de la entidad pago. **Referencia D-027:** la aclaración sobre servicio, vigencia y pago no cubre los pagos parciales; siguen pendientes. **Referencia D-027 (sexta aclaración):** la renovación del servicio no exige registrar un pago en el MVP y ningún estado de pago determina la vigencia. Los pagos parciales siguen pendientes (post-MVP).
- **Afecta:** modelo de pagos, estados de deuda.
- **Prioridad:** Baja (post-MVP: D-011).
- **Origen:** `definicion-producto.md` §6 (pregunta abierta implícita).
- **Respuesta:** propietario del proyecto.

### COM-05 — Comprobantes y fiscalidad
- **Pregunta:** ¿Se requieren facturas/boletas o comprobantes dentro de la plataforma, considerando regímenes de distintos países?
- **Por qué:** el alcance fiscal puede duplicar el módulo comercial. **Referencia D-028:** cada relación comercial puede tener sus propios comprobantes y obligaciones fiscales.
- **Afecta:** módulo comercial, alcance.
- **Prioridad:** Baja (post-MVP: D-011).
- **Origen:** `definicion-producto.md` §6.
- **Respuesta:** propietario del proyecto.

### COM-06 — Avisos e información al profesor
- **Pregunta:** **Decidido por D-008:** el sistema debe informar al profesor sobre la situación financiera (contenido obligatorio). Pendiente: canal y antelación de los avisos ("próximo a vencer", pagos vencidos, servicios por finalizar), y si el alumno recibe también notificaciones.
- **Por qué:** cierra el circuito de renovaciones; D-008 convierte la información al profesor en requisito, sin definir su forma.
- **Afecta:** notificaciones, canal de contacto, panel del profesor.
- **Prioridad:** Baja (post-MVP: D-011; el contenido obligatorio de D-008 se materializa en la etapa comercial; los avisos deportivos del MVP se definen en MUL-03).
- **Origen:** `definicion-producto.md` §6, actualizada por D-008.
- **Respuesta:** propietario del proyecto.

### COM-07 — Catálogo de estados y matriz de combinaciones
- **Pregunta:** ¿Cuál es el catálogo definitivo de estados por dimensión (servicio, planificación, pago) y la matriz completa de combinaciones permitidas? D-008 da seis ejemplos válidos pero no un catálogo exhaustivo.
- **Por qué:** sin el catálogo cerrado, los flujos del profesor y las vistas (vigentes/próximos a vencer/vencidos de `definicion-producto.md` §6) no pueden diseñarse. **Referencia D-028:** el catálogo de estados debe distinguir el estado de pago del alumno al profesor (D-008) de cualquier estado de la relación entre el profesor y la plataforma; no se asume que uno determine al otro.
- **Afecta:** motor de estados, vistas comerciales, reportes.
- **Prioridad:** Baja (post-MVP: D-011; el principio de independencia ya está decidido en D-008).
- **Origen:** desglose de D-008 §3 y §5.
- **Respuesta:** propietario del proyecto.

### COM-08 — Asociación de pagos con servicios, períodos y saldos
- **Pregunta:** ¿Cómo se asocian los pagos a servicios y a períodos concretos? ¿Cómo se representan pagos parciales, saldos pendientes y lo "ya pagado" de cada período? ¿Qué criterio determina cuándo un pago se considera vencido (fecha pactada, período de gracia)?
- **Por qué:** D-008 declara los escenarios como "requieren análisis" y no define su mecánica; es el núcleo operativo del registro de cobros externos. **Referencia D-027:** el estado del pago es independiente de la vigencia del servicio. La asociación de pagos con servicios y períodos, y los pagos parciales, siguen pendientes. **Referencia D-028:** la tarifa puede asociarse a una planificación o a un paquete de entrenamiento. Qué es un "paquete" y cómo se asocia con servicios, períodos y pagos sigue pendiente. **Referencia D-027 (sexta aclaración):** el servicio admite duraciones configurables; su asociación con tarifas, planificaciones o paquetes sigue pendiente (post-MVP).
- **Afecta:** modelo comercial, vistas de deuda, historial de pagos, ingresos.
- **Prioridad:** Baja (post-MVP: D-011).
- **Origen:** desglose de D-008 §4 y §5.
- **Respuesta:** propietario del proyecto.

### COM-09 — Renovaciones, prórrogas y múltiples servicios
- **Pregunta:** ¿Cómo se gestionan renovaciones y prórrogas de un servicio? ¿Un alumno puede tener varios servicios vigentes simultáneos con el mismo profesor, y con profesores distintos (coherente con D-002)? ¿Cómo se identifican y priorizan? **Referencia D-027:** no hay extensión automática ni reanudación por el paso del tiempo; las renovaciones y prórrogas son decisión del profesor (D-027 §7).
- **Por qué:** el seguimiento de renovaciones es funcionalidad declarada; la coexistencia de servicios no está definida. **Aclaración D-027:** el profesor puede mantener o renovar el servicio; cómo se registra comercialmente una renovación no está definido. **Referencia D-028:** la renovación se refiere al servicio entre profesor y alumno; la relación del profesor con la plataforma es independiente. **Referencia D-027 (sexta aclaración):** la renovación es una acción explícita del profesor que extiende la vigencia y deja constancia de quién la hizo; su registro comercial sigue fuera del MVP.
- **Afecta:** módulo comercial, vistas del profesor, relación con REL-02.
- **Prioridad:** Baja (post-MVP: D-011).
- **Origen:** desglose de D-008 §5.
- **Respuesta:** propietario del proyecto.

---

## 9. Seguridad y privacidad

### SEG-01 — Modelo de despliegue del web app actual ✅ RESUELTA (cambio de alcance)
- **Resolución:** Aclaración aprobada por el propietario: **Google Apps Script no será utilizado en App Fitness 2.0**; la aplicación GAS existente es una versión de muestra y referencia funcional (descubrimiento de funcionalidades, reglas de negocio, problemas y oportunidades), no la arquitectura objetivo ni un condicionante tecnológico. El modelo de despliegue de la muestra **no es una decisión pendiente del producto**. Ver decisión D-009 (precisión de alcance).
- **Residual operativo (derivado a SEG-06):** mientras la aplicación de muestra siga accesible en producción con datos de alumnos reales, las vulnerabilidades documentadas en `analisis-seguridad.md` (V1–V5) siguen siendo un riesgo operativo del sistema de muestra, no del producto nuevo.

### SEG-02 — Permisos de Drive de las planillas
- **Pregunta:** ¿Cómo están compartidas las planillas de CONFIG, registro, catálogo y alumnos? ¿Alguien fuera del proyecto tiene acceso?
- **Por qué:** los IDs de spreadsheets viajan al navegador (V2) y están embebidos en el código.
- **Afecta:** riesgo de fuga del sistema actual.
- **Prioridad:** Alta.
- **Origen:** `analisis-seguridad.md` R2.
- **Respuesta:** propietario del proyecto.

### SEG-03 — Incidentes y anomalias observadas
- **Pregunta:** ¿Ha habido códigos filtrados, registros anómalos en REGISTRO_ENTRENAMIENTOS o accesos de terceros?
- **Por qué:** distingue riesgo teórico de daño real y prioriza mitigaciones.
- **Afecta:** evaluación de riesgo, plan de continuidad del sistema actual.
- **Prioridad:** Media.
- **Origen:** `analisis-seguridad.md` §8.
- **Respuesta:** propietario del proyecto.

### SEG-04 — Editores del proyecto Apps Script
- **Pregunta:** ¿Quiénes tienen rol de editor (acceso a los logs que registran códigos y nombres [Confirmado en `analisis-backend.md` §8])?
- **Por qué:** los logs actuales exponen datos personales.
- **Afecta:** higiene del sistema actual.
- **Prioridad:** Media.
- **Origen:** `analisis-seguridad.md` §8.
- **Respuesta:** propietario del proyecto.

### SEG-05 — Privacidad y retención de datos personales en el nuevo producto (parcialmente decidida por D-014, complemento)
- **Decidido (D-014, complemento de 2026-12-05):** el usuario dispone de mecanismos para solicitar la exportación de sus datos. Existe un procedimiento para solicitar la eliminación de la cuenta. Deben definirse políticas de conservación, anonimización y eliminación. La plataforma permite adaptar textos, plazos y requisitos a distintas jurisdicciones. Se registra la aceptación de las condiciones y de la información de privacidad. No se selecciona ninguna jurisdicción. La validación legal por jurisdicción es requisito previo al lanzamiento en cada mercado.
- **Pregunta pendiente:**
  - ¿Qué base legal y consentimiento aplican a los datos de salud-deportivos en cada jurisdicción?
  - ¿Cuáles son los plazos de retención, exportación y eliminación? (VPD-16)
  - ¿Qué jurisdicciones y mercados iniciales aplican? (VPD-17)
  - ¿Se limita el MVP a personas adultas? Este punto no se asume y requiere una decisión explícita.
  - ¿Cómo afecta la eliminación de cuenta del alumno a lo que conserva el profesor? (relación con REL-05 y REG-07)
- **Por qué:** el producto opera con datos personales y en múltiples jurisdicciones. **Referencias:** D-001 (la invitación por correo implica tratar datos de contacto de no usuarios), D-002 (visibilidad por autorización explícita del alumno, REL-04/REL-05), D-009, D-022 (derechos de acceso a datos que describen al alumno, REG-07) y D-030 (finalización de la vinculación).
- **Afecta:** modelo de datos, ciclo de vida, términos del servicio, infraestructura y persistencia (gate G3), RA-PRI-04, RA-PRI-05 y RA-PRI-10.
- **Prioridad:** Alta (no bloquea el análisis, sí el diseño de datos personales).
- **Referencia D-031:** PR-15 posterga la selección de proveedores cloud y el diseño de la infraestructura de producción. PR-19 contempla un servicio de correo especializado, que tratará correos como datos personales. G3b permanece abierto. El desarrollo usa solo datos ficticios.
- **Origen:** consolidación de `analisis-seguridad.md` §1 y `definicion-producto.md` §1.
- **Respuesta:** propietario + investigación legal adicional.

### SEG-06 — Retiro de la aplicación de muestra y destino de sus datos
- **Pregunta:** ¿Cuándo se retira del acceso público la aplicación GAS de muestra? ¿Qué ocurre con los datos reales de alumnos que contiene (planillas de configuración, registro y alumnos)? ¿Se exportan, archivan o eliminan?
- **Por qué:** D-009 establece que GAS no forma parte del producto, pero las vulnerabilidades V1–V5 del sistema de muestra siguen operativas mientras esté accesible y contenga datos reales.
- **Afecta:** riesgo operativo, privacidad, migración (LEG-01/LEG-04).
- **Prioridad:** Media.
- **Origen:** derivado de la resolución de SEG-01 (D-009).
- **Respuesta:** propietario del proyecto.

### SEG-07 — Requisitos de seguridad de App Fitness 2.0 ✅ RESUELTA
- **Resolución:** Decisión **D-014** (`decisiones-producto.md`, aprobada 2026-12-05). Ocho principios obligatorios: autenticación individual; aislamiento entre profesores; autorización por relación; validación en servidor; privacidad y compartición controlada por el alumno; trazabilidad sin datos sensibles en logs; protección de cuentas (recuperación, anti-automatización, sesiones); minimización de datos.
- **Pendientes de definición posterior** (fase de arquitectura / diseño): mecanismos concretos y controles verificables; políticas de retención y requisitos legales (SEG-05); detalle de políticas de cuentas (USR-05); modelo de autorizaciones de compartición (REL-04); diseño de auditoría (REG-03).

### SEG-08 — Información privada del profesor ✅ RESUELTA
- **Resolución:** Decisión **D-022** (`decisiones-producto.md`, aprobada 2026-12-05; origen: ambigüedad A-05 de `arquitectura/requisitos-arquitectonicos.md` §5). Es información privada del profesor: sus planificaciones (con borradores y plantillas personales), sus ejercicios personalizados no oficiales, sus notas, observaciones y evaluaciones privadas sobre alumnos, sus configuraciones y preferencias, y la información de trabajo que no haya decidido compartir. El alumno vinculado accede a las planificaciones destinadas a él y a la información de su relación, pero no a borradores, plantillas ni notas internas. El administrador no obtiene acceso automático (D-021). Se mantienen las reglas de D-002.
- **Pendientes derivados:** PLA-12, PLA-13, REG-07. Referencias en EJE-10 (ambigüedad A-08), REL-05 y SEG-05.

---

## 10. Sistema actual y migración de información

### LEG-01 — Volumen real de datos en producción
- **Pregunta:** ¿Cuántas planillas de alumnos existen en producción (solo hay 2 en `legacy/`)? ¿Volumen real de REGISTRO_ENTRENAMIENTOS y tamaño de la planilla más grande?
- **Por qué:** sin ello no se puede dimensionar la migración ni calibrar los riesgos; el repositorio local está incompleto para auditoría.
- **Afecta:** migración, evaluación de rendimiento, alcance de datos históricos.
- **Prioridad:** Alta.
- **Origen:** `analisis-rendimiento.md` §7, `analisis-backend.md` §8.
- **Respuesta:** propietario + exportación de datos.

### LEG-02 — Estructura real de las planillas de alumnos
- **Pregunta:** ¿Las planillas se organizan por bloques semanales con encabezados de color [Hipótesis]? ¿Todas usan la hoja `Hoja 1` [hardcodeado, Confirmado en código]? ¿Los códigos siempre en mayúsculas? ¿Se conserva toda la historia en la misma hoja?
- **Por qué:** el parser actual depende de colores y posiciones; entender el formato real es requisito para extraer reglas de negocio y para cualquier migración.
- **Afecta:** `reglas-negocio.md`, migración, `modelo-datos-actual.md`.
- **Prioridad:** Alta.
- **Origen:** `flujos-funcionales.md` §D, `analisis-backend.md` §3.6.
- **Respuesta:** propietario (revisión de planillas reales).

### LEG-03 — Estado de los triggers del sistema actual
- **Pregunta:** ¿El script está bound a alguna spreadsheet? ¿Se ejecutó `crearTriggerAlumnos`? ¿Cuál de las dos vías de generación de código (`onEdit` vs `onEditAlumnos`) es la vigente?
- **Por qué:** el comportamiento administrativo actual no es determinable estáticamente.
- **Afecta:** comprensión del flujo I, riesgos de concurrencia.
- **Prioridad:** Media.
- **Origen:** `analisis-backend.md` §3.10–3.13, §8.
- **Respuesta:** propietario.

### LEG-04 — Alcance de la migración
- **Pregunta:** ¿Qué datos históricos se migran (alumnos, códigos, entrenamientos completados, catálogo de ejercicios, videos) y cuáles se descartan? ¿Los IDs posicionales actuales pueden mapearse a la nueva estructura?
- **Por qué:** los IDs actuales dependen de posiciones y no son estables [Confirmado en `analisis-rendimiento.md` §4].
- **Afecta:** estrategia de migración, historial del nuevo sistema.
- **Prioridad:** Alta (pero posterior a las decisiones de modelo del nuevo producto).
- **Origen:** consolidación de `analisis-rendimiento.md` §4 y `flujos-funcionales.md` §E.
- **Respuesta:** propietario + investigación técnica.

### LEG-05 — Versiones previas del sistema
- **Pregunta:** ¿Existen versiones anteriores o archivos adicionales del frontend/backend no copiados a `legacy/` (más plantillas HTML, CSS/JS propios)?
- **Por qué:** el `index.html` contiene bloques comentados que evidencian evolución; la copia local podría estar incompleta.
- **Afecta:** completitud de la auditoría.
- **Prioridad:** Baja.
- **Origen:** `analisis-frontend.md` §13, inventario inicial.
- **Respuesta:** propietario.

---

## 11. Experiencia multiplataforma

### MUL-01 — Prioridad de plataformas ✅ RESUELTA
- **Resolución:** Decisión **D-018** (`decisiones-producto.md`, aprobada 2026-12-05). El MVP será una aplicación web responsive para móviles, tablets y computadores. El alumno tiene experiencia mobile-first (consultar plan, registrar series y cargas, historial, lugares y equipamiento); el profesor y el administrador tienen experiencia desktop-first (crear planificaciones, gestionar alumnos y cuentas, catálogo, supervisión). Una plataforma y cuentas para todos los perfiles; evolución posterior posible hacia aplicaciones nativas Android e iOS.
- **Pendientes:** MUL-02 (uso sin conexión) sigue abierta. Framework, lenguaje, PWA vs. otras estrategias y arquitectura frontend/backend corresponden a la etapa de arquitectura y no son preguntas de producto.
### MUL-02 — Uso sin conexión
- **Pregunta:** ¿El alumno necesita registrar entrenamientos sin conectividad (sótanos de gimnasio sin señal)?
- **Por qué:** es el principal justificante técnico de una app instalable vs. web. **Referencia D-003:** la captura de series y cargas por ejercicio ocurre necesariamente en el gimnasio, lo que acentúa la dependencia de esta respuesta.
- **Afecta:** arquitectura (diferida), sincronización.
- **Prioridad:** Media.
- **Origen:** derivado del escenario de uso declarado (§1) + limitaciones observadas del uso en gimnasio. Investigación con usuarios.
- **Respuesta:** propietario + investigación de contexto de uso.

### MUL-03 — Notificaciones
- **Pregunta:** ¿Se requieren notificaciones push (nuevos planes, recordatorios, vencimientos) o basta email?
- **Por qué:** canal de renovaciones (COM-06) y de comunicación profesor–alumno. **Referencias D-029 y D-027:** antes de la fecha de inicio el alumno no ve la planificación, por lo que un aviso temprano revelaría su existencia. Quedan sin definir los avisos al publicar, al llegar la fecha de inicio, al publicarse una nueva versión y al retirar una planificación. **Referencia D-029 (retiro y re-publicación):** tampoco están definidos los avisos al alumno al retirar o al volver a publicar una planificación.
- **Afecta:** alcance multiplataforma, canal comercial.
- **Prioridad:** Baja.
- **Origen:** `definicion-producto.md` §6 (avisos) + consolidación.
- **Respuesta:** propietario.

---

## 12. Otras decisiones relevantes

### OTR-01 — Idiomas y localización
- **Pregunta:** ¿La plataforma es monolingüe (español) o multi-idioma, dado el alcance multi-país?
- **Por qué:** afecta modelo de contenidos, formatos de fecha/número/unidades (kg/lb).
- **Afecta:** i18n, unidades de carga (¿kg, lb, ambas por alumno?).
- **Prioridad:** Media.
- **Origen:** derivado de `definicion-producto.md` §1 (multi-país). Investigación adicional: unidades preferidas por mercado.
- **Respuesta:** propietario.

### OTR-02 — Unidades de carga y distancia
- **Pregunta:** ¿Las cargas se expresan en kg, lb, o configurable por alumno/lugar?
- **Por qué:** impacta el modelo de ejecución y las estadísticas (RM).
- **Afecta:** registro, RM, reportes.
- **Referencia D-036 (parcial):** las marcas de 1RM y la prescripción porcentual usan kg inicialmente y no mezclan unidades sin conversión explícita. Sigue abierto el resto.
- **Prioridad:** Media.
- **Origen:** derivado de los análisis (cargas en texto libre con "K" [Confirmado en `analisis-backend.md` §3.4]) y el alcance multi-país.
- **Respuesta:** propietario.

### OTR-03 — Alcance comercial de la plataforma misma ✅ RESUELTA
- **Resolución:** Decisión **D-013** (`decisiones-producto.md`, aprobada 2026-12-05): App Fitness 2.0 será un **producto SaaS comercial**, administrado y operado centralmente por el proveedor. Profesores y alumnos acceden con cuentas individuales (D-001), sin infraestructura propia; el aislamiento entre profesores (D-002) se mantiene. Pendientes para etapas posteriores: implementación técnica del multi-tenancy, infraestructura cloud, despliegue, planes/precios, pasarelas, límites de uso y soporte (ver OTR-06).

### OTR-06 — Planes, precios, límites y soporte del SaaS (monetización no decidida: D-028)
- **Pregunta:** ¿Qué planes de suscripción ofrecerá la plataforma (gratuito, por alumno, por características)? ¿Precios y modalidades? ¿Límites de uso por profesor/alumno? ¿Qué modelo de soporte y operación tendrá el servicio?
- **Por qué:** D-013 aprueba el modelo SaaS pero deja expresamente pendientes los planes comerciales, límites y soporte; además, la gestión comercial in-app está fuera del MVP (D-011), con lo que estos aspectos se decidirán cerca del lanzamiento comercial. **Referencia D-028:** existe una relación comercial independiente entre el propietario de la plataforma y el profesor, y su modelo de monetización no está decidido. Se consideran comisión por ventas, suscripción del profesor u otros modelos, sin seleccionar ninguno. No se definen tarifas, comisiones ni pasarelas.
- **Afecta:** modelo de negocio, operación, roadmap comercial.
- **Prioridad:** Baja (Grupo C).
- **Origen:** desglose de D-013 §4.
- **Respuesta:** propietario del proyecto, en etapa comercial.

### OTR-07 — Fecha de calendario de una ejecución y fecha de referencia entre países (parcialmente decidida por D-024 y D-027)
- **Decidido:**
  - D-024: el sistema registra automáticamente la fecha real de ejecución, sin que el alumno la ingrese. No hay horarios, turnos ni reservas. La hora exacta es un dato técnico interno y ninguna diferencia de zona horaria impide consultar o ejecutar una sesión.
  - D-027 (sexta aclaración): las fechas de inicio y término de una planificación son fechas de calendario, inclusivas, sin horas obligatorias y sin zona horaria. Los registros de ejecución pueden guardar timestamps como información técnica de inserción, sin que el usuario interactúe con zonas horarias ni se conviertan las fechas de planificación.
- **Contradicción:** no se identifica ninguna con D-024. D-024 no se modifica.
- **Pregunta pendiente:**
  - ¿Qué determina la fecha de calendario de una ejecución y la fecha de referencia («hoy») al comprobar si cae dentro del período inclusivo de una planificación, cuando profesor y alumno están en países distintos y sin pedir zona horaria al usuario (D-024 §6 y §7)?
  - **A-14, delimitada (2026-12-05):** ¿qué fecha de calendario se asigna como fecha de ejecución a una sesión que se inicia un día y se finaliza otro (la de inicio, la de finalización o ambas)? D-027 no fija un plazo para terminar una sesión iniciada. Solo se refiere a este criterio de fecha de ejecución. No se propone solución, no bloquea REG-05, no modifica D-024 ni las fechas de planificación (calendario, sin hora ni zona horaria) y no introduce configuración de zona horaria para el usuario.
  - ¿Cómo ve el profesor la fecha de ejecución del alumno?
  - ¿Pueden mostrarse las horas de forma informativa? D-024 dice que no son un requisito, no que esté prohibido mostrarlas.
  - ¿Las fechas de vigencia del servicio siguen el mismo criterio de calendario inclusivo que las de las planificaciones? D-027 lo define para las planificaciones.
- **Por qué:** D-027 deja de pedir zona horaria para las fechas de planificación, pero no dice cómo se decide si un día cae dentro del período cuando las dos partes están en países distintos.
- **Afecta:** modelo conceptual de planificación y ejecución, requisitos RA-GLO-01, RA-INT-20 y RA-INT-21, vistas de supervisión (P0-12). Relacionada con OTR-01 y OTR-02.
- **Prioridad:** Media (Grupo B: se resuelve con el modelo conceptual).
- **Origen:** ambigüedad A-07 de `arquitectura/requisitos-arquitectonicos.md` §5, acotada por D-024 y D-027. Descripción original: "Fecha de una sesión entre zonas horarias. D-010 plantea el escenario Chile–España, pero ninguna decisión define a qué zona horaria pertenece una sesión."
- **Respuesta:** propietario del proyecto.
### OTR-08 — Efectos del incumplimiento comercial del profesor frente a la plataforma
- **Pregunta:** D-028 establece que la relación entre el profesor y la plataforma es independiente de la relación entre el alumno y el profesor, y que no se asume que el incumplimiento de una determine automáticamente el estado de la otra. Pendiente: si el profesor incumple una obligación comercial con la plataforma, ¿qué consecuencias tiene, si las hay, sobre su cuenta, sobre el acceso de sus alumnos a sus planificaciones y sobre la conservación de los historiales?
- **Por qué:** D-028 no define el efecto y prohíbe asumirlo. Depende del modelo de monetización, que no está decidido (OTR-06). Afecta a la protección del alumno (D-001, D-002) y a la retención de datos.
- **Afecta:** continuidad del servicio al alumno, retención (REL-05, SEG-05), RA-EVO-08. Relacionada con OTR-06 y PLA-04.
- **Prioridad:** Media (Grupo C: depende del modelo de monetización, post-MVP).
- **Origen:** desglose de D-028 (aspectos no decididos).
- **Respuesta:** propietario del proyecto.

### OTR-04 — Línea de tiempo y operación en paralelo
- **Pregunta:** ¿El sistema actual seguirá operativo en producción mientras se construye el nuevo? ¿Hay fecha objetivo de corte o convivencia?
- **Por qué:** define si se necesita sincronización temporal, doble registro o congelamiento de datos.
- **Afecta:** migración, estrategia de despliegue, prioridades.
- **Prioridad:** Alta.
- **Origen:** no definido (vacío detectado).
- **Respuesta:** propietario del proyecto.

### OTR-05 — Roadmap de organizaciones y gimnasios como entidades
- **Pregunta:** ¿Cuándo y con qué alcance se incorporarían (si es que se incorporan) organizaciones, gimnasios como entidades y administradores de organización? ¿Qué funcionalidades lo justificarían (redes de profesores, gestión de gimnasios, convenios)?
- **Por qué:** D-010 los excluye del MVP; la evolución futura no está planificada.
- **Afecta:** roadmap, perfiles, modelo de organizaciones (futuro).
- **Prioridad:** Baja.
- **Origen:** derivada de la resolución de USR-01, GYM-02 y GYM-05 por D-010.
- **Respuesta:** propietario del proyecto.

---

## Resumen de trazabilidad

| Categoría | IDs | Total |
|---|---|---|
| 1. Usuarios y permisos | USR-04, USR-08, USR-10 (USR-01, USR-02, USR-03, USR-05, USR-06, USR-07, USR-09 resueltas → D-010, D-015, D-001, D-019, D-021) | 3 |
| 2. Relación profesor–alumno | REL-02, REL-04, REL-05, REL-07 (REL-01, REL-03 y REL-06 resueltas → D-002, D-030, D-020) | 4 |
| 3. Lugares y equipamiento | GYM-06..08 (GYM-01, GYM-02, GYM-03, GYM-04, GYM-05 resueltas → D-005, D-010) | 3 |
| 4. Planificaciones | PLA-02, PLA-03, PLA-09, PLA-10, PLA-13 (PLA-01, PLA-04, PLA-05, PLA-06, PLA-08, PLA-11, PLA-12, PLA-14, PLA-15, PLA-16 y PLA-17 resueltas → D-004, D-027, D-017, D-026, D-029, D-023, D-025) | 5 |
| 5. Ejercicios y alternativas | EJE-07, EJE-08, EJE-10, EJE-11 (EJE-01 a EJE-06 y EJE-09 resueltas → D-006, D-015, D-007, D-016) | 4 |
| 6. Registro y seguimiento | REG-02, REG-03, REG-07 (REG-01, REG-04, REG-05 y REG-06 resueltas → D-003, D-027) | 3 |
| 7. RM y estadísticas | RM-01..05 (RM-06 y RM-07 resueltas → D-036) | 5 |
| 8. Servicios y cobros | COM-02..09 (COM-01 resuelta → D-008) | 8 |
| 9. Seguridad y privacidad | SEG-02..06 (SEG-01, SEG-07 y SEG-08 resueltas → D-009, D-014, D-022) | 5 |
| 10. Sistema actual y migración | LEG-01..05 | 5 |
| 11. Multiplataforma | MUL-02, MUL-03 (MUL-01 resuelta → D-018) | 2 |
| 12. Otras decisiones | OTR-01, OTR-02, OTR-04..OTR-08 (OTR-03 resuelta → D-013) | 7 |
| **Total pendientes** | | **54** |

> Cambios 2026-12-06 (actualización de D-036; misma decisión, sin decisión nueva): **RM-06 y RM-07 quedan resueltas** y salen de los grupos B y C. RM-05 sigue abierta solo para cargas equivalentes entre implementos y otros cálculos derivados. Quedan 54 pendientes (A1: 0, A2: 1, B: 27, C: 26; 0 críticas, 19 altas, 21 medias, 14 bajas).

> Cambios 2026-12-06 (registro de D-036 — marcas de fuerza y prescripción porcentual): **ninguna pregunta se cierra.** RM-02, RM-03, RM-05 y OTR-02 quedan parcialmente respondidas; RM-01 no se ve afectada. Nuevas **RM-06** (Alta, Grupo B) y **RM-07** (Media, Grupo C). Quedan 56 pendientes (A1: 0, A2: 1, B: 28, C: 27; 0 críticas, 20 altas, 22 medias, 14 bajas).

> Cambios 2026-12-05 (aprobación de PR-20 a PR-24 en D-032): **ninguna pregunta se cierra.** **REL-07** queda parcialmente decidida para el Incremento 1 (estados visibles, equivalencia para el invitado, aceptación con correo verificado, rechazo sin revelación, límites configurables sin cifras). El bloqueo de un profesor por el invitado sigue pendiente y fuera del Incremento 1. **REG-03** queda resuelta solo en lo necesario para el Incremento 1 (estructura mínima de eventos, registros técnicos separados, sin direcciones de red ni plazo de retención). Siguen 54 pendientes (A1: 0, A2: 1, B: 27, C: 26; 0 críticas, 19 altas, 21 medias, 14 bajas).
> Cambios 2026-12-05 (registro de las decisiones arquitectónicas PR-01 a PR-19 en D-031): **ninguna pregunta se cierra ni se abre.** Siguen 54 pendientes (A1: 0, A2: 1, B: 27, C: 26; 0 críticas, 19 altas, 21 medias, 14 bajas). Se añaden referencias en SEG-05 (PR-15 posterga proveedores y producción; G3b abierto), USR-04 (PR-09 no impide federar la identidad) y REG-03 (PR-12 lista eventos auditables; siguen abiertos quién consulta y la retención). Las preguntas que dependen de elecciones tecnológicas o de decisiones futuras se mantienen abiertas.
> Cambios 2026-12-05 (registro consolidado de las 10 preguntas A2; incorporado en complementos a D-001, D-003, D-004, D-005, D-006, D-007, D-014 y D-019, y en la decisión nueva D-030): **quedan resueltas PLA-05, EJE-09, REG-04, REG-06, GYM-04, EJE-06, USR-05, USR-07 y REL-03.** **SEG-05 queda parcialmente resuelta** (principios aprobados; siguen abiertas la base legal, los plazos, las jurisdicciones, la edad mínima y el efecto de la eliminación de cuenta). Las nueve resueltas salen de A2 (A2: 1). Sin preguntas nuevas. Los aspectos no listados quedan en preguntas existentes (OTR-02, EJE-07, EJE-08, GYM-06, REL-04, REL-05, MUL-03, PLA-09, PLA-10, USR-08, USR-10, REL-07). Distribución: A1: 0, A2: 1, B: 27, C: 26. Prioridades: 0 críticas, 19 altas, 21 medias, 14 bajas.
> Cambios 2026-12-05 (cierre de REG-05 e interpretaciones confirmadas; incorporados en D-027 y D-029, sin decisión nueva): **REG-05 queda resuelta** y sale del Grupo B (B: 27): el alumno puede finalizar sin detalle completo, se conserva la diferencia entre series ejecutadas, parciales y sin registro, y la ausencia de datos no es serie completada. REG-06 sigue abierta (ejercicios omitidos y sustituidos). **OTR-07 / A-14** siguen abiertas y A-14 queda delimitada al criterio de fecha de ejecución de una sesión que cruza días; no bloquea REG-05, no modifica D-024 ni agrega configuración de zona horaria. Las seis interpretaciones del informe anterior quedan confirmadas. Se corrige la fila «Servicios y cobros» de la tabla de totales (COM-02..09 son 8 preguntas). Sin preguntas nuevas. Distribución: A1: 0, A2: 10, B: 27, C: 26. Prioridades: 0 críticas, 27 altas, 22 medias, 14 bajas.
> Cambios 2026-12-05 (consolidación de PLA-17, PLA-16 y REG-05; incorporadas en D-029 y D-027, sin decisión nueva): **PLA-17 y PLA-16 quedan resueltas** y salen del Grupo B (B: 28). **REG-05 sigue abierta** (parcialmente decidida): quedan cubiertas la acción que termina una sesión, las sesiones simultáneas y el registro retroactivo; falta la obligatoriedad del registro por serie y si puede registrarse un entrenamiento sin detalle por serie. OTR-07 añade un aspecto pendiente (fecha de una sesión que se inicia un día y se finaliza otro). Referencias nuevas en PLA-10 (versión que se publica al volver a publicar), MUL-03, PLA-02, REG-06, REL-03 y REL-05, que siguen pendientes. Sin preguntas nuevas. Distribución: A1: 0, A2: 10, B: 28, C: 26. Prioridades: 0 críticas, 28 altas, 22 medias, 14 bajas.

> Cambios 2026-12-05 (consolidación de las definiciones aprobadas para PLA-04, PLA-11 y PLA-12; incorporadas en D-027 y D-029, sin decisión nueva): **PLA-04, PLA-11 y PLA-12 quedan resueltas.** PLA-04 y PLA-12 salen de A2 (A2: 10) y PLA-11 sale de B. Nueva PLA-17 (Media, B: planificación retirada), derivada de D-029. Se reformulan PLA-16 y OTR-07 (siguen parcialmente decididas): OTR-07 conserva la fecha de referencia entre países y la fecha de vigencia del servicio; no se identifica contradicción con D-024. Referencias añadidas en REG-05, MUL-03, PLA-02, REL-03, REL-05, COM-04, COM-08 y COM-09, que siguen pendientes (los aspectos comerciales quedan fuera del MVP). Distribución: A1: 0, A2: 10, B: 30, C: 26. Prioridades: 0 críticas, 28 altas, 24 medias, 14 bajas.

> Cambios 2026-12-05 (corrección de D-029 sobre la consulta antes de la fecha de inicio; misma decisión, sin decisión nueva): el alumno no puede consultar el contenido de una planificación publicada antes de su fecha de inicio. El profesor puede publicar antes de esa fecha, pero la publicación no hace visible el contenido. Desde la fecha de inicio la consulta no depende de que el servicio esté vigente. Iniciar sesiones sigue exigiendo ambas vigencias. Se corrige la lectura anterior de D-029, que daba la consulta por disponible al publicar. PLA-12 y PLA-04 siguen parcialmente decididas. Nuevo aspecto pendiente en PLA-12: qué ve el alumno antes de la fecha de inicio (nada o que existe una planificación futura) y si se le avisa (MUL-03). Se mantiene pendiente el resto de PLA-12 y de PLA-04. Sin preguntas nuevas ni resueltas por completo. Distribución: A1: 0, A2: 12, B: 30, C: 26. Prioridades: 0 críticas, 30 altas, 24 medias, 14 bajas.

> Cambios 2026-12-05 (decisión D-029 — borrador y publicación): PLA-12 queda parcialmente decidida (borrador solo del profesor propietario; publicar es una acción explícita; publicada = disponible para consulta del alumno destinatario; publicada no habilita la ejecución; las modificaciones posteriores generan versión integral). PLA-04 resuelve qué significa publicar y la consulta antes del inicio (esta última como lectura a confirmar). Siguen pendientes en PLA-12: versiones de borradores, visibilidad de una nueva versión publicada, retirar una publicación y efecto del fin de la vinculación. Siguen pendientes en PLA-04: granularidad y zona horaria de las fechas, si la plataforma valida o advierte al publicar, modificación de fechas en curso, qué acción constituye iniciar una sesión y plazo (PLA-11), acción que mantiene o renueva el servicio, duraciones distintas de la mensual, sesiones pendientes, registro tardío, y el registro comercial de renovaciones y pagos parciales. PLA-13 referenciada. Sin preguntas nuevas ni resueltas por completo. Distribución: A1: 0, A2: 12, B: 30, C: 26. Prioridades: 0 críticas, 30 altas, 24 medias, 14 bajas.

> Cambios 2026-12-05 (quinta aclaración de D-027: vigencia de la planificación y duración de los bloques; misma decisión, sin decisión nueva): PLA-04 sigue parcialmente decidida. Resuelto: la vigencia de la planificación y la duración de sus bloques son independientes; la duración o cantidad de semanas de los bloques no modifica ni extiende la vigencia; si la estructura no cabe en el período, el profesor ajusta fechas o contenido. Con esto queda resuelta la relación entre las fechas de la planificación y los bloques. Nuevo aspecto pendiente dentro de PLA-04: si la plataforma advierte o valida cuando la estructura no cabe, y si permite publicar esa planificación (PLA-12). Siguen pendientes: granularidad y zona horaria de las fechas (OTR-07), si el profesor puede modificar las fechas, si se puede consultar una planificación antes de su inicio, qué acción constituye iniciar una sesión y plazo para terminarla (PLA-11), acción que mantiene o renueva el servicio en el MVP, qué significa publicar (PLA-12), duraciones del servicio distintas de la mensual, sesiones pendientes, registro tardío, y el registro comercial de renovaciones y pagos parciales. Sin preguntas nuevas ni resueltas por completo. Distribución: A1: 0, A2: 12, B: 30, C: 26. Prioridades: 0 críticas, 30 altas, 24 medias, 14 bajas.

> Cambios 2026-12-05 (cuarta aclaración de D-027: vigencia de las planificaciones y sesión de acceso frente a sesión de entrenamiento; misma decisión, sin decisión nueva): PLA-04 sigue parcialmente decidida. Resuelto: cada planificación tiene fechas de inicio y término definidas explícitamente por el profesor (esto responde qué define el fin de una planificación), su vigencia es independiente de la del servicio, y esas fechas determinan cuándo se pueden iniciar sesiones de entrenamiento junto con la vigencia del servicio. Se distingue la sesión de acceso de la sesión de entrenamiento: el usuario siempre puede ingresar y conserva su información e historial conforme a sus permisos. Siguen pendientes: granularidad y zona horaria de las fechas (OTR-07), relación con bloques y con el período del servicio, si el profesor puede modificar las fechas, si se puede consultar una planificación antes de su inicio, qué acción constituye iniciar una sesión y plazo para terminarla (PLA-11), acción que mantiene o renueva el servicio en el MVP, qué significa publicar (PLA-12), duraciones distintas de la mensual, sesiones pendientes, registro tardío, y el registro comercial de renovaciones y pagos parciales. Sin preguntas nuevas ni resueltas por completo. Distribución: A1: 0, A2: 12, B: 30, C: 26. Prioridades: 0 críticas, 30 altas, 24 medias, 14 bajas.

> Cambios 2026-12-05 (tercera aclaración de D-027: regla de vigencias para iniciar sesiones; misma decisión, sin decisión nueva): PLA-04 sigue parcialmente decidida. Resuelto: para iniciar una nueva sesión deben estar vigentes el servicio y la planificación específica; si cualquiera termina no se inician sesiones nuevas de esa planificación; el acceso histórico se conserva; una sesión iniciada con ambas vigencias activas puede terminarse. Con esto queda resuelta la pregunta de si ejecutar exige ambas vigencias a la vez. Siguen pendientes: qué define el fin de una planificación, qué acción constituye "iniciar" una sesión y si hay plazo para terminarla (PLA-11), acción que mantiene o renueva el servicio en el MVP, qué significa publicar (PLA-12), duraciones distintas de la mensual, sesiones pendientes al terminar una planificación o publicar otra, registro tardío, y el registro comercial de renovaciones y los pagos parciales. Sin preguntas nuevas ni resueltas por completo. Distribución: A1: 0, A2: 12, B: 30, C: 26. Prioridades: 0 críticas, 30 altas, 24 medias, 14 bajas.

> Cambios 2026-12-05 (segunda aclaración de D-027: vigencia del servicio independiente de la vigencia de cada planificación; misma decisión, sin decisión nueva): PLA-04 sigue parcialmente decidida. Resuelto: el servicio y cada planificación tienen vigencias independientes; el servicio puede seguir vigente tras terminar una planificación y entonces el profesor puede publicar otras; el fin del servicio no elimina planificaciones ni ejecuciones históricas. Con esto queda resuelta la duda de si la "vigencia" de D-027 es la de D-008 (son dos vigencias separadas). Siguen pendientes: qué define el fin de una planificación, si ejecutar exige ambas vigencias a la vez, qué significa publicar (PLA-12), acción que mantiene o renueva el servicio en el MVP, duraciones distintas de la mensual, sesiones pendientes al terminar una planificación o publicar otra, registro tardío, y el registro comercial de renovaciones y los pagos parciales. Sin preguntas nuevas ni resueltas por completo. Distribución: A1: 0, A2: 12, B: 30, C: 26. Prioridades: 0 críticas, 30 altas, 24 medias, 14 bajas.

> Cambios 2026-12-05 (decisión D-028 — separación de relaciones comerciales): PLA-04 sigue parcialmente decidida; se resuelve el aspecto de que "el servicio" de D-008 y D-027 es el de la relación profesor–alumno y de que la relación del profesor con la plataforma no determina la vigencia del alumno. Siguen pendientes los demás aspectos de PLA-04 y el registro comercial de renovaciones y pagos parciales. OTR-06 sigue pendiente (monetización no decidida). Nueva OTR-08 (Media, Grupo C: efectos del incumplimiento comercial del profesor frente a la plataforma). COM-03, COM-05, COM-07, COM-08 y COM-09 referenciadas. Distribución: A1: 0, A2: 12, B: 30, C: 26. Prioridades verificadas: 0 críticas, 30 altas, 24 medias, 14 bajas.

> Cambios 2026-12-05 (aclaración de D-027 sobre servicio, vigencia y pago; misma decisión, sin decisión nueva): PLA-04 sigue parcialmente decidida y se reformula. Resuelto: la relación servicio–vigencia–pago, la decisión del profesor de mantener la vigencia sin período de gracia obligatorio ni límite de la plataforma, y la conservación histórica. Pendiente: si la vigencia de D-027 es la de D-008, cómo se mantiene o renueva en el MVP, duraciones distintas de la mensual y su relación con los bloques, pendientes al renovar y registro tardío. COM-02 resuelve su parte de período de gracia y sigue abierta en lo comercial. COM-04, COM-08 y COM-09 siguen pendientes (pagos parciales y registro comercial de renovación no cubiertos). Sin preguntas nuevas ni resueltas por completo. Distribución: A1: 0, A2: 12, B: 30, C: 25. Prioridades verificadas: 0 críticas, 30 altas, 23 medias, 14 bajas.

> Cambios 2026-12-05 (decisión D-027 — vigencia mensual y sesiones pendientes): ninguna pregunta queda completamente resuelta. PLA-04 (parcialmente decidida: fin de período, acceso histórico, sin extensión automática) se reformula y se reclasifica de Grupo B a A2. Registra la tensión interpretativa con D-008 (período de servicio frente a vigencia de la planificación; renovación sin módulo comercial en el MVP). PLA-16 (parcialmente decidida: sesiones no ejecutadas se conservan como pendientes) y COM-02 (parcialmente decidida) siguen abiertas. Referencias añadidas en COM-09, REL-03, REG-05, OTR-07, PLA-12, PLA-09 y PLA-03. Sin preguntas nuevas. Distribución: A1: 0, A2: 12, B: 30, C: 25. Prioridades verificadas: 0 críticas, 30 altas, 23 medias, 14 bajas.

> Cambios 2026-12-05 (decisión D-026 — orden sugerido de las sesiones): PLA-08 resuelta (orden sugerido del profesor; el alumno puede ejecutar en otro orden sin incumplimiento ni bloqueo; la planificación conserva el orden original; el historial refleja el orden y las fechas reales). Nueva PLA-16 (Media, B: sesiones no ejecutadas y avance del alumno). REG-06 se mantiene como pregunta independiente y pendiente. Referencias añadidas en PLA-03, PLA-04, PLA-05 y PLA-09. Distribución: A1: 0, A2: 11, B: 31, C: 25. Prioridades verificadas: 0 críticas, 30 altas, 23 medias, 14 bajas. Total sin cambio: sale PLA-08 y entra PLA-16.

> Cambios 2026-12-05 (decisión D-025 — etiquetas descriptivas de sesión): PLA-15 resuelta (las etiquetas son títulos del profesor, no fechas ni compromisos; el alumno ejecuta cualquier día; la identidad de la sesión es independiente del día; la fecha efectiva es la registrada por el sistema). Se retira del Grupo B. Referencias añadidas en PLA-08 (orden de ejecución y sesión no ejecutada), PLA-10 (identificar una misma sesión entre versiones) y OTR-07. Sin preguntas nuevas. Distribución: A1: 0, A2: 11, B: 31, C: 25. Prioridades verificadas: 0 críticas, 30 altas, 23 medias, 14 bajas.

> Cambios 2026-12-05 (decisión D-024 — fechas de planificación y registro de ejecución): A-07 (OTR-07) queda parcialmente resuelta. Decidido: registro automático de la fecha real de ejecución, sin horarios, turnos ni reservas, hora exacta como dato técnico interno, sin restricciones por zona horaria. Pendiente en OTR-07: qué zona horaria define la fecha y cómo la ve cada parte. Nueva PLA-15 (Media, B: asociación de sesiones a días y fechas). REG-05 y PLA-08 referenciadas. Distribución: A1: 0, A2: 11, B: 32, C: 25. Prioridades verificadas: 0 críticas, 30 altas, 24 medias, 14 bajas.

> Cambios 2026-12-05 (decisión D-023 — versionado integral de la planificación): PLA-14 registrada y resuelta (origen: ambigüedad A-06; unidad de versión = planificación completa, fotografía integral por versión). PLA-10 reformulada: sigue pendiente solo la restauración, eliminación y granularidad de los cambios históricos. PLA-11 y PLA-12 siguen pendientes, con referencia a D-023. Sin preguntas nuevas. Distribución: A1: 0, A2: 11, B: 31, C: 25. Prioridades verificadas: 0 críticas, 30 altas, 23 medias, 14 bajas.

> Cambios 2026-12-05 (decisión D-022 — información privada del profesor): SEG-08 registrada y resuelta (origen: ambigüedad A-05). Nuevas PLA-12 (Alta, A2: borrador, entrega al alumno y versionado), PLA-13 (Media, B: compartición por el profesor de su información de trabajo) y REG-07 (Media, B: notas, observaciones y evaluaciones privadas). Referencias añadidas en EJE-10 (A-08), REL-05 y SEG-05, que siguen pendientes. Distribución: A1: 0, A2: 11, B: 31, C: 25. Prioridades verificadas: 0 críticas, 30 altas, 23 medias, 14 bajas.

> Cambios 2026-12-05 (decisión D-021 — privilegios mínimos del administrador): USR-09 registrada y resuelta (origen: ambigüedad A-02). Nueva USR-10 (Alta, Grupo B: información operativa, accesos excepcionales y límites de gestión de vinculaciones y roles). USR-08, USR-07 y REG-03 referenciadas, siguen pendientes. Distribución: A1: 0, A2: 10, B: 29, C: 25. Prioridades verificadas: 0 críticas, 29 altas, 21 medias, 14 bajas.

> Cambios 2026-12-05 (decisión D-020 — invitación de alumnos sin revelar cuentas): REL-06 resuelta y reclasificada de Grupo B a A2 (queda registrada en la tabla A2 como resuelta, por lo que no suma a ningún grupo pendiente). Nueva REL-07 (Alta, Grupo B: estados visibles de la invitación y protección contra abuso). USR-07 sigue pendiente. Distribución: A1: 0, A2: 10, B: 28, C: 25. Prioridades verificadas: 0 críticas, 28 altas, 21 medias, 14 bajas. Total sin cambio: sale REL-06 y entra REL-07.

> Cambios 2026-12-05 (sincronización con la Etapa 0 de arquitectura): registradas como pendientes las ambigüedades A-03 → REL-06 (Alta), A-04 → USR-08 (Media) y A-07 → OTR-07 (Media), todas Grupo B, sin duplicados previos (comprobado). Se conservan sus descripciones y su relación con los requisitos arquitectónicos. Ninguna se resolvió. USR-07 sigue pendiente. Distribución: A1: 0, A2: 10, B: 28, C: 25. Prioridades verificadas: 0 críticas, 28 altas, 21 medias, 14 bajas.

> Cambios 2026-12-05 (decisión D-019 — una persona con roles de profesor y alumno): USR-06 registrada y resuelta (origen: ambigüedad A-01 de la Etapa 0 de arquitectura). Nueva USR-07 (Alta, A2: incorporación de roles, cambio de contexto, auto-vinculación y combinación con el rol administrador; condiciona el gate G2). Distribución: A1: 0, A2: 10, B: 25, C: 25. Prioridades verificadas: 0 críticas, 27 altas, 19 medias, 14 bajas.

> Cambios 2026-12-05 (decisión D-018 — plataforma prioritaria): MUL-01 resuelta, última pregunta A1. A1 queda en 0; no hay preguntas bloqueantes para iniciar el diseño de arquitectura según la clasificación vigente (el inicio de esa fase sigue sujeto a autorización expresa). MUL-02 (offline) y MUL-03 (notificaciones) siguen abiertas. Distribución: A1: 0, A2: 9, B: 25, C: 25. Prioridades verificadas: 0 críticas, 26 altas, 19 medias, 14 bajas.

> Cambios 2026-12-05 (decisión D-017 — versionado de planificaciones): PLA-06 resuelta (A1). Nuevas PLA-10 (Media, B: granularidad, restauración y eliminación de versiones) y PLA-11 (Media, B: sesión parcialmente ejecutada y comunicación de cambios al alumno). Dependencias revisadas: REG-06 (la representación de series incompletas se apoya en la versión con que se inició la sesión), REG-02 (la vista del profesor compara contra la versión utilizada) y PLA-05 (la secuenciación de bloques convive con versiones del plan). A1 queda con 1 bloqueante: MUL-01. Distribución: A1: 1, A2: 9, B: 25, C: 25. Prioridades verificadas: 0 críticas, 27 altas, 19 medias, 14 bajas.

> Cambios 2026-12-05 (decisión D-016 — requisitos de equipamiento por ejercicio): EJE-04 resuelta (A1) y EJE-05 resuelta en su definición general (múltiples implementos, obligatorios, opcionales, alternativas). Nueva EJE-11 (Media, Grupo B: atributos de clasificación: grupos musculares, patrón, finalidad). EJE-07 sigue abierta (algoritmo y ponderaciones fuera de D-016); GYM-07 sigue abierta. A1 queda con 2 bloqueantes: PLA-06 y MUL-01. Distribución: A1: 2, A2: 9, B: 23, C: 25. Prioridades (recuento verificado sobre el documento): 0 críticas, 28 altas, 17 medias, 14 bajas.

> Cambios 2026-12-05 (decisión D-015 — administración y gobernanza del catálogo): EJE-02 resuelta (catálogo híbrido; propuestas aprobadas solo por administradores; inmutabilidad referencial) y USR-02 resuelta (perfiles principales definidos). Nueva EJE-10 (Media, Grupo B: flujo de propuestas). A1 queda con 3 bloqueantes: EJE-04, PLA-06, MUL-01. Privacidad administrativa registrada (acceso excepcional justificado y auditado; relación con REG-03). Distribución: A1: 3, A2: 10, B: 22, C: 25. Prioridades: 0 críticas, 28 altas, 18 medias, 14 bajas.

> Cambios 2026-12-05 (decisión D-014 — principios de seguridad y privacidad): SEG-07 resuelta (ocho principios obligatorios: autenticación individual, aislamiento, autorización por relación, validación en servidor, compartición controlada por el alumno, trazabilidad sin sensibles, protección de cuentas, minimización). A1 queda con 4 bloqueantes: EJE-02, EJE-04, PLA-06, MUL-01. Pendientes de definición posterior: mecanismos y controles (arquitectura), SEG-05, USR-05, REL-04, REG-03. Distribución: A1: 4, A2: 11, B: 21, C: 25. Prioridades: 0 críticas, 30 altas, 17 medias, 14 bajas.

> Cambios 2026-12-05 (decisión D-013 — SaaS comercial): OTR-03 resuelta (Grupo A1); retirada de A1, que queda con 5 bloqueantes (EJE-02, EJE-04, PLA-06, SEG-07, MUL-01). Derivada nueva: OTR-06 (Baja, Grupo C: planes, precios, límites y soporte del SaaS). La implementación técnica del multi-tenancy queda registrada como asunto de la fase de arquitectura, no como pregunta de producto. Distribución: A1: 5, A2: 11, B: 21, C: 25. Prioridades: 0 críticas, 31 altas, 17 medias, 14 bajas.

> Cambios 2026-12-05 (revisión crítica del Grupo A, sin nueva decisión de producto): subdivisión A1/A2 y reclasificación de 5 preguntas a Grupo B (GYM-06, REG-02, REG-05, OTR-02, OTR-04). Clasificación anterior del Grupo A conservada para trazabilidad. Resultado: A1 = 6, A2 = 11, B = 21, C = 24 (total 62). Sin cambios de prioridad.
>
> Cambios 2026-12-05 (decisión D-012 — aprobación del alcance del MVP): la revisión 2 de `alcance-mvp.md` queda aprobada como línea base (P0: 13, P1: 10, P2: 9). Clasificación A/B/C inicial (22 antes, 16 durante, 24 en especificación/implementación), luego revisada críticamente. Corregida la omisión de REG-03 en la tabla de categorías (auditoría, Grupo B). Ninguna pregunta se marcó resuelta por la aprobación del alcance. Distribución por prioridad: 0 críticas, 32 altas, 17 medias, 13 bajas.

> Cambios 2026-12-05 (revisión 2 del alcance MVP, sin nueva decisión): RM-01, RM-02 y RM-05 dejan de bloquear el MVP (cálculos en P1); REG-06 pasa a condicionar el MVP (forma del registro y de la comparación básica, ahora P0). Sin cambios de prioridad ni de conteo total.

> Cambios 2026-12-05 (decisión D-011 — enfoque deportivo del MVP, gestión comercial excluida): nueva clasificación por impacto MVP al inicio del documento y `alcance-mvp.md` creado con propuesta P0/P1/P2 (pendiente de aprobación). Prioridades del bloque comercial reducidas por ser post-MVP: COM-02, COM-04, COM-05, COM-06, COM-07, COM-08, COM-09 y REL-02 → Baja; COM-03 → Media. Ninguna se marcó resuelta (D-008 sigue vigente como principio del producto completo). Distribución resultante: 0 críticas, 32 altas, 17 medias, 13 bajas.

> Cambios 2026-12-05 (decisión D-010 — público y enfoque MVP): USR-01, GYM-02 y GYM-05 resueltas para el alcance inicial (MVP = profesor independiente + alumno, sin organizaciones ni integraciones con gimnasios; los lugares son datos del alumno según D-005). Derivada nueva: OTR-05 (Baja: roadmap de organizaciones post-MVP). OTR-03 referenciada (la administración interna de la plataforma queda ligada al modelo de negocio). No se resolvió ninguna selección de funcionalidades del MVP (pendiente por decisión explícita). Distribución resultante: 0 críticas, 36 altas, 21 medias, 5 bajas.

> Cambios 2026-12-05 (aclaración de alcance D-009 — GAS fuera del producto): SEG-01 resuelta por cambio de alcance: el modelo de despliegue de la aplicación de muestra no es decisión pendiente de App Fitness 2.0. Derivadas: SEG-06 (Media: retiro de la app de muestra y destino de sus datos reales) y SEG-07 (Alta: requisitos de seguridad del nuevo producto derivados de V1–V5). SEG-05 referenciada a D-009. Los hallazgos de `analisis-seguridad.md` se conservan íntegros como antecedente. Distribución resultante: 0 críticas, 38 altas, 22 medias, 4 bajas.

> Cambios 2026-12-05 (decisión D-008): COM-01 resuelta (tres dimensiones independientes; el pago nunca condiciona automáticamente el acceso; el profesor decide informado). Desglosada en COM-07 (Alta: catálogo de estados y matriz de combinaciones) y COM-08 (Alta: asociación de pagos, saldos, criterio de vencimiento) y COM-09 (Media: renovaciones, prórrogas, múltiples servicios). COM-02 reducida a la mecánica manual del fin natural del servicio (Media); COM-06 ampliada a "información al profesor" y elevada a Media; COM-03 referenciada. Distribución resultante: 1 crítica, 37 altas, 21 medias, 4 bajas.

> Cambios 2026-12-05 (decisión D-007): EJE-03 resuelta (prescripción flexible: parámetros variables por ejercicio y por semana, sin estructura fija; lista no cerrada). Desglosada en EJE-09 (Alta: taxonomía de parámetros por disciplina, combinaciones válidas, validaciones, indicaciones libres). Nueva RM-05 (Alta: cálculos derivados — cargas por %RM, redondeo, valores por defecto). RM-01 y RM-02 elevadas a Alta (D-007 habilita valores derivados en prescripción). REG-04, RM-03 y RM-04 actualizadas con referencias. Distribución resultante: 2 críticas, 36 altas, 18 medias, 5 bajas.

> Cambios 2026-12-05 (decisión D-006): EJE-01 resuelta en su definición general (alternativas del profesor + sugerencias automáticas, sin modificación silenciosa, trazabilidad prescrito→seleccionado→ejecutado). Desglosada en EJE-06 (Alta: autorización, alcance temporal, notificaciones) y EJE-07 (Alta: equivalencia, ponderaciones, diferencias de carga) y EJE-08 (Media: causas y cadenas de sustitución). EJE-04 y REG-06 actualizadas con referencias (EJE-04 es ahora prerrequisito del motor de sugerencias). Distribución resultante: 3 críticas, 32 altas, 20 medias, 5 bajas.

> Cambios 2026-12-05 (decisión D-005): GYM-01 resuelta (el alumno registra sus lugares e inventarios con el catálogo estándar por categorías) y GYM-03 resuelta en su granularidad base (catálogo por categorías + ítem adicional). Desglosadas en GYM-06 (Alta: administración/modificaciones y rol del profesor), GYM-07 (Media: cantidades, marcas, capacidades) y GYM-08 (Baja: disponibilidad temporal). GYM-02 reducida a Alta (dimensión organizacional; el equipamiento ya no depende de ella) y GYM-04 elevada a Alta (selección de lugar por sesión declarada sin mecánica). Nuevas EJE-04 (Alta: relación catálogo equipamiento↔ejercicios) y EJE-05 (Media: ejercicios multi-implemento). Distribución resultante: 3 críticas, 31 altas, 19 medias, 5 bajas.

> Cambios 2026-12-05 (decisión D-004): PLA-01 resuelta (bloques de duración flexible por semanas, sesiones y prescripciones por semana, métodos de progresión como capacidades). Desglosada en PLA-05, PLA-06 (Alta), PLA-08 (Media) y PLA-09 (Alta). PLA-02 reformulada (reutilización/duplicación de bloques), PLA-03 acotada (reglas de progresión), PLA-04 anclada a bloques. RM-04 elevada a Media; GYM-04 referenciada. Distribución resultante: 5 críticas, 28 altas, 18 medias, 4 bajas.
>
> Cambios 2026-12-05 (decisión D-003): REG-01 resuelta (registro de ejecución estructurada, divergencia planificación–ejecución permitida). Desglosada en REG-04, REG-05 y REG-06 (todas Alta). REG-02 elevada a Alta y ampliada (visibilidad y validación del profesor sobre la ejecución, registro retroactivo). EJE-03, MUL-02 y RM-01..03 actualizadas con referencias.
>
> Cambios 2026-12-05 (decisión D-002): REL-01 resuelta en su definición general (independencia de profesores, multi-profesor simultáneo, autorización explícita de compartido, sin visibilidad automática). Desglosada en REL-04 (Alta) y REL-05 (Alta). REL-02 reducida a la vista consolidada del alumno (Media). REL-03 acotada al detalle operativo del cierre.
>
> Cambios 2026-12-05 (decisión D-001): USR-03 resuelta en su modelo general (cuentas por correo, invitación para alumnos, independencia cuenta–relación). Desglosada en USR-04 (Baja) y USR-05 (Media).
