# Decisiones de Producto — App Fitness 2.0

> Registro formal de decisiones aprobadas por el propietario del proyecto. Contiene decisiones de producto y decisiones arquitectónicas de principio aprobadas (D-031 y D-032).
> Cada decisión tiene identificador único, fecha, descripción, estado y preguntas derivadas pendientes.
> Las decisiones arquitectónicas de principio no sustituyen los ADR técnicos, que se registran aparte y solo con aprobación expresa, y no seleccionan tecnologías (restricción de fase, `00-project-governance.md` §8).

---

## D-001 — Cuentas y registro de usuarios

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve USR-03 de `preguntas-pendientes.md` (modelo general).
- **Documentos actualizados:** `preguntas-pendientes.md`.

### Descripción

#### 1. Cuentas personales

- Cada profesor tiene una **cuenta individual**.
- Cada alumno tiene una **cuenta individual**.
- El **correo electrónico** es el identificador de acceso.
- Cada usuario tiene una **contraseña personal**.
- Se contempla **recuperación de contraseña**.
- Cada usuario tiene un **perfil propio**.

#### 2. Registro de profesores

- Los profesores pueden **registrarse por iniciativa propia**, sin invitación previa.

#### 3. Registro de alumnos

- Los alumnos **no se registran libremente** en la primera versión del producto.
- Reciben una **invitación de un profesor por correo electrónico**.
- Mediante esa invitación crean su propia cuenta.
- La **vinculación con el profesor requiere la aceptación del alumno**.

#### 4. Independencia de las cuentas

- La cuenta del alumno es **independiente de su relación con cualquier profesor**.
- Si la relación profesional termina, el alumno **conserva su cuenta** (y, por la regla anterior, su identidad e historial propio).
- El modelo permite que un alumno se **vincule con otros profesores en el futuro**.

### Implicaciones de producto (registradas, sin decisión técnica)

- Sustituye al esquema de código de acceso del sistema actual como mecanismo de identidad. El destino del código de acceso (conservar como código corto de invitación, eliminar, o reutilizar con otro propósito) no está decidido en esta decisión.
- La vinculación profesor–alumno pasa a ser una **relación explícita con ciclo de vida propio** (invitación → aceptación → activa → finalizada), separada de la existencia de las cuentas.
- Refuerza REL-01 y REL-03 de `preguntas-pendientes.md`: las reglas de visibilidad multi-profesor y de finalización de vinculación siguen pendientes y ahora son directamente necesarias.

### Preguntas derivadas todavía pendientes

| ID (en `preguntas-pendientes.md`) | Aspecto |
|---|---|
| USR-04 | Proveedores externos de autenticación (Google, Apple, etc.) |
| USR-05 | Verificación del correo electrónico; políticas de recuperación y seguridad de cuentas |
| REL-03 | Reglas detalladas para finalizar una vinculación profesor–alumno (existente; ahora requiere solo el detalle, el principio de conservación de cuenta ya está decidido) |

### Preguntas no afectadas pero relacionadas

- USR-01 (administradores de organización/plataforma) sigue abierta.
- USR-02 (alcance de self-service del alumno) sigue abierta; el registro por invitación define el alta, no las capacidades posteriores.

### Complemento aprobado (2026-12-05): seguridad de las cuentas (USR-05)
**Verificación y recuperación**
1. La **verificación del correo electrónico es obligatoria**.
2. La recuperación de contraseña se hace mediante un **enlace temporal de un solo uso**.
3. El sistema **no revela si una dirección de correo está registrada**.
4. Al recuperar la contraseña se **cierran las sesiones de acceso existentes**.
**Protección contra abuso y sesiones de acceso**
5. Los intentos automatizados se limitan con **restricciones progresivas, sin bloqueo permanente** de la cuenta.
6. Las sesiones de acceso **expiran por inactividad y por una duración máxima**. Los valores concretos quedan pendientes (VPD-15).
**Credenciales y segundo factor**
7. Se exigen contraseñas de **calidad adecuada** y se **rechazan las contraseñas comprometidas**.
8. **No se exige rotación periódica** obligatoria de contraseñas.
9. El **segundo factor es obligatorio para los administradores de plataforma** (D-015, D-021).
10. **No se exige segundo factor** a profesores ni a alumnos en el MVP.
**Lecturas a confirmar** (no modifican ningún criterio aprobado):
- Las sesiones de acceso son distintas de las sesiones de entrenamiento (D-027, cuarta aclaración). Cerrar las sesiones de acceso al recuperar la contraseña no finaliza ni elimina una sesión de entrenamiento abierta, que sigue abierta hasta que el alumno la finalice (D-027).
- La verificación del correo del alumno que crea su cuenta desde una invitación se resuelve dentro del flujo de invitación (D-020, REL-07). Qué funciones se restringen hasta verificar el correo no se define aquí.
- «Segundo factor» es un requisito de producto: el mecanismo no se elige en esta fase.
**Compatibilidad:** concreta D-014 §7 sin modificarlo. Es coherente con D-020 (la recuperación y el acceso no revelan si un correo está registrado), con D-019 (una identidad y un correo por persona) y con D-021 (refuerza la protección del administrador). D-027, cuarta aclaración: las vigencias no afectan al acceso a la aplicación.
**Aspectos no decididos:** los valores de expiración, de límites de intentos, de vigencia de los enlaces y de calidad de contraseña (VPD-15); el mecanismo y la recuperación del segundo factor del administrador; los proveedores externos de autenticación (USR-04); un segundo factor opcional o futuro para profesores y alumnos.
**Estado:** USR-05 resuelta en sus políticas. Los valores siguen pendientes como VPD-15.
---

## D-002 — Independencia entre profesores y alumnos

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve REL-01 de `preguntas-pendientes.md` (definición general).
- **Documentos actualizados:** `preguntas-pendientes.md`.

### Descripción

#### 1. Independencia de los profesores

- Cada profesor administra sus **propias relaciones con alumnos**.
- Cada profesor administra sus **propias planificaciones**.
- Las planificaciones **pertenecen al profesor que las creó**.
- Un profesor **no puede consultar automáticamente** las planificaciones de otro profesor.

#### 2. Experiencia del alumno

- El alumno puede consultar las planificaciones de **todos los profesores con los que mantiene una vinculación vigente**.
- Puede tener **varios profesores simultáneamente**.
- Su **cuenta e historial personal** son independientes de esas relaciones.

#### 3. Compartir información

- El alumno puede **autorizar que determinados datos se compartan entre profesores**.
- La autorización debe ser **explícita**.
- El acceso compartido se **limita a la información autorizada**.
- **No existe visibilidad automática** entre profesores.

#### 4. Finalización de una relación

- Finalizar una vinculación **no elimina la cuenta del alumno** (consistente con D-001).
- **No elimina su historial personal**.
- El profesor **deja de tener acceso a la información privada** de esa relación, salvo aquella que el alumno haya autorizado conservar o compartir, según las políticas que se definan posteriormente.

### Implicaciones de producto (registradas, sin decisión técnica)

- La vinculación profesor–alumno queda confirmada como relación **multi-activo y asimétrica**: el alumno acumula vinculaciones vigentes; cada profesor solo ve lo suyo más lo explícitamente autorizado.
- La propiedad de las planificaciones es del profesor; el acceso del alumno a una planificación deriva de la vinculación vigente, no de la propiedad. Este desacople (plan del profesor, acceso por relación) es el principio estructurante del dominio de planificación.
- El modelo de visibilidad se define por **listas de autorización explícitas del alumno**, no por roles inferidos.

### Preguntas derivadas todavía pendientes

| ID (en `preguntas-pendientes.md`) | Aspecto |
|---|---|
| REL-04 | Qué datos concretos pueden compartirse entre profesores; granularidad, vigencia y revocación de la autorización |
| REL-05 | Políticas de conservación/acceso de la información de una relación finalizada (el "según las políticas que se definan" de §4) |
| REL-03 | Detalle operativo del cierre: quién puede finalizar, efectos sobre planificaciones vigentes y servicios activos (se mantiene, ahora más acotada) |
| REL-02 | Gestión comercial independiente (confirmada por §1); queda pendiente si el alumno necesita vista consolidada |

### Preguntas no afectadas pero relacionadas

- GYM-05 (visibilidad del gimnasio) queda reforzada en su lógica: sin visibilidad automática también hacia organizaciones.
- SEG-05 (privacidad/retención) debe incorporar el modelo de autorizaciones explícitas del alumno.

### Trazabilidad

- D-001 (cuentas independientes) → D-002 (relaciones independientes): la segunda extiende el principio de la primera desde la identidad al dominio de planificación y visibilidad.

---

## D-003 — Registro de resultados reales de entrenamiento

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve REG-01 de `preguntas-pendientes.md` (registro de valores ejecutados).
- **Documentos actualizados:** `preguntas-pendientes.md`.

### Descripción

La plataforma permitirá que los alumnos **registren los resultados reales** de los ejercicios que ejecutan durante sus entrenamientos.

Se distingue explícitamente entre:

- **Planificación:** lo que el profesor prescribe al alumno.
- **Ejecución:** lo que el alumno realmente realiza.

El registro de ejecución contempla como mínimo:

- Ejercicio realizado.
- Peso o carga utilizada, cuando corresponda.
- Cantidad de repeticiones.
- Resultado individual de cada serie, cuando corresponda.
- Posibilidad de registrar ejercicios que no utilizan cargas externas.

El resultado ejecutado **puede ser diferente de lo planificado**. Ejemplo normativo: prescripción de 3 series de 10 repeticiones con 60 kg; el alumno puede registrar 10, 10 y 8 repeticiones con esa carga.

### Objetivo a futuro

La información registrada debe habilitar:

- Evolución de cargas por ejercicio.
- Estimación y evolución de 1RM.
- Cálculo y seguimiento de porcentajes de RM.
- Volumen de entrenamiento.
- Récords y marcas personales.
- Comparación entre planificación y ejecución.
- Gráficos de progreso a lo largo del tiempo.

### Implicaciones de producto (registradas, sin decisión técnica)

- La ejecución se registra con **estructura** (ejercicio, series, repeticiones, carga), abandonando el modelo booleano del sistema actual ("realizado/no realizado"). La marca "completado" pasa a ser derivable de la existencia del registro, sin que esto se haya decidido como equivalencia.
- La **divergencia planificación–ejecución es un caso de uso de primera clase**, no un error: el modelo conceptual debe representarla (mayores o menores repeticiones, cargas distintas, y — pendiente — omitidos/sustituidos).
- Las funcionalidades de análisis de `definicion-producto.md` §5 dejan de ser "futuras contempladas" y pasan a tener **fuente de datos confirmada**; sus detalles de cálculo siguen pendientes (RM-01..04).

### Preguntas derivadas todavía pendientes

| ID (en `preguntas-pendientes.md`) | Aspecto |
|---|---|
| REG-04 | Métricas registrables por tipo de ejercicio (tiempo, distancia, repeticiones, RPE, etc.) y unidades |
| REG-05 | Registro obligatorio u opcional; granularidad mínima por planificación; registro retroactivo |
| REG-06 | Manejo de series incompletas, ejercicios omitidos, sustituidos (conecta con EJE-01) |
| REG-02 | Qué información de ejecución consulta el profesor y si puede validarla/corregirla (existente, reforzada) |
| RM-01..03 | Fórmulas de 1RM, momento de cálculo, origen de las marcas personales (existentes, ahora con fuente de datos asegurada) |

### Preguntas no afectadas pero relacionadas

- EJE-03 (estructura de la prescripción) se refuerza: la comparación planificación–ejecución requiere estructura en ambos lados.
- MUL-01/MUL-02 (plataformas y uso sin conexión) ganan urgencia: la captura de series ocurre en el gimnasio, con las manos ocupadas.

### Trazabilidad

- D-001 (cuentas) → D-002 (relaciones y visibilidad) → D-003 (ejecución estructurada por alumno): la ejecución pertenece al historial **personal** del alumno, que por D-001/D-002 es independiente de las relaciones; la visibilidad de cada profesor sobre esa ejecución queda gobernada por las autorizaciones explícitas de D-002 (ver REG-02, REL-04).

### Complemento aprobado (2026-12-05): registro de ejecución, métricas y series o ejercicios omitidos, parciales o sustituidos (REG-04 y REG-06)
**Registro de ejecución y métricas (REG-04)**
1. El registro de ejecución **refleja los parámetros de prescripción** del catálogo central (D-007, EJE-09).
2. **Captura P0:** repeticiones, carga, duración y distancia.
3. RPE, RIR, tempo y ritmo **pueden formar parte de la prescripción**. Su **captura efectiva queda para P1** (alcance P1-23).
4. Cada registro **conserva las unidades** con que se ingresó.
5. El modelo **no impide ampliar** el catálogo ni la captura en el futuro.
**Ejercicios y series omitidos, parciales o sustituidos (REG-06)**
1. La comparación se hace **siempre contra la versión con la que se inició la sesión** (D-017, D-023).
2. Un ejercicio **sin series registradas al finalizar** se considera **omitido**.
3. Un ejercicio **sustituido** conserva la trazabilidad **prescrito → seleccionado → ejecutado** (D-006).
4. El ejercicio prescrito queda identificado como **sustituido, no omitido**.
5. Una **serie parcialmente ejecutada** es una ejecución **inferior a lo prescrito en algún parámetro cuantificable**, o una **marca explícita del alumno**.
6. Las **series sin registro** y los **ejercicios omitidos no suman** volumen, RM ni marcas.
7. Las **series parciales** contabilizan **únicamente los valores realmente registrados**.
8. **No se mezclan** las estadísticas del ejercicio sustituido con las del ejercicio prescrito.
9. La **justificación específica de omisiones queda fuera del MVP**.
**Lecturas a confirmar** (no modifican ningún criterio aprobado):
- «Omitido» se determina al finalizar la sesión. Mientras la sesión está abierta, un ejercicio sin series es un ejercicio aún sin registro.
- Las series del ejercicio sustituido se registran bajo el ejercicio seleccionado y ejecutado. La serie sin registro nunca cuenta como ejecutada (D-027, séptima aclaración, finalización con series incompletas).
- «Parámetro cuantificable» abarca los parámetros numéricos del catálogo. No se define si una carga distinta de la prescrita (por ejemplo, menor) se clasifica como serie parcial o solo se muestra como divergencia entre lo prescrito y lo ejecutado (ejemplo normativo de D-003: 10, 10 y 8).
- Las métricas no listadas (por ejemplo altura, repeticiones al fallo o rounds) no forman parte de la captura P0. Podrían incorporarse ampliando el catálogo. No se decide aquí.
**Compatibilidad:** desarrolla D-003 sin contradecirlo: la ejecución puede diferir de lo planificado y esa divergencia es de primera clase. Es coherente con D-006 (tríada trazable), D-007 (parámetros flexibles), D-015 §2 (inmutabilidad referencial), D-017 y D-023 (versión de inicio) y D-027, séptima aclaración (series sin registro).
**Aspectos no decididos:** preferencia de unidad por alumno y conversión (OTR-02); equivalencia entre ejercicios y diferencias de carga (EJE-07); causa de la omisión o sustitución (EJE-08, P1-21); presentación de la comparación y del cumplimiento (REG-02, P0-12); fórmulas de RM y marcas (RM-01 a RM-05).
**Estado:** REG-04 y REG-06 resueltas.
---

## D-004 — Planificaciones mediante bloques de duración flexible organizados por semanas

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve PLA-01 de `preguntas-pendientes.md` (unidad temporal de la planificación).
- **Documentos actualizados:** `preguntas-pendientes.md`.

### Descripción

Las planificaciones se organizan mediante **bloques de duración flexible**, estructurados internamente por **semanas**.

El profesor define libremente la duración de cada bloque, sin ciclos de duración fija.

Cada bloque puede contener:

- Una duración definida por el profesor.
- Semanas de entrenamiento.
- Una o varias sesiones por semana.
- Ejercicios y prescripciones para cada sesión.
- Métodos de progresión definidos por el profesor.

### Métodos de progresión (capacidades a soportar; sin implementación ni reglas matemáticas definidas)

- Progresión de cargas.
- Progresión de repeticiones.
- Intensidad mediante RPE.
- Intensidad mediante porcentajes de RM.
- Semanas de descarga.
- Combinaciones de diferentes métodos.

Estos métodos son ejemplos de capacidades del producto; su implementación y sus reglas quedan pendientes.

### Relación con decisiones anteriores

- **D-001:** las planificaciones pertenecen al profesor que las crea.
- **D-002:** el alumno consulta las planificaciones de sus profesores vinculados, respetando las reglas de acceso.
- **D-003:** la ejecución real registrada por el alumno puede compararse con lo planificado.

La estructura debe permitir analizar a futuro la evolución del alumno **a lo largo de diferentes semanas y bloques**.

### Implicaciones de producto (registradas, sin decisión técnica)

- La unidad de planificación queda definida: **bloque (flexible) → semana → sesión → ejercicio/prescripción**. Sustituye la estructura implícita y posicional del sistema actual.
- La progresión se ancla al **bloque** (métodos por bloque/semana), lo que conecta con D-003: la comparación planificación–ejecución podrá medirse dentro de una semana, entre semanas y entre bloques.
- La **vigencia** (tercer pilar comercial, `definicion-producto.md` §6) tiene ahora un anclaje natural (bloques con duración), pero su relación exacta bloque↔vigencia↔servicio no está decidida (PLA-04 sigue abierta).

### Preguntas derivadas todavía pendientes

| ID (en `preguntas-pendientes.md`) | Aspecto |
|---|---|
| PLA-05 | Relación entre bloques: secuenciación, solapamiento, transición |
| PLA-06 | Edición de una planificación en ejecución: qué puede cambiar y efectos sobre lo ya registrado |
| PLA-08 | Semanas incompletas o períodos sin entrenamiento (viajes, lesiones, pausas) |
| PLA-09 | Representación estructurada de progresiones y descargas (continúa PLA-03, acotada) |
| PLA-02 | Reutilización y duplicación de bloques/programas (existente, reformulada) |
| PLA-04 | Vigencia y bloque: qué ocurre al vencer o finalizar un bloque (existente, reformulada) |

### Trazabilidad

- D-001 (cuentas) → D-002 (relaciones y propiedad) → D-003 (ejecución) → D-004 (estructura temporal): la ejecución de D-003 se inscribe en un marco temporal comparable (semanas y bloques), condición necesaria para el análisis de evolución declarado como objetivo.

### Complemento aprobado (2026-12-05): relación entre bloques (PLA-05)
1. Los bloques tienen un **orden sugerido, no obligatorio**.
2. Los bloques **no se solapan temporalmente**.
3. Los bloques **no tienen vigencias propias**: la vigencia pertenece a la planificación (D-027).
4. **No hay reglas automáticas de transición** entre bloques.
5. «**Bloque actual**» no se establece como una regla de negocio compleja ni como una condición basada exclusivamente en el calendario. Si la interfaz lo muestra, es presentación sin efecto sobre permisos, vigencias ni ejecución.
6. **Reordenar bloques genera una nueva versión integral** (D-023).
**Lecturas a confirmar** (no modifican ningún criterio aprobado):
- «No se solapan» significa que los bloques no tienen fechas propias que se superpongan. El alumno puede ejecutar sesiones de cualquier bloque, porque el orden es sugerido (D-025, D-026). El trabajo simultáneo se expresa con sesiones dentro de un mismo bloque.
- La duración de cada bloque sigue definiéndola el profesor y es independiente de la vigencia de la planificación (D-004, D-027 quinta aclaración).
**Compatibilidad:** coherente con D-004 (bloque → semana → sesión), D-017 y D-023 (versionado integral), D-024 (fechas de planificación de calendario, sin agenda), D-025 y D-026 (etiquetas y orden sugerido) y D-027 (ninguna planificación avanza por el paso del tiempo).
**Aspectos no decididos:** cómo se declara la progresión entre semanas y bloques (PLA-09); qué versión queda publicada al volver a publicar (PLA-10); efecto de ejecutar fuera de orden sobre la progresión (PLA-03, PLA-09).
**Estado:** PLA-05 resuelta.
---

## D-005 — Inventario de equipamiento por lugar de entrenamiento

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve GYM-01 y GYM-03 (en su granularidad base) de `preguntas-pendientes.md`.
- **Documentos actualizados:** `preguntas-pendientes.md`.

### Descripción

Cada alumno registra **uno o varios lugares** donde realiza sus entrenamientos. Cada lugar tiene un **inventario propio de equipamiento**, configurado mediante un **catálogo estándar** organizado por categorías, con **selección múltiple (checkboxes)**.

El inventario es **independiente de que el lugar corresponda a un gimnasio registrado** en la plataforma. Un alumno que entrena exclusivamente en su domicilio puede usar la funcionalidad sin pertenecer a organización o gimnasio alguno.

### Categorías iniciales del catálogo (referencia funcional, no lista definitiva)

1. **Máquinas de musculación:** polea alta y baja; polea doble regulable; press de pecho en máquina; press de pecho iso-lateral; pec deck / contractor de pecho; press de hombros; leg curl sentado y acostado; leg extension; prensa de piernas; hack squat; abductores y aductores; máquinas para espalda y brazos.
2. **Pesos libres:** barras olímpicas; discos; mancuernas; kettlebells.
3. **Estructuras y bancos:** rack o jaula de potencia; Smith machine; bancos planos y ajustables.
4. **Equipamiento funcional:** TRX; anillas; cajones; cuerdas; balones medicinales y wall balls.
5. **Equipamiento cardiovascular:** cinta de correr; bicicleta estática; remo; SkiErg; Air Bike.
6. **Accesorios:** bandas elásticas; colchonetas; otros accesorios.

Se contempla una alternativa para indicar **equipamiento adicional** no incluido en el catálogo.

### Implicaciones de producto (registradas, sin decisión técnica)

- El inventario alimenta tres capacidades futuras declaradas: identificar ejercicios compatibles, ayudar al profesor a adaptar planificaciones (D-004) y proponer alternativas cuando falte equipamiento (EJE-01).
- Se habilita que **el alumno seleccione el lugar donde realizará cada sesión** (principio declarado; la mecánica por sesión sigue pendiente, GYM-04).
- La adaptación de planificaciones deja de ser responsabilidad exclusiva del profesor (como en el sistema actual) para tener una base de datos explícita por alumno.

### Aspectos NO decididos (quedan como preguntas)

- Disponibilidad temporal del equipamiento (GYM-08).
- Cantidades de máquinas o unidades disponibles (GYM-07).
- Marcas, modelos, capacidades o rangos de carga (GYM-07).
- Gestión de modificaciones del inventario (GYM-06).
- Si el profesor puede administrar o sugerir cambios en el inventario del alumno (GYM-06).
- Relación entre el catálogo de equipamiento y el catálogo de ejercicios (EJE-04).
- Ejercicios que requieren varios implementos (EJE-05).

### Trazabilidad

- D-001 (cuentas) → D-002 (relaciones) → D-003 (ejecución) → D-004 (bloques/semanas) → D-005 (equipamiento por lugar): el lugar de ejecución y su inventario contextualizan la ejecución de D-003 dentro de la estructura temporal de D-004; la visibilidad del profesor sobre estos datos se rige por D-002 (el lugar es un dato del alumno, no de la relación).

### Complemento aprobado (2026-12-05): lugar de entrenamiento en la ejecución (GYM-04)
1. El alumno **elige el lugar al iniciar el entrenamiento**.
2. Si el alumno **no tiene lugares registrados**, puede iniciar **sin seleccionar uno**.
3. La **ejecución conserva el lugar elegido** (D-003).
4. En el MVP la plataforma **informa las incompatibilidades de equipamiento** (D-016) y **muestra las alternativas definidas por el profesor** (D-006).
5. **No se modifica ni se adapta automáticamente** la planificación durante la sesión.
6. **No se contempla el cambio de lugar a mitad de sesión** en el MVP.
**Lecturas a confirmar** (no modifican ningún criterio aprobado):
- Cada sesión tiene un solo lugar (consecuencia de los puntos 3 y 6).
- El lugar forma parte del registro de ejecución, que el profesor vinculado consulta como el resto de la ejecución (D-002, P0-8 y P0-12).
**Compatibilidad:** desarrolla el principio de D-005 («el alumno podrá seleccionar el lugar donde realizará cada sesión»). Es coherente con D-006 (las sugerencias y la adaptación no modifican silenciosamente la planificación), con D-016 (requisitos de equipamiento) y con D-017 (la sesión conserva su versión). Las sugerencias automáticas siguen siendo P1 (P1-14).
**Aspectos no decididos:** qué ocurre con el inventario histórico si el lugar se modifica después de ejecutar (GYM-06); atributos avanzados y disponibilidad (GYM-07, GYM-08); equivalencia entre ejercicios (EJE-07).
**Estado:** GYM-04 resuelta.
---

## D-006 — Adaptación y sustitución de ejercicios

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve EJE-01 de `preguntas-pendientes.md` (mecánica de alternativas, en su definición general).
- **Documentos actualizados:** `preguntas-pendientes.md`.

### Descripción

Mecanismo combinado de **alternativas definidas por el profesor** y **sugerencias automáticas de la plataforma**.

#### 1. Alternativas definidas por el profesor

- El profesor puede asociar **uno o varios ejercicios alternativos** a un ejercicio originalmente prescrito.
- Las alternativas pueden usarse cuando el alumno no disponga del equipamiento necesario o no pueda realizar el original por otra circunstancia a definir.

#### 2. Sugerencias de la plataforma

La plataforma puede sugerir alternativas considerando: grupos musculares involucrados, patrón o tipo de movimiento, equipamiento requerido, equipamiento disponible en el lugar seleccionado (D-005) y características/finalidad del ejercicio original.

**Las sugerencias automáticas no pueden modificar silenciosamente la planificación del profesor.**

#### 3. Control y trazabilidad

- El profesor conserva el control de la planificación y de las alternativas que haya definido.
- La plataforma conserva la relación entre: **ejercicio originalmente prescrito → ejercicio alternativo seleccionado → ejercicio efectivamente ejecutado**.
- La información debe permitir comparar la planificación original con la ejecución real, manteniendo trazabilidad de las sustituciones (conecta con D-003).

#### 4. Ejemplo funcional

Prescripción: press de pecho en máquina. El alumno selecciona su domicilio (mancuernas y banca). La plataforma ofrece una alternativa definida por el profesor y/o sugerencias compatibles. La planificación original no desaparece ni se sobrescribe.

### Implicaciones de producto (registradas, sin decisión técnica)

- El catálogo de ejercicios requerirá **atributos** por ejercicio (grupos musculares, patrón de movimiento, equipamiento requerido, finalidad) más allá del par nombre/video del antecedente `EJERCICIOS.xlsx`: los tutoriales también aplican a los ejercicios alternativos.
- La sustitución queda representada como **tríada trazable** (prescrito → seleccionado → ejecutado), integrando D-003 y D-005 en el flujo de ejecución.
- El alumno interviene en la selección (lugar y alternativa) sin poder alterar la prescripción original: principio de control del profesor + acción del alumno.

### Aspectos NO decididos (quedan como preguntas)

- Si el alumno puede sustituir directamente o necesita autorización del profesor (EJE-06).
- Sustituciones temporales o permanentes (EJE-06).
- Cómo se determina la equivalencia entre dos ejercicios y cómo se ponderan grupos musculares, patrones y finalidad (EJE-07).
- Gestión de diferencias de carga entre ejercicios (EJE-07).
- Si una alternativa puede tener a su vez otras alternativas (EJE-08).
- Registro de sustituciones por lesión, dolor, preferencia o falta de equipamiento (EJE-08).
- Notificaciones al profesor por sustituciones realizadas (EJE-06).

### Trazabilidad

- D-001 (cuentas) → D-002 (relaciones) → D-003 (ejecución) → D-004 (estructura) → D-005 (equipamiento) → **D-006 (adaptación)**: la sustitución se resuelve en el punto de cruce entre la prescripción del profesor (D-004), la ejecución real del alumno (D-003) y el equipamiento del lugar (D-005), preservando la autoría y el control del profesor sobre la planificación.

### Complemento aprobado (2026-12-05): control de las sustituciones (EJE-06)
1. El alumno **puede sustituir directamente** un ejercicio, **sin autorización adicional**, **únicamente entre las alternativas definidas previamente por el profesor** (§1).
2. La sustitución del MVP es **temporal** y corresponde a **una sola sesión**.
3. Las **sustituciones permanentes las realiza el profesor** mediante la modificación de la planificación, que genera una **nueva versión** (D-023).
4. El profesor **puede consultar la trazabilidad** de las sustituciones (prescrito → seleccionado → ejecutado).
5. Las **notificaciones activas quedan para P1**.
6. Si el ejercicio **no tiene alternativa definida**, el alumno **no puede sustituirlo** en el MVP y **puede omitirlo**.
**Lecturas a confirmar** (no modifican ningún criterio aprobado):
- Una sustitución temporal no modifica la planificación ni crea una versión: queda en el registro de la ejecución (D-017, D-003).
- La sustitución permanente iniciada por el alumno, el registro de la causa de la sustitución y la notificación al profesor corresponden a P1 (P1-21) y no se definen aquí.
- Omitir un ejercicio no exige justificación en el MVP (D-003, complemento REG-06; D-027, séptima aclaración).
**Compatibilidad:** coherente con D-006 §1 y §3 (alternativas del profesor, trazabilidad, la planificación original no se sobrescribe), con D-005 (el lugar determina las incompatibilidades informadas), con D-017 y D-023 y con el alcance P0-8.
**Aspectos no decididos:** equivalencia entre ejercicios y diferencias de carga (EJE-07); causa de la sustitución y alternativas de alternativas (EJE-08); notificaciones (MUL-03).
**Estado:** EJE-06 resuelta.
---

## D-007 — Prescripción flexible de ejercicios

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve EJE-03 de `preguntas-pendientes.md` (estructura de la prescripción).
- **Documentos actualizados:** `preguntas-pendientes.md`.

### Descripción

Cada ejercicio dentro de una planificación tiene una **prescripción flexible**: el profesor selecciona los parámetros que necesita según la naturaleza del ejercicio y el método de entrenamiento. **No se impone una estructura fija** (series/repeticiones/peso) para todos los ejercicios.

### Parámetros de referencia (ejemplos de capacidades, no lista cerrada)

- Cantidad de series.
- Repeticiones.
- Carga o peso.
- Tiempo de descanso.
- Intensidad mediante RPE.
- Repeticiones en reserva (RIR).
- Porcentajes de RM.
- Tempo de ejecución.
- Duración.
- Distancia.
- Ritmo o velocidad objetivo.
- Indicaciones y observaciones del profesor.

### Flexibilidad y progresión

- Los parámetros **pueden variar entre semanas** dentro de un mismo bloque (D-004).
- La prescripción es compatible con los **métodos de progresión de D-004**.
- La plataforma puede calcular **valores derivados** cuando corresponda (p. ej. carga equivalente al 75% de RM).
- **Cálculos automáticos, fórmulas y reglas específicas quedan pendientes.**

### Relación con decisiones anteriores

- **D-003:** permitirá comparar lo planificado con lo ejecutado.
- **D-004:** permitirá expresar progresiones dentro de bloques y semanas.
- **D-005:** permitirá considerar el equipamiento disponible.
- **D-006:** permitirá conservar la prescripción original y registrar las sustituciones.

### Implicaciones de producto (registradas, sin decisión técnica)

- La prescripción es un **conjunto variable de parámetros** por ejercicio, elegidos por el profesor: sustituye el texto libre del sistema actual (donde todo iba mezclado como "ejercicio 2x15 5 K") por estructura sin rigidez.
- El lado de la ejecución (D-003) deberá reflejar los parámetros efectivamente usados correspondientes a los prescritos (detalle pendiente en REG-04).
- Los valores derivados (%RM) conectan la prescripción con la RM estimada del alumno: las fórmulas y el momento de cálculo siguen abiertos (RM-01, RM-02, RM-05).

### Aspectos NO decididos (quedan como preguntas)

- Taxonomía de parámetros por tipo de ejercicio/disciplina y su extensibilidad (EJE-09).
- Fórmulas, redondeos y valores por defecto de los cálculos derivados (RM-01, RM-02, RM-05).
- Validaciones de combinaciones de parámetros (EJE-09).
- Unidades de los parámetros (OTR-02, REG-04).

### Trazabilidad

- D-001 → D-002 → D-003 (ejecución) → D-004 (bloques/semanas) → D-005 (equipamiento) → D-006 (sustitución con prescripción original conservada) → **D-007 (prescripción flexible)**: define el "qué" estructurado de cada ejercicio que D-003 compara, D-004 organiza en el tiempo, D-005 adapta por equipamiento y D-006 preserva ante sustituciones.

### Complemento aprobado (2026-12-05): catálogo de parámetros de prescripción (EJE-09)
1. Los parámetros de prescripción provienen de un **catálogo centralizado administrado por la plataforma**.
2. El catálogo es **ampliable centralmente mediante administración controlada**. No es una lista inmutable.
3. Todos los profesores usan un **vocabulario común**. No hay parámetros arbitrarios por profesor, para que las estadísticas sean comparables.
4. **Cada parámetro define su magnitud y su unidad.**
5. Las **validaciones consideran tipos y rangos**. Las combinaciones inusuales **pueden advertirse sin bloquear automáticamente**.
6. Cada tipo de ejercicio puede sugerir parámetros por defecto, sin que ninguno sea obligatorio (análisis aprobado).
7. Las indicaciones libres del profesor son un campo complementario y no sustituyen a los parámetros estructurados (análisis aprobado).
**Lecturas a confirmar** (no modifican ningún criterio aprobado):
- El contenido inicial del catálogo parte de los parámetros de referencia de esta decisión. Su lista concreta es contenido administrado, no una decisión de producto.
- «Administración controlada» remite a los administradores de plataforma (D-015). El proceso para proponer un parámetro nuevo no se define aquí.
- Ampliar el catálogo no invalida planes ni ejecuciones existentes (D-015 §2, D-017).
**Compatibilidad:** coherente con D-007 (la lista de referencia no es cerrada y el profesor selecciona los parámetros), con D-012 §3.5 (conjunto inicial ampliable), con D-015 (gobernanza central) y con D-023 (las versiones conservan lo prescrito).
**Aspectos no decididos:** unidades y conversión (OTR-02); proceso de propuesta de nuevos parámetros (relacionado con EJE-10); atributos de clasificación del ejercicio (EJE-11); representación de progresiones (PLA-09); fórmulas derivadas (RM-05).
**Estado:** EJE-09 resuelta.
---

## D-008 — Independencia entre servicio contratado, vigencia de planificación y estado de pago

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve COM-01 de `preguntas-pendientes.md` (principio de separación de estados).
- **Documentos actualizados:** `preguntas-pendientes.md`.

### 1. Principio fundamental

Tres dimensiones independientes:

1. **Servicio contratado:** relación comercial profesor–alumno (servicio/plan contratado y condiciones).
2. **Vigencia de la planificación:** disponibilidad y estado de las planificaciones del alumno.
3. **Estado de pago:** situación financiera de los importes asociados al servicio.

**Ninguna dimensión modifica automáticamente el estado de las otras.**

### 2. Regla de negocio aprobada

Un pago pendiente o vencido **no** debe suspender, finalizar ni modificar automáticamente el servicio, la vigencia de la planificación, ni la posibilidad de que el alumno continúe consultando y ejecutando su planificación.

El sistema **informa al profesor** sobre la situación financiera para que tome las decisiones correspondientes. El profesor conserva el control para suspender, modificar, renovar o finalizar un servicio o planificación.

**No se implementa ninguna regla automática que condicione el acceso al entrenamiento al estado del pago.**

### 3. Ejemplos de situaciones válidas

| Servicio | Planificación | Pago |
|---|---|---|
| Vigente | Vigente | Pagado |
| Vigente | Vigente | Pendiente |
| Vigente | Vigente | Vencido |
| Vigente | Finalizada | Pagado |
| Vigente | Sin planificación | Pendiente |
| Finalizado | Finalizada | Pagado |

Ilustran la independencia; **no constituyen catálogo definitivo ni matriz exhaustiva**.

### 4. Gestión de pagos

Escenarios a contemplar: pagos mensuales o periódicos; pagos parciales; pagos pendientes y vencidos; registro de pagos realizados externamente; historial de pagos por alumno; renovaciones; consulta de ingresos por período y resúmenes históricos.

El procesamiento de pagos dentro de la plataforma **no forma parte del alcance inicial** (ya definido): el profesor registra pagos recibidos por medios externos.

Modelo de datos y reglas de cálculo detalladas: **pendientes**.

### Implicaciones de producto (registradas, sin decisión técnica)

- El módulo comercial se organiza en tres dimensiones de estado con transiciones independientes; los flujos de "cobranza" y de "acceso" quedan desacoplados por diseño.
- Relación con D-004: la vigencia de la planificación es la dimensión temporal de los bloques; su enlace con el servicio es informativo/operacional para el profesor, no automático.
- Contraste con el sistema actual: no existía dimensión comercial alguna; esta decisión introduce dominio nuevo sin predecesor funcional.

### Aspectos NO decididos (quedan como preguntas)

- Catálogo definitivo de estados por dimensión y matriz completa de combinaciones (COM-07).
- Asociación de pagos con servicios y períodos; saldos; criterio de vencimiento (COM-08).
- Pagos parciales y periodicidad (COM-04).
- Efectos operativos del final natural de un servicio sobre accesos, con mecánica manual (COM-02, reducida).
- Renovaciones, prórrogas, varios servicios por alumno (COM-09).
- Monedas y países (COM-03); comprobantes (COM-05); canal de avisos al profesor (COM-06 — D-008 lo hace obligatorio en contenido, pendiente en canal).

### Trazabilidad

- D-001 (cuentas) → D-002 (relaciones) → D-003 (ejecución) → D-004 (estructura) → D-005 (equipamiento) → D-006 (sustitución) → D-007 (prescripción) → **D-008 (dominio comercial)**: el alumno de D-001/D-002 es sujeto de servicios; el profesor conserva control (D-002) también sobre las decisiones comerciales; ninguna dimensión automática puede tocar el acceso del alumno al entrenamiento.

---

## D-009 — Precisión de alcance: Google Apps Script no forma parte de App Fitness 2.0

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada (precisión de alcance; **no** es una decisión arquitectónica ni tecnológica del producto)
- **Origen:** resuelve SEG-01 de `preguntas-pendientes.md` por cambio de alcance.
- **Documentos actualizados:** `preguntas-pendientes.md`.

### Enunciado

**Google Apps Script no será utilizado en App Fitness 2.0.** La aplicación GAS existente es una **versión de muestra y referencia funcional**: sirve para descubrir funcionalidades, reglas de negocio, problemas y oportunidades de mejora. No constituye la arquitectura objetivo ni condiciona la tecnología a utilizar.

El modelo de despliegue de la aplicación de muestra **no es una decisión pendiente** del producto.

### Qué queda fuera y qué queda en pie

- **Fuera:** cualquier pregunta relativa al despliegue, permisos y operación del sistema GAS como decisión de producto (SEG-01).
- **En pie (residual operativo, SEG-06):** mientras la aplicación de muestra siga accesible y contenga datos de alumnos reales, sus vulnerabilidades documentadas siguen siendo un riesgo operativo de la muestra, ajeno al producto.
- **En pie (hallazgos como antecedente):** `analisis-seguridad.md`, `analisis-backend.md`, `analisis-frontend.md`, `flujos-funcionales.md` y `analisis-rendimiento.md` se conservan íntegros como documentación histórica y técnica del sistema de muestra.

### Lecciones del sistema actual → requisitos de seguridad para App Fitness 2.0

Las vulnerabilidades comprobadas (V1–V5 en `analisis-seguridad.md`) se traducen en lecciones que deben convertirse en requisitos verificables (detalle y verificación: SEG-07):

| Lección (origen) | Requisito de partida para App Fitness 2.0 |
|---|---|
| V1: operación sensible sin autorización (marcar como realizado con par código/ID arbitrario) | Validación de pertenencia y permisos en **toda** operación sensible: registro de ejecución, sustitución, consulta de planificaciones y datos comerciales |
| V2: fuga de identificadores al cliente (spreadsheetId en la respuesta) | Minimización de datos: las respuestas solo contienen lo que el destinatario necesita |
| V3: credencial embebida como valor por defecto en el backend | Sin credenciales ni valores por defecto en código; autenticación individual (D-001) |
| V4: errores y logs que exponen nombres, códigos e IDs | Mensajes de error y logs sin datos personales ni credenciales |
| V5: estados no validados en servidor (alumno inactivo podía seguir registrando) | Estados y permisos validados en el servidor, sin confiar en el cliente |
| R1/R3: autenticación por código compartido, sin límite de intentos, `Math.random()` | Autenticación individual con contraseña y recuperación (D-001, detalle en USR-04/USR-05) |
| R4: credencial en `localStorage` sin logout | Gestión de sesión y credenciales como parte del diseño de identidad (USR-05) |
| Visibilidad (nueva, D-002) | Aislamiento de información entre profesores y acceso al alumno solo por relación/autorización vigente |

Estos requisitos se registran como **punto de partida**; su concreción y modo de verificación quedan pendientes (SEG-07) y no implican elección de tecnología alguna.

### Trazabilidad

- D-001 → … → D-008 (dominios funcionales) → **D-009 (alcance)**: el producto define sus dominios con independencia total de la plataforma de la muestra; los análisis del sistema GAS se citan en adelante únicamente como antecedente funcional y fuente de lecciones.

---

## D-010 — Público objetivo y enfoque inicial del MVP

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** define el público objetivo del MVP; resuelve GYM-02, GYM-05 (para el alcance inicial) y la parte organizacional de USR-01.
- **Documentos actualizados:** `preguntas-pendientes.md`, `definicion-producto.md`.

### 1. Público objetivo inicial

La primera versión se orienta principalmente a **profesores independientes que gestionan alumnos de manera remota**, con alumnos que entrenan en distintos lugares, ciudades o países.

### 2. Principios del enfoque

- El profesor independiente usa la plataforma **sin pertenecer a gimnasio u organización**.
- El alumno usa la plataforma **sin pertenecer a gimnasio u organización**.
- La relación profesor–alumno es **independiente de cualquier organización deportiva**.
- Un profesor puede gestionar alumnos que entrenan en diferentes gimnasios, centros deportivos o domicilios.
- El alumno registra **múltiples lugares** de entrenamiento, cada uno con su inventario (D-005).
- El profesor diseña y supervisa planificaciones **de manera remota**.
- La plataforma **no depende de integraciones con gimnasios** para sus funcionalidades principales.

### 3. Escenario principal de uso (referencia, no límite)

Profesor independiente en Chile gestiona remotamente a un alumno en España que entrena en un gimnasio de Madrid; el profesor crea y supervisa la planificación considerando el equipamiento disponible en el lugar de entrenamiento del alumno.

### 4. Alcance de la decisión

Define público objetivo y enfoque del MVP. **No define:** lista definitiva de funcionalidades del MVP, arquitectura, tecnologías, diseño de interfaz, infraestructura, modelo de datos, estrategia de publicación multiplataforma.

### Implicaciones de producto (registradas, sin decisión técnica)

- Perfiles del MVP: **profesor independiente + alumno**. Organizaciones, gimnasios como entidades y administradores de organización quedan **fuera del alcance inicial** (posible evolución futura, ver OTR-05).
- Los "gimnasios" del MVP existen únicamente como **lugares de entrenamiento del alumno** con inventario (D-005), sin perfil ni visibilidad propios (GYM-05 resuelta para el alcance inicial).
- El escenario de referencia condiciona la prioridad de las capacidades ya decididas: planificación remota (D-004/D-007), adaptación por equipamiento (D-005/D-006), registro de ejecución (D-003) y gestión comercial del profesor (D-008).
- La selección de funcionalidades del MVP sigue pendiente: esta decisión define **para quién**, no **qué** entra al MVP.

### Trazabilidad

- D-001 (cuentas) → D-002 (relaciones independientes) → D-003–D-008 (dominios) → D-009 (alcance tecnológico) → **D-010 (público y enfoque MVP)**: materializa el principio de independencia de D-002 como estrategia de lanzamiento (profesores independientes, sin organizaciones) y convierte el escenario multi-país de la visión en el caso de uso representativo del producto.

---

## D-011 — Enfoque deportivo del MVP y exclusión de la gestión comercial

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** define el enfoque funcional del MVP; impulsa el documento `alcance-mvp.md`.
- **Documentos actualizados:** `preguntas-pendientes.md`; nuevo `alcance-mvp.md`.

### 1. Decisión principal

El MVP se centra en la **gestión deportiva**: un profesor independiente gestiona alumnos de manera remota, crea planificaciones y supervisa entrenamientos; los alumnos consultan sus planificaciones, ejecutan entrenamientos y registran resultados.

### 2. Exclusión de la gestión comercial y financiera

Fuera del alcance del MVP inicial: catálogo de servicios/planes comerciales; asociación alumno-servicio; precios y condiciones; vigencias comerciales y renovaciones; registro/seguimiento de cobros y pagos; pagos pendientes, vencidos y parciales; historial financiero por alumno; reportes de ingresos.

**Estas funcionalidades no se descartan** (candidatas a etapa posterior). **La exclusión no modifica D-008**: la independencia servicio/vigencia/pago sigue siendo principio aprobado del producto completo; simplemente no se implementa en el MVP.

### Implicaciones

- La clasificación P0/P1/P2 de `alcance-mvp.md` es una **propuesta para revisión del usuario**, no una decisión aprobada.
- El módulo comercial pasa a etapa posterior: sus preguntas (COM-02..09, REL-02) se conservan con prioridad reducida, **sin marcarse resueltas**.
- La vigencia de planificación en el MVP se ancla a la vinculación y a los bloques (D-004), sin dimensión de servicio.

### Trazabilidad

- D-001 → … → D-010 (público) → **D-011 (enfoque deportivo del MVP)**: el MVP activa el ciclo completo profesor→plan→ejecución→seguimiento (D-003 a D-007) para el público de D-010, posponiendo el dominio comercial aprobado en D-008 a una etapa posterior sin contradecirlo.

---

## D-012 — Aprobación del alcance funcional del MVP

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** aprueba la revisión 2 de `alcance-mvp.md`.
- **Documentos actualizados:** `alcance-mvp.md`, `preguntas-pendientes.md`.

### 1. Alcance aprobado

Clasificación funcional del MVP: **P0: 13 funcionalidades** (indispensables para la primera versión utilizable), **P1: 10** (evolución posterior al primer MVP), **P2: 9** (etapas futuras). El detalle de las 32 funcionalidades se conserva en `alcance-mvp.md`.

### 2. Objetivo del MVP

Primera versión utilizable que completa el ciclo deportivo: **Planificar → Adaptar al equipamiento → Ejecutar → Registrar resultados → Supervisar**, con el profesor independiente gestionando alumnos remotos y el alumno consultando, entrenando y registrando.

### 3. Precisiones que forman parte de la aprobación

1. Un alumno puede mantener relaciones con varios profesores simultáneamente; cada profesor administra sus planificaciones y no accede automáticamente a información privada de otros.
2. La adaptación manual al equipamiento y la selección de alternativas definidas por el profesor son P0.
3. La trazabilidad prescrito → alternativa seleccionada → ejecutado se conserva.
4. La autorización para sustituciones por iniciativa del alumno **sigue pendiente** (EJE-06).
5. La prescripción flexible de D-007 es P0; el primer incremento puede implementar un **conjunto inicial de parámetros**, manteniendo la capacidad de ampliación.
6. La comparación básica planificación–ejecución es P0; gráficos y análisis avanzados son P1.
7. Gestión comercial y financiera fuera del MVP (D-011).
8. Organizaciones y gimnasios como entidades fuera del MVP (D-010).

### 4. Línea base y evolución

El alcance aprobado es la **línea base funcional** para preparar la siguiente etapa. No es inmutable: toda modificación futura deberá documentarse, justificarse y ser trazable. P1 y P2 no se descartan: forman la visión evolutiva.

### Trazabilidad

- D-001 → … → D-011 (enfoque deportivo) → **D-012 (línea base del MVP)**: fija el qué del primer incremento sobre las decisiones D-001–D-011, dejando las preguntas abiertas clasificadas por urgencia (grupos A/B/C en `preguntas-pendientes.md`) como preparación de la etapa de arquitectura, sin iniciarla.

---

## D-013 — Modelo de distribución SaaS comercial

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve OTR-03 de `preguntas-pendientes.md` (A1).
- **Documentos actualizados:** `preguntas-pendientes.md`.

### 1. Decisión

App Fitness 2.0 será un **producto SaaS comercial**, administrado y operado centralmente por el proveedor de la plataforma. Profesores y alumnos acceden con sus cuentas individuales, sin instalar, administrar ni mantener infraestructura propia.

### 2. Justificación

El público inicial son profesores independientes que gestionan alumnos remotos, sin recursos financieros, técnicos ni físicos para operar infraestructura on-premise. El modelo SaaS les ofrece una herramienta profesional sin trasladarles esa responsabilidad operativa.

### 3. Implicaciones funcionales y de producto aprobadas

- Plataforma administrada centralmente.
- Profesores y alumnos acceden con cuentas individuales (D-001).
- La infraestructura y la operación del servicio son responsabilidad del proveedor.
- Los profesores no requieren servidores ni instalaciones propias.
- El servicio permite a profesores independientes trabajar con alumnos en distintos países (D-010).
- Se mantiene el aislamiento entre profesores y las reglas de acceso de D-002.
- Coherente con D-010 (público) y D-011 (alcance).

### 4. Aspectos NO decididos (a analizar en las etapas correspondientes)

- Implementación técnica del multi-tenancy (base compartida, separadas o híbrida).
- Proveedor de infraestructura cloud.
- Estrategia de despliegue y escalabilidad.
- Planes comerciales, precios y modalidades de suscripción (ver OTR-06).
- Facturación, cobros y pasarelas de pago.
- Límites de uso por profesor o alumno.
- Modelo de soporte y operación.

La gestión comercial y financiera **dentro de la aplicación** sigue fuera del MVP (D-011); esto no impide que el producto tenga, más adelante, un modelo comercial de suscripción SaaS.

### Implicaciones para la preparación de arquitectura

- Queda fijado el marco de tenancy a nivel de producto: **un servicio centralizado multi-profesor**; la mecánica técnica (partición de datos, identificación de inquilino, aislamiento en consultas) es asunto de la fase de arquitectura, alimentado además por SEG-07 y D-002.
- Refuerza A1 restantes: EJE-02 (gobernanza de contenido compartido entre inquilinos) y SEG-07 (aislamiento verificable).

### Trazabilidad

- D-001 (cuentas) → D-002 (aislamiento) → … → D-012 (línea base) → **D-013 (SaaS comercial)**: la identidad individual de D-001 y el aislamiento de D-002 pasan a ser prerrequisitos de un servicio multi-inquilino operado centralmente para el público de D-010.

---

## D-014 — Principios de seguridad y privacidad

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve SEG-07 de `preguntas-pendientes.md` (A1).
- **Documentos actualizados:** `preguntas-pendientes.md`.

### Descripción

Ocho principios **obligatorios** para el diseño y desarrollo de App Fitness 2.0:

1. **Autenticación individual:** profesores y alumnos acceden mediante cuentas propias.
2. **Aislamiento:** ningún profesor puede acceder a los datos privados de otro profesor.
3. **Autorización por relación:** cada profesor accede únicamente a los alumnos con vinculación vigente y a la información autorizada.
4. **Validación en servidor:** operaciones y permisos se validan en backend; nunca se confía exclusivamente en identificadores, estados o permisos enviados por el cliente.
5. **Privacidad y compartición:** el alumno controla qué información personal e historial autoriza compartir con otros profesores.
6. **Trazabilidad:** registrar operaciones relevantes y cambios importantes, evitando contraseñas, credenciales y datos sensibles en logs.
7. **Protección de cuentas:** recuperación segura de contraseña, protección contra intentos automatizados y gestión segura de sesiones.
8. **Minimización de datos:** recopilar y conservar únicamente la información necesaria para las funcionalidades del producto y sus obligaciones aplicables.

### Alcance

- Requisitos obligatorios para diseño y desarrollo.
- **No** constituyen arquitectura técnica ni certificación de cumplimiento normativo. Mecanismos concretos, controles verificables, políticas de retención y requisitos legales se detallarán posteriormente (fase de arquitectura; preguntas SEG-05, USR-05, REL-04, REG-03).

### Trazabilidad con decisiones anteriores

- Codifica a nivel de requisitos las lecciones V1–V5 del sistema de muestra (`analisis-seguridad.md`, antecedente conservado): autenticación individual (vs. código compartido, V3/R1), autorización por relación (vs. V1), aislamiento (D-002), validación en servidor (vs. V5), minimización (vs. V2), logs sin sensibles (vs. V4).
- Principio 5 materializa D-002 §3; principio 7 concreta el alcance declarado en D-001; principio 6 conecta con REG-03; principio 8 con SEG-05.
- D-001 → D-002 → … → D-013 (SaaS) → **D-014 (principios de seguridad)**: en un servicio multi-inquilino, estos principios son la contrapartida obligatoria del tenancy centralizado.

### Complemento aprobado (2026-12-05): privacidad y retención de datos personales (SEG-05, resolución parcial)
Principios aprobados, sin elegir jurisdicción ni plazos:
1. El usuario dispone de **mecanismos para solicitar la exportación** de sus datos.
2. Existe un **procedimiento para solicitar la eliminación** de la cuenta.
3. Deben definirse **políticas de conservación, anonimización y eliminación**.
4. La plataforma permite **adaptar textos, plazos y requisitos a distintas jurisdicciones**.
5. Se **registra la aceptación de las condiciones y de la información de privacidad**.
6. **No se selecciona ninguna jurisdicción legal concreta.**
7. **No se definen todavía plazos** de retención ni de eliminación.
8. **No se asume que el MVP esté limitado a personas adultas.** Este punto queda pendiente de una decisión explícita.
9. La **validación legal por jurisdicción** es requisito previo al lanzamiento en cada mercado.
**Lecturas a confirmar** (no modifican ningún criterio aprobado):
- Estos principios concretan D-014 §8 (minimización) y no sustituyen la revisión legal ni constituyen cumplimiento normativo.
- Qué ocurre con los datos del alumno que el profesor conserva cuando el alumno elimina su cuenta no está definido. Depende de REL-05 y REG-07.
**Compatibilidad:** coherente con D-001 §4 y D-002 §4 (el alumno conserva cuenta e historial al finalizar una vinculación), D-010 (multi-país sin asumir países), D-014 §8, D-022 y D-030.
**Aspectos no decididos (SEG-05 sigue abierta):** base legal y consentimiento por jurisdicción; plazos de retención y eliminación (VPD-16); jurisdicciones y mercados (VPD-17); residencia de los datos; edad mínima y personas menores de edad; derechos de acceso del alumno a las notas privadas del profesor (REG-07); tratamiento de las invitaciones no aceptadas (RA-PRI-07).
**Estado:** SEG-05 parcialmente resuelta.
---

## D-015 — Administración de plataforma y gobernanza del catálogo

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve EJE-02 y USR-02 de `preguntas-pendientes.md` (A1 y A2 respectivamente).
- **Documentos actualizados:** `preguntas-pendientes.md`, `definicion-producto.md`.

### 1. Perfiles principales

1. **Administrador de plataforma:** administración global, gestión de cuentas, mantenedores, catálogo oficial de ejercicios, categorías, grupos musculares, equipamiento y configuraciones generales.
2. **Profesor:** administra sus alumnos, planificaciones y ejercicios personalizados.
3. **Alumno:** consulta planificaciones, registra entrenamientos y administra sus datos personales, lugares y equipamiento.

### 2. Gobernanza del catálogo

- El administrador mantiene el **catálogo oficial compartido**.
- Los profesores pueden crear **ejercicios personalizados** para sus planificaciones.
- Los profesores pueden **proponer** ejercicios para el catálogo oficial.
- Solo usuarios con **permisos administrativos** pueden aprobar, incorporar o modificar ejercicios del catálogo oficial.
- Los ejercicios usados en planificaciones e historiales **conservan su identidad y trazabilidad aunque el catálogo cambie**.

### 3. Privacidad administrativa

- Tener permisos administrativos **no concede automáticamente** acceso al contenido privado de planificaciones e historiales de alumnos.
- Los accesos excepcionales por soporte o administración deberán estar **justificados y auditados** (conecta con D-014 §6 y REG-03).
- Se podrán incorporar **niveles administrativos especializados** en el futuro; no es obligatorio implementarlos todos en el MVP (evolución: OTR-05).

### Implicaciones de producto

- El modelo de catálogo es **híbrido**: oficial (curado por administración) + personalizado por profesor. La identidad y trazabilidad de los ejercicios referenciados (inmutabilidad referencial) alimenta directamente PLA-06 (integridad prescripción↔ejecución) y la comparación planificación–ejecución.
- El perfil administrador de plataforma es propio del modelo SaaS (D-013): la administración interna queda definida con alcance y límites de privacidad.
- Los datos personales/lugares/equipamiento del alumno son administrados por el propio alumno (coherente con D-005).

### Trazabilidad

- D-001 (cuentas) → D-002 (aislamiento) → D-005 (equipamiento) → D-013 (SaaS) → D-014 (seguridad) → **D-015 (administración y gobernanza)**: define quién cura el contenido compartido y los límites de privacidad del administrador, cerrando la gobernanza del catálogo que la arquitectura necesita (ex-EJE-02).

---

## D-016 — Requisitos de equipamiento por ejercicio

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve EJE-04 de `preguntas-pendientes.md` (A1) y la definición general de EJE-05.
- **Documentos actualizados:** `preguntas-pendientes.md`.

### Descripción

Cada ejercicio del catálogo puede declarar **requisitos de equipamiento estructurados**:

1. **Múltiples implementos:** un ejercicio puede requerir varios elementos simultáneamente.
2. **Equipamiento obligatorio:** elementos indispensables para ejecutar el ejercicio tal como está definido.
3. **Equipamiento opcional:** elementos complementarios cuya ausencia no impide la ejecución.
4. **Alternativas de equipamiento:** elementos diferentes que permiten una variante válida del ejercicio.

La plataforma **compara los requisitos del ejercicio con el inventario** del lugar de entrenamiento seleccionado por el alumno (D-005). Cuando falta equipamiento obligatorio, puede **identificar la incompatibilidad** y **facilitar la selección de alternativas definidas por el profesor** (D-006, D-015).

### Límites de la decisión (no definido)

- Estructura técnica y modelo de datos.
- Algoritmo automático de equivalencias.
- Ponderaciones de similitud entre ejercicios.
- Cantidades, marcas, modelos o capacidades del equipamiento (GYM-07).
- Reglas avanzadas de sustitución.

### Implicaciones de producto

- Da soporte de datos al P0-8 (adaptación manual): la incompatibilidad deja de depender de la memoria del profesor.
- Las sugerencias automáticas (P1-14) se apoyan en esta relación, pero su algoritmo y ponderaciones siguen abiertos (EJE-07).
- Los requisitos de cada ejercicio del catálogo oficial se mantienen bajo la gobernanza de D-015.

### Trazabilidad

- D-005 (inventario por lugar) → D-006 (alternativas) → D-015 (catálogo híbrido) → **D-016 (requisitos por ejercicio)**: cierra el vínculo ejercicio↔inventario que conecta el catálogo con los lugares del alumno.

---

## D-017 — Versionado de planificaciones y protección de ejecuciones

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve PLA-06 de `preguntas-pendientes.md` (A1).
- **Documentos actualizados:** `preguntas-pendientes.md`.

### Reglas aprobadas

1. Cada modificación de una planificación por el profesor **genera una nueva versión**.
2. Cada entrenamiento ejecutado **conserva la referencia a la versión utilizada**.
3. Los entrenamientos completados y sus resultados **no se modifican retroactivamente**.
4. Una sesión que ya comenzó **conserva la versión con la que fue iniciada**.
5. Las sesiones que todavía no comenzaron **usan la versión vigente más reciente**.
6. Se conserva un **historial de modificaciones** que permite consultar qué cambió y cuándo.

### Ejemplo de comportamiento

Sesión prescrita como 3 × 10 con 60 kg; el profesor cambia después a 3 × 8 con 70 kg. Las ejecuciones anteriores conservan 3 × 10 con 60 kg; las sesiones futuras usan 3 × 8 con 70 kg; los resultados reales registrados permanecen intactos.

### Límites (no definido)

- Implementación técnica del versionado.
- Granularidad de las versiones.
- Políticas de restauración o eliminación.
- Tratamiento de modificaciones con una sesión parcialmente ejecutada, más allá de conservar la versión con la que comenzó.
- Estrategia de almacenamiento.

### Implicaciones de producto

- Garantiza que la comparación básica prescrito vs. ejecutado (P0-12) sea siempre contra lo que realmente se prescribió en el momento de la sesión, no contra el estado actual del plan.
- Se articula con la inmutabilidad referencial del catálogo (D-015) y con la trazabilidad prescrito→alternativa→ejecutado (D-006).
- El historial de modificaciones es una forma de trazabilidad en el sentido de D-014 §6.

### Trazabilidad

- D-003 (ejecución) → D-004 (bloques) → D-006 (sustitución) → D-007 (prescripción) → D-015 (inmutabilidad referencial del catálogo) → **D-017 (versionado)**: completa el esquema de integridad prescripción↔ejecución que la comparación P0 necesita.

---

## D-018 — Plataforma prioritaria y estrategia multidispositivo

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve MUL-01 de `preguntas-pendientes.md` (A1, última bloqueante).
- **Documentos actualizados:** `preguntas-pendientes.md`, `alcance-mvp.md` (referencia en §10).

### Decisión

El MVP de App Fitness 2.0 será una **aplicación web responsive**, compatible con móviles, tablets y computadores.

### Experiencias prioritarias

**Alumno: mobile-first**
- Consultar planificaciones durante el entrenamiento.
- Registrar series, repeticiones, cargas y resultados.
- Consultar historial.
- Gestionar lugares y equipamiento.

**Profesor y administrador: desktop-first**
- Crear y editar planificaciones.
- Gestionar alumnos y cuentas.
- Administrar catálogo y mantenedores.
- Revisar ejecuciones y supervisar resultados.

### Principios aprobados

1. Una misma plataforma y cuentas para todos los perfiles.
2. Diseño responsive para los distintos tamaños de pantalla.
3. Experiencia optimizada según las actividades principales de cada perfil.
4. Posibilidad de evolucionar posteriormente hacia aplicaciones nativas Android e iOS.

### Aspectos no decididos (etapa de arquitectura)

- Framework frontend.
- Lenguaje de programación.
- PWA frente a otras estrategias web.
- Tecnologías móviles nativas.
- Arquitectura frontend/backend.

### Implicaciones de producto

- El flujo de captura en gimnasio (D-003) se diseña para pantallas pequeñas y uso con una mano; la edición de bloques, semanas y prescripciones (D-004, D-007) se diseña para pantalla grande.
- La publicación como aplicación nativa pasa a ser evolución posterior, no requisito del MVP (D-012).
- **MUL-02 (uso sin conexión) sigue abierta**: D-018 no la resuelve, y tiene relevancia para el registro en gimnasios con mala señal.

### Trazabilidad

- D-010 (público: profesores independientes con alumnos remotos) → D-011 (enfoque deportivo) → D-012 (línea base del MVP) → **D-018 (plataforma)**: fija el canal sobre el que se entrega el MVP aprobado, sin elegir tecnología.

---

## D-019 — Una persona con roles de profesor y alumno

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** aprueba la ambigüedad A-01 identificada en `arquitectura/requisitos-arquitectonicos.md` §5. Se registra como USR-06 (resuelta) en `preguntas-pendientes.md`.
- **Documentos actualizados:** `preguntas-pendientes.md`.
- **Relación con D-001:** precisa que "cuenta individual" significa una cuenta por persona, no una cuenta por rol. No contradice D-001.

### Decisión

- Una persona puede tener **simultáneamente los roles de profesor y de alumno**.
- Usa **una única cuenta e identidad**, asociada a **un solo correo electrónico**.
- Puede operar en ambos roles **sin crear cuentas duplicadas**.
- Los permisos se mantienen **diferenciados según el rol y el contexto**.
- Tener ambos roles **no implica acceso automático a información protegida** ni excepciones a las reglas de autorización.

### Implicaciones de producto (registradas, sin decisión técnica)

- El correo electrónico identifica a la persona, no al rol. Un mismo correo no puede dar lugar a dos cuentas (una de profesor y otra de alumno).
- Las reglas de D-002 y D-014 se aplican **por rol y contexto**. En su rol de profesor, la persona accede solo a sus propios alumnos y planificaciones. En su rol de alumno, accede solo a sus propias planificaciones, ejecuciones e historial. Ser ambas cosas no mezcla esos datos.
- El historial personal del alumno (D-001 §4, D-002 §4) permanece independiente de la actividad que la misma persona realice como profesor.
- El rol de administrador de plataforma (D-015) sigue siendo un perfil distinto. Esta decisión no define si puede combinarse con los otros dos.

### Aspectos no decididos (quedan como pregunta)

- Cómo se incorpora el segundo rol, cómo se cambia de contexto y si se evita que una persona se vincule consigo misma (USR-07).
- Si un administrador de plataforma puede tener también rol de profesor o de alumno (USR-07).
- Qué ocurre al invitar a un correo que ya tiene cuenta (ambigüedad A-03, aún no registrada como pregunta).

### Trazabilidad

- D-001 (cuentas individuales, correo como identificador) → D-002 (aislamiento y autorización por relación) → D-014 (principios de seguridad) → D-015 (perfiles) → **D-019 (una identidad, varios roles)**: fija que la identidad es única por persona y que la autorización sigue separada por rol y contexto.
- Afecta al diseño del módulo de identidad y de autorización (requisitos RA-SEG-01, RA-SEG-02, RA-SEG-04 en `arquitectura/requisitos-arquitectonicos.md`) y desbloquea parcialmente el gate G2 del plan de trabajo (queda USR-07).

### Complemento aprobado (2026-12-05): incorporación de roles, contexto y combinaciones (USR-07)
1. Una identidad puede tener los roles de **profesor y alumno**.
2. Un **profesor puede convertirse en alumno aceptando una invitación**.
3. Un **alumno puede activar explícitamente su perfil de profesor sin crear otra cuenta**.
4. El **rol de alumno solo se obtiene mediante invitación** (D-001 §3).
5. La interfaz incorpora un **selector visible de contexto** y **muestra siempre el rol activo**.
6. El **servidor valida los permisos y el rol en cada operación** (D-014 §4).
7. **Cambiar de contexto no exige volver a autenticarse.**
8. Se **rechaza la auto-vinculación**: una persona no puede vincularse consigo misma como profesor y alumno.
9. El **rol de administrador de plataforma es exclusivo**: no se combina con los roles de profesor o alumno.
**Lecturas a confirmar** (no modifican ningún criterio aprobado):
- Como un correo identifica una sola cuenta (D-019), quien necesite ser administrador y profesor o alumno usa otra cuenta con otro correo.
- Un profesor invitado con el correo de su cuenta existente acepta autenticándose (D-020).
**Compatibilidad:** coherente con D-001 (los alumnos no se registran libremente; los profesores sí), D-014 §3 y §4, D-015 y D-021 (perfil de administrador distinto y con privilegios mínimos) y D-020 (invitación sin revelar cuentas).
**Aspectos no decididos:** qué ocurre con las vinculaciones y los datos si una persona desactiva un rol; el alta de administradores (USR-08) y su alcance operativo (USR-10); los estados visibles de la invitación (REL-07).
**Estado:** USR-07 resuelta.
---

## D-020 — Invitación de alumnos sin revelar la existencia de cuentas

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** aprueba la ambigüedad A-03 de `arquitectura/requisitos-arquitectonicos.md` §5 y resuelve REL-06 de `preguntas-pendientes.md`.
- **Documentos actualizados:** `preguntas-pendientes.md`, `arquitectura/requisitos-arquitectonicos.md`, `arquitectura/plan-trabajo.md`.
- **Relación con D-001:** D-001 §3 describe la invitación como el medio para que el alumno cree su cuenta. D-020 la extiende al caso de un correo que ya tiene cuenta. No contradice D-001, que mantiene la aceptación explícita del alumno.

### Comportamiento aprobado

1. El profesor puede invitar **cualquier dirección de correo**, esté registrada o no.
2. El sistema **no revela al profesor** si el correo ya tiene una cuenta.
3. Si existe una cuenta, su titular recibe una invitación y puede **aceptarla o rechazarla autenticándose**.
4. Si no existe, la persona recibe una invitación para **registrarse** y, posteriormente, aceptar el vínculo.
5. En ambos casos, el vínculo profesor–alumno **solo se crea después de la aceptación explícita del alumno**.
6. **No se crean cuentas duplicadas** (coherente con D-019: una persona, una cuenta).

### Implicaciones de producto (registradas, sin decisión técnica)

- Lo que el profesor puede observar tras invitar es el mismo, exista o no la cuenta. Esto protege la privacidad de las personas (D-014 §5 y §8) y evita que la función de invitar sirva para averiguar qué correos están registrados.
- Un profesor puede ser invitado como alumno por otro profesor sin crear una cuenta nueva (D-019). La aceptación se hace desde la misma cuenta y en el contexto de alumno.
- La invitación no otorga acceso a nada: el acceso del profesor al alumno nace con la vinculación vigente (D-002).

### Aspectos no decididos (quedan como pregunta)

- Qué estados de la invitación ve el profesor (pendiente, aceptada, rechazada, vencida) sin revelar indirectamente si existe una cuenta, y qué límites de uso evitan el abuso de las invitaciones (REL-07).
- Vigencia de la invitación y reglas de contraseña y sesión (VPD-15, USR-05).
- Contenido del mensaje de invitación y qué información del profesor se muestra al invitado antes de aceptar (REL-07).
- Administración de múltiples roles en una misma cuenta: **sigue pendiente en USR-07**. D-020 no la resuelve.
- Finalización de la vinculación (REL-03).

### Trazabilidad

- D-001 (invitación y aceptación) → D-002 (acceso por vinculación vigente) → D-014 (privacidad y minimización) → D-019 (una identidad, varios roles) → **D-020 (invitación sin revelar cuentas)**: fija el flujo de entrada de un alumno de forma coherente con la identidad única y con la privacidad de los correos.
- Afecta a RA-SEG-13, RA-SEG-01 y al nuevo RA-PRI-09 en `arquitectura/requisitos-arquitectonicos.md`; es parte del gate G2 del plan de trabajo.

---

## D-021 — Privilegios mínimos del administrador de plataforma

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** aprueba la ambigüedad A-02 de `arquitectura/requisitos-arquitectonicos.md` §5. Se registra como USR-09 (resuelta) en `preguntas-pendientes.md`.
- **Documentos actualizados:** `preguntas-pendientes.md`, `arquitectura/requisitos-arquitectonicos.md`, `arquitectura/plan-trabajo.md`.
- **Relación con D-015:** D-015 §3 ya establecía que los permisos administrativos no dan acceso automático al contenido privado. D-021 fija el principio general y precisa qué puede hacer el administrador.

### Principio aprobado: privilegios mínimos

1. El administrador de plataforma puede **gestionar cuentas, estados, roles y vinculaciones**.
2. Puede **consultar la información operativa necesaria** para administrar y dar soporte a la plataforma.
3. **No tiene acceso automático** a planificaciones, entrenamientos, resultados ni contenido privado de profesores y alumnos.
4. Los **accesos excepcionales** a contenido privado requieren **justificación y auditoría**.
5. El rol de administrador global **no implica acceso irrestricto** a los datos de los usuarios.

### Implicaciones de producto (registradas, sin decisión técnica)

- La administración de la plataforma y el acceso al contenido de entrenamiento son capacidades separadas. Ser administrador global no concede la segunda.
- La gestión de vinculaciones por el administrador convive con D-020: el vínculo profesor–alumno solo se crea tras la aceptación explícita del alumno. Qué puede hacer exactamente el administrador sobre una vinculación queda como pregunta (USR-10).
- Coherente con D-014 §2, §3, §6 y §8, y con D-002: el aislamiento y la autorización por relación no tienen excepciones por rol administrativo.

### Aspectos no decididos (quedan como pregunta)

No se definen procedimientos de soporte ni detalles técnicos. Quedan abiertos:

- Qué datos concretos forman la "información operativa necesaria" (USR-10).
- Qué se entiende por justificación, quién puede autorizar un acceso excepcional, por cuánto tiempo y si se informa al titular de los datos (USR-10, REG-03).
- Alcance de "gestionar vinculaciones" y de "gestionar roles" frente a D-019 y D-020 (USR-10, USR-07).
- Alta y retiro de administradores (USR-08).
- Qué actividad administrativa se audita y quién consulta la auditoría (REG-03).

### Trazabilidad

- D-002 (aislamiento) → D-014 (principios de seguridad y privacidad) → D-015 (administración y gobernanza) → **D-021 (privilegios mínimos)**: cierra el alcance del rol de mayor alcance en un servicio multi-inquilino (D-013) sin excepciones al aislamiento.
- Afecta a RA-SEG-07, RA-SEG-16 (nuevo), RA-AUD-03 y RA-OPE-03 en `arquitectura/requisitos-arquitectonicos.md`; forma parte del diseño de autenticación y autorización (gate G2).

---

## D-022 — Clasificación de la información privada del profesor

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** aprueba la ambigüedad A-05 de `arquitectura/requisitos-arquitectonicos.md` §5. Se registra como SEG-08 (resuelta) en `preguntas-pendientes.md`.
- **Documentos actualizados:** `preguntas-pendientes.md`, `arquitectura/requisitos-arquitectonicos.md`, `arquitectura/plan-trabajo.md`.

### Información privada del profesor

1. **Planificaciones propias**, incluidos borradores y plantillas personales.
2. **Ejercicios personalizados** que todavía no forman parte del catálogo oficial.
3. **Notas, observaciones y evaluaciones privadas** sobre alumnos.
4. **Configuraciones y preferencias personales.**
5. **Información de trabajo** que el profesor no haya decidido compartir.

### Reglas complementarias

- El alumno vinculado accede a las planificaciones destinadas a él y a la información que corresponda a su relación.
- El alumno **no** accede a borradores, plantillas personales ni notas internas del profesor.
- El administrador de plataforma **no obtiene acceso automático** a estos contenidos (D-021).
- Se mantienen las reglas de autorización y compartición de D-002.

### Implicaciones de producto (registradas, sin decisión técnica)

- Esta clasificación completa lo que significa "datos privados" en D-002 y D-014 §2: ningún otro profesor accede a ellos.
- El profesor distingue entre lo que trabaja para sí (borradores, plantillas, notas) y lo que entrega al alumno. Esa frontera aparece por primera vez en una decisión.
- El principio 5 de D-014 (el alumno controla la compartición de su información) no se modifica. D-022 habla de la información del profesor, y la frase "no haya decidido compartir" sugiere que el profesor podría compartir parte de ella. Esa posibilidad no está definida.

### Aspectos no decididos (quedan como pregunta; no se inventan reglas)

- Cuándo una planificación deja de ser borrador y queda "destinada" al alumno, y cómo se relaciona con el versionado de D-017 (PLA-12).
- Si el profesor puede compartir su información de trabajo (plantillas, ejercicios personalizados) y cómo (PLA-13).
- Si las notas, observaciones y evaluaciones privadas forman parte del MVP, cómo se tratan al terminar la vinculación y qué derechos de acceso tiene el alumno sobre datos que lo describen (REG-07, REL-05, SEG-05).
- Qué ocurre con las planificaciones que usan un ejercicio personalizado cuando este pasa al catálogo oficial (ambigüedad A-08, EJE-10).

### Trazabilidad

- D-002 (aislamiento y autorización por relación) → D-014 (principios de seguridad) → D-015 (catálogo híbrido y ejercicios personalizados) → D-021 (privilegios mínimos del administrador) → **D-022 (información privada del profesor)**: define el alcance concreto del aislamiento entre profesores.
- Afecta a RA-SEG-04, RA-SEG-07 y al nuevo RA-SEG-17 en `arquitectura/requisitos-arquitectonicos.md`.

---

## D-023 — Versionado integral de la planificación

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** aprueba la ambigüedad A-06 de `arquitectura/requisitos-arquitectonicos.md` §5 (unidad que se versiona). Se registra como PLA-14 (resuelta) en `preguntas-pendientes.md`.
- **Documentos actualizados:** `preguntas-pendientes.md`, `arquitectura/requisitos-arquitectonicos.md`, `arquitectura/plan-trabajo.md`.
- **Relación con D-017:** D-017 estableció el versionado y dejó fuera su granularidad. D-023 define la unidad. No modifica las reglas de D-017.

### Decisión

1. Cada modificación de una planificación genera una **nueva versión completa**.
2. Cada versión conserva una **fotografía integral** de su contenido.
3. Las sesiones iniciadas **mantienen la versión con la que comenzaron**.
4. Las sesiones no iniciadas **utilizan la versión vigente más reciente**.
5. El historial permite **identificar los cambios entre versiones**.

### Implicaciones de producto (registradas, sin decisión técnica)

- La unidad de versionado es la planificación completa. No se versionan por separado bloques, semanas, sesiones ni ejercicios.
- Cada versión se puede consultar tal como estaba, sin depender de las versiones posteriores.
- Cada modificación, por pequeña que sea, produce una versión completa. Esto incide en el volumen de datos que se acumula (RA-ESC-03, VPD-05). No se define aquí cómo se almacena.

### Aspectos que siguen pendientes (no se amplía la decisión)

- **PLA-10:** restauración de versiones anteriores, eliminación de versiones y granularidad de los cambios históricos (cuánto detalle muestra el historial de cambios entre versiones).
- **PLA-11:** comportamiento de las series parcialmente ejecutadas cuando cambia la versión.
- **PLA-12:** si los borradores generan versiones y cuándo una planificación queda destinada al alumno. D-023 no lo aclara.

### Trazabilidad

- D-003 (ejecución) → D-004 (estructura) → D-017 (versionado y protección de ejecuciones) → D-022 (borrador vs. destinada al alumno) → **D-023 (versionado integral)**: completa el modelo de integridad entre prescripción y ejecución definiendo qué se versiona.
- Afecta a RA-INT-01, RA-INT-11 (nuevo), RA-AUD-04 y RA-ESC-03 en `arquitectura/requisitos-arquitectonicos.md`.

---

## D-024 — Fechas de planificación y registro de ejecución

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve parcialmente la ambigüedad A-07 de `arquitectura/requisitos-arquitectonicos.md` §5 (registrada como OTR-07 en `preguntas-pendientes.md`).
- **Documentos actualizados:** `preguntas-pendientes.md`, `arquitectura/requisitos-arquitectonicos.md`, `arquitectura/plan-trabajo.md`.

### Criterios aprobados

1. Las planificaciones se organizan mediante **bloques, semanas y sesiones asociadas a días** y, cuando corresponda, **fechas**.
2. **No existen horarios obligatorios, turnos ni reservas** para realizar las sesiones.
3. El alumno **decide libremente en qué momento del día entrena**.
4. El sistema **registra automáticamente la fecha real de ejecución**, sin exigir que el alumno la ingrese manualmente.
5. La **hora exacta** puede conservarse como dato técnico interno, pero **no tiene relevancia funcional** ni debe mostrarse como requisito al alumno o al profesor.
6. La **zona horaria** debe permitir interpretar correctamente la fecha de ejecución, especialmente cuando profesor y alumno están en países distintos.
7. **No se introduce una agenda horaria** ni restricciones que impidan consultar o ejecutar una sesión por diferencias de zona horaria.

### Revisión de compatibilidad con decisiones anteriores

No se encontraron contradicciones. Se registran estas lecturas:

| Decisión | Lectura de compatibilidad |
|---|---|
| D-003 (ejecución real) | D-003 define lo que registra el alumno (ejercicio, carga, repeticiones, resultado por serie). La fecha no figura entre esos datos: la registra el sistema (criterio 4). El registro retroactivo sigue abierto en REG-05. |
| D-004 (bloques, semanas, sesiones) | D-024 precisa que las sesiones se asocian a días y, cuando corresponda, a fechas. Cuándo corresponde no está definido (PLA-15). |
| D-017 (versionado y protección de ejecuciones) | "Sesión que ya comenzó" se entiende como un hecho (el alumno empezó a ejecutarla), no como una hora del día. **Lectura a confirmar.** |
| D-018 (web responsive, alumno mobile-first) | Registrar la fecha automáticamente reduce la interacción en el gimnasio. No hay conflicto. |
| D-023 (versionado integral) | El historial de modificaciones de una planificación identifica "cuándo" cambió (D-017 §6, D-023 §5). El criterio 5 se refiere a la ejecución del alumno. **Lectura a confirmar:** no elimina la trazabilidad temporal de las modificaciones ni de la auditoría (D-014 §6). |
| D-010 (profesor en Chile, alumno en España) | Es el escenario que motiva los criterios 6 y 7. |

### Implicaciones de producto (registradas, sin decisión técnica)

- El producto no gestiona agenda: no hay turnos, reservas ni ventanas horarias. Una sesión puede consultarse y ejecutarse en cualquier momento.
- La diferencia de zona horaria entre profesor y alumno nunca bloquea una acción.

### Aspectos no decididos (quedan como pregunta)

- **Qué zona horaria define la fecha de una ejecución** y cómo ve esa fecha cada parte. D-024 exige que se interprete correctamente, pero no fija la regla (OTR-07).
- **Cuándo una sesión tiene fecha asociada** y qué ocurre si el alumno entrena en un día distinto al asociado (PLA-15, con PLA-08).
- Si se puede mostrar la hora de forma informativa (D-024 dice que no es requisito, no que esté prohibido mostrarla) (OTR-07).
- Registro retroactivo del alumno (REG-05).

### Estado de A-07

**Parcialmente resuelta.** Están decididos el registro automático de la fecha de ejecución, la ausencia de horarios y de restricciones por zona horaria, y el carácter interno de la hora exacta. Sigue abierta la regla de la zona horaria que define la fecha (OTR-07) y la asociación de sesiones a días y fechas (PLA-15).

### Trazabilidad

- D-003 (ejecución) → D-004 (estructura) → D-010 (alumnos en otros países) → D-017/D-023 (versionado) → D-018 (mobile-first) → **D-024 (fechas y registro automático)**: define cómo se trata el tiempo en el producto sin introducir agenda ni restricciones horarias.
- Afecta a RA-GLO-01, RA-INT-12 (nuevo) y RA-USA-06 (nuevo) en `arquitectura/requisitos-arquitectonicos.md`.

---

## D-025 — Etiquetas descriptivas de sesión y fecha efectiva de ejecución

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve PLA-15 de `preguntas-pendientes.md` (asociación de sesiones a días y fechas), planteada por D-024 §1.
- **Documentos actualizados:** `preguntas-pendientes.md`, `arquitectura/requisitos-arquitectonicos.md`, `arquitectura/plan-trabajo.md`.
- **Relación con D-024:** D-025 precisa el criterio 1 de D-024 ("sesiones asociadas a días y, cuando corresponda, fechas") y es coherente con su criterio 4 (registro automático de la fecha real de ejecución).

### Criterios aprobados

1. Las etiquetas de las sesiones, como «Martes 29», «Miércoles 30» o «Jueves 1», son **títulos o referencias descriptivas asignadas por el profesor**.
2. **No representan** fechas obligatorias, vencimientos, turnos ni compromisos de calendario.
3. El alumno puede realizar una sesión **en cualquier otro día**, sin restricciones por la etiqueta asignada.
4. La **identidad de la sesión planificada** se mantiene independientemente del día en que se ejecute.
5. El sistema **registra automáticamente la fecha real de ejecución**, conforme a D-024.
6. Se mantiene la **distinción entre la referencia descriptiva de la sesión y la fecha efectiva de ejecución**.

### Implicaciones de producto (registradas, sin decisión técnica)

- La etiqueta de una sesión es un dato del profesor y la fecha de ejecución es un dato del sistema. Son datos distintos y no se sustituyen entre sí.
- Ejecutar una sesión un día distinto al que sugiere su etiqueta no es una desviación ni un incumplimiento. La comparación entre lo prescrito y lo ejecutado (D-003) se hace sobre la sesión planificada, no sobre el día.
- Confirma la ausencia de agenda y de restricciones horarias de D-024.
- Antecedente: el sistema de muestra ya usaba encabezados por día en las planillas de alumnos (ver `analisis-backend.md`). D-025 define su significado en el producto nuevo: son referencias descriptivas.

### Aspectos no decididos (no se amplía la decisión)

- Qué zona horaria define la fecha efectiva de ejecución y cómo la ve cada parte (OTR-07).
- Si el orden de ejecución de las sesiones es libre o sugerido, y cómo se representa una sesión que no se ejecutó (PLA-08, REG-06). D-025 permite hacer una sesión "en cualquier otro día", pero no dice nada sobre el orden.
- Cómo se identifica una misma sesión entre versiones sucesivas de la planificación para mostrar los cambios entre versiones (PLA-10, D-023).
- Si existen fechas planificadas a nivel de bloque o semana (inicio y fin de un bloque) y su relación con la vigencia (PLA-04, PLA-08). D-025 trata solo las etiquetas de sesión.

### Estado de PLA-15

**Resuelta.** Con D-025 queda definido que las etiquetas no son fechas obligatorias, que el alumno puede ejecutar la sesión cualquier día y que la identidad de la sesión es independiente del día de ejecución.

### Trazabilidad

- D-003 (ejecución) → D-004 (bloques, semanas, sesiones) → D-017/D-023 (versionado) → D-024 (fechas y registro automático) → **D-025 (etiquetas descriptivas)**: fija qué significa el día asociado a una sesión.
- Afecta a RA-INT-12, RA-INT-13 (nuevo), RA-USA-06 y RA-GLO-01 en `arquitectura/requisitos-arquitectonicos.md`.

---

## D-026 — Orden sugerido de las sesiones

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve PLA-08 de `preguntas-pendientes.md`.
- **Documentos actualizados:** `preguntas-pendientes.md`, `arquitectura/requisitos-arquitectonicos.md`, `arquitectura/plan-trabajo.md`.
- **Relación con D-024 y D-025:** continúa su línea (sin agenda ni compromisos de calendario). D-025 permitía ejecutar una sesión cualquier día pero no trataba el orden entre sesiones. D-026 lo trata.

### Criterios aprobados

1. El profesor puede establecer un **orden sugerido** para las sesiones de una planificación.
2. El alumno puede **ejecutar las sesiones en un orden diferente**.
3. Alterar el orden sugerido **no constituye incumplimiento** ni **bloquea** la consulta o la ejecución.
4. La planificación **conserva el orden definido originalmente** por el profesor.
5. El historial debe reflejar el **orden y las fechas reales de ejecución**, sin confundirlos con el orden sugerido.

### Implicaciones de producto (registradas, sin decisión técnica)

- Son dos datos distintos: el orden sugerido pertenece a la planificación (y por tanto a su versión, D-023) y el orden real de ejecución pertenece al historial del alumno.
- Coherente con D-024 y D-025: ni las fechas, ni las etiquetas, ni el orden son compromisos de calendario.
- **Lectura a confirmar sobre la pregunta original de PLA-08:** PLA-08 preguntaba cómo representar semanas incompletas y pausas (viaje, lesión, vacaciones) y si el bloque se desplaza, se congela o tiene huecos. Con D-024, D-025 y D-026 la planificación no está atada a fechas ni a un orden obligatorio. Por eso una pausa se refleja como un período sin ejecuciones en el historial, y el plan no se desplaza ni se congela. Esta lectura es una consecuencia de las decisiones aprobadas y no una regla nueva. Cualquier regla adicional queda fuera de esta decisión.

### Aspectos no decididos (no se amplía la decisión)

- Cómo se representa una **sesión que no se ejecutó** y cómo se muestra el avance del alumno en la planificación (PLA-16). Es distinto de REG-06, que trata las series incompletas, los ejercicios omitidos y los sustituidos, y que **sigue pendiente** y es independiente.
- Cómo trata la progresión semana a semana (PLA-03, PLA-09) una ejecución en orden distinto al sugerido.
- Relación entre bloques (PLA-05): D-026 trata el orden de las sesiones de una planificación.
- Efecto de las pausas sobre la vigencia (PLA-04).
- Qué zona horaria define la fecha real de ejecución (OTR-07).

### Estado de PLA-08

**Resuelta** por D-026, con la lectura anterior sobre pausas y semanas incompletas pendiente de tu confirmación. Los aspectos residuales están en PLA-16, PLA-03, PLA-09, PLA-04 y OTR-07.

### Trazabilidad

- D-004 (bloques, semanas, sesiones) → D-017/D-023 (versionado) → D-024 (fechas) → D-025 (etiquetas) → **D-026 (orden sugerido)**: completa el tratamiento flexible del tiempo en la planificación.
- Afecta a RA-INT-14 (nuevo) y RA-USA-06 en `arquitectura/requisitos-arquitectonicos.md`.

---

## D-027 — Vigencia mensual y sesiones pendientes

- **Fecha de aprobación:** 2026-12-05
- **Última actualización:** 2026-12-05 (primera aclaración sobre la relación entre servicio, vigencia y pago; segunda aclaración sobre la independencia entre la vigencia del servicio y la de cada planificación; tercera aclaración sobre la regla de vigencias para iniciar sesiones; cuarta aclaración sobre la vigencia de las planificaciones y la diferencia entre sesión de acceso y sesión de entrenamiento; quinta aclaración sobre la independencia entre la vigencia de la planificación y la duración de sus bloques; sexta aclaración consolidada sobre fechas de las planificaciones, sesiones de entrenamiento y renovación del servicio; séptima aclaración consolidada sobre inicio y finalización de entrenamientos, sesiones pendientes y seguimiento del progreso, que incorpora la finalización con series incompletas y las seis interpretaciones confirmadas el 2026-12-05). Es la misma decisión actualizada, no una decisión nueva.
- **Estado:** Aprobada
- **Origen:** nueva decisión de producto. Resuelve parcialmente PLA-04, PLA-16 y COM-02, que siguen abiertas en lo que esta decisión no cubre.
- **Documentos actualizados:** `preguntas-pendientes.md`, `arquitectura/requisitos-arquitectonicos.md`, `arquitectura/plan-trabajo.md`.

### Criterios aprobados

1. La planificación del profesor contempla, como regla general, un **período mensual de servicio**.
2. El alumno es **responsable de realizar las sesiones dentro del período** contratado.
3. No completar todas las sesiones dentro del período **no genera una extensión automática**.
4. Al finalizar el período, la planificación **permanece disponible como registro histórico**, pero **no se puede continuar ejecutando sin renovar el servicio**.
5. Las sesiones no ejecutadas **se conservan como pendientes en el historial**. No se eliminan ni se consideran completadas.
6. El sistema **no interpreta automáticamente** la ausencia de ejecuciones como vacaciones, lesión, abandono o solicitud de pausa.
7. El alumno comunica estas situaciones al profesor por **canales externos**. El profesor decide cómo gestionar la planificación y sus futuras publicaciones.
8. No se debe **avanzar, extender ni reanudar** automáticamente una planificación por el simple paso del tiempo.

> **Nota de lectura (2026-12-05):** los aspectos que las aclaraciones 1 a 5 señalan como pendientes quedan resueltos por las aclaraciones sexta y séptima, salvo los que se listan en «Aspectos no decididos». Se conservan los textos originales como antecedente.

### Aclaración aprobada: relación entre servicio, vigencia y pago

1. El **servicio** corresponde al período contratado entre profesor y alumno, normalmente mensual.
2. La **vigencia** determina durante qué período el alumno puede ejecutar sus planificaciones.
3. El **estado del pago es independiente** de la vigencia del servicio.
4. Si existe retraso o vencimiento del pago, el profesor **puede decidir mantener vigente** el servicio.
5. El profesor puede mantener esa vigencia **durante el tiempo que estime conveniente**. No existe un período de gracia obligatorio ni un límite temporal impuesto por la plataforma.
6. La plataforma debe **respetar la decisión del profesor** de mantener o no vigente el servicio.
7. Las planificaciones y ejecuciones **históricas se conservan** independientemente de la vigencia.
8. El **fin de la vigencia impide continuar ejecutando** planificaciones, salvo que el profesor decida mantener o renovar el servicio.

### Segunda aclaración aprobada: vigencia del servicio y vigencia de las planificaciones

1. La **vigencia del servicio** contratado entre profesor y alumno es **independiente de la vigencia de cada planificación**.
2. El servicio **puede continuar vigente aunque una planificación haya terminado**.
3. Mientras el servicio esté vigente, el profesor **puede publicar nuevas planificaciones**.
4. El **fin de una planificación no implica el fin del servicio**.
5. El **fin del servicio no elimina** las planificaciones ni las ejecuciones históricas.

**Lecturas a confirmar** (no modifican ningún criterio aprobado; precisan a qué evento se refiere cada uno):

- La "vigencia" de la primera aclaración (criterios 2 a 5 y 8) es la **vigencia del servicio**. Cada planificación tiene su **propia vigencia**, que es la dimensión "vigencia de la planificación" de D-008.
- El "período mensual de servicio" (criterio 1) y "renovar el servicio" (criterio 4) se refieren al **servicio**. Que termine una planificación no obliga a renovar el servicio mientras este siga vigente.
- Esta aclaración **no dice** si ejecutar una planificación exige que estén vigentes a la vez el servicio y la propia planificación, ni qué define el fin de una planificación. La primera cuestión la resuelve la tercera aclaración (para iniciar una sesión nueva, sí). La segunda la resuelve la cuarta aclaración (fechas de inicio y término explícitas definidas por el profesor).

### Tercera aclaración aprobada: regla de vigencias para iniciar sesiones

1. Para **iniciar una nueva sesión** deben estar vigentes **tanto el servicio** entre profesor y alumno **como la planificación específica**.
2. Si **cualquiera** de esas vigencias termina, el alumno **no puede iniciar nuevas sesiones** de esa planificación.
3. El **acceso histórico** a planificaciones y ejecuciones **se conserva**.
4. Una sesión iniciada mientras ambas vigencias estaban activas **puede terminarse** aunque alguna de ellas venza durante su ejecución.

**Alcance:** esta aclaración resuelve la pregunta de si ejecutar exige ambas vigencias a la vez (para iniciar una sesión, sí). No define qué acción constituye "iniciar" una sesión, ni si existe un plazo para terminar una sesión iniciada, ni qué define el fin de una planificación (resuelto por la cuarta aclaración). Los demás aspectos siguen pendientes (PLA-04).

### Cuarta aclaración aprobada: vigencia de las planificaciones y sesión de acceso frente a sesión de entrenamiento

**A. Vigencia de las planificaciones**

1. Cada planificación tiene una **fecha de inicio y una fecha de término definidas explícitamente por el profesor**.
2. La vigencia de cada planificación es **independiente** de la vigencia del servicio entre profesor y alumno.
3. Las fechas de vigencia **determinan cuándo se pueden iniciar sesiones de entrenamiento**, respetando la regla de que también debe estar vigente el servicio.

**B. Sesión de acceso y sesión de entrenamiento**

1. Se distingue explícitamente la **sesión de acceso o autenticación** a la aplicación de la **sesión de entrenamiento**.
2. El usuario **siempre puede ingresar a su cuenta**, independientemente de que el servicio o una planificación estén vencidos.
3. Las restricciones de vigencia del servicio y de la planificación afectan el **inicio de nuevas sesiones de entrenamiento**, no el acceso a la aplicación.
4. El usuario **conserva el acceso a su información e historial** conforme a sus permisos, aunque no pueda iniciar nuevos entrenamientos.

**Terminología:** en las decisiones D-003 a D-027, "sesión" significa sesión de entrenamiento (la que el profesor planifica y el alumno ejecuta). La "sesión de acceso" es la de autenticación a la que se refiere la gestión de sesiones de D-014 §7.

**Lecturas a confirmar** (no modifican ningún criterio aprobado):

- B.2 se refiere a las vigencias del servicio y de la planificación. No se entiende que anule los bloqueos de seguridad (D-014 §7) ni los estados de cuenta que administra el administrador (D-021).
- La fecha de término de una planificación es el límite de esa planificación. No es una fecha de las etiquetas de sesión: D-025 mantiene que estas son descriptivas.
- B no resuelve si el profesor conserva el acceso cuando incumple una obligación con la plataforma: D-028 §5 prohíbe asumir ese efecto y sigue pendiente en OTR-08.

**Alcance:** esta aclaración resuelve qué define el fin de una planificación (las fechas explícitas del profesor). No define la granularidad ni la zona horaria de esas fechas, ni su relación con el período del servicio (la relación con los bloques la resuelve la quinta aclaración), ni si el profesor puede modificarlas, ni qué ve el alumno antes de la fecha de inicio. La consulta del contenido antes de esa fecha queda resuelta por D-029 (corrección): no se puede. Los demás aspectos siguen pendientes (PLA-04).

### Quinta aclaración aprobada: vigencia de la planificación y duración de los bloques

1. La **vigencia de una planificación** y la **duración de sus bloques** son conceptos **independientes**.
2. Las fechas de inicio y término de la planificación determinan el **período durante el cual se pueden iniciar sesiones de entrenamiento**, respetando también la vigencia del servicio.
3. La duración o la cantidad de semanas de los bloques **no modifica ni extiende automáticamente** la vigencia de la planificación.
4. Si la estructura de bloques **no cabe** dentro del período definido, **corresponde al profesor** ajustar las fechas o el contenido de la planificación.

**Lecturas a confirmar** (no modifican ningún criterio aprobado):

- D-004 mantiene que el profesor define la duración de cada bloque. Esta aclaración establece que esa duración no determina la vigencia de la planificación.
- Ajustar las fechas o el contenido es una modificación del profesor, y por tanto genera una nueva versión de la planificación (D-023).
- El punto 4 dice a quién corresponde el ajuste. No dice si la plataforma advierte o valida cuando la estructura no cabe, ni si permite publicar esa planificación. Eso queda pendiente (PLA-04).

### Sexta aclaración aprobada (consolidada): fechas de las planificaciones, sesiones de entrenamiento y renovación del servicio

**B. Fechas y vigencia de las planificaciones**

1. Las fechas de inicio y término de las planificaciones son **fechas de calendario, sin horas obligatorias**.
2. Ambas fechas son **inclusivas**.
3. **No se requiere configurar ni solicitar una zona horaria** para interpretar las fechas de inicio y término de una planificación.
4. Los registros de ejecución **pueden almacenar timestamps como información técnica de inserción**. Esto no implica que el usuario deba interactuar con zonas horarias ni que las fechas de planificación deban convertirse según una zona horaria.
5. El profesor **puede modificar las fechas** de una planificación publicada o en curso. El cambio genera una nueva versión integral (D-023).
6. Las modificaciones **no alteran ejecuciones ya registradas** ni cambian la versión asociada a sesiones que ya fueron iniciadas.
7. Si la estructura de bloques excede el período de vigencia, la plataforma **debe advertirlo, pero permitir publicar** si el profesor confirma expresamente.
8. La duración de los bloques no modifica automáticamente las fechas de vigencia (ya fijado por la quinta aclaración).

**C. Sesiones de entrenamiento**

1. Una sesión de entrenamiento se considera **iniciada** cuando el alumno pulsa explícitamente la acción «**Iniciar entrenamiento**».
2. Al iniciar, queda **asociada a la versión** de planificación correspondiente (D-017, D-023).
3. Si el servicio o la planificación vencen durante una sesión ya iniciada, el alumno **puede terminarla**.
4. Una sesión iniciada **no tiene un plazo de vencimiento automático** para ser terminada.
5. Las sesiones **pendientes** al finalizar una planificación **no se trasladan ni se completan automáticamente**.
6. El **profesor decide** si incorpora sesiones pendientes a otra planificación.
7. **No se permite registrar retroactivamente** como iniciada dentro de la vigencia una sesión que nunca fue iniciada durante ese período.
8. Una sesión efectivamente iniciada dentro de la vigencia **puede completarse y registrarse posteriormente**, aunque la vigencia haya terminado.

**D. Vigencia y renovación del servicio**

1. La **renovación** del servicio entre profesor y alumno requiere una **acción explícita del profesor**.
2. Esa acción **extiende la vigencia** del servicio.
3. El sistema debe **conservar quién realizó la renovación** y las fechas anteriores y nuevas.
4. El servicio admite **duraciones configurables**, no exclusivamente mensuales.
5. La renovación **no exige registrar un pago en la plataforma** durante el MVP.
6. La vigencia del servicio **continúa siendo independiente** de la vigencia de cada planificación.
7. **No se introduce una dependencia automática** entre pagos y vigencia del servicio.

**Lecturas a confirmar** (no modifican ningún criterio aprobado):

- **"Mantener" y "renovar" el servicio** (primera aclaración, criterios 4, 5 y 8) se materializan con la misma acción explícita del profesor que extiende la vigencia (D1 y D2). Es coherente con los criterios 3 y 8 originales: no hay extensión automática.
- **Modificar las fechas** de una planificación publicada genera una nueva versión integral que, según D-029, queda en borrador y requiere una nueva publicación explícita. Mientras no se publique, se entiende que siguen vigentes las fechas de la última versión publicada.
- **Corresponde al profesor ajustar** (quinta aclaración, punto 4) es una responsabilidad. B7 añade que la plataforma advierte y que el profesor puede publicar confirmando expresamente.
- **"Sesión iniciada"** de D-017 §4 y D-023 se entiende como la sesión en la que el alumno pulsó «Iniciar entrenamiento» (C1). D-017 no se modifica.

**Sobre OTR-07 y la zona horaria.** Quedan resueltos: las fechas de planificación son fechas de calendario sin zona horaria (B1 a B3), y los timestamps de ejecución son información técnica de inserción sin interacción del usuario con zonas horarias (B4). **No hay contradicción con D-024**: D-024 §5 ya trata la hora exacta como dato técnico interno y su §6 pide que la zona horaria permita interpretar correctamente la fecha de ejecución; B4 es compatible con ello. D-024 no se modifica. Queda pendiente, y no se inventa, qué determina la fecha de calendario de una ejecución y la fecha de referencia («hoy») al comprobar el período inclusivo, cuando profesor y alumno están en países distintos y sin pedir zona al usuario (OTR-07).

**Alcance:** esta aclaración no define el registro comercial de renovaciones, los pagos parciales ni la asociación del servicio con tarifas y paquetes (COM-04, COM-08, COM-09, fuera del MVP).

### Séptima aclaración aprobada (consolidada): inicio y finalización de entrenamientos, sesiones pendientes y seguimiento del progreso (con la finalización con series incompletas y las interpretaciones confirmadas)

**Inicio y finalización de entrenamientos**

1. El alumno inicia un entrenamiento con la acción explícita «**Iniciar entrenamiento**».
2. El alumno lo finaliza con la acción explícita «**Finalizar entrenamiento**».
3. Un entrenamiento **no se completa automáticamente** por cerrar la aplicación, abandonar la pantalla ni por el paso del tiempo.
4. Si el alumno abandona la aplicación sin finalizar, la sesión **permanece abierta** hasta que la finalice explícitamente.
5. Un alumno puede tener **como máximo una sesión de entrenamiento activa** a la vez. Mientras exista una, no puede iniciar otra.
6. Una sesión iniciada dentro de la vigencia correspondiente **puede terminarse y registrarse** aunque después venza el servicio o la planificación.
7. La ejecución **conserva la versión de planificación con la que se inició** (D-017, D-023).

**Sesiones pendientes y seguimiento del progreso**

1. Las sesiones pendientes al **finalizar o retirar** una planificación **no se trasladan automáticamente**.
2. El profesor **selecciona manualmente** qué sesiones pendientes incorpora a una nueva planificación.
3. La incorporación **forma parte de la nueva planificación** y respeta su propio versionado.
4. **No se confunde** una sesión pendiente con una completada, ni con una que ya no puede ejecutarse por vencimiento o retiro.
5. El seguimiento del progreso distingue, como mínimo: **sesiones completadas**; **sesiones pendientes todavía ejecutables**; y **sesiones pendientes que ya no pueden ejecutarse** por el vencimiento o el retiro de la planificación.
6. Se conserva la **trazabilidad histórica** de las sesiones originales, incluso cuando algunas se incorporan a otra planificación.
7. **Incorporar** una sesión pendiente **no equivale a completar** la sesión original.

El retiro y la re-publicación de planificaciones se definen en D-029.

**Lecturas a confirmar** (no modifican ningún criterio aprobado):
**Finalización con series incompletas (cierre de REG-05, aprobado 2026-12-05)**
1. El alumno **puede finalizar explícitamente** un entrenamiento aunque no haya registrado el detalle de todas las series prescritas.
2. **No se exige** que todas las series tengan datos para permitir «Finalizar entrenamiento».
3. El sistema **conserva la diferencia** entre: series ejecutadas y registradas; series parcialmente ejecutadas; y series no ejecutadas o sin registro.
4. La **ausencia de datos** de una serie **nunca se interpreta como una serie completada**.
5. Finalizar **cierra la sesión**, pero **no convierte** automáticamente las series prescritas en ejecutadas.
6. Los registros realmente ingresados **se conservan** y permiten distinguir la **ejecución real** de la **planificación original** (la versión con la que se inició la sesión, D-017, D-023; divergencia permitida por D-003).
7. En el MVP **no se exige una justificación** por cada serie omitida. No existe una decisión aprobada que establezca lo contrario.
**Interpretaciones confirmadas** (aprobadas 2026-12-05; ya son definitivas y no modifican ningún criterio anterior):
1. Una sesión se considera **completada únicamente cuando el alumno ejecuta «Finalizar entrenamiento»**. La finalización explícita es la condición; completada se refiere a la sesión y no implica que todas sus series estén ejecutadas (regla 5 de la finalización con series incompletas).
2. La condición de sesión **ejecutable o no ejecutable se deriva de la situación actual** de publicación, retiro y vigencias. No es un estado histórico permanente.
3. **Volver a publicar** una planificación no reabre sesiones finalizadas ni modifica registros históricos. Las sesiones que nunca se iniciaron pueden volver a ejecutarse si se cumplen las condiciones de publicación y vigencia.
4. El alumno **conserva el acceso** a una planificación retirada únicamente si ya había tenido derecho a verla. Si se retira antes de su fecha de inicio, nunca llega a verla.
5. La **sesión activa única** se aplica por alumno, considerando todos sus profesores. El bloqueo se informa al alumno, sin revelar información de otros profesores ni de sus relaciones.
6. Una **sesión iniciada no caduca** automáticamente y puede finalizarse más tarde, incluso si vencieron las vigencias correspondientes.
**Pendiente delimitado (no bloquea el cierre de REG-05):** qué fecha de calendario se asigna como fecha de ejecución a una sesión iniciada un día y finalizada otro (OTR-07, A-14). No se propone solución, no se modifica D-024 y no se introduce configuración de zona horaria por el usuario.

### Revisión de compatibilidad con decisiones anteriores

**D-008 (independencia servicio / vigencia / pago).** D-008 dice que un pago pendiente o vencido no suspende, finaliza ni modifica automáticamente el servicio, la vigencia de la planificación ni la posibilidad de consultar y ejecutar, y que el profesor conserva el control. Con la aclaración:

- **No hay contradicción literal.** El fin de la vigencia es un hecho temporal. El estado del pago es otra dimensión y no interviene en la vigencia (aclaración 3). Ninguna regla de D-027 depende de que el pago esté al día.
- **Se armoniza con el control del profesor.** Ante un retraso o vencimiento del pago, el profesor decide si mantiene vigente el servicio, sin período de gracia obligatorio ni límite impuesto por la plataforma (aclaraciones 4 a 6). Es la misma regla de D-008: la plataforma informa y el profesor decide.
- **Tensión señalada antes de las aclaraciones, ahora resuelta en lo esencial.** Antes no estaba claro si el período mensual pertenecía a la vigencia de la planificación o al servicio contratado. La primera aclaración asocia el período al servicio. La segunda separa la vigencia del servicio de la vigencia de cada planificación, que son dos de las tres dimensiones independientes de D-008 (servicio contratado y vigencia de la planificación). El ejemplo de D-008 "servicio vigente, planificación finalizada" corresponde a este caso.
- **Combinación de las vigencias:** la tercera aclaración la fija para iniciar sesiones nuevas (deben estar vigentes ambas). La cuarta fija qué define el fin de una planificación (fechas explícitas del profesor) y la sexta, que son fechas de calendario inclusivas sin zona horaria.
- **No se modifica D-008 ni se crea una excepción.**

**Otras decisiones:**

| Decisión | Compatibilidad |
|---|---|
| D-004 (bloques, semanas, sesiones) | Compatible. "Normalmente mensual" admite otras duraciones; cómo se definen y su relación con los bloques no está definido (PLA-04). La quinta aclaración fija que la vigencia de la planificación y la duración de sus bloques son independientes, y que la duración de los bloques sigue definiéndola el profesor. |
| D-017 / D-023 (versionado) | Compatible. La sesión iniciada conserva su versión (C2), puede terminarse aunque venza una vigencia (C3, C8) y modificar fechas o contenido genera una nueva versión integral sin alterar ejecuciones ni sesiones iniciadas (B5, B6). La sexta aclaración precisa que "iniciada" es la acción «Iniciar entrenamiento» sin modificar D-017. |
| D-024 (§5 hora técnica, §6 zona horaria, §7 sin restricciones por zona horaria) | Compatible; no se encuentra contradicción. Las fechas de planificación son de calendario sin zona (B1 a B3) y los timestamps de ejecución son información técnica (B4), lo que coincide con D-024 §5. Queda pendiente qué determina la fecha de calendario de una ejecución y la fecha de referencia entre países (OTR-07), sujeta a D-024 §6 y §7. D-024 no se modifica. |
| D-025 (etiquetas descriptivas) | Compatible. D-025 prohíbe restringir por la etiqueta de la sesión. D-027 restringe por la vigencia, no por la etiqueta. Las fechas de vigencia de una planificación (cuarta aclaración) son distintas de las etiquetas de sesión, que siguen siendo descriptivas. |
| D-026 (orden sugerido) | Compatible. Ejecutar fuera de orden sigue sin ser incumplimiento. Lo no ejecutado queda pendiente al terminar la vigencia. |
| D-002 (acceso por vinculación vigente) | Compatible. La planificación histórica sigue siendo consultable por el alumno y el profesor vinculados. |
| D-011 (comercial fuera del MVP) | Compatible. La renovación es una acción explícita del profesor que no exige registrar un pago en el MVP (D5). El registro comercial de renovaciones sigue fuera del MVP. |
| D-003 (registro de resultados reales) | Compatible. D-003 define qué se registra por serie y permite que la ejecución difiera de lo planificado (ejemplo 10, 10 y 8). Finalizar sin detalle completo, y distinguir series ejecutadas, parcialmente ejecutadas y sin registro, desarrolla esa divergencia permitida sin contradecirla. Lo no registrado nunca se interpreta como ejecutado. Las acciones «Iniciar entrenamiento» y «Finalizar entrenamiento», la sesión activa única y la regla de no registrar retroactivamente una sesión no iniciada (C7) tampoco lo contradicen. |
| D-002 / D-024 (alumno con varios profesores; fecha automática) | Compatible. La sesión activa única es por alumno, entre todos sus profesores, y el bloqueo se informa solo al alumno sin revelar a otros profesores ni relaciones (D-002, D-020, D-022). D-024 registra automáticamente la fecha real de ejecución; queda por definir únicamente qué fecha de calendario se asigna a una sesión que se inicia un día y se finaliza otro (OTR-07, A-14). D-024 no se modifica y no se agrega configuración de zona horaria. |
| D-014 (principios de seguridad y privacidad) | Compatible. D-014 §6 exige trazabilidad: la renovación conserva quién la realizó y las fechas anteriores y nuevas (D3). D-014 §7 se refiere a la sesión de acceso. |
| D-022 (información privada del profesor) | Compatible. El profesor decide si incorpora sesiones pendientes a otra planificación (C6) dentro de su información de trabajo. |
| D-029 (borrador y publicación) | Compatible. Modificar las fechas de una planificación publicada genera una versión en borrador que requiere nueva publicación. La advertencia de B7 se muestra al publicar. El retiro (no se inician sesiones nuevas, pero la iniciada puede terminarse) sigue la misma lógica que el vencimiento de vigencias, y las pendientes de una planificación retirada no se trasladan (séptima aclaración). |
| D-014 §7 (gestión segura de sesiones) | Compatible. Se refiere a la sesión de acceso. La cuarta aclaración la distingue de la sesión de entrenamiento y fija que las vigencias no afectan el acceso a la aplicación. |

### Implicaciones de producto (registradas, sin decisión técnica)

- El servicio tiene una duración configurable (normalmente mensual) y una vigencia propia. Fuera de ella se pueden consultar las planificaciones, pero no iniciar sesiones nuevas, salvo que el profesor renueve el servicio con una acción explícita.
- La renovación extiende la vigencia del servicio, deja constancia de quién la hizo y de las fechas anteriores y nuevas, y no exige registrar un pago en el MVP.
- El servicio y cada planificación tienen vigencias distintas. Una planificación puede terminar con el servicio vigente, y entonces el profesor puede publicar otra. El fin de una planificación no cierra el servicio y el fin del servicio no elimina nada del historial.
- Las fechas de inicio y término de una planificación son fechas de calendario inclusivas, sin hora ni zona horaria, fijadas por el profesor. La duración de los bloques no las determina ni las extiende. Si la estructura no cabe, la plataforma advierte y el profesor puede publicar confirmando.
- Una sesión se inicia con la acción «Iniciar entrenamiento». Para iniciar una sesión nueva deben estar vigentes el servicio y la planificación. Una sesión iniciada con ambas vigencias activas puede terminarse y registrarse después, sin plazo automático.
- No se registra retroactivamente como iniciada una sesión que nunca se inició dentro de la vigencia.
- El acceso a la aplicación (sesión de acceso) nunca depende de las vigencias. El usuario ve su información e historial conforme a sus permisos.
- La plataforma no cierra la vigencia por impago ni impone un período de gracia. Ningún estado de pago determina automáticamente la vigencia.
- Las sesiones pendientes se conservan en el historial. No se trasladan ni se completan automáticamente al finalizar o retirar una planificación. El profesor elige manualmente cuáles incorpora a una nueva planificación, y la incorporación forma parte de esa planificación y sigue su propio versionado. La sesión original conserva su trazabilidad y no se completa por haber sido incorporada.
- El progreso distingue como mínimo sesiones completadas, pendientes todavía ejecutables y pendientes que ya no pueden ejecutarse por vencimiento o retiro.
- El alumno inicia y finaliza cada entrenamiento con acciones explícitas. Un entrenamiento no se completa por cerrar la aplicación, abandonar la pantalla ni por el paso del tiempo. Solo puede haber una sesión activa por alumno.
- El sistema no infiere motivos de ausencia (vacaciones, lesión, abandono, pausa). Ninguna planificación avanza, se extiende ni se reanuda por el paso del tiempo, y las progresiones automáticas (P1) no pueden avanzar solo por el calendario.

### Aspectos no decididos (no se amplía la decisión)

- **Series omitidas y sustituidas (REG-06):** cómo se representa un ejercicio omitido o sustituido y cómo se trata en la comparación planificación–ejecución y en las estadísticas. La obligatoriedad del registro por serie queda cerrada (REG-05).
- **Fecha de referencia entre países:** qué determina la fecha de calendario de una ejecución y la fecha de «hoy» al comprobar el período inclusivo; cómo la ve el profesor; si la hora puede mostrarse de forma informativa; si las fechas de vigencia del **servicio** siguen el mismo criterio que las de las planificaciones; y, como criterio separado y acotado, qué fecha de ejecución se asigna a una sesión que se inicia un día y se finaliza otro (OTR-07, A-14).
- **Registro comercial de renovaciones, pagos parciales y asociación del servicio con tarifas y paquetes.** Siguen fuera del MVP (COM-04, COM-08, COM-09). Acciones manuales del cierre comercial (COM-02).
- **Avisos al alumno** al publicar una planificación, al llegar su fecha de inicio, al publicarse una nueva versión, al retirarla o al volver a publicarla (MUL-03).
- **Qué versión queda publicada al volver a publicar** una planificación retirada si hubo modificaciones durante el retiro (PLA-10, D-029).

### Estado de las preguntas relacionadas

- **PLA-04, PLA-11 y PLA-12:** resueltas.
- **PLA-16:** resuelta (séptima aclaración): destino de las pendientes, incorporación manual y estados del progreso.
- **PLA-17:** resuelta por D-029 (retiro y re-publicación).
- **REG-05:** resuelta (inicio y finalización explícitos, sesión activa única, sin cierre automático, finalización con series incompletas permitida y diferencia conservada entre series ejecutadas, parciales y sin registro). REG-06 sigue abierta para ejercicios omitidos y sustituidos.
- **OTR-07:** parcialmente decidida. Sigue la fecha de referencia entre países y, delimitado en A-14, la fecha de ejecución de una sesión que cruza días.
- **COM-02:** parcialmente decidida. **COM-04, COM-08, COM-09:** siguen pendientes (post-MVP).
- No se marcan como resueltos los aspectos comerciales que quedaron fuera del MVP.

### Trazabilidad

- D-004 (bloques) → D-008 (independencia servicio/vigencia/pago) → D-011 (comercial fuera del MVP) → D-017/D-023 (versionado) → D-024/D-025/D-026 (tiempo flexible) → D-029 (publicación) → **D-027 (vigencia mensual, sus siete aclaraciones y sesiones pendientes)**: define cuándo se pueden iniciar sesiones, cómo se renueva el servicio y qué pasa con lo no ejecutado, sin automatismos por el paso del tiempo y respetando la decisión del profesor.
- Afecta a RA-INT-15, RA-INT-16, RA-INT-17, RA-INT-18, RA-INT-19, RA-INT-20, RA-INT-21, RA-INT-22, RA-INT-25, RA-INT-26, RA-INT-27, RA-INT-28, RA-INT-29, RA-AUD-06, RA-SEG-12, RA-SEG-18, RA-EVO-01, RA-USA-06 y RA-GLO-01 en `arquitectura/requisitos-arquitectonicos.md`.

## D-028 — Separación de relaciones comerciales

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** aclaración del modelo comercial previa al cierre de PLA-04. Afecta a PLA-04, OTR-06 y a las preguntas comerciales.
- **Documentos actualizados:** `preguntas-pendientes.md`, `arquitectura/requisitos-arquitectonicos.md`, `arquitectura/plan-trabajo.md`.
- **Relación con D-008, D-011, D-013 y D-027:** aclara referencias. No modifica ni invalida ningún criterio aprobado.

### Criterios aprobados

1. Existe una **relación comercial entre profesor y alumno**. El alumno paga al profesor por sus servicios de entrenamiento, según las tarifas y condiciones que este establezca. La tarifa puede estar asociada a una planificación o a un paquete de entrenamiento.
2. Existe una **relación comercial independiente entre el propietario de App Fitness 2.0 y el profesor**, correspondiente al uso de la plataforma.
3. El **modelo de monetización de la plataforma NO está decidido**. Se consideran como alternativas la comisión por ventas, la suscripción del profesor u otros modelos, sin seleccionar ninguno.
4. El pago del alumno al profesor y el eventual pago del profesor a la plataforma son **operaciones independientes**.
5. **No se asume** que el vencimiento o incumplimiento de una obligación comercial determine automáticamente el estado de la otra relación.

### Revisión de compatibilidad

| Decisión | Compatibilidad y aclaración de referencias |
|---|---|
| **D-008** | Compatible. D-008 define el servicio contratado como "relación comercial entre el profesor y el alumno" y el estado de pago como la situación de "los importes asociados al servicio contratado". Por lo tanto D-008 trata la **primera relación** (alumno → profesor). D-028 aclara que existe una segunda relación, que D-008 no trata. Los tres estados independientes de D-008 y la regla de que un pago pendiente o vencido no suspende automáticamente el servicio se mantienen. |
| **D-011** | Compatible. D-011 excluye del MVP la gestión comercial y financiera del profesor (servicios, tarifas, cobros, ingresos). La relación entre la plataforma y el profesor no figura en esa lista. D-013 §4 ya establecía que la gestión comercial dentro de la aplicación sigue fuera del MVP y que un modelo de suscripción es posible más adelante. D-028 no cambia el alcance del MVP. |
| **D-013** | Compatible. D-013 ya dejaba pendientes planes, precios, facturación y límites de uso. D-028 confirma que existe la relación comercial con el profesor y que su modelo no está decidido. |
| **D-027** | Compatible. "Renovar el servicio" y "mantener vigente el servicio" se refieren al servicio entre profesor y alumno (criterio 1). La vigencia del alumno no se determina por la relación entre el profesor y la plataforma (criterio 5). |
| **D-001 / D-002** | Compatible. La cuenta y el historial del alumno son independientes de sus relaciones; ninguna obligación comercial entre profesor y plataforma los altera por sí sola. |

### Implicaciones de producto (registradas, sin decisión técnica)

- Hay dos relaciones comerciales separadas, cada una con sus propias condiciones, su propio estado y su propio historial. Ninguna depende de la otra.
- El estado de pago de D-008 pertenece a la relación alumno–profesor. La obligación del profesor frente a la plataforma es otra cosa y no se mezcla con ese estado.
- El modelo de monetización de la plataforma queda abierto. Ninguna parte del producto debe presuponer comisión, suscripción u otra modalidad.

### Aspectos no decididos (no se amplía la decisión)

- Modelo de monetización, tarifas, comisiones, pasarelas de pago, facturación y límites de uso (OTR-06). No se define nada de esto.
- Qué consecuencias tiene, si las hay, el incumplimiento comercial del profesor frente a la plataforma sobre su cuenta, sus alumnos y los historiales (OTR-08). El criterio 5 prohíbe asumir un efecto automático.
- Qué es un "paquete de entrenamiento" y cómo se asocia la tarifa a una planificación o a un paquete (COM-08, COM-09).
- Cómo se registra comercialmente una renovación entre profesor y alumno y cómo se gestionan los pagos parciales (PLA-04, COM-04, COM-08, COM-09). Siguen pendientes.

### Estado de las preguntas relacionadas

- **PLA-04:** sigue parcialmente decidida. D-028 resuelve un aspecto: "el servicio" de D-027 es el de la relación profesor–alumno, y la relación con la plataforma no determina la vigencia del alumno. Siguen pendientes los demás aspectos.
- **OTR-06:** sigue pendiente. D-028 confirma que existe la relación y que su modelo no está decidido.
- **OTR-08 (nueva):** efectos del incumplimiento del profesor frente a la plataforma.
- **COM-03, COM-05, COM-07, COM-08, COM-09:** siguen pendientes; reciben referencias.

### Trazabilidad

- D-008 (servicio, vigencia, pago) → D-011 (comercial fuera del MVP) → D-013 (SaaS comercial) → D-027 (vigencia) → **D-028 (separación de relaciones comerciales)**: distingue la relación alumno–profesor de la relación profesor–plataforma sin decidir la monetización.
- Afecta a RA-EVO-08 (nuevo), RA-EVO-01 y RA-INT-18 en `arquitectura/requisitos-arquitectonicos.md`.

---

## D-029 — Estados de una planificación: borrador y publicación

- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Corrección:** 2026-12-05. El desarrollador corrigió el criterio 3: publicar una planificación no hace que su contenido sea visible de inmediato para el alumno; solo lo puede consultar desde la fecha de inicio (ver «Corrección aprobada»). Se corrige la misma decisión; no se crea otra.
- **Origen:** definición aprobada para PLA-12 (frontera entre borrador y planificación destinada al alumno), planteada por D-022. Se registra como decisión nueva porque PLA-12 es una cuestión distinta de las cubiertas por D-027 y D-023, a las que remite sin repetirlas.
- **Consolidación:** 2026-12-05. El desarrollador aprobó siete definiciones adicionales de publicación y visibilidad (ver «Definiciones consolidadas»). Se incorporan en esta misma decisión; no se crea otra.
- **Consolidación (retiro y re-publicación):** 2026-12-05. El desarrollador aprobó las reglas de retiro y de volver a publicar (ver «Retiro y re-publicación»). Se incorporan en esta misma decisión; no se crea otra.
- **Documentos actualizados:** `preguntas-pendientes.md`, `arquitectura/requisitos-arquitectonicos.md`, `arquitectura/plan-trabajo.md`, `estado-actual-proyecto.md`.

### Definición aprobada

1. Una planificación en estado **borrador** solo puede ser **consultada y modificada por el profesor propietario**.
2. **Publicar** una planificación requiere una **acción explícita del profesor**.
3. Una vez publicada, queda dirigida al alumno destinatario, quien **solo puede consultar su contenido desde la fecha de inicio** de la planificación (ver «Corrección aprobada»).
4. Estar publicada **no habilita automáticamente la ejecución**. Para iniciar sesiones deben cumplirse las vigencias del servicio y de la planificación, según D-027.
5. Las modificaciones posteriores generan una **nueva versión integral**, respetando D-023.

### Corrección aprobada (2026-12-05): publicar no hace visible el contenido antes de la fecha de inicio

1. El profesor **puede publicar una planificación antes de su fecha de inicio**.
2. La publicación **no hace que el contenido sea inmediatamente visible** para el alumno.
3. El alumno **puede consultar el contenido únicamente desde la fecha de inicio** de la planificación.
4. Desde esa fecha, **la consulta no depende de que el servicio esté vigente**. El acceso a la cuenta y al histórico se mantiene según las reglas aprobadas (D-027, cuarta aclaración).
5. **Iniciar sesiones de entrenamiento** sigue requiriendo que estén vigentes **tanto el servicio como la planificación** (D-027).

**Corrige** la interpretación anterior, que tomaba publicar como hacer disponible el contenido de inmediato.

**Precisión posterior:** la lectura anterior sobre publicar después de la fecha de inicio queda confirmada por las definiciones consolidadas (A7).

### Definiciones consolidadas de publicación y visibilidad (2026-12-05)

1. **Antes de la fecha de inicio**, el alumno no puede ver la planificación, **ni su título ni su contenido**.
2. Las **modificaciones de un borrador generan una nueva versión**, respetando el versionado integral de D-023.
3. **Modificar una planificación publicada** genera una nueva versión **en estado borrador**. Esa versión requiere una **nueva acción explícita de publicación** del profesor.
4. El profesor **puede retirar** una planificación publicada.
5. **Retirar** una planificación impide **nuevas ejecuciones**, pero **conserva las versiones, ejecuciones e historial**.
6. **La publicación y la visibilidad para el alumno son conceptos distintos**: publicar anticipadamente no hace visible el contenido antes de la fecha de inicio.
7. Si una planificación se publica **después de su fecha de inicio**, el alumno puede consultarla **desde su publicación**.

**Con esto quedan resueltas** las preguntas de PLA-12 sobre qué ve el alumno antes de la fecha de inicio, si los borradores generan versiones, si una nueva versión llega sola al alumno y si se puede retirar una publicación.

### Retiro y re-publicación de planificaciones (2026-12-05)

1. Si el profesor **retira** una planificación publicada, el alumno **no puede iniciar nuevas sesiones** de entrenamiento basadas en ella.
2. Si el alumno **ya había iniciado una sesión** antes del retiro, **puede terminarla** y registrar su ejecución normalmente.
3. El retiro **no elimina** la planificación, sus versiones, las sesiones ni los registros históricos.
4. El alumno **conserva el acceso de consulta** a la planificación retirada y a sus resultados históricos, mientras mantenga los permisos correspondientes.
5. El profesor **puede volver a publicar** una planificación retirada mediante una **acción explícita**.
6. La re-publicación **respeta las reglas de publicación y vigencia** de D-029 y D-027. **No reactiva automáticamente sesiones ni altera los registros históricos.**

**Diferencias entre retirar, finalizar la vigencia y volver a publicar**

| | Retirar | Finalizar la vigencia | Volver a publicar |
|---|---|---|---|
| Qué es | Acción explícita del profesor sobre una planificación publicada | Hecho temporal: llega la fecha de término de la planificación (inclusive) o termina la vigencia del servicio (D-027) | Acción explícita del profesor sobre una planificación retirada |
| Iniciar sesiones nuevas | No se pueden | No se pueden | Se pueden solo si se cumplen la publicación y las vigencias (D-029, D-027) |
| Sesión ya iniciada | Puede terminarse y registrarse | Puede terminarse y registrarse (D-027) | No se reabren sesiones finalizadas |
| Historial, versiones y ejecuciones | Se conservan | Se conservan | No se alteran |
| Consulta del alumno | Conserva consulta de la planificación y de sus resultados | Conserva consulta (D-027, acceso histórico) | Sin cambios |
| Cómo se revierte | Volver a publicar | Solo si el profesor modifica las fechas (nueva versión, que requiere publicar) o renueva el servicio (D-027) | No aplica |

**Lecturas a confirmar** (no modifican ningún criterio aprobado):
**Interpretaciones confirmadas** (aprobadas 2026-12-05; ya son definitivas):
- **"Conserva el acceso"** (punto 4) se refiere únicamente a quien ya tenía derecho a ver la planificación. Si se retira antes de su fecha de inicio, el alumno nunca llega a verla.
- **"Mientras mantenga los permisos correspondientes"** remite a la vinculación vigente (D-002). El efecto de finalizar la vinculación sigue en REL-03 y REL-05.
- **"No reactiva automáticamente sesiones"**: volver a publicar no reabre sesiones finalizadas ni modifica registros históricos. Las sesiones que nunca se iniciaron pueden volver a ejecutarse si se cumplen las condiciones de publicación y vigencia (D-027). Véase la séptima aclaración de D-027.

### Revisión de compatibilidad

| Decisión | Compatibilidad |
|---|---|
| D-022 | Compatible. D-022 clasifica los borradores como información privada del profesor y dice que el alumno accede a las planificaciones "destinadas a él". D-029 define que "destinada" es "publicada", y la corrección añade que el contenido solo es consultable desde la fecha de inicio. |
| D-023 / D-017 | Compatible. Cada modificación genera una versión integral (también las del borrador), y la sesión iniciada conserva su versión. Lectura a confirmar: la "versión vigente más reciente" de D-017 §5 y D-023 se entiende como la última versión **publicada**, no un borrador. |
| D-027 | Compatible. Publicar, consultar y poder iniciar sesiones son cosas distintas: la ejecución depende de las vigencias del servicio y de la planificación (D-027), y la consulta desde la fecha de inicio no depende del servicio. Modificar las fechas de una planificación publicada genera una versión en borrador que requiere nueva publicación (D-027, sexta aclaración, B5). El retiro sigue la lógica del vencimiento de vigencias: no se inician sesiones nuevas y la sesión iniciada puede terminarse (D-027, C3 y C8). Las pendientes de una planificación retirada no se trasladan (D-027, séptima aclaración). D-027 recibe esos aspectos; D-029 no los repite. |
| D-021 / D-014 | Compatible. El administrador no accede al borrador por su rol (D-021), y el aislamiento entre profesores se mantiene. |
| D-008 | No se modifica ni se ve afectada. |

### Lecturas a confirmar (no se añaden reglas)

- La **"versión vigente más reciente"** de D-017 §5 y D-023 es la última versión **publicada**. Mientras una nueva versión esté en borrador, sigue en vigor la última versión publicada.
- **"Impide nuevas ejecuciones"** (A5) significa no poder iniciar sesiones nuevas: confirmado por el retiro consolidado (la sesión ya iniciada puede terminarse).
- Retirar una planificación es **distinto de que termine su vigencia**: son dos eventos con efectos parecidos sobre iniciar sesiones pero independientes (véase la tabla de diferencias).
- Que el borrador solo lo consulte el profesor propietario implica que **no se comparte con otros profesores** mientras sea borrador. La compartición de plantillas y ejercicios personalizados sigue pendiente (PLA-13).
- Las interpretaciones de «Retiro y re-publicación» sobre "conserva el acceso", "permisos" y "no reactiva sesiones" quedaron confirmadas (2026-12-05).

### Aspectos no decididos (no se amplía la decisión)

- **Qué versión queda publicada al volver a publicar** si hubo modificaciones durante el retiro (la última publicada antes del retiro o una versión posterior en borrador) (PLA-10).
- **Avisos al alumno** al publicar, al llegar la fecha de inicio, al publicarse una nueva versión, al retirar o al volver a publicar una planificación (MUL-03). Como antes de la fecha de inicio el alumno no ve nada, un aviso temprano revelaría que existe una planificación.
- **Fin de la vinculación:** qué ocurre con los borradores, las planificaciones publicadas y las retiradas (REL-03, REL-05).

### Estado de las preguntas relacionadas

- **PLA-12:** resuelta.
- **PLA-17:** resuelta (retiro y re-publicación). Los avisos al alumno siguen en MUL-03.
- **PLA-04 y PLA-11:** resueltas (véase D-027, sexta aclaración).
- **PLA-16:** resuelta (véase D-027, séptima aclaración).
- **PLA-13:** sigue pendiente; referencia a esta decisión.
- **REL-03:** resuelta por D-030. Los borradores siguen siendo privados del profesor y el alumno conserva la consulta de lo que ya podía ver. La conservación posterior sigue en REL-05.

### Trazabilidad

- D-022 (información privada del profesor) → D-023 (versionado integral) → D-027 (vigencias y reglas para iniciar sesiones) → **D-029 (borrador, publicación y visibilidad)**: define cuándo el alumno puede ver una planificación y deja claro que verla no es poder ejecutarla.
- Afecta a RA-INT-23, RA-INT-24, RA-SEG-17 y RA-INT-21 en `arquitectura/requisitos-arquitectonicos.md`.
---
## D-030 — Finalización de la vinculación profesor–alumno
- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada
- **Origen:** resuelve REL-03 de `preguntas-pendientes.md` (desglose de D-001 y D-002 §4).
- **Documentos actualizados:** `preguntas-pendientes.md`, `arquitectura/requisitos-arquitectonicos.md`, `arquitectura/plan-trabajo.md`, `estado-actual-proyecto.md`.
### Decisión
1. **Cualquiera de las partes** (alumno o profesor) puede finalizar la vinculación de forma **unilateral**.
2. El efecto es **inmediato**, **sin preaviso ni motivo obligatorio**.
3. La **otra parte recibe un aviso básico**.
4. El **profesor pierde el acceso a los datos privados del alumno** (D-002 §4), salvo lo que el alumno haya autorizado conservar o compartir.
5. El profesor **conserva sus propias planificaciones y plantillas**, **sin datos de ejecución ni inventario privado** del alumno (D-002 §1, D-022).
6. **No se pueden iniciar sesiones nuevas** de ese profesor.
7. Una **sesión ya iniciada puede terminarse y registrarse** (D-027, D-029).
8. El **alumno conserva su cuenta, su historial y el acceso a lo que ya podía consultar** (D-001 §4, D-002 §4).
9. Los **borradores siguen siendo privados del profesor** (D-029).
10. El **servicio asociado termina hacia el futuro**, sin alterar los registros históricos ni los pagos ya registrados (D-008).
11. Las **sesiones pendientes pasan a ser no ejecutables** por la finalización de la vinculación.
12. Una **nueva invitación genera una vinculación nueva**. No reactiva automáticamente la anterior.
13. Los **plazos de conservación** y el detalle de lo que el profesor puede conservar **siguen pendientes en REL-05**.
### Lecturas a confirmar (no modifican ningún criterio aprobado)
- **«Lo que ya podía consultar»** tiene el mismo sentido que en D-029: lo que el alumno ya tenía derecho a ver. Una planificación que nunca fue visible para él no pasa a serlo.
- Una sesión terminada tras finalizar la vinculación queda en el historial del alumno. El profesor no la ve salvo autorización del alumno (D-002 §4).
- La nueva vinculación no devuelve al profesor el acceso a los datos de la anterior. El alumno decide qué comparte (D-002 §3, REL-04).
- «No ejecutable por finalización de la vinculación» es una causa más de la condición de ejecutable (D-027, séptima aclaración). Se deriva de la situación actual y no es un estado permanente.
- El fin del período mensual del servicio no finaliza la vinculación (D-027). La vinculación termina solo por la acción de una de las partes.
- Las planificaciones retiradas siguen la misma regla de consulta que las publicadas (D-029).
### Revisión de compatibilidad
| Decisión | Compatibilidad |
|---|---|
| D-001 / D-002 | Compatible. Aplica D-001 §4 y D-002 §4: el alumno conserva cuenta e historial, y el profesor pierde el acceso a lo privado salvo lo autorizado. |
| D-008 | Compatible. El servicio termina por la finalización de la vinculación, no por el estado del pago. Un pago pendiente no impide el cierre ni se altera. |
| D-011 / D-028 | Compatible. El MVP no gestiona cobros. No se crea ninguna obligación comercial. |
| D-019 / D-020 | Compatible. Finalizar la vinculación no afecta a la cuenta ni a los roles. Una nueva invitación sigue la regla de D-020. |
| D-017 / D-023 | Compatible. Las sesiones iniciadas conservan su versión y no se alteran los registros. |
| D-022 | Compatible. Los borradores, las plantillas y las planificaciones propias siguen siendo información privada del profesor. |
| D-027 | Compatible. Una sesión iniciada puede terminarse aunque cambie la situación (C3, C8). La finalización de la vinculación es otra causa de no ejecutable, junto con el vencimiento y el retiro. |
| D-029 | Compatible. El profesor conserva sus borradores. El alumno conserva la consulta de lo publicado que ya podía ver, incluidas las planificaciones retiradas. |
| D-014 | Compatible. Aplica los principios 2, 3 y 5 (aislamiento, autorización por relación y control del alumno). |
### Implicaciones de producto (registradas, sin decisión técnica)
- La vinculación tiene el ciclo invitada → aceptada (vigente) → finalizada, y la finalización puede ser iniciada por el alumno o por el profesor.
- Al finalizar, el acceso del profesor a los datos del alumno se retira en el mismo momento.
- La sesión de entrenamiento abierta del alumno no se pierde: puede terminarse, y el historial queda con el alumno.
### Aspectos no decididos (no se amplía la decisión)
- **Conservación posterior:** plazos y lo que el profesor puede conservar del historial de la relación (REL-05).
- **Datos compartibles con el profesor** tras el cierre y su revocación (REL-04).
- **Canal, contenido y momento del aviso** (MUL-03).
- **Efecto de la eliminación de cuenta del alumno** sobre lo que conserva el profesor (SEG-05, REL-05, REG-07).
- **Aspectos comerciales** de la relación (COM-02 y siguientes), fuera del MVP.
### Estado de las preguntas relacionadas
- **REL-03:** resuelta.
- **REL-05, REL-04, MUL-03:** siguen pendientes.
### Trazabilidad
- D-001 §4 → D-002 §4 → D-008 → D-019 → D-027 → D-029 → **D-030 (finalización de la vinculación)**.
- Afecta a RA-SEG-05, RA-SEG-12, RA-INT-20, RA-INT-23, RA-INT-29 y RA-INT-37 en `arquitectura/requisitos-arquitectonicos.md`.
---
## D-031 — Decisiones arquitectónicas base del MVP (PR-01 a PR-19) y requisitos de desarrollo local
- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada (decisiones de principio PR-01 a PR-19 y requisitos adicionales). No es un ADR y no selecciona tecnologías, motores de datos ni proveedores.
- **Origen:** propuesta consolidada de arquitectura mínima para el Incremento 1, aprobada por el desarrollador con los alcances que se indican a continuación. Las alternativas se compararon en esa propuesta y se resumen en la tabla.
- **Documentos actualizados:** `arquitectura/requisitos-arquitectonicos.md`, `arquitectura/plan-trabajo.md`, `preguntas-pendientes.md`, `estado-actual-proyecto.md`; propuesta pendiente en `arquitectura/propuesta-incremento-1.md`.
- **Nota de alcance:** este registro contiene decisiones arquitectónicas de principio autorizadas expresamente por el desarrollador. El encabezado de este documento indica que no contiene decisiones de arquitectura; esa discrepancia se informó y no se corrigió sin autorización. Las decisiones D-001 a D-030 no se modifican.
### Decisiones aprobadas
| ID | Decisión aprobada (alcance exacto) | Alternativas consideradas |
|---|---|---|
| PR-01 Monolito modular | Backend organizado en módulos funcionales con responsabilidades claras. No se adoptan microservicios para el MVP | Servicios por dominio; funciones sin servidor |
| PR-02 Base compartida con aislamiento lógico | SaaS centralizado y multi-inquilino con aislamiento lógico de datos. Las operaciones respetan propiedad, roles y vínculos autorizados | Base o esquema por profesor; híbrida |
| PR-03 Autorización centralizada | Autorización en el backend, con denegación por defecto y validación de permisos en cada operación. El frontend nunca es una frontera de seguridad | Reglas dispersas por operación; motor de políticas externo |
| PR-04 Modelo conceptual mínimo | Se contemplan identidad, roles, profesores, alumnos, vínculos, servicios, planificaciones, versiones, ejercicios, equipamiento, sesiones y ejecuciones. No se modelan anticipadamente todas las funcionalidades futuras | — |
| PR-05 Persistencia relacional con soporte semiestructurado | Se conservan fotografías completas e inmutables de las versiones de planificaciones. Las ejecuciones se mantienen consultables con independencia de la planificación vigente. No se selecciona el motor de base de datos | Documental; relacional estricta |
| PR-06 Frontend y backend separados | Separación lógica y desplegable, con comunicación mediante contratos API. Permite incorporar aplicaciones Android/iOS con los mismos servicios. El backend sigue siendo un monolito modular | Aplicación unida con renderizado en servidor; modelo mixto |
| PR-07 API orientada a recursos | Contratos claros y versionados, independientes del frontend, preparados para clientes web y móviles | Consultas flexibles del cliente; llamadas por comando |
| PR-08 Aplicación web responsive | Mobile-first para alumnos y desktop-first para profesores y administradores. Es el cliente del MVP | Dos aplicaciones; aplicación instalable (P2) |
| PR-09 Identidad propia | App Fitness gestiona directamente cuentas y credenciales: registro, inicio de sesión, almacenamiento seguro de contraseñas, verificación de correo, recuperación y gestión y revocación de sesiones. Se pueden usar bibliotecas especializadas y maduras. No se desarrolla criptografía propia | Proveedor de identidad gestionado; híbrida |
| PR-10 Sesiones con estado en servidor | Control de sesiones desde el backend, con expiración por inactividad y duración máxima y revocación. Recuperar la contraseña invalida las sesiones anteriores. **Los valores concretos de expiración quedan pendientes** | Credenciales autocontenidas; credencial corta con renovación |
| PR-11 Roles y contexto | Identidad única con roles de profesor y alumno, selección explícita del contexto, validación del contexto y permisos en el backend y cambio de contexto sin nueva autenticación. El rol de administrador de plataforma es separado | — |
| PR-12 Auditoría | Se registran eventos relevantes, incluidos inicio y cierre de sesión, cambios de contraseña, invitaciones y aceptación de vínculos, finalización de vínculos, cambios de roles y permisos y operaciones administrativas. Se registran actor, acción, fecha y recurso, sin credenciales, tokens ni información privada innecesaria | — |
| PR-13 Gestión de secretos | Ningún secreto en el código ni en el repositorio. Credenciales separadas por entorno. Variables de entorno en el desarrollo local y mecanismos seguros en futuros entornos alojados | Gestor de secretos dedicado (para entornos alojados) |
| PR-14 Pruebas de aislamiento | Se prueban el aislamiento entre profesores, los permisos de alumnos, la protección ante cambios de identificadores en las solicitudes y la autorización en el backend. Forman parte del desarrollo | — |
| PR-15 Arquitectura preparada para alojamiento SaaS | La arquitectura permite alojamiento futuro. La comparación y selección de proveedores cloud se posterga. No se contratan servicios ni se diseña ahora una infraestructura de producción | Plataforma gestionada; contenedores orquestados; máquinas virtuales (no se aprobó ninguna) |
| PR-16 Entornos | Desarrollo local; pruebas y demostración; producción como evolución futura. La prioridad inmediata es el entorno local. Los entornos alojados quedan fuera del alcance actual | — |
| PR-17 Repositorio | El repositorio remoto previsto es https://github.com/rreyescl/APP-FITNESS-2.0.git, que el usuario indica que está vacío. No se crea otro. No se ejecutan operaciones Git. Antes de futuras operaciones Git se revisa el estado y se protege el contenido existente. `legacy/` permanece intacto | Repositorio separado sin `legacy/`; un solo repositorio con `legacy/` |
| PR-18 Migraciones | La estrategia futura contempla migraciones versionadas y reproducibles, con protección contra la pérdida accidental de datos. No se crean scripts ni migraciones ejecutables todavía | Esquema declarativo automático |
| PR-19 Correo transaccional | La aplicación necesita correo para verificación, recuperación de contraseñas e invitaciones. Se contempla un servicio especializado. No se selecciona proveedor. Cómo probar estos flujos en desarrollo local se define después, sin exigir contratar un servicio desde el primer día | Correo del proveedor de infraestructura; servidor propio |
### Requisitos adicionales aprobados
**Desarrollo y demostración local** (prioridad del MVP: ejecutarse en el MacBook del usuario):
1. Frontend, backend y base de datos ejecutables localmente, como servicios independientes.
2. Se evaluará coordinarlos con Docker Compose, como enfoque **preferente a evaluar en el diseño técnico**. No se aprueba como tecnología.
3. Acceso desde el navegador del MacBook y posibilidad de acceso desde otros dispositivos de la misma red local.
4. Datos ficticios para las demostraciones. No se usa información real de alumnos.
5. Posibilidad de migrar después a infraestructura alojada sin rediseñar la aplicación.
6. No se requiere acceso remoto por Internet por ahora.
**Futuras aplicaciones nativas:** la separación frontend/backend y los contratos API deben permitir incorporar clientes Android/iOS sin duplicar reglas de negocio.
### Lecturas a confirmar (no modifican ningún criterio aprobado)
- **«Servicios independientes»** (requisitos locales) significa procesos o despliegues separados (frontend, backend, base de datos). No contradice PR-01: el backend sigue siendo un monolito modular.
- **«Servicios» en PR-04** remite al servicio contratado entre profesor y alumno (D-008, D-027). No incorpora gestión comercial (D-011).
- **«Rol de administrador separado»** (PR-11) se lee como rol exclusivo, que no se combina con profesor o alumno (D-019, complemento de USR-07).
- **Ejecución local y modelo SaaS:** D-013 y RA-OPE-01 describen un servicio operado centralmente por el proveedor. La prioridad de ejecutar el MVP en el equipo local se lee como entorno de desarrollo, demostración y validación temprana, no como el modo de operación para usuarios reales. PR-02 y PR-15 mantienen el SaaS centralizado como destino.
- **PR-17 y el contenido a publicar:** la decisión no establece qué contenido se publica en el remoto. `legacy/` contiene hojas con datos reales de alumnos, de modo que publicar ese contenido contradiría la regla de datos ficticios y el steering §5. Qué se publica en el remoto queda pendiente de decisión expresa.
- **Acceso desde la red local:** los datos de demostración son ficticios. Cómo se aplica la protección de los datos en tránsito (RA-SEG-14) en la red local no está definido.
- **PR-12** amplía la lista mínima propuesta para REG-03. REG-03 sigue abierta (quién consulta, retención y detalle administrativo).
- **PR-16 y el Incremento 1:** el criterio «entorno de pruebas desplegado» de la propuesta no corresponde a lo aprobado, que prioriza el entorno local. No se aprobó CI/CD ni infraestructura de producción.
### Revisión de compatibilidad
| Decisión | Compatibilidad |
|---|---|
| D-013 (SaaS) | Compatible. PR-02 resuelve el aspecto «implementación técnica del multi-tenancy» en su principio (base compartida con aislamiento lógico). No se modifica D-013. Siguen sin decidir el proveedor cloud, el despliegue y la escalabilidad |
| D-014 (seguridad y privacidad) | Compatible. PR-03, PR-09 a PR-14 concretan los principios 1 a 4, 6 y 7. Los controles verificables completos siguen en la propuesta |
| D-017 / D-023 (versionado) | Compatible. PR-05 conserva fotografías completas e inmutables y ejecuciones atadas a su versión |
| D-018 (web responsive) | Compatible. PR-06 y PR-08 mantienen la web responsive como cliente del MVP y habilitan clientes nativos futuros |
| D-019 / D-020 / complemento USR-07 | Compatible. PR-09 y PR-11 aplican una identidad única con roles y contexto validado en el backend |
| D-021 (privilegios mínimos del administrador) | Compatible. PR-11 mantiene el rol separado |
| D-009 / D-010 | Compatible. El producto no depende del sistema de muestra y no se asumen países |
| D-024, D-027 a D-030 | No se modifican. Los aspectos residuales de fechas (OTR-07) siguen abiertos |
### Aspectos no decididos (no se amplía la decisión)
- Lenguajes, frameworks y tecnologías. Motor de base de datos. Proveedores cloud. Proveedor de correo.
- Configuración concreta de Docker y Docker Compose.
- Valores de expiración de sesiones (VPD-15) y demás valores provisionales (VPD-04, 05, 13, 14, 18).
- Detalles criptográficos y bibliotecas de implementación. Mecanismo del segundo factor del administrador.
- CI/CD y pipelines. Estrategia de pruebas de correo en local.
- Qué contenido se publica en el repositorio remoto.
- REL-05 y plazos de conservación. OTR-07 y demás aspectos de fechas y zonas horarias.
- G3b: requisitos legales, jurisdicción, retención, edad mínima y condiciones de producción.
- Las propuestas PR-20 a PR-24 (reglas mínimas de REL-07 y REG-03, valores iniciales, alcance del Incremento 1 y criterio de salida reducido): no están aprobadas. Se conservan en `arquitectura/propuesta-incremento-1.md`.
### Estado de las preguntas relacionadas
- Ninguna pregunta se cierra con esta decisión (54 pendientes).
- SEG-05 sigue parcialmente resuelta. USR-04, REG-03 y MUL-02 siguen abiertas. PR-09 no impide federar la identidad más adelante.
### Trazabilidad
- D-013 → D-014 → D-018 → D-019 → D-030 → **D-031 (base arquitectónica del MVP)**.
- Afecta a RA-SEG-23, RA-COM-05, RA-OPE-06, RA-OPE-07 y RA-OPE-08, y modifica RA-SEG-04, RA-SEG-09, RA-MAN-01, RA-MAN-05, RA-COM-04, RA-AUD-01 y RA-INT-11 en `arquitectura/requisitos-arquitectonicos.md`.
### Actualización posterior
- D-032 (2026-12-05) aprueba PR-20 a PR-24 y precisa que el repositorio remoto contendrá solo App Fitness 2.0, su documentación y los archivos necesarios para su desarrollo, sin `legacy/` ni datos reales. En lo que se refiere a PR-20 a PR-24 y al contenido del remoto, D-032 sustituye las líneas correspondientes de «Aspectos no decididos» y de las lecturas a confirmar de esta decisión, que se conservan como antecedente. El resto de D-031 no cambia.

---
## D-032 — Aprobación de PR-20 a PR-24: invitaciones y vinculación, auditoría mínima, valores iniciales, alcance del Incremento 1 y criterio de salida
- **Fecha de aprobación:** 2026-12-05
- **Estado:** Aprobada (PR-20 a PR-24, con los ajustes y exclusiones indicados). No autoriza programar, no cambia la fase, no selecciona tecnologías y no crea ADR.
- **Origen:** paquete PR-20 a PR-24 de la propuesta consolidada, aprobado por el desarrollador con ajustes. Complementa D-031 (PR-01 a PR-19) y se apoya en D-020, D-030 y los complementos de D-001, D-014 y D-019.
- **Documentos actualizados:** `.kiro/steering/00-project-governance.md`, `arquitectura/requisitos-arquitectonicos.md`, `arquitectura/plan-trabajo.md`, `arquitectura/propuesta-incremento-1.md`, `preguntas-pendientes.md`, `estado-actual-proyecto.md`.
### PR-20 — Reglas mínimas de invitaciones y vinculación (aprobada)
1. El profesor **no puede determinar** si el correo invitado ya tiene una cuenta.
2. La experiencia visible para el invitado es **equivalente** exista o no una cuenta.
3. El invitado **conoce quién lo invita y qué está aceptando**. La información de vencimiento puede presentarse como estado.
4. El invitado acepta con una **cuenta cuyo correo esté verificado y coincida** con el correo invitado.
5. La aceptación es **explícita e idempotente**, también ante solicitudes simultáneas.
6. La invitación **puede vencer o cancelarse**.
7. El profesor consulta los estados **Pendiente, Aceptada, Vencida y Cancelada**. **No existe un estado Rechazada** que permita inferir si hay cuenta.
8. El invitado puede **aceptar o rechazar**. Un rechazo no revela nada al profesor: para él la invitación **permanece pendiente hasta su vencimiento o cancelación**.
9. **Invitar al propio correo se rechaza.**
10. Si **ya existe una vinculación vigente** entre el profesor y el alumno, **se informa al profesor**.
11. **Cualquiera de las partes** finaliza unilateralmente la vinculación, con efecto inmediato y aviso básico a la otra parte (D-030).
12. Una **nueva invitación** puede crear una vinculación nueva después de finalizar la anterior.
13. Los **límites de invitaciones y reinvitaciones son configurables**. **No se aprueban cifras fijas** de frecuencia ni cuotas diarias.
**Exclusión:** el **bloqueo de un profesor por el invitado** permanece pendiente y **fuera del Incremento 1**. **REL-07 no queda completamente resuelta.**
### PR-21 — Auditoría mínima y REG-03 (aprobada, alcance limitado al Incremento 1)
1. La auditoría respeta **íntegramente PR-12 y D-031**, con todos los eventos ya aprobados.
2. Cada evento contempla como estructura mínima: **actor e identidad, rol o contexto activo, acción, recurso afectado, resultado, fecha y hora.**
3. Los **intentos fallidos y otros registros técnicos** pueden almacenarse **separados** de la auditoría de negocio, sin secretos ni información privada innecesaria.
4. **No se incluyen direcciones de red** en la auditoría de negocio.
5. **No se fija un plazo definitivo de retención** de los registros técnicos.
6. **REG-03 se considera resuelta solo en lo necesario para el Incremento 1.** No se declara resuelta en su totalidad (quién consulta la auditoría, retención y detalle administrativo siguen abiertos).
### PR-22 — Valores iniciales provisionales (aprobada)
Son **parámetros iniciales de diseño, revisables y no permanentes.**
| Parámetro | Valor o criterio aprobado (provisional, revisable) |
|---|---|
| Idioma inicial | Español neutro, con textos externalizados |
| Escenario de diseño | Hasta 500 profesores y 10.000 alumnos activos en 12 a 18 meses, como hipótesis técnica y no como compromiso comercial |
| Dispositivo de referencia | Teléfono de gama media con navegador actual y conexión móvil intermitente |
| Accesibilidad | Objetivo WCAG 2.1 nivel AA en los flujos del incremento |
| Compatibilidad | Últimas dos versiones mayores de los navegadores principales de escritorio y móvil |
| Verificación de correo | Enlace válido durante 24 horas |
| Recuperación de contraseña | Enlace válido durante 1 hora |
| Invitaciones | Vigencia inicial de 14 días |
| Sesiones de profesor y alumno | 14 días de inactividad y 30 días de duración máxima |
| Intentos fallidos | Retardo progresivo a partir del quinto fallo, con incremento gradual. **Los intervalos exactos requieren definición técnica durante la implementación** |
| Contraseñas | Mínimo inicial de 10 caracteres, sin reglas arbitrarias de composición, y rechazo de contraseñas comprometidas (conforme a D-001 y D-014) |
**No se aprueba:** la eliminación automática de cuentas no verificadas a los siete días; valores definitivos de sesiones administrativas; plazos de retención o eliminación de información. La seguridad administrativa y sus parámetros siguen pendientes, porque la administración de plataforma y el segundo factor administrativo están fuera del Incremento 1.
### PR-23 — Alcance del Incremento 1 (aprobado)
El incremento se centra en identidad, autenticación, seguridad, invitaciones y vinculaciones.
**Incluye:**
1. Registro de profesores.
2. Verificación de correo electrónico.
3. Inicio y cierre de sesión.
4. Recuperación de contraseña.
5. Revocación de las sesiones anteriores al recuperar la contraseña.
6. Identidad única por persona.
7. Perfiles y roles de profesor y alumno.
8. Activación explícita del perfil de profesor por una persona que ya dispone de perfil de alumno.
9. Selector de contexto profesor/alumno.
10. Validación de identidad, rol y permisos en el backend.
11. Invitaciones de alumnos.
12. Aceptación explícita de invitaciones.
13. Creación de vinculaciones.
14. Finalización unilateral de vinculaciones.
15. Registro de la aceptación de condiciones y su versión.
16. Auditoría de eventos relevantes.
17. Pruebas automáticas de autenticación, autorización, aislamiento e intentos de acceso indebido.
La verificación del correo en el registro inicial activa la cuenta y el perfil de profesor. Eso no impide que una persona que ya tiene cuenta y perfil de alumno active después su perfil de profesor (USR-07).
**Correo electrónico:** los flujos de verificación, recuperación e invitación deben poder **probarse completamente en el entorno local sin contratar un proveedor externo.** La integración con un proveedor real de correo queda pendiente de selección.
**Excluye:** funcionalidades deportivas; planificaciones y ejecuciones de entrenamientos; administración de plataforma; segundo factor administrativo; producción y datos reales; notificaciones push; proveedores externos de autenticación; políticas definitivas de retención y eliminación (REL-05, SEG-05); bloqueo de profesores por el invitado.
El incremento debe poder demostrarse localmente con datos ficticios.
### PR-24 — Criterio de salida de ARCHITECTURE DESIGN limitado al Incremento 1 (aprobado)
La fase podrá considerarse completa **para este incremento** cuando se cumplan **todas** estas condiciones:
1. Alcance y criterios de aceptación del incremento documentados y aprobados.
2. Tecnologías seleccionadas y ADR correspondientes aprobados expresamente por el usuario.
3. Requisitos de seguridad de D-014 traducidos a controles y verificaciones concretas para el incremento.
4. Plan de pruebas aprobado.
5. G3a verificado para desarrollo y demostración local con datos ficticios.
6. G3b documentado como condición previa a producción.
7. Riesgos y áreas diferidas identificados y revisados.
8. Autorización expresa del usuario para iniciar la implementación.
**La aprobación de PR-24 no autoriza a programar ni cambia automáticamente la fase.** El usuario autorizará expresamente el cierre de arquitectura, el cambio de fase y el inicio de la implementación cuando corresponda.
**Áreas diferidas (trabajo posterior):** escalabilidad y rendimiento avanzados; observabilidad y operación de producción; infraestructura y despliegue de producción; CI/CD; seguridad administrativa avanzada; USR-08 y USR-10; políticas de retención y eliminación; proveedores externos.
**G3a y G3b:** G3a corresponde al entorno local de desarrollo y demostración con datos ficticios. G3b corresponde a las condiciones pendientes para una futura puesta en producción. **G3b no se considera satisfecho ni se aprueba implícitamente.**
### Gobernanza
El desarrollador autorizó actualizar `00-project-governance.md` para reflejar el criterio de salida limitado al Incremento 1 y las autorizaciones necesarias para una futura implementación acotada. La actualización no habilita producción, CI/CD, infraestructura cloud ni contratación de servicios, mantiene la protección de `legacy/` y la prohibición de datos reales en el repositorio, y no cambia la fase vigente.
### Aclaración de PR-17 (repositorio remoto)
El repositorio remoto se destina exclusivamente a App Fitness 2.0, su documentación y los archivos necesarios para su desarrollo. `legacy/` y los datos reales permanecen fuera. Esto resuelve el punto que D-031 dejaba pendiente sobre el contenido a publicar. No autoriza ninguna operación Git.
### Lecturas a confirmar (no modifican ningún criterio aprobado)
- **«Informar al profesor» de una vinculación vigente** (PR-20, punto 10) se limita a la vinculación del propio profesor con esa persona, que él ya conoce. No revela la existencia de ninguna otra cuenta (D-020).
- **G3a**: PR-24 lo define como la condición de privacidad del desarrollo y la demostración local con datos ficticios. Esa lectura incluye las capacidades técnicas de privacidad previstas en el diseño (RA-PRI-04, RA-PRI-10), que antes se describían como contenido de G3a. No se declara satisfecho.
- **Criterios de aceptación:** PR-23 aprueba el alcance. Los criterios CA-01 a CA-16 de la propuesta no se aprobaron expresamente. Siguen como propuesta en `arquitectura/propuesta-incremento-1.md` y su aprobación es la condición 1 de PR-24. CA-16 debe reformularse como demostración local con datos ficticios.
- **«Retardo progresivo a partir del quinto fallo»** sustituye a la propuesta «tras 5 fallos seguidos» con intervalos de 1, 5, 15 y 60 minutos, que no se aprobó como cifra.
- **Sesiones administrativas** (30 minutos y 8 horas) quedan sin aprobar.
### Revisión de compatibilidad
| Decisión | Compatibilidad |
|---|---|
| D-001 y complemento USR-05 | Compatible. Los valores provisionales concretan sin modificar las políticas aprobadas |
| D-014 | Compatible. PR-21 y PR-22 aplican los principios 6 y 7. La traducción completa de D-014 a controles sigue pendiente (PR-24, condición 3) |
| D-019, D-020 y complemento USR-07 | Compatible. PR-20 mantiene que el profesor no puede inferir la existencia de cuentas. PR-23 respeta la activación del perfil de profesor por quien ya es alumno |
| D-030 | Compatible. La finalización unilateral y la nueva vinculación se repiten sin cambios. REL-05 sigue abierta |
| D-031 | Compatible. Los valores y el alcance se apoyan en PR-01 a PR-19. No se seleccionan tecnologías. El criterio de salida exige ADR y tecnologías aprobadas, como D-031 mantiene pendientes |
| D-011 / D-028 | Compatible. No se incorpora gestión comercial |
### Aspectos no decididos (no se amplía la decisión)
- Cifras de límites de invitaciones y reinvitaciones. Bloqueo de un profesor por el invitado.
- Intervalos exactos del retardo progresivo. Sesiones administrativas. Eliminación de cuentas no verificadas.
- Plazos de retención y eliminación de registros técnicos y de información.
- Quién consulta la auditoría y la retención de la auditoría de negocio (REG-03).
- Mecanismo de prueba local del correo. Proveedor de correo.
- Lenguajes, frameworks, motor de datos, Docker y Docker Compose, proveedores cloud.
- Criterios de aceptación CA-01 a CA-16, plan de pruebas y mapa de controles de D-014.
- G3b y las condiciones de producción.
### Estado de las preguntas relacionadas
- **REL-07:** parcialmente decidida para el Incremento 1. Sigue abierta (bloqueo por el invitado y límites concretos).
- **REG-03:** resuelta solo en lo necesario para el Incremento 1. Sigue abierta en lo demás.
- **REL-05, SEG-05, USR-08, USR-10, OTR-07:** sin cambio.
- El total de pendientes no cambia (54).
### Trazabilidad
- D-020 → D-030 → D-031 → **D-032 (reglas de invitación, auditoría mínima, valores iniciales, alcance del Incremento 1 y criterio de salida)**.
- Afecta a RA-INT-38 y RA-AUD-07 (nuevos) y modifica RA-SEG-13, RA-SEG-19, RA-SEG-20, RA-SEG-21, RA-PRI-08, RA-PRI-09, RA-GLO-03, RA-OPE-08 y RA-AUD-01 en `arquitectura/requisitos-arquitectonicos.md`. Actualiza los VPD-04, 05, 13, 14, 15 y 18.
### Actualización posterior (definiciones de G3a y G3b, 2026-12-05)
- El desarrollador fijó estas definiciones. La separación formal de ambos gates aprobada en este PR-24 se mantiene. Esta nota precisa su contenido y no cambia el significado de la decisión; las lecturas anteriores sobre G3a se conservan como antecedente.
- **G3a — Desarrollo y demostración local.** Capacidad de desarrollar y demostrar App Fitness 2.0 localmente, con datos ficticios, incluidos los controles de privacidad, autenticación, autorización y aislamiento necesarios para ese entorno. **Estado: POR VERIFICAR.** No se declara satisfecho hasta comprobarlo.
- **G3b — Preparación para producción.** Conjunto de condiciones adicionales que deben cumplirse antes de poner el sistema en producción, incluidas las decisiones de infraestructura, operación, seguridad, privacidad y cumplimiento que correspondan. **Estado: ABIERTO.** No se considera satisfecho.

---
## D-033 — Autorización de IMPLEMENTATION — INCREMENTO 1 y aprobaciones de cierre de arquitectura
- **Fecha:** 2026-12-06. **Estado:** aprobada por el desarrollador.
- **Aprobado:** criterios de aceptación CA-01 a CA-24; mapa de controles de D-014; plan de pruebas del Incremento 1; selecciones Eclipse Temurin 25, Spring Boot 4.2.0, Angular 22.3.x con TypeScript 6.0.x, Caddy (proxy HTTPS y CA local), Thymeleaf, gitleaks, npm audit y OSV-Scanner sin consultas externas inicialmente; Maven 3.x con Maven Wrapper, npm 11.x y Node.js 24 LTS.
- **Invitaciones (opción A de ADR-T10):** inicio de sesión automático tras completar el alta. Una cuenta existente sin verificar no puede aceptar ni verificar su correo con ese enlace. Se mantienen D-020 y D-032.
- **Riesgos:** matriz revisada como línea base. Los pendientes y diferidos se conservan, sin declararlos mitigados.
- **PR-24:** cumplimiento documental. **G3a** se verifica durante la implementación local y es obligatorio antes de terminar el Incremento 1. **G3b** sigue siendo condición previa a producción.
- **Fase:** IMPLEMENTATION — INCREMENTO 1, acotada al alcance de PR-23 (sin funcionalidades deportivas). Datos ficticios. `legacy/` intacto. Sin Git sin instrucción. Licencias comerciales, costes y consultas externas de escáneres requieren autorización adicional.

---
## D-034 — Conservación de cuentas pendientes de verificación (corrige R-03)
- **Fecha:** 2026-12-06. **Estado:** aprobada por el desarrollador, con confirmación expresa del texto registrado (incluido el riesgo residual) tras la implementación y sus pruebas. Precisa D-033 y la opción A de ADR-T10; no reabre ningún ADR.
- **Regla:** un nuevo registro con un correo que ya tiene una cuenta pendiente **nunca sustituye ni modifica** su contraseña, credenciales ni datos. Una invitación tampoco puede sustituir o verificar una cuenta pendiente. Esto reemplaza la recomendación de «sustituir la cuenta pendiente» de los criterios de aceptación.
- **Reanudación:** el titular recibe un enlace nuevo en su correo, que invalida el anterior. Intervalo mínimo de 60 s y máximo de 5 enlaces por 24 h, provisionales. La respuesta es idéntica exista o no la cuenta.
- **Riesgo residual:** si un tercero registró primero el correo, conoce la contraseña de la cuenta que el titular verifica. Pendiente decidir cómo cerrarlo junto con la recuperación de contraseña.
- **Cierre del riesgo residual (aprobado y implementado 2026-12-06):** el enlace reemitido tras un registro duplicado se marca como «exige contraseña nueva». Al verificar, el titular fija una contraseña nueva en la misma transacción que activa la cuenta. La contraseña anterior y la del intento duplicado dejan de servir. Si falta o es inválida, el enlace no se gasta. Las cuentas nuevas sin reanudación no cambian. Se implementó también la recuperación de contraseña (REC-01 a REC-06).

---
## D-035 — Verificación con el enlace original: exige la contraseña del registro (cierra R-03)
- **Fecha:** 2026-12-06. **Estado:** aprobada por el desarrollador. Complementa D-034. No reabre ningún ADR.
- **Regla:** para verificar una cuenta pendiente con el enlace **original** del registro hay que escribir la contraseña con la que se inició el registro. Si no coincide, la cuenta sigue pendiente y el enlace no la activa.
- **Se mantiene D-034:** el enlace **reanudado** (tras un registro duplicado) exige elegir una contraseña nueva. Quien no conoce la contraseña original, por ejemplo el titular de un correo que otra persona registró, se registra de nuevo y continúa con el enlace reanudado.
- **Controles de implementación (provisionales y configurables):** los intentos fallidos con un enlace original se cuentan en el propio enlace (registro técnico, no auditoría de negocio). Al quinto, el enlace se invalida (`af.tokens.verification-max-attempts`). Un error no gasta el enlace antes de ese límite. Los tokens siguen siendo de un solo uso.
- **Contrato:** `POST /api/v1/auth/email-verifications` acepta el campo opcional `password`. Es un cambio compatible en el esquema, pero un cliente que verifique sin contraseña ahora recibe `400 password_required`.

---
## D-036 — Marcas de fuerza del alumno (1RM manual) y prescripción porcentual
- **Fecha:** 2026-12-06. **Estado:** definición funcional aprobada por el desarrollador y registrada. **No autoriza implementación.** Su prioridad y su inclusión en el alcance quedan como **propuesta pendiente de aprobación** (`alcance-mvp.md`, «Propuesta pendiente: D-036»). No es parte del Incremento 1 (PR-23).
- **Actualización aprobada (2026-12-06):** el desarrollador resolvió RM-06, RM-07 y los puntos abiertos de RM-05. Se incorporan en esta misma decisión (§2, §3, §4 y §5); no se crea otra.
- **Origen:** nueva capacidad funcional. Concreta, para un caso acotado, los «porcentajes de RM» y los «valores derivados» que D-007 dejó sin reglas, y responde en parte RM-02, RM-03, RM-05 y OTR-02.
- **Documentos actualizados:** `preguntas-pendientes.md`, `alcance-mvp.md`, `definicion-producto.md`, `estado-actual-proyecto.md`.
### 1. Marcas de fuerza del alumno
1. Cada alumno tiene marcas de fuerza propias. Inicialmente para **peso muerto convencional** y **back squat**.
2. Cada marca es el **1RM (100 %)** del alumno en ese movimiento.
3. Cada registro contiene: valor numérico del 1RM, unidad (inicialmente **kg**), fecha de registro o actualización, identidad de quien hizo la operación e **historial de valores anteriores**.
4. El 1RM se **ingresa manualmente**. No se calcula a partir de ejecuciones, series, repeticiones ni fórmulas de estimación.
### 2. Propiedad y acceso
1. Las marcas **pertenecen al alumno** y son **únicas por alumno y ejercicio**. No hay marcas independientes por profesor.
2. El alumno puede consultar, registrar y actualizar sus marcas.
3. El alumno **autoriza individualmente a cada profesor** vinculado a consultar y modificar sus marcas. Solo los profesores autorizados acceden. Todos comparten el mismo valor vigente (un único 1RM por alumno y ejercicio).
4. El **historial** es visible para el alumno y para los profesores autorizados.
5. La **identidad de quien hizo cada modificación solo la ve el alumno**. Los profesores ven fechas y valores, no la identidad de otros responsables.
6. Cada modificación queda **auditada** con su responsable.
7. Al terminar una vinculación, el profesor **pierde de inmediato** el acceso a las marcas. La terminación no elimina las marcas ni su historial.
8. Se mantienen el aislamiento entre alumnos y las reglas de autorización vigentes (D-014 §2–§4).
### 3. Prescripción porcentual
1. El profesor puede elegir la modalidad porcentual solo en **ejercicios explícitamente compatibles** (§4).
2. **Peso objetivo = 1RM vigente × porcentaje / 100.**
3. Un único porcentaje para todas las series del ejercicio. No hay porcentajes distintos por serie en esta versión.
4. El porcentaje es **mayor que 0 y menor o igual que 100**.
5. **Sin redondeo automático.** Se conservan los decimales necesarios y se omiten los ceros finales innecesarios. Unidad inicial kg. No se mezclan unidades sin una conversión explícita.
6. El peso calculado es una **referencia** para el alumno, no una carga obligatoria.
7. Si no hay marca vigente compatible, **no se calcula ni se inventa** un peso objetivo.
8. Se puede **publicar sin 1RM**. El peso no se calcula hasta que exista una marca.
9. Si el alumno registra su 1RM después de publicar, **la versión publicada no cambia**. Para incorporar el cálculo hace falta una nueva versión.
10. La **carga fija y la prescripción porcentual son excluyentes** en un mismo ejercicio.
11. Convive con las modalidades de prescripción existentes (D-007) sin alterar su funcionamiento.
### 4. Compatibilidad del catálogo
1. La compatibilidad se **administra explícitamente en el catálogo centralizado** (D-015).
2. Se incorpora explícitamente **«Peso muerto convencional»** al catálogo central. Back squat y peso muerto convencional son, inicialmente, los **únicos** ejercicios habilitados.
3. No se habilitan ejercicios por similitud de nombre ni se fusionan variantes.
4. La compatibilidad es explícita y ampliable a otros movimientos.
### 5. Visualización del alumno
En una planificación publicada, el alumno ve: series, repeticiones, porcentaje prescrito, 1RM usado, unidad y peso objetivo. Si no hay 1RM compatible, se indica que **falta registrar la marca**, sin mostrar un peso calculado.
### 6. Versionado
1. Al publicar, la fotografía de la versión (D-023) conserva: ejercicio, porcentaje, 1RM usado, unidad y peso objetivo.
2. Un cambio posterior del 1RM **no altera versiones ya publicadas**.
3. Los **borradores** pueden recalcular con la marca vigente.
4. Una nueva publicación puede usar el 1RM actualizado y lo conserva en su propia fotografía.
5. Las sesiones iniciadas siguen con la versión que les corresponde (D-017 §4, D-023 §3).
### 7. Auditoría
Se registra quién creó o modificó cada marca y cuándo, con el mecanismo de auditoría existente (D-014 §6, PR-21). No se crea un mecanismo paralelo.
### Revisión de compatibilidad
| Decisión | Compatibilidad |
|---|---|
| D-001 / D-002 §4 / D-030 | Compatible. Las marcas son del alumno, sobreviven a la vinculación y el profesor pierde el acceso al terminarla (D-030 §4). |
| D-002 §3 / D-012 §3.1 / D-014 §5 / REL-04 | Compatible (RM-06 resuelta). El alumno autoriza a cada profesor de forma individual, y los profesores no ven la identidad de otros responsables, así que ninguno deduce otras vinculaciones. REL-04 sigue abierta para los demás datos. |
| D-003 (complemento REG-04/REG-06) | Compatible. Las marcas manuales no se derivan de ejecuciones. La regla de que las series sin registro no suman RM ni marcas sigue aplicando a cálculos derivados futuros. |
| D-007 y complemento EJE-09 | Compatible. %RM ya era un parámetro de referencia. El porcentaje es un parámetro más del catálogo centralizado, con magnitud, unidad y rango. |
| D-015 / D-016 | Compatible. La compatibilidad y el nuevo ejercicio se administran en el catálogo oficial centralizado (RM-07 resuelta). |
| D-017 / D-023 / D-029 | Compatible. Las versiones publicadas son inmutables y conservan los valores usados. Los borradores siguen siendo privados del profesor. |
| D-019 / D-021 / D-022 | Compatible. Se aplica por rol y contexto. El administrador no obtiene acceso automático. Las marcas no son información privada del profesor. |
| D-031 / PR-21 / PR-23 | Compatible. Usa la auditoría existente y queda fuera del Incremento 1. No se elige tecnología ni se crea ADR. |
### Aspectos no decididos (no se amplía la decisión)
- **RM-05 (parcial):** cargas equivalentes entre implementos y otros cálculos derivados.
- **REL-04:** datos compartibles distintos de las marcas; vigencia y revocación de la autorización.
- **RM-03 (parcial):** marcas de referencia iniciales y marcas derivadas de la ejecución (P1 #18).
- **RM-01:** sin efecto; esta capacidad no usa fórmulas de estimación.
- **OTR-02 (parcial):** otras unidades y su conversión.
### Trazabilidad
- D-007 (prescripción flexible, %RM) → D-015 (catálogo oficial) → D-017/D-023 (versionado integral) → D-030 (finalización de la vinculación) → **D-036 (marcas de fuerza y prescripción porcentual)**.
- Impacto arquitectónico (integridad de la fotografía, auditoría, autorización por relación) a analizar al especificar la funcionalidad. No se modifica `arquitectura/requisitos-arquitectonicos.md` ni ningún ADR.

---
## D-037 — Lugares de entrenamiento e inventario: reglas de la funcionalidad P0 #4 (P-01 a P-10)
- **Fecha:** 2026-12-06. **Estado:** aprobada por el desarrollador, con autorización expresa para implementar P0 #4 fuera del Incremento 1 (PR-23 no la incluye). Implementada el mismo día.
- **Origen:** diseño de P0 #4 sobre D-005 y su complemento GYM-04. Responde en parte GYM-06. No modifica decisiones anteriores.
- **Documentos actualizados:** `preguntas-pendientes.md` (GYM-06), `estado-actual-proyecto.md`.
### Reglas aprobadas
1. **P-01 — Catálogo central de equipamiento:** contenido inicial con las categorías de D-005, cargado por migración mientras no exista administración (USR-08). Los elementos retirados se desactivan, no se borran, y los inventarios que ya los tienen los muestran como retirados.
2. **P-02 — El profesor solo consulta:** no modifica ni sugiere cambios en los lugares ni en el inventario del alumno.
3. **P-03 — Visibilidad:** todos los profesores con vinculación vigente consultan los lugares activos del alumno, sin autorización por profesor (P0 #8). Al terminar la vinculación, el acceso se pierde de inmediato (D-030 §4). Los profesores no reciben la identidad del autor de los cambios.
4. **P-04 — Sin dirección ni ubicación** del lugar (D-014 §8).
5. **P-05 — Archivar en vez de borrar:** el lugar archivado se conserva para futuras referencias y no se puede elegir.
6. **P-06 — Cambios inmediatos:** las ediciones del inventario se aplican al momento, sin fecha de vigencia. Un lugar puede tener el inventario vacío.
7. **P-07 — Requisito para P0 #10:** al iniciar una sesión, la ejecución conservará una fotografía del lugar y su inventario. El lugar se elige al inicio y no cambia durante la sesión; se puede iniciar sin lugar si el alumno no tiene ninguno (complemento GYM-04). **No implementado:** se implementará con #10.
8. **P-08 — Equipamiento adicional en texto libre:** propio del lugar, fuera del catálogo y de la compatibilidad automática de D-016.
9. **P-09 — Límites provisionales y configurables:** 20 lugares por alumno, 30 elementos adicionales por lugar, 80 caracteres para el nombre y 60 para cada etiqueta. Nombre único entre los lugares activos del alumno.
10. **P-10 — Auditoría:** alta, edición del inventario y archivado, con el mecanismo existente (PR-21), sin etiquetas libres ni datos personales innecesarios.
### Compatibilidad
Coherente con D-005 y GYM-04, D-002, D-014 §2–§4 y §8, D-015 §1 (el alumno administra sus lugares), D-016 (el catálogo central es la base de la compatibilidad futura), D-021 (sin acceso automático del administrador), D-030 y PR-21. No cambia ADR ni tecnologías.
### Aspectos no decididos
GYM-06 en lo que excede estas reglas (sugerencias del profesor, gobernanza administrativa del catálogo cuando exista administración); GYM-07 y GYM-08; la fotografía de P-07 hasta implementar #10.
