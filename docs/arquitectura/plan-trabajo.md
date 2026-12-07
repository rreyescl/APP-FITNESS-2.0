# Plan de trabajo — Fase ARCHITECTURE DESIGN
> **Actualización 2026-12-06 (D-033):** ARCHITECTURE DESIGN se cerró para el Incremento 1 y la fase vigente es **IMPLEMENTATION — INCREMENTO 1**. Condiciones de PR-24: 1 a 4 y 7 aprobadas o revisadas; 5 (G3a) **pendiente de verificación física durante la implementación** y obligatoria antes de terminar el incremento; 6 (G3b) documentada y abierta; 8 otorgada. Las tablas siguientes conservan su contenido como historial.

> Fase: ARCHITECTURE DESIGN (autorizada por el desarrollador el 2026-12-05; ver `.kiro/steering/00-project-governance.md`).
> Estado de este documento: **plan aprobado por el desarrollador (2026-12-05)** con dos precisiones (ver abajo). Refleja las decisiones arquitectónicas aprobadas (D-031, D-032 y los once ADR aprobados el 2026-12-06: T01 a T11, excepto T12) sin añadir otras.
>
> **Precisiones de la aprobación:**
> - **MUL-02 (uso sin conexión) es P2** y no bloquea el MVP. El diseño debe considerar su evolución futura sin imponer su implementación ahora. En consecuencia, el gate **G5** deja de ser condición para cerrar el ADR de frontend.
> - **SEG-05:** no se asumen países de lanzamiento. Las jurisdicciones se identificarán cuando se definan los mercados iniciales.
> Restricciones vigentes: sin código, sin dependencias, sin prototipos, `legacy/` intacto, decisiones definitivas solo con aprobación expresa (steering §3 y §8).
> **Actualización 2026-12-05 (D-031):** el desarrollador aprobó las decisiones arquitectónicas de principio PR-01 a PR-19 (`decisiones-producto.md`, D-031). No se crearon ADR y no se seleccionaron tecnologías. El estado por área está en §8.
> **Actualización 2026-12-05 (D-032):** el desarrollador aprobó PR-20 a PR-24: reglas de invitación, auditoría mínima, valores iniciales provisionales, alcance del Incremento 1 y un criterio de salida de la fase limitado a ese incremento, con la separación G3a/G3b. Ver §8 y §9. La aprobación no autoriza programar ni cambia la fase.

## 1. Entradas y restricciones de producto que condicionan el diseño

Toda alternativa debe respetar estas decisiones aprobadas (`docs/decisiones-producto.md`):

| Restricción | Origen | Efecto sobre la arquitectura |
|---|---|---|
| Servicio SaaS centralizado, operado por el proveedor, multi-profesor | D-013 | Multi-tenancy es un tema de primer nivel; su mecánica técnica está **sin decidir** |
| Aplicación web responsive; alumno mobile-first, profesor y administrador desktop-first; evolución posible a nativo | D-018 | Canal único para todos los perfiles; el diseño no debe cerrar el paso a clientes nativos |
| Cuentas individuales por correo y contraseña; recuperación; alumnos solo por invitación | D-001 | Módulo de identidad propio del producto |
| Aislamiento entre profesores; acceso por vinculación vigente; compartición solo con autorización explícita del alumno | D-002, D-014 | Autorización por relación en cada operación |
| Ocho principios de seguridad y privacidad (validación en servidor, trazabilidad sin datos sensibles, minimización, etc.) | D-014 | Criterios de validación de cada decisión |
| Administrador de plataforma sin acceso automático a contenido privado; accesos excepcionales justificados y auditados | D-015 | Control de acceso y auditoría para soporte |
| Catálogo híbrido (oficial + personalizado + propuestas); identidad de ejercicios inmutable ante cambios | D-015 | Referencias estables entre catálogo, planes y ejecuciones |
| Requisitos de equipamiento por ejercicio comparados con el inventario del lugar | D-005, D-016 | Relación ejercicio↔equipamiento↔lugar |
| Planificaciones versionadas; ejecuciones atadas a su versión; resultados completados inmutables | D-017 | Historial de versiones y referencia de ejecución a versión |
| Prescripción flexible con parámetros ampliables; ejecución estructurada por serie | D-003, D-007, D-012 §3.5 | Modelo de datos tolerante a parámetros variables |
| Alcance MVP: 13 funcionalidades P0; P1 y P2 posteriores; comercial y organizaciones fuera | D-011, D-012 | Diseñar para P0; no cerrar el paso a P1/P2 |
| Google Apps Script fuera del producto | D-009 | El sistema de muestra no condiciona la tecnología |
| Multi-país (profesor y alumno en países distintos) | D-010 | Zonas horarias, unidades, idioma y residencia de datos |

## 2. Preguntas A2 que pueden condicionar decisiones arquitectónicas

Las 10 preguntas A2 vigentes (las 9 originales más USR-07, derivada de D-019) quedaron así el 2026-12-05: EJE-09, REG-04, PLA-05, REG-06, GYM-04, EJE-06, USR-05, USR-07 y REL-03 **resueltas**, y SEG-05 **parcialmente resuelta**. PLA-12 (derivada de D-022) y PLA-04 (reclasificada desde Grupo B por D-027) fueron A2 y quedaron resueltas por D-029 y D-027. Ninguna impedía comenzar el diseño general. Para cada una se indica qué decisión condiciona y **antes de qué punto debe resolverse**; mientras tanto se puede avanzar con un **supuesto provisional** (marcado como tal, nunca como decisión).

| Pregunta | Decisión arquitectónica que condiciona | Resolver antes de… | Supuesto provisional para avanzar | Riesgo si no se resuelve a tiempo |
|---|---|---|---|---|
| **SEG-05** Retención, privacidad y cumplimiento (**parcialmente resuelta por D-014, complemento**) | Infraestructura cloud (regiones y residencia de datos), persistencia (borrado, retención), registro de auditoría | **Cerrar ADR de infraestructura cloud y de persistencia.** Faltan base legal, plazos, jurisdicciones, edad mínima y el efecto de eliminar la cuenta; la validación legal por jurisdicción es requisito previo al lanzamiento en cada mercado | Principios aprobados (RA-PRI-10): exportación, eliminación, aceptación registrada, parametrización por jurisdicción. Sin región única ni jurisdicción supuesta | Alto: una región o proveedor inadecuado puede ser costoso de revertir |
| ~~EJE-09~~ Lista y taxonomía de parámetros de prescripción | Estrategia de persistencia, validación y contratos de API | **Resuelta por D-007 (complemento).** Catálogo central ampliable, vocabulario común, magnitud y unidad por parámetro, validaciones de tipo y rango | Ya no se necesita supuesto provisional. El diseño debe admitir ampliar el catálogo sin invalidar datos (RA-INT-31) | Cerrado. Quedan OTR-02 y PLA-09 |
| ~~REG-04~~ Métricas de ejecución por tipo de ejercicio | Persistencia / modelo de datos | **Resuelta por D-003 (complemento).** Captura P0 de repeticiones, carga, duración y distancia; RPE, RIR, tempo y ritmo en P1; unidades conservadas por registro | Ya no se necesita supuesto provisional (RA-INT-32) | Cerrado. Queda OTR-02 |
| ~~PLA-05~~ Secuenciación entre bloques | Modelo conceptual de planificación y versionado | **Resuelta por D-004 (complemento).** Orden sugerido, sin solapamiento ni vigencias propias, sin transiciones automáticas; reordenar genera una versión integral | Ya no se necesita supuesto provisional (RA-INT-36) | Cerrado. Quedan PLA-09 y PLA-10 |
| ~~PLA-12~~ Borrador, publicación y visibilidad | Modelo conceptual de planificación, versiones y visibilidad del alumno | **Resuelta por D-029 (consolidación)**. Queda PLA-17 (planificación retirada) | El borrador es del profesor propietario; publicar es explícito; el alumno no ve ni título ni contenido antes de la fecha de inicio; modificar una publicada crea una versión en borrador; el profesor puede retirar | Bajo tras D-029; PLA-17 afecta los estados de la planificación |
| ~~PLA-04~~ Vigencia, servicio, fechas y renovación | Modelo conceptual (estado de la planificación y del servicio) y autorización de la ejecución | **Resuelta por D-027 (seis aclaraciones), D-028 y D-029** para el alcance del MVP. Lo comercial queda en COM-04, COM-08 y COM-09 (fuera del MVP) | Fechas de calendario inclusivas sin zona horaria; para iniciar una sesión («Iniciar entrenamiento») deben estar vigentes servicio y planificación; la sesión iniciada puede terminarse; la renovación es una acción explícita del profesor sin exigir pago | Bajo tras D-027; la fecha de referencia entre países sigue en OTR-07 |
| ~~REG-06~~ Series incompletas, omitidas | Modelo de ejecución y comparación prescrito/ejecutado | **Resuelta por D-003 (complemento).** Omitidos, sustituidos y parciales; estadísticas que cuentan solo lo registrado | Ya no se necesita supuesto provisional (RA-INT-33) | Cerrado. Quedan EJE-07 y EJE-08 |
| ~~GYM-04~~ Lugar en la ejecución | Modelo de ejecución | **Resuelta por D-005 (complemento).** El lugar se elige al iniciar, la ejecución lo conserva y el MVP solo informa incompatibilidades | Ya no se necesita supuesto provisional (RA-INT-34) | Cerrado. Queda GYM-06 |
| ~~REL-03~~ Finalización de vinculación | Modelo de autorización por relación y estados de la vinculación; retención posterior (REL-05) | **Resuelta por D-030.** Cierre unilateral e inmediato por cualquiera de las partes, con los efectos de RA-INT-37 | Ya no se necesita supuesto provisional | Cerrado. Quedan REL-05 y REL-04 |
| ~~USR-05~~ Políticas de cuenta | Diseño del módulo de identidad y gestión de sesiones | **Resuelta por D-001 (complemento).** Verificación, recuperación, límites progresivos, sesiones de acceso con expiración y segundo factor del administrador. Los valores siguen en VPD-15 | Ya no se necesita supuesto provisional (RA-SEG-19 a RA-SEG-21) | Cerrado. Quedan los valores (VPD-15) |
| ~~USR-07~~ Roles, cambio de contexto y combinaciones | Modelo de roles y contexto en identidad y autorización | **Resuelta por D-019 (complemento).** Activación explícita, selector de contexto, auto-vinculación rechazada y administrador exclusivo | Ya no se necesita supuesto provisional (RA-SEG-22) | Cerrado. Quedan USR-08 y USR-10 |
| ~~REL-06~~ Invitación a un correo que ya tiene cuenta | Flujo de invitación y vinculación (identidad, privacidad, autorización) | **Resuelta por D-020** (clasificada A2 por su impacto; ya no bloquea). Queda REL-07 (estados visibles y abuso) | Invitación a cualquier correo sin revelar si existe cuenta; vínculo solo tras aceptación explícita (D-020) | Bajo tras D-020; REL-07 afecta privacidad |
| ~~EJE-06~~ Autorización de sustituciones por el alumno | Reglas de autorización de la adaptación | **Resuelta por D-006 (complemento).** Sustitución directa solo entre alternativas del profesor; temporal en el MVP | Ya no se necesita supuesto provisional (RA-INT-35) | Cerrado. Quedan EJE-07, EJE-08 y MUL-03 |

### Otras preguntas (B y C) con efecto arquitectónico que conviene vigilar

| Pregunta | Decisión afectada | Cuándo resolver |
|---|---|---|
| MUL-02 Uso sin conexión (P2) | Frontend (estrategia web), sincronización | No bloquea el MVP; se documenta el impacto de agregarlo (RA-EVO-04) |
| REG-03 Auditoría y actividad | Seguridad, persistencia, logging | Durante el diseño de seguridad |
| USR-10 Información operativa y accesos excepcionales del administrador (D-021) | Modelo de autorización del rol administrativo, auditoría | Junto con G2 y el diseño de seguridad |
| PLA-13 Compartición por el profesor de su información de trabajo (D-022) | Aislamiento entre profesores, plantillas | Con el modelo conceptual y el diseño de seguridad |
| REG-07 Notas, observaciones y evaluaciones privadas (D-022) | Alcance, retención, privacidad | Antes de cerrar el modelo conceptual; con SEG-05 |
| REL-04, REL-05 Compartición selectiva y retención post-relación | Autorización, retención | Junto con REL-03 y SEG-05 |
| PLA-10 (restauración, eliminación y detalle del historial; qué versión queda publicada al volver a publicar). La unidad de versión quedó resuelta por D-023 y PLA-11 por D-027 | Modelo de versionado | Con el modelo conceptual |
| OTR-02 Unidades; OTR-01 Idiomas | Modelo de datos, frontend | Antes del modelo conceptual (unidades) |
| OTR-07 Fecha de calendario de una ejecución y fecha de referencia entre países (A-07, parcialmente decidida por D-024 y D-027). PLA-15 quedó resuelta por D-025 | Modelo conceptual de planificación y ejecución; vistas del profesor | Con el modelo conceptual (G1). Ya fijado: registro automático de la fecha, fechas de planificación de calendario inclusivas sin zona horaria, timestamps técnicos, sin agenda horaria ni restricciones por zona horaria. A-14 (fecha de ejecución de una sesión que cruza días) delimitada a ese criterio; no bloquea REG-05 |
| OTR-06 Monetización de la plataforma y OTR-08 Efectos del incumplimiento comercial del profesor frente a la plataforma (D-028) | Modelo de tenancy, retención de datos, continuidad del servicio al alumno | No condicionan el MVP. Se mantienen abiertas; el diseño no presupone ninguna modalidad de monetización (RA-EVO-08) |
| ~~PLA-16~~ Sesiones no ejecutadas y avance del alumno; ~~PLA-17~~ Planificación retirada | Modelo conceptual de ejecución, historial, supervisión y estados de la planificación | **Resueltas por D-027 (séptima aclaración) y D-029 (retiro y re-publicación).** Ya fijado: pendientes no se trasladan y el profesor las incorpora manualmente; el progreso distingue completadas, pendientes ejecutables y pendientes no ejecutables; retirar impide sesiones nuevas pero la iniciada puede terminarse; el profesor puede volver a publicar |
| ~~REG-05~~ Obligatoriedad y granularidad del registro | Modelo de ejecución (sesión activa única, inicio y fin explícitos, registro por serie) | **Resuelta por D-027 (séptima aclaración)**: «Iniciar entrenamiento» y «Finalizar entrenamiento» explícitos, sin cierre automático, una sesión activa por alumno, y finalización permitida con series incompletas (se conserva la diferencia entre series ejecutadas, parciales y sin registro; la ausencia de datos no es serie completada). Derivado en el modelo: REG-04 (métricas), REG-06 (omitidos y sustituidos) |
| OTR-04 Convivencia con el sistema actual | Despliegue y migración | Antes del diseño de despliegue |
| EJE-10, EJE-11 Propuestas y atributos de ejercicios | Módulo de catálogo | Con el modelo conceptual de catálogo |
| USR-04 Proveedores externos de autenticación | Autenticación | Se mantiene como opción abierta en las alternativas |

## 3. Áreas de diseño y comparación

Para cada área se producirá un documento de **alternativas** (sin seleccionar tecnologías concretas hasta su revisión) y, tras la aprobación, un **ADR**.

| # | Área | Preguntas de diseño | Criterios principales | Depende de |
|---|---|---|---|---|
| 0 | **Requisitos arquitectónicos y atributos de calidad** | ¿Qué requisitos no funcionales se derivan de D-001–D-018 (aislamiento, disponibilidad, latencia en gimnasio, privacidad, auditoría, multi-país)? | Trazabilidad a decisiones aprobadas | Entradas de §1 |
| 1 | **Estilo arquitectónico general** | ¿Una sola unidad desplegable modular o varias? ¿Cómo evolucionar hacia P1/P2? | Complejidad operativa de un equipo pequeño, coste, evolución | Área 0 |
| 2 | **Modelo conceptual de dominio y tenancy** | Entidades y relaciones del dominio aprobado; cómo se identifica y aísla el inquilino (base compartida, separadas, híbrida) | Aislamiento verificable (D-014), coste por profesor, operación | Área 0; EJE-09, REG-04, PLA-05, REG-06, GYM-04 |
| 3 | **Persistencia** | Relacional, documental o mixto; manejo de parámetros flexibles; historial de versiones; retención y borrado | Integridad de versiones (D-017, D-023: versión completa por modificación), flexibilidad (D-007), consultas de comparación y progreso | Área 2; SEG-05 |
| 4 | **Autenticación y autorización** | Identidad propia o delegada, con una única identidad por persona y varios roles (D-019); sesiones; autorización por relación y contexto en cada operación; accesos excepcionales de soporte | Principios 1–4 y 7 de D-014; USR-04 abierto | REL-03, USR-05, USR-07 |
| 5 | **Backend y API** | Estilo de interfaz del servicio; validación en servidor; contratos; minimización de respuestas | Principio 4 y 8 de D-014; consumo por web y futuro nativo | Áreas 1, 3, 4; EJE-06 |
| 6 | **Frontend** | Estrategia web responsive; enrutamiento y renderizado; PWA o no; captura rápida en gimnasio; evolución a nativo | Rendimiento en móvil, accesibilidad, un solo código para todos los perfiles (D-018) | Área 5 (MUL-02 es P2: se considera su evolución sin imponerla) |
| 7 | **Infraestructura cloud** | Modelo de nube; regiones y residencia de datos; servicios gestionados vs. autoadministrados; proveedor | Coste, cumplimiento, operación por un equipo pequeño | SEG-05; Áreas 1, 3 |
| 8 | **Despliegue y entornos** | Entornos, entrega continua, versionado de la aplicación, estrategia de migraciones y reversión | Fiabilidad, reversibilidad; coexistencia con el sistema de muestra (OTR-04) | Área 7 |
| 9 | **Escalabilidad y rendimiento** | Carga esperada del MVP, patrones de crecimiento, cuellos de botella (comparación prescrito/ejecutado, historial), caché | Lecciones de `analisis-rendimiento.md` (historia acumulada, relecturas completas) | Áreas 3, 5, 7 |
| 10 | **Seguridad y privacidad** | Mapeo de los 8 principios de D-014 a controles verificables; auditoría; gestión de secretos; protección de datos personales | Verificabilidad y trazabilidad; lecciones V1–V5 | Áreas 2–5, 7; REG-03 |
| 11 | **Estrategia de pruebas y calidad** | Qué se prueba en cada nivel; pruebas de aislamiento entre profesores; pruebas de autorización; datos de prueba anonimizados | Criterios de aceptación de `alcance-mvp.md` §9; privacidad (steering §5) | Todas las anteriores |
| 12 | **Observabilidad y operación** | Registro, métricas, alertas, soporte, respuesta a incidentes | D-014 §6; D-015 (accesos auditados) | Áreas 7, 10 |

> Observabilidad y operación se añade a las áreas solicitadas porque D-014 y D-015 imponen trazabilidad y auditoría de accesos excepcionales, y D-013 asigna la operación al proveedor.

## 4. Secuencia de trabajo propuesta

```mermaid
graph TD
    E0[Etapa 0: Requisitos y atributos de calidad] --> E1[Etapa 1: Estilo general + modelo conceptual y tenancy]
    E1 --> E2[Etapa 2: Persistencia + autenticación y autorización]
    E2 --> E3[Etapa 3: Backend/API + frontend]
    E1 --> E4[Etapa 4: Infraestructura cloud + despliegue + escalabilidad]
    E2 --> E5[Etapa 5: Seguridad y privacidad + observabilidad]
    E3 --> E6[Etapa 6: Estrategia de pruebas]
    E4 --> E6
    E5 --> E6
    E6 --> E7[Etapa 7: Consolidación de ADR y revisión final]
```

Puertas de decisión (gates) ligadas a las preguntas A2:

| Gate | Condición previa | Habilita |
|---|---|---|
| ~~G1~~ | EJE-09, REG-04, PLA-05, REG-06 y GYM-04 **resueltas** (D-007, D-003, D-004, D-005; 2026-12-05) | Habilita cerrar el modelo conceptual y el ADR de persistencia |
| ~~G2~~ | REL-03, USR-05 y USR-07 **resueltas** (D-030, D-001, D-019; 2026-12-05). REL-07, USR-08 y USR-10 siguen en Grupo B | Habilita cerrar el ADR de autenticación y autorización |
| **G3** | SEG-05 **parcialmente resuelta**: faltan base legal, plazos, jurisdicciones y edad mínima, con investigación legal para las jurisdicciones que resulten de los mercados iniciales (no se asumen países) | Cerrar los ADR de infraestructura cloud y de persistencia (retención) Por indicación del usuario se trabaja con la separación conceptual **G3a** (capacidades técnicas de privacidad: no declarado satisfecho) y **G3b** (cumplimiento legal, jurisdicciones y condiciones de producción: abierto). La separación quedó aprobada con PR-24 (D-032): **G3a** (desarrollo y demostración local): capacidad de desarrollar y demostrar el producto localmente con datos ficticios, incluidos los controles de privacidad, autenticación, autorización y aislamiento de ese entorno. **Por verificar**, no satisfecho. **G3b** (preparación para producción): condiciones adicionales previas a producción, incluidas las decisiones de infraestructura, operación, seguridad, privacidad y cumplimiento. **Abierto**, no satisfecho. |
| ~~G4~~ | EJE-06 **resuelta** (D-006; 2026-12-05) | Habilita especificar los contratos de API de la adaptación |
| ~~G5~~ | ~~MUL-02 resuelta~~ **Retirado:** MUL-02 es P2 (no bloquea el MVP); se documenta su impacto como requisito de evolución (RA-EVO-04) | — |
| **G6** | OTR-04 resuelta | Diseño de despliegue y migración |

Las etapas 0, 1 y la redacción de alternativas pueden comenzar de inmediato con los supuestos provisionales de §2.

## 5. Formato de entregables (propuesto)

Ubicación: `docs/arquitectura/`.

| Entregable | Contenido |
|---|---|
| `requisitos-arquitectonicos.md` | Requisitos no funcionales y atributos de calidad con trazabilidad a D-001–D-018 |
| `alternativas-<área>.md` | Alternativas, ventajas, desventajas, costes, riesgos, reversibilidad y recomendación marcada como tal |
| `modelo-conceptual.md` | Entidades, relaciones y reglas del dominio, en Markdown/Mermaid (documentación, no esquema ejecutable) |
| `adr/ADR-NNN-<tema>.md` | Decisión aprobada con fecha, contexto, alternativas y consecuencias (solo tras aprobación expresa) |
| `mapa-seguridad.md` | Correspondencia de los 8 principios de D-014 con controles verificables |

## 6. Riesgos de la fase

| Riesgo | Mitigación |
|---|---|
| Decidir tecnologías antes de resolver SEG-05 (residencia y retención de datos) | Gate G3 antes de cerrar infraestructura y persistencia. ADR-T02 aprobó solo el motor (PostgreSQL 18.x); retención, región y producción siguen en G3b |
| Sobre-diseñar para P1/P2 | Diseñar para P0; verificar solo que P1/P2 no queden bloqueados |
| Elegir un modelo de tenancy difícil de revertir | Tratarlo como decisión de primer nivel, con alternativas y análisis de reversibilidad |
| Esquema de prescripción demasiado rígido para D-007 | Mitigado por G1 resuelta (catálogo central ampliable, D-007); verificar en el ADR de persistencia |
| Fuga de datos del sistema de muestra a herramientas externas durante comparaciones | Usar solo información pública; nada del proyecto se transmite (steering §5) |

## 7. Próximos pasos propuestos

1. **Revisión y aprobación de este plan** (orden de etapas, áreas y gates).
2. **Etapa 0:** `requisitos-arquitectonicos.md` redactado (pendiente de tu revisión).
3. ~~Resolver las preguntas de los gates G1, G2 y G4~~ **Hecho el 2026-12-05** (EJE-09, REG-04, PLA-05, REG-06, GYM-04, REL-03, USR-05, USR-07 y EJE-06).
4. **Continuar SEG-05** (resuelta en parte): faltan la investigación legal por jurisdicción, los plazos de retención, la edad mínima y el efecto de eliminar la cuenta. Es la única A2 abierta y condiciona infraestructura y persistencia.
5. **Etapa 1:** las alternativas de estilo general y de tenancy se presentaron en la propuesta consolidada del 2026-12-05, y PR-01 y PR-02 quedaron aprobadas en D-031 (sin ADR).
6. La comparación tecnológica está en `comparacion-tecnologica-incremento-1.md`. Los ADR T01 a T06 y T10 fueron **aprobados el 2026-12-06** (`adr/README.md`, §10). La tercera ronda (T07, T08, T09 y T11) fue **aprobada el 2026-12-06**: son once ADR aprobados en total. T12 no está preparado (§11).
7. D-032 aprobó PR-20 a PR-24 (alcance del Incremento 1, valores provisionales y criterio de salida limitado). Siguen: los ADR restantes (T03, T05 a T12) y las decisiones complementarias de herramientas de construcción, criterios de aceptación, plan de pruebas y mapa de controles de D-014. Todo requiere autorización expresa.

Salvo los once ADR aprobados el 2026-12-06 (T01 a T11, excepto T12), no se redactarán más ADR ni se seleccionarán más tecnologías hasta que cada área tenga su documento de alternativas revisado por ti.

## 8. Estado de las áreas tras D-031 y los ADR aprobados
Once ADR aprobados el 2026-12-06 (T01 a T11, excepto T12; ver `adr/README.md`). El resto de lo aprobado es de principio y está en `decisiones-producto.md` (D-031, D-032).
| # | Área | Estado | Aprobado | Sigue abierto |
|---|---|---|---|---|
| 0 | Requisitos | Hecho | `requisitos-arquitectonicos.md` (123 requisitos) | Confirmar los derivados |
| 1 | Estilo general | Aprobado en principio | PR-01 monolito modular. ADR-T01 aprobado (2026-12-06): Java 25 LTS + Spring Boot 4.x | Distribución OpenJDK, versión menor y parche de Spring Boot. Maven 3.x con Maven Wrapper aprobado (versión exacta al crear el wrapper) |
| 2 | Dominio y tenancy | Aprobado en principio | PR-02, PR-04 | Detalle del Incremento 1 (propuesta) |
| 3 | Persistencia | Aprobado en principio | PR-05. ADR-T02 aprobado (2026-12-06): PostgreSQL 18.x | Versión menor y parche, esquema físico sin diseñar, acceso a datos y migraciones: ADR-T03 aprobado (JPA/Hibernate con SQL explícito y Flyway) |
| 4 | Autenticación y autorización | Aprobado en principio | PR-03, PR-09 a PR-12, valores iniciales provisionales (D-032 PR-22). ADR-T10 aprobado (2026-12-06): Spring Security con sesiones en servidor | Intervalos del retardo, Argon2id, lista local de contraseñas, dos detalles de la opción A de invitaciones, sesiones administrativas, segundo factor |
| 5 | Backend y API | Aprobado en principio | PR-06, PR-07. ADR-T01 aprobado (2026-12-06) | ADR-T06 aprobado (2026-12-06): REST con JSON, errores estándar y OpenAPI. Pendiente: catálogo de endpoints y verificaciones técnicas |
| 6 | Frontend | Aprobado en principio | PR-08. ADR-T04 aprobado (2026-12-06): Angular 22.x, TypeScript y Node.js 24 LTS | ADR-T05 aprobado (2026-12-06): Angular Material y CDK con tema propio. Pendiente: identidad de marca, versión menor y parche de Angular. npm 11.x y Node 24 LTS fijado aprobados (decisión complementaria) |
| 7 | Infraestructura cloud | Postergada | PR-15 | Proveedores y producción (G3b) |
| 8 | Despliegue y entornos | Parcial | PR-16 a PR-19. Correo probable en local sin proveedor externo (D-032 PR-23). ADR-T07 y ADR-T08 aprobados (2026-12-06) | Producto de proxy y herramienta de la autoridad local, CI/CD (diferido), proveedor de correo (G3b) |
| 9 | Escalabilidad y rendimiento | Diferida | — | Antes de la ejecución de entrenamientos |
| 10 | Seguridad y privacidad | Parcial | PR-12 a PR-14, auditoría mínima (D-032 PR-21). ADR-T11 aprobado (2026-12-06) | Mapa de controles de D-014 para el incremento, G3a por verificar, G3b |
| 11 | Pruebas | Parcial | PR-14. ADR-T09 aprobado (2026-12-06) | Plan de pruebas del incremento |
| 12 | Observabilidad y operación | Diferida | — | Antes de producción |
**PR-20 a PR-24:** aprobadas por D-032. Los criterios de aceptación siguen como propuesta (CA-01 a CA-24 en `criterios-aceptacion-incremento-1.md`) hasta su aprobación expresa.
**Gobernanza:** `00-project-governance.md` se actualizó para reflejar el criterio de salida limitado al Incremento 1 y la posibilidad de una fase de implementación acotada, siempre sujeta a autorización expresa. La fase vigente sigue siendo ARCHITECTURE DESIGN.

## 9. Criterio de salida aprobado, limitado al Incremento 1 (D-032, PR-24)
**Definiciones de gates.** **G3a — Desarrollo y demostración local:** capacidad de desarrollar y demostrar App Fitness 2.0 localmente, con datos ficticios, incluidos los controles de privacidad, autenticación, autorización y aislamiento necesarios para ese entorno. Por verificar. **G3b — Preparación para producción:** conjunto de condiciones adicionales previas a producción, incluidas las decisiones de infraestructura, operación, seguridad, privacidad y cumplimiento que correspondan. Abierto y no satisfecho.

La aprobación del criterio no autoriza a programar ni cambia la fase. El usuario autorizará expresamente el cierre de arquitectura, el cambio de fase y el inicio de la implementación.
| # | Condición | Estado |
|---|---|---|
| 1 | Alcance y criterios de aceptación documentados y aprobados | Alcance aprobado (PR-23). **CA-01 a CA-24 propuestos** (`criterios-aceptacion-incremento-1.md`), pendientes de aprobación |
| 2 | Tecnologías seleccionadas y ADR aprobados expresamente | Casi cumplida. Once ADR **aprobados el 2026-12-06** (T01 a T11, excepto T12) y las decisiones complementarias de construcción. Selecciones de detalle **recomendadas, sin aprobar** (`selecciones-tecnicas-incremento-1.md`): Temurin 25, Spring Boot 4.2.x, Angular 22.3.x, Caddy, Thymeleaf, gitleaks y OSV-Scanner |
| 3 | Requisitos de D-014 traducidos a controles y verificaciones para el incremento | **Propuesto** (`mapa-controles-d014-incremento-1.md`), pendiente de aprobación |
| 4 | Plan de pruebas aprobado | **Propuesto** (`plan-pruebas-incremento-1.md`), pendiente de aprobación. ADR-T09 define la estrategia |
| 5 | G3a verificado (desarrollo y demostración local con datos ficticios, con sus controles de privacidad, autenticación, autorización y aislamiento) | **Verificado solo documentalmente, con brechas** (`cierre-arquitectura-incremento-1.md` §2). No declarado satisfecho: sin código, sin pruebas ejecutadas y con Docker detenido |
| 6 | G3b documentado como condición previa a producción (infraestructura, operación, seguridad, privacidad y cumplimiento) | Documentado en D-031, D-032 y SEG-05. Abierto. No se considera satisfecho |
| 7 | Riesgos y áreas diferidas identificados y revisados | **Matriz propuesta** (23 riesgos, `cierre-arquitectura-incremento-1.md` §3), pendiente de tu revisión |
| 8 | Autorización expresa del usuario para iniciar la implementación | No otorgada |
**Áreas diferidas:** escalabilidad y rendimiento avanzados; observabilidad y operación de producción; infraestructura y despliegue de producción; CI/CD; seguridad administrativa avanzada; USR-08 y USR-10; políticas de retención y eliminación; proveedores externos.
## 10. ADR aprobados
Índice vigente: `adr/README.md`. La aprobación de un ADR no autoriza por sí misma la implementación.
| ADR | Título | Archivo | Estado |
|---|---|---|---|
| ADR-T01 | Backend: Java 25 LTS y Spring Boot 4.x | `adr/ADR-T01-backend.md` | **Aprobado (2026-12-06)** |
| ADR-T02 | Base de datos: PostgreSQL 18.x | `adr/ADR-T02-base-de-datos.md` | **Aprobado (2026-12-06)** |
| ADR-T03 | Acceso a datos y migraciones | `adr/ADR-T03-acceso-a-datos-y-migraciones.md` | **Aprobado (2026-12-06)** |
| ADR-T04 | Frontend: Angular 22.x, TypeScript y Node.js 24 LTS | `adr/ADR-T04-frontend.md` | **Aprobado (2026-12-06)** |
| ADR-T05 | Sistema visual | `adr/ADR-T05-sistema-visual.md` | **Aprobado (2026-12-06)** |
| ADR-T06 | Contratos API | `adr/ADR-T06-contratos-api.md` | **Aprobado (2026-12-06)** |
| ADR-T10 | Identidad y sesiones | `adr/ADR-T10-identidad-y-sesiones.md` | **Aprobado (2026-12-06)** |
| ADR-T07 | Entorno y ejecución local | `adr/ADR-T07-entorno-local.md` | **Aprobado (2026-12-06)** |
| ADR-T08 | Correo transaccional | `adr/ADR-T08-correo-transaccional.md` | **Aprobado (2026-12-06)** |
| ADR-T09 | Estrategia de pruebas | `adr/ADR-T09-estrategia-de-pruebas.md` | **Aprobado (2026-12-06)** |
| ADR-T11 | Secretos y configuración | `adr/ADR-T11-secretos-y-configuracion.md` | **Aprobado (2026-12-06)** |
**No preparado:** ADR-T12 (política de versiones). No es imprescindible para comenzar (§11.2). Los elementos aprobados en T07, T08, T09 y T11 (Docker Compose mixto, HTTPS local, Mailpit, Testcontainers y demás) conservan los pendientes que cada ADR declara.
**Decisiones complementarias aprobadas** (no asignadas a ADR-T12): ver §11.1.
**Entorno verificado (2026-12-06, sin instalar nada):** Node.js v24.23.0 y npm v11.21.3, administrados con nvm. nvm mantiene Node 22 como alias predeterminado: hay que seleccionar Node 24 al trabajar en el proyecto. Docker Desktop y su línea de comandos (29.2.1) están presentes. MacBook con procesador ARM y 24 GB de memoria. No hay un JDK utilizable, Maven, Gradle, herramienta de certificados locales ni proxy inverso. No se instala ni se actualiza nada hasta autorizar la implementación.

## 11. Decisiones complementarias de construcción y bloqueos del inicio
### 11.1 Herramientas de construcción: decisiones aprobadas el 2026-12-06
Aprobadas expresamente por el usuario. **No corresponden a ADR-T12.** No se instalaron herramientas ni se crearon wrappers o archivos de proyecto: eso ocurre al crear el esqueleto, cuando se autorice la implementación.
| Decisión | Aprobado | Motivo registrado | Detalle pendiente |
|---|---|---|---|
| Construcción del backend | **Maven 3.x con Maven Wrapper** | Spring Boot 4.2 lo soporta explícitamente (3.6.3 o superior) y su proyecto padre alinea las versiones gestionadas (verificado). El wrapper evita instalar Maven, que hoy no está. Maven 4 solo figura como candidata (4.0.0-rc-7) | Versión exacta de Maven 3.x al crear el wrapper |
| Gestor de paquetes del frontend | **npm 11.x** | Ya instalado (11.21.3) y predeterminado de Angular. `npm ci` y `npm audit` sin herramientas nuevas | Versión exacta al crear el esqueleto |
| Entorno de Node.js | **Node.js 24 LTS fijado para el proyecto** | Angular 22 lo admite y nvm mantiene Node 22 como alias predeterminado | Cómo se fija (archivo de versión para nvm y restricción de motor en el manifiesto): se implementa en el esqueleto |
Alternativas no elegidas: Gradle (9.9.3 vigente) y pnpm (12.26.0).
### 11.2 ADR-T12 y control de versiones de herramientas
**No es imprescindible para comenzar y se deja pendiente.** Al crear el esqueleto las versiones quedan fijadas por el BOM de Spring Boot (proyecto padre de Maven), el archivo de bloqueo de npm y las versiones de Java y Node elegidas. La política de actualización periódica puede aprobarse durante el Incremento 1.
### 11.3 Qué falta realmente para cerrar ARCHITECTURE DESIGN del Incremento 1
**Actualización 2026-12-06:** los documentos de cierre están preparados como propuesta: `criterios-aceptacion-incremento-1.md`, `mapa-controles-d014-incremento-1.md`, `plan-pruebas-incremento-1.md`, `selecciones-tecnicas-incremento-1.md` y `cierre-arquitectura-incremento-1.md` (G3a, riesgos y lo que falta para autorizar). Lo que sigue es la lista original; lo pendiente ahora es **aprobarlos** y tu autorización expresa (condición 8).
**Condiciones de D-032 (PR-24) aún pendientes:**
- **Condición 1:** aprobar los criterios de aceptación CA-01 a CA-24 (consolidan CA-01 a CA-16).
- **Condición 2:** casi cumplida. Quedan selecciones de detalle: distribución OpenJDK y versiones menores y parches, producto de proxy y herramienta de la autoridad local, motor de plantillas y herramientas de escaneo de secretos y dependencias.
- **Condición 3:** mapa de controles de D-014 para el incremento.
- **Condición 4:** plan de pruebas del incremento aprobado.
- **Condición 5:** verificar G3a (contrastar el diseño con los controles de privacidad, autenticación, autorización y aislamiento del entorno local).
- **Condición 7:** revisión de riesgos.
- **Condición 8:** tu autorización expresa, con la actualización de la gobernanza que corresponda.

**Comprobaciones previas al esqueleto:** que el servicio de contenedores arranque y la licencia de Docker Desktop, y la instalación de la distribución OpenJDK elegida (no se instala nada hasta autorizar).
**No bloquean el esqueleto; se resuelven antes de la función que los necesita:** intervalos del retardo progresivo, parámetros de Argon2id, lista local de contraseñas, comprobación de la duración absoluta de sesión y los dos detalles de la opción A de invitaciones (ADR-T10); identidad de marca (ADR-T05); verificación del mapeo JSONB con Jackson 3 (antes del Incremento 2); catálogo de endpoints y códigos de error (ADR-T06).
