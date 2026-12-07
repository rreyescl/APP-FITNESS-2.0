# Alcance del MVP — App Fitness 2.0

> Fase: DISCOVERY AND SYSTEM ANALYSIS.
> Base: decisiones D-001 a D-012. **La clasificación P0/P1/P2 de la revisión 2 de este documento fue formalmente aprobada por el usuario (decisión D-012, 2026-12-05) y constituye la línea base funcional del MVP.** Toda modificación futura deberá documentarse, justificarse y ser trazable.
> No contiene arquitectura, tecnologías ni modelo de datos (restricción de fase).
> Revisión 2 (2026-12-05, aprobada por D-012): incorpora los ajustes sobre comparación básica (P0), progresión manual (P0), seguridad base (P0), adaptación al equipamiento (P0) y compartición selectiva (P1).

## 1. Objetivo del MVP

Permitir que un **profesor independiente** gestione a sus alumnos de manera remota —cree planificaciones, las supervise y vea su ejecución— y que sus **alumnos** consulten sus planificaciones, ejecuten los entrenamientos y registren sus resultados reales, en el marco del enfoque deportivo aprobado en D-011 (gestión comercial excluida).

## 2. Público objetivo y escenario principal (D-010)

- Profesor independiente, sin pertenencia a gimnasio u organización; alumno independiente, en otro lugar, ciudad o país.
- Escenario de referencia: profesor en Chile, alumno en España que entrena en un gimnasio de Madrid; el profesor planifica remotamente considerando el equipamiento disponible en el lugar del alumno.
- Sin integraciones con gimnasios para las funcionalidades principales.

## 3. Problema principal que el MVP busca resolver

Un profesor remoto no puede hoy entregar, adaptar ni supervisar planificaciones estructuradas a alumnos que entrenan en lugares con equipamiento distinto y desconocido, ni observar qué ejecutaron realmente. El MVP resuelve el ciclo **prescribir → adaptar → ejecutar → registrar → comparar → supervisar** con datos estructurados, reemplazando el flujo artesanal de planillas observado en el sistema de muestra (texto libre, marcas booleanas, adaptación 100% manual, sin visibilidad de la ejecución).

## 4. Flujo completo profesor–alumno que el MVP debe permitir

```mermaid
sequenceDiagram
    participant P as Profesor (Chile)
    participant A as Alumno (Madrid)
    P->>A: Invitación por correo (D-001)
    A->>A: Crea su cuenta; acepta la vinculación (D-001/D-002)
    A->>A: Registra lugar(es) de entrenamiento + inventario (D-005)
    P->>P: Consulta los lugares e inventarios del alumno
    P->>P: Crea bloque: semanas, sesiones; prescripciones flexibles, distintas por semana (D-004/D-007)
    P->>P: Considera el equipamiento disponible; define alternativas donde corresponde (D-006)
    P->>A: Entrega/activa la planificación (acceso por vinculación vigente)
    A->>A: Selecciona el lugar donde hará la sesión (D-005)
    A->>A: Ve incompatibilidades y alternativas del profesor; elige (D-006)
    A->>A: Ejecuta y registra resultados reales por ejercicio/serie (D-003)
    P->>P: Consulta ejecución, comparación prescrito vs. ejecutado e historial
    P->>P: Ajusta el bloque o crea el siguiente (progresión manual por semana)
```

## 5–6. Catálogo de funcionalidades y clasificación propuesta (P0/P1/P2)

**P0 — indispensable para el objetivo del MVP** *(13 funcionalidades, aprobadas por D-012)*

| # | Funcionalidad | Decisiones base |
|---|---|---|
| 1 | Cuentas: registro libre de profesor, invitación de alumno por correo, aceptación, login y recuperación básica | D-001 |
| 2 | Perfiles mínimos de profesor y alumno | D-001 |
| 3 | Vinculación profesor–alumno: invitación, aceptación, finalización básica (detalle en REL-03) | D-001, D-002 |
| 4 | Lugares de entrenamiento del alumno con inventario por catálogo estándar (checkboxes) y campo adicional | D-005 |
| 5 | Catálogo de ejercicios base (global, curado por plataforma) con tutoriales de video | Antecedente `EJERCICIOS.xlsx`, EJE-02 |
| 6 | Creación de planificaciones: bloques de duración flexible, semanas, sesiones | D-004 |
| 7 | Prescripciones flexibles por ejercicio (D-007), con **definición manual de prescripciones distintas entre semanas** dentro de un bloque | D-004, D-007 |
| 8 | **Adaptación al equipamiento, forma manual:** el profesor consulta lugares e inventarios del alumno, los considera al diseñar/adaptar, define alternativas por ejercicio y el alumno puede seleccionarlas, con trazabilidad prescrito→alternativo→ejecutado | D-005, D-006 |
| 9 | Consulta del plan por el alumno (solo sus profesores vinculados) | D-002, D-004 |
| 10 | Registro de ejecución por ejercicio y serie, con divergencia planificación–ejecución | D-003 |
| 11 | Historial de entrenamientos del alumno (personal, independiente de relaciones) | D-001, D-003 |
| 12 | **Supervisión básica del profesor:** vista de la ejecución de sus alumnos y **comparación básica entre lo prescrito y lo ejecutado** (por serie y por ejercicio) | D-003, REG-02 |
| 13 | **Seguridad y aislamiento base:** autenticación individual; control de acceso por relación profesor–alumno en cada operación; aislamiento de información entre profesores; permisos básicos para alumnos vinculados a varios profesores (cada profesor ve solo lo suyo); validación server-side; minimización de respuestas | D-001, D-002, D-009, SEG-07 |

**P1 — importante, después del primer incremento** *(10 funcionalidades, aprobadas por D-012)*

| # | Funcionalidad | Decisiones/preguntas base |
|---|---|---|
| 14 | Sugerencias automáticas de ejercicios alternativos y recomendaciones inteligentes (motor por grupos musculares, patrón, equipamiento) | D-006, EJE-04, EJE-07 |
| 15 | Cálculos automáticos: RM estimada, %RM, cargas derivadas | RM-01, RM-02, RM-05 |
| 16 | **Motores de progresión automáticos:** cálculo de progresiones entre semanas, automatización, semanas de descarga calculadas (la progresión manual ya es P0) | PLA-03, PLA-09 |
| 17 | **Análisis avanzado:** gráficos, estadísticas, tendencias y evolución (sobre la comparación básica del P0) | D-003 |
| 18 | Marcas personales (derivadas de la ejecución) | RM-03 |
| 19 | Plantillas y reutilización/duplicación de bloques | PLA-02 |
| 20 | **Compartición selectiva de información histórica entre profesores** (autorizaciones explícitas del alumno) | D-002, REL-04 |
| 21 | Registro de causa de sustitución y sustituciones temporales/permanentes con notificación al profesor | EJE-06, EJE-08 |
| 22 | Notificaciones básicas (nuevo plan disponible, plan finalizado) | MUL-03 |
| 23 | Captura de RPE/RIR en prescripción y ejecución (parámetros de D-007 contemplados en la evolución; no obligatorios en el primer incremento) | D-007, RM-04, REG-04 |

**P2 — evolución futura** *(9 funcionalidades, aprobadas por D-012)*

| # | Funcionalidad | Base |
|---|---|---|
| 24 | Gestión comercial y financiera completa (servicios, precios, cobros, pagos, ingresos) — etapa posterior | D-008 (principio), D-011 (exclusión) |
| 25 | Procesamiento de pagos en plataforma (pasarelas) | `definicion-producto.md` §6 |
| 26 | Organizaciones, gimnasios como entidades, administradores de organización | D-010, OTR-05 |
| 27 | Atributos avanzados de equipamiento (cantidades, marcas, capacidades) | GYM-07 |
| 28 | Disponibilidad temporal del equipamiento | GYM-08 |
| 29 | Multi-idioma y localización avanzada | OTR-01 |
| 30 | Uso sin conexión / app instalable offline | MUL-02 |
| 31 | Vista consolidada comercial del alumno | REL-02 |
| 32 | Cadenas de alternativas (alternativa de alternativa) | EJE-08 |

### Notas de la revisión 2

- **Comparación:** la supervisión básica (qué se prescribió vs. qué se ejecutó, por serie y ejercicio) es P0 (#12); gráficos, estadísticas y tendencias son P1 (#17).
- **Progresiones:** el profesor puede diseñar **manualmente** una progresión semanal desde el MVP (#7, parámetros distintos por semana, D-007); los motores automáticos son P1 (#16).
- **Seguridad:** ningún requisito fundamental de autorización, aislamiento o privacidad (D-002/D-009) baja a P1; la compartición selectiva de histórico entre profesores es P1 (#20) porque es una capacidad adicional, no un prerrequisito del aislamiento.
- **Adaptación:** la consulta de inventarios y la consideración manual del equipamiento son P0 (#8); las sugerencias automáticas son P1 (#14).
- D-007 (prescripción flexible) íntegra en P0; RM/%RM/cargas derivadas permanecen en P1; RPE/RIR evolucionan sin obligación de implementarse en el primer incremento.

### Propuesta pendiente: D-036 (marcas de fuerza y prescripción porcentual) — **no aprobada, no modifica la línea base**

> Registrada el 2026-12-06. Las tablas P0/P1/P2 anteriores siguen siendo la línea base de D-012 hasta que el desarrollador apruebe o rechace esta propuesta.

**Relación con las funcionalidades aprobadas:**
- **P1 #15** (RM estimada, %RM, cargas derivadas): D-036 cubre solo la carga por %RM sobre un 1RM **manual**. La RM estimada sigue en #15.
- **P1 #18** (marcas personales derivadas de la ejecución): D-036 define marcas **manuales**. Las derivadas siguen en #18.
- **Depende de** P0 #5 (catálogo, con compatibilidad explícita), #6–#7 (planificación y prescripción), #9 (consulta del alumno), #13 (seguridad) y del versionado (D-017, D-023). **No depende** del registro de ejecución (#10).

**Clasificación propuesta: P1, como funcionalidad nueva #33** (P1 pasaría de 10 a 11). Justificación:
- No es indispensable para el ciclo del MVP: el profesor ya puede prescribir la carga en kg (D-007), y la nota de la revisión 2 deja «RM/%RM/cargas derivadas» en P1.
- Al no depender de la ejecución, puede ser la **primera funcionalidad P1** en implementarse, cuando se autorice un incremento que la incluya.
- No forma parte del Incremento 1 (PR-23 excluye funcionalidades deportivas).

**Alternativas:** (a) incluirla en P0, lo que amplía la línea base de D-012 y exige su aprobación expresa; (b) tratarla como parte de #15 sin crear #33, lo que mezcla marcas manuales con cálculos estimados.

**Preguntas previas:** RM-06 y RM-07 quedaron resueltas en la actualización de D-036 (2026-12-06). La clasificación sigue pendiente de aprobación.

## 7. Funcionalidades expresamente fuera del MVP

- Todo el bloque comercial/financiero de D-011 §2 (servicios, precios, vigencias comerciales, cobros, pagos, historial financiero, reportes de ingresos).
- Procesamiento de pagos y pasarelas.
- Organizaciones, gimnasios como entidades, administradores (OTR-05).
- Integraciones con gimnasios.
- Multi-idioma y conversión de monedas con reportes.
- Motores automáticos de progresión, sugerencias inteligentes y análisis avanzado (P1, primer post-incremento).
- Offline completo, disponibilidad temporal de equipamiento, cadenas de alternativas.

## 8. Dependencias entre funcionalidades

```mermaid
graph LR
    cuentas[Cuentas D-001] --> vinculacion[Vinculación D-002]
    vinculacion --> plan[Planificación D-004/D-007]
    plan --> consulta[Consulta del alumno]
    lugares[Lugares+inventario D-005] --> adapt[Adaptación manual D-006]
    catalogo[Catálogo de ejercicios EJE-02] --> plan
    catalogo --> adapt
    adapt --> ejecucion[Ejecución D-003]
    consulta --> ejecucion
    ejecucion --> historial[Historial]
    ejecucion --> comparacion[Comparación básica P0]
    comparacion --> analisis[Análisis avanzado P1]
    ejecucion --> rm[RM y %RM P1]
    rm --> motor[Motor de progresión P1]
    lugares --> sugerencias[Sugerencias automáticas P1]
    catalogo --> sugerencias
    cuentas --> seguridad[Seguridad por operación P0]
    vinculacion --> seguridad
    ejecucion --> seguridad
```

Reglas clave:

- Sin catálogo de ejercicios (#5) no hay prescripción ni alternativas: prerrequisito del núcleo.
- La adaptación manual (#8) requiere lugares+inventario (#4); las sugerencias automáticas (#14) requieren además EJE-04 (requisitos de equipamiento por ejercicio) y EJE-07 (equivalencias): de ahí su P1.
- El registro de ejecución (#10) es prerrequisito de historial, comparación, supervisión, RM y análisis.
- La comparación básica (#12) requiere ejecución y prescripción estructurada; el análisis avanzado (#17) requiere la comparación básica.
- La progresión manual (#7) solo requiere el editor de bloques; el motor automático (#16) requiere además RM (%RM) y las reglas de PLA-03/PLA-09.
- La seguridad (#13) atraviesa todo: no es un módulo, es una propiedad de cada operación.

## 9. Criterios de aceptación generales (MVP "realmente operativo")

1. **E2E del escenario de referencia:** un profesor (Chile) se registra, invita por correo a un alumno (España), el alumno crea su cuenta, acepta, registra un lugar con inventario, el profesor consulta ese inventario, crea un bloque de al menos 2 semanas con sesiones y **prescripciones distintas entre semanas**, define al menos una alternativa de ejercicio por equipamiento, el alumno consulta el plan, selecciona lugar, registra una ejecución con divergencia real (p. ej. 10/10/8), sustituye un ejercicio usando la alternativa del profesor, y el profesor ve la ejecución, **la comparación prescrito vs. ejecutado por serie**, la sustitución y el historial.
2. **Aislamiento verificado:** ningún profesor puede ver datos de alumnos no vinculados; ningún alumno ve planificaciones de profesores no vinculados; un alumno con dos profesores no genera fuga de información de uno hacia el otro; las respuestas al cliente no exponen identificadores internos.
3. **Autorización en servidor:** toda operación sensible valida sesión, identidad y pertenencia (SEG-07).
4. **Integridad del ciclo:** la ejecución registrada no modifica la prescripción original; la sustitución conserva la tríada prescrito→seleccionado→ejecutado; la comparación básica es visible para el profesor sin cálculos de RM.
5. **Persistencia de historial:** el alumno conserva su historial al finalizar una vinculación.
6. **Volumen mínimo:** el flujo completo funciona para varios alumnos simultáneos de un profesor con lugares distintos.
7. Sin componente comercial: ninguna pantalla, estado ni flujo de pago/servicio en el producto.

## 10. Preguntas pendientes que afectan el alcance

**Bloquean o condicionan directamente el MVP (resolver antes de arquitectura):**

| Pregunta | Por qué condiciona |
|---|---|
| USR-02 | Self-service del alumno: define qué gestiona el alumno (lugares, perfil) sin el profesor |
| USR-05 | Políticas de cuenta/recuperación: prerrequisito de P0-1 |
| REL-03 | Finalización de vinculación: prerrequisito de P0-3 (y del criterio 5) |
| GYM-04 | Selección de lugar por sesión y su registro en la ejecución (P0-8/10) |
| GYM-06 | Administración del inventario (quién lo modifica y cuándo) (P0-4) |
| EJE-02 | Estructura y gobernanza del catálogo de ejercicios: prerrequisito de P0-5 |
| EJE-04 | Requisitos de equipamiento por ejercicio: base de la incompatibilidad mostrada al alumno (P0-8) |
| EJE-06 | Autorización de sustitución por el alumno: define el flujo P0-8 |
| EJE-09 | Taxonomía de parámetros de prescripción: prerrequisito de P0-7 |
| PLA-05, PLA-06 | Relación entre bloques y edición en ejecución: prerrequisito de P0-6 |
| PLA-02 | Reutilización mínima de bloques (si baja a P0) |
| REG-02 | Alcance de la vista del profesor y de la comparación básica (P0-12) |
| REG-04 | Métricas registrables por tipo de ejercicio (P0-10) |
| REG-05 | Obligatoriedad y registro retroactivo (P0-10) |
| SEG-07 | Requisitos de seguridad verificables: prerrequisito de P0-13 |
| SEG-05 | Retención/privacidad de datos personales: condición de diseño |
| ~~MUL-01~~ | **Resuelta por D-018:** aplicación web responsive; alumno mobile-first, profesor y administrador desktop-first |
| OTR-02 | Unidades de carga (kg/lb): afecta registro y prescripción |
| OTR-04 | Convivencia con el sistema actual durante el MVP |

> Nota revisión 2: RM-01/RM-02/RM-05 salen de la lista bloqueante del MVP (los cálculos son P1); condicionan el primer post-incremento. REG-06 (series incompletas) condiciona la forma de la comparación básica y la ejecución: se agrega a las condicionantes directas.

| Pregunta | Por qué condiciona |
|---|---|
| REG-06 | Representación de series incompletas/omitidos: afecta el registro y la comparación básica (P0-10/12) |

**Pueden esperar (post-MVP o paralelas):** todo el bloque COM-02..09 y REL-02 (etapa comercial), OTR-01 (idiomas), OTR-05 (organizaciones), GYM-07/GYM-08 (atributos avanzados), EJE-07/EJE-08 (motor de sugerencias y cadenas, P1), RM-01, RM-02, RM-03, RM-04, RM-05 (P1), PLA-03, PLA-08, PLA-09 (motores, P1), MUL-02/MUL-03, LEG-01..05 (migración, cerca del corte), SEG-02..04/SEG-06 (riesgo del sistema de muestra), OTR-03 (modelo de negocio).

## Trazabilidad

D-001 (cuentas) → D-002 (relaciones) → D-003 (ejecución) → D-004 (bloques) → D-005 (equipamiento) → D-006 (sustitución) → D-007 (prescripción) → D-008 (principio comercial, post-MVP) → D-009 (GAS fuera) → D-010 (público) → D-011 (enfoque deportivo). La evolución post-MVP (comercial, organizaciones, pagos, motores automáticos) no contradice ninguna decisión: D-008 y D-010 quedan como principios vigentes para el producto completo.
