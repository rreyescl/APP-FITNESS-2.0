# Definición Inicial de Producto — App Fitness 2.0

> Fase: DISCOVERY AND SYSTEM ANALYSIS.
> Documento de definición funcional. No contiene decisiones tecnológicas ni de arquitectura (restricción de fase, `00-project-governance.md` §8).

## 0. Principio rector

**App Fitness 2.0 NO es una migración ni una réplica del sistema actual.**

El sistema existente (Google Apps Script + Google Sheets, analizado en `analisis-backend.md`, `analisis-frontend.md` y `flujos-funcionales.md`) es únicamente una **referencia funcional**: fuente de reglas de negocio verificadas, limitaciones observadas y oportunidades de mejora. Ninguna restricción técnica del sistema actual condiciona el diseño del nuevo producto.

## 1. Visión del producto

Plataforma de entrenamiento físico que conecta **profesores y alumnos** para:

- Gestionar planificaciones de entrenamiento.
- Ejecutar y registrar entrenamientos.
- Hacer seguimiento y análisis de la evolución del rendimiento físico.
- Administrar la actividad profesional del profesor: vigencias de servicios, cobros e ingresos.

La relación profesor–alumno es **independiente de la ubicación geográfica y de la pertenencia a un gimnasio**.

**Escenario de referencia:**
- Un profesor reside en Chile.
- Su alumno reside en España y entrena en un gimnasio de Madrid.
- El profesor diseña y supervisa la planificación remotamente, considerando el equipamiento disponible en el gimnasio de Madrid.

Esto implica que el modelo de datos no puede asumir una organización común entre profesor y alumno.

## 2. Perfiles y relaciones

> **Alcance del MVP (decisión D-010):** la primera versión se orienta a **profesores independientes que gestionan alumnos de manera remota**. Profesor y alumno usan la plataforma sin pertenecer a gimnasio u organización alguna, y las funcionalidades principales no dependen de integraciones con gimnasios. Los perfiles "gimnasio/centro como entidad de plataforma" y "administrador de organización" quedan **fuera del alcance inicial** (evolución futura registrada como pregunta de roadmap). Escenario de referencia: profesor independiente en Chile, alumno en España entrenando en un gimnasio de Madrid, planificación supervisada remotamente considerando el equipamiento del lugar.

> **Perfiles principales (decisión D-015):** el producto contempla tres perfiles. El **administrador de plataforma** gestiona cuentas, mantenedores, el catálogo oficial de ejercicios, categorías, grupos musculares, equipamiento y configuraciones generales; el **profesor** administra sus alumnos, planificaciones y ejercicios personalizados; el **alumno** consulta planificaciones, registra entrenamientos y administra sus datos personales, lugares y equipamiento. Tener permisos administrativos **no concede acceso automático** al contenido privado de planificaciones e historiales; los accesos excepcionales deben estar justificados y auditados. Podrán incorporarse niveles administrativos especializados en el futuro (no obligatorios en el MVP).

| Perfil | Rol conceptual | Alcance |
|---|---|---|
| Administrador de plataforma | Administración global: cuentas, mantenedores, catálogo oficial de ejercicios, categorías, grupos musculares, equipamiento, configuraciones generales; sin acceso automático a contenido privado (D-015) | **MVP** (niveles especializados: evolución) |
| Profesor independiente | Diseña, entrega y supervisa planificaciones; administra sus alumnos y ejercicios personalizados; propone ejercicios al catálogo oficial. *Gestión de servicios, precios, cobros e ingresos: etapa posterior (D-011)* | **MVP** |
| Alumno independiente | Consulta y ejecuta planificaciones; registra su actividad; administra datos personales, lugares y equipamiento; consulta su historial y evolución | **MVP** |
| Gimnasio / centro deportivo | Lugar de entrenamiento con inventario de equipamiento propio (dato del alumno, sin perfil ni visibilidad de plataforma) | MVP como dato (D-005); entidad propia: roadmap (OTR-05) |
| Administrador de organización | Gestión de gimnasios/centros con múltiples profesores | Fuera del MVP (OTR-05) |

### Reglas de relación (nivel producto)

1. Un profesor puede trabajar con alumnos de **distintos gimnasios y países**; no es obligatorio que profesor y alumno pertenezcan a la misma organización.
2. Un alumno puede trabajar con **más de un profesor** simultáneamente. Las reglas de coexistencia (visibilidad de datos, prioridad de planificación, gestión de conflictos) quedan pendientes de definición.

### Preguntas abiertas de perfiles

- ~~¿Qué ve exactamente cada profesor de un alumno compartido (historial completo, solo su planificación)?~~ → Resuelto por D-002 (sin visibilidad automática; autorización explícita del alumno; detalle pendiente en REL-04).
- ~~¿El gimnasio tiene visibilidad de la actividad de sus socios entrenando con profesores externos?~~ → Resuelto por D-010 (el gimnasio no es entidad de plataforma en el MVP).
- ~~¿Existe perfil "administrador de plataforma/organización"?~~ → Resuelto por D-010 para el MVP (sin organizaciones); administración interna ligada a OTR-03; evolución en OTR-05.
- ~~¿Quién registra el equipamiento de un gimnasio?~~ → Resuelto por D-005 (el alumno registra sus lugares e inventarios).
- Pendientes: alcance de self-service del alumno (USR-02); proveedores externos de autenticación (USR-04); verificación de correo y políticas de cuentas (USR-05).

## 3. Planificación del entrenamiento

### Funcionalidades previstas

- Crear y administrar planificaciones (por alumno).
- Programar **series, repeticiones, cargas, descansos e intensidad**.
- Diseñar **programas de sobrecarga progresiva**.
- Adaptar ejercicios al **equipamiento disponible** para cada alumno en cada lugar de entrenamiento.
- Asociar **ejercicios alternativos** cuando no exista determinado equipamiento.
- Consultar el **historial de entrenamientos**.
- Definir **períodos de vigencia** de las planificaciones personalizadas.
- Administrar **renovaciones** de planificaciones o servicios asociados.

### Contraste con el sistema actual (referencia)

| Necesidad del nuevo producto | Estado en el sistema actual |
|---|---|
| Estructura de planificación (días/secciones/ejercicios) | Implícita en el formato visual de las planillas (colores, posiciones); sin modelo de datos |
| Series, repeticiones, cargas | Mezcladas en texto libre junto al nombre del ejercicio (p. ej. sufijos "2x15 5 K") |
| Sobrecarga progresiva | Inexistente: no hay progresión calculada |
| Adaptación por equipamiento | Inexistente: no hay modelo de equipamiento |
| Ejercicios alternativos | Inexistente: relación 1:1 ejercicio→video tutorial |
| Historial | REGISTRO_ENTRENAMIENTOS (solo código + ID posicional + fecha) |
| Vigencias | Columnas `Desde`/`Hasta` en CONFIG_ALUMNOS y textos en la planilla, **no interpretadas por el código** |
| Renovaciones | Manuales |
| Videos tutoriales | Catálogo EJERCICIOS con match por nombre/prefijo: funcionalidad útil a conservar como concepto |

### Preguntas abiertas de planificación

- ¿La planificación se organiza por semana, mes, mesociclo, o por vigencia libre?
- ¿El profesor define plantillas reutilizables (programas tipo) o cada planificación es artesanal?
- ¿El alumno puede registrar valores reales ejecutados (peso logrado, repeticiones efectivas) o solo marcar completado?
- ¿Quién marca el entrenamiento como realizado: solo el alumno, o puede el profesor validar/ajustar?
- ¿Cómo se representan los ejercicios alternativos: árbol de sustitución, lista de equivalentes por patrón de movimiento, elección del alumno en ejecución?

## 4. Equipamiento y lugares de entrenamiento

### Modelo conceptual

- Un alumno puede entrenar en **uno o varios lugares**: gimnasios, centros deportivos, domicilio, otros.
- Cada lugar tiene su **inventario de equipamiento** y limitaciones propias.
- El profesor consulta esa información al diseñar la planificación; el sistema debería poder **avisar o filtrar** cuando un ejercicio de la planificación requiere equipamiento no disponible en el lugar de ejecución.

### Entidades emergentes (a confirmar en la fase de arquitectura de datos)

- Lugar de entrenamiento (con tipo: gimnasio / centro / domicilio / otro).
- Inventario de equipamiento por lugar.
- Catálogo global de equipamiento (tipos de máquina, barras, mancuernas, etc.).
- Relación alumno–lugar (frecuencia, lugar principal).

### Contraste con el sistema actual

No existe concepto alguno de equipamiento ni de lugar. La adaptación era responsabilidad total del profesor al escribir la planilla.

### Preguntas abiertas

- ¿Granularidad del equipamiento: "máquina de prensa" genérica o marcas/modelos?
- ¿El alumno cambia de lugar temporalmente (viaje) y la planificación debe re-adaptarse en caliente?
- ¿Los gimnasios se registran como entidades de la plataforma (con perfil propio) o como lugares privados definidos por cada alumno?

### Antecedente funcional: catálogo de ejercicios del sistema actual

Durante el análisis de `legacy/` se identificó la planilla **`EJERCICIOS.xlsx`** (hoja `EJERCICIOS` del sistema actual, referenciada por `Código.gs`), un catálogo con dos campos principales:

- **Ejercicio:** nombre del ejercicio.
- **Video Tutorial:** URL de YouTube con un tutorial para realizarlo.

El sistema actual lo usa exclusivamente para adjuntar el video tutorial a cada línea de la planilla del alumno, mediante coincidencia de nombre exacta o por prefijo (ver `analisis-backend.md` §3.3–3.4 y `flujos-funcionales.md` §F).

**Este catálogo es una referencia funcional** que puede servir como punto de partida para App Fitness 2.0, pero **no necesariamente será el catálogo definitivo**. No constituye una decisión de producto: su adopción, ampliación o reemplazo queda pendiente.

Constituye antecedente para las futuras decisiones sobre:

- **Catálogo de ejercicios** (estructura, gobernanza, propiedad por profesor o global — EJE-02).
- **Tutoriales y material audiovisual** (qué material acompaña a cada ejercicio y con qué mecánica de match, hoy por nombre/prefijo).
- **Equipamiento requerido por ejercicio** (el catálogo actual no registra requisitos de equipamiento; su relación con el catálogo de equipamiento de D-005 está pendiente — EJE-04).
- **Ejercicios alternativos y sustituciones** (mecánica no decidida — EJE-01; casos multi-implemento — EJE-05).

Trazabilidad: el inventario de equipamiento por lugar (decisión **D-005**) y este antecedente convergen en la pregunta de cómo vincular cada ejercicio con el equipamiento que requiere.

## 5. Seguimiento y análisis del entrenamiento

### Funcionalidades previstas (futuras, contempladas en el modelo)

- Registro de entrenamientos realizados.
- Cálculo de **1RM estimada**.
- Cálculo automático de **porcentajes de RM** (para prescribir cargas relativas).
- Gráficos de evolución.
- Historial de **marcas personales**.
- Seguimiento de cargas y **volumen de entrenamiento**.
- Evaluación del progreso del alumno.

### Implicación de diseño (no tecnológica)

Estas funciones requieren que la ejecución se registre con **estructura** (ejercicio, carga, series, repeticiones), no como texto libre. Es la divergencia más profunda respecto del sistema actual, donde la planificación era texto plano y el registro era un booleano (realizado/no realizado) con fecha.

### Preguntas abiertas

- ¿Fórmulas de 1RM a soportar (Epley, Brzycki, Lander, media de varias)? ¿Configurable por profesor? (D-036 no usa fórmulas: el 1RM es manual.)
- ¿Se calculan en el momento de prescripción, en el de registro, o ambos? → Parcialmente resuelto por D-036 (prescripción porcentual sobre 1RM manual; la publicación conserva los valores usados).
- ¿El alumno carga sus marcas o se derivan de los registros de ejecución? → Parcialmente resuelto por D-036 (1RM manual para peso muerto convencional y back squat; marcas derivadas siguen en RM-03).
- ¿Se contempla métrica RPE / RIR o solo volumen y cargas?

## 6. Gestión comercial y financiera del profesor

### Funcionalidades previstas

- Registro de **servicios o planes personalizados** que ofrece (catálogo propio del profesor).
- Asociación de **alumnos a servicios contratados**.
- Definición de **precios** y **períodos de vigencia**.
- Fechas de **inicio y vencimiento** de planificaciones o servicios.
- Vista de alumnos con servicios **vigentes, próximos a vencer y vencidos**.
- Registro de **cobros y pagos recibidos**.
- Consulta de **pagos pendientes y vencidos**.
- Consulta de **ingresos por período**.
- **Ingresos históricos y resúmenes mensuales**.
- **Historial de pagos de cada alumno**.
- Facilitar el seguimiento de **renovaciones**.

### Regla de diseño central: separación de estados

Se deben distinguir explícitamente tres conceptos independientes:

1. **Vigencia de una planificación** (período en que el plan es aplicable/ejecutable).
2. **Estado del pago** (pendiente, pagado, vencido, monto y fecha).
3. **Servicio contratado** (qué compró el alumno, con sus condiciones).

Ejemplo normativo: un alumno puede tener planificación vigente con un pago pendiente. Los tres estados deben poder representarse sin confundirse; las combinaciones válidas/inválidas quedan pendientes de definición.

### Multimoneda

- Profesores y alumnos pueden estar en países distintos: la plataforma debe **trabajar con distintas monedas**.
- Alcance inicial (definido): registro y seguimiento. **No se asume procesamiento de pagos** en la plataforma: los cobros se realizan por medios externos y se registran manualmente.
- La **integración con pasarelas de pago queda como posibilidad futura**, fuera del alcance inicial.

### Contraste con el sistema actual

| Necesidad | Estado actual |
|---|---|
| Catálogo de servicios del profesor | Inexistente |
| Asociación alumno–servicio | Implícita (una planilla = un alumno) |
| Precios, vigencias, vencimientos | Columnas/texos no interpretados por el código |
| Cobros, pagos, ingresos | Totalmente externos (sin registro) |
| Multimoneda | No aplica |
| Reportes | Inexistentes |

La "columnas `Desde`/`Hasta` en CONFIG_ALUMNOS" del sistema actual es el único vestigio de vigencia; nunca fue operativa.

### Preguntas abiertas

- ¿La moneda se define por profesor, por servicio, o por transacción? ¿Conversión/reportes consolidados?
- ¿Qué ocurre funcionalmente cuando un servicio vence: se bloquea la planificación, solo se marca, depende del profesor?
- ¿Los pagos pueden ser parciales (planes en cuotas)?
- ¿Un alumno compartido entre dos profesores: cada profesor gestiona sus servicios independientemente?
- ¿Se requiere factura/boleta o comprobante dentro de la plataforma (regímenes fiscales por país)?
- ¿Cuál es la antelación de aviso de "próximo a vencer" y por qué canal (email, notificación push, solo visual)?

## 7. Alcance explícito de esta definición

**Incluye:** modelo funcional conceptual, perfiles, dominios funcionales, preguntas abiertas.

**Excluye (restricción de fase):** arquitectura, stack tecnológico, modelo de datos físico, APIs, esquemas, wireframes, decisiones de plataforma (web/native/híbrido), y toda decisión de implementación. La condición "escalable y preferentemente multiplataforma" queda registrada como **requisito de producto** a materializar en la fase de arquitectura.

## 8. Trazabilidad hacia los análisis del sistema actual

| Documento | Aporte a esta definición |
|---|---|
| `analisis-backend.md` | Reglas verificadas de acceso, planificación, registro, generación de códigos |
| `analisis-frontend.md` | Experiencia mínima del alumno (login por código → plan → completar) |
| `flujos-funcionales.md` | Flujos A–J que el nuevo producto debe cubrir y superar |
| `analisis-seguridad.md` | Riesgos que el nuevo producto debe eliminar por diseño (autorización, sesiones, separación de estados) |
| `analisis-rendimiento.md` | Patrones de degradación a evitar (IDs posicionales, historia sin límite, relecturas completas) |
