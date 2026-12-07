# Plan de pruebas del Incremento 1
> Fase: ARCHITECTURE DESIGN. **APROBADO por el desarrollador el 2026-12-06 (D-033)** (D-032, PR-24, condición 4). Define qué se prueba y qué resultado se espera. **Ninguna prueba existe ni se ha ejecutado**: no hay código ni entorno.
> Fecha de preparación: 2026-12-06.
> Se apoya en ADR-T09 (estrategia de pruebas), `criterios-aceptacion-incremento-1.md` (CA) y `mapa-controles-d014-incremento-1.md`. No cambia decisiones.

## 1. Alcance
Identidad, autenticación, sesiones, recuperación, invitaciones, vinculación, roles, autorización, aislamiento multi-tenant, auditoría, seguridad de la API, correo, entorno local, accesibilidad y base de datos. Incluye escenarios negativos en cada área. Excluye funcionalidades deportivas, administración, producción, CI/CD (diferido) y pruebas de carga (no hay requisito de rendimiento en este incremento).

## 2. Niveles (ADR-T09)
| Nivel | Significado | Herramienta prevista |
|---|---|---|
| U | Unidad, sin base de datos | JUnit |
| I | Integración con PostgreSQL 18 real | Spring Boot Test y Testcontainers |
| A | API completa con sesión, CSRF y autorización | Spring MockMvc o cliente HTTP sobre la aplicación en prueba |
| E | Extremo a extremo en navegador | Playwright |
| F | Componente de frontend | Vitest y Angular Testing |
| X | Verificación automática de accesibilidad | axe-core más revisión manual |
| M | Comprobación manual guiada del entorno | Lista de verificación |

## 3. Entorno y datos de prueba
- **Datos ficticios únicamente.** Correos en dominios reservados (`example.test`, `example.com`).
- **Personas:** PROF-A y PROF-B (profesores sin relación); ALU-1 (vinculado a A); ALU-2 (vinculado a A y B); ALU-3 (sin vínculos); DUAL (profesor y alumno); NUEVO (sin cuenta); PEND (cuenta sin verificar).
- **Reloj inyectado** para vencimientos de tokens, invitaciones y sesiones. Ninguna prueba espera tiempo real.
- **Correo:** Mailpit local (ADR-T08), con consulta por su API.
- **Base de datos:** PostgreSQL 18 con Testcontainers, esquema creado solo con Flyway. **Requiere el demonio de Docker en ejecución** (hoy no lo está).
- **Aislamiento entre pruebas:** cada prueba crea sus datos o usa una base limpia. Sin dependencia de orden.
- **Uniformidad** significa mismo estado HTTP, mismo cuerpo y mismas cabeceras relevantes, con tolerancia de tiempo documentada.

## 4. Casos
Cada caso tiene ID, escenario, resultado esperado y nivel. «Neg.» marca escenario negativo.

### 4.1 Autenticación (AUT)
| ID | Escenario | Resultado esperado | Nivel |
|---|---|---|---|
| AUT-01 | Registro con correo nuevo y contraseña válida | Cuenta pendiente, un correo de verificación, sin acceso aún | A |
| AUT-02 | Neg. Registro con correo que ya existe | Misma respuesta visible que AUT-01. No se crea una segunda cuenta. El titular recibe un aviso distinto por correo | A |
| AUT-03 | Neg. Acceso con cuenta no verificada | Rechazo con la respuesta uniforme de acceso, sin sesión | A |
| AUT-04 | Neg. Enlace de verificación vencido, ya usado o alterado | Rechazo. El token se guarda solo como huella. Un token usado no vuelve a servir | I |
| AUT-05 | Verificar con el enlace correcto, mediante una acción explícita | Cuenta activa y perfil de profesor creado. Un GET sobre el enlace no consume el token | A |
| AUT-06 | Acceso correcto y cierre de sesión | Sesión creada. El cierre la invalida en el servidor | A |
| AUT-07 | Neg. Acceso con correo inexistente y con contraseña errónea | Respuestas uniformes entre ambos casos | A |
| AUT-08 | Neg. Cinco o más fallos seguidos, incluso con cuenta inexistente | Retardo creciente con indicación de reintento. Sin bloqueo permanente. Un acceso correcto posterior funciona tras el retardo | A |
| AUT-09 | Neg. Contraseña de menos de 10 caracteres, demasiado larga, o común de la lista local | Rechazo con mensaje claro. Una contraseña larga sin símbolos se acepta | U |
| AUT-10 | Almacenamiento de la contraseña | Se guarda solo el verificador adaptativo. Se recifra al iniciar sesión si cambian los parámetros | I |
| AUT-11 | Correos con mayúsculas, espacios o variantes de normalización | Se tratan como un único correo normalizado | U |

### 4.2 Sesiones (SES)
| ID | Escenario | Resultado esperado | Nivel |
|---|---|---|---|
| SES-01 | Neg. Sesión inactiva más allá del límite provisional (14 días) | Rechazada. Pide acceso de nuevo | A |
| SES-02 | Neg. Sesión activa más allá de la duración máxima (30 días) | Rechazada aunque haya actividad | A |
| SES-03 | Revocar una sesión y revocar todas las de una persona | Las sesiones revocadas dejan de funcionar de inmediato | A |
| SES-04 | Iniciar sesión con un identificador de sesión previo (fijación) | El identificador cambia al autenticar. El anterior no sirve | A |
| SES-05 | Atributos de la cookie de sesión | HttpOnly y SameSite Lax siempre. Secure en HTTPS | A |
| SES-06 | Neg. Usar la cookie tras cerrar sesión | Rechazada | A |
| SES-07 | Neg. Sesión con identificador inventado o manipulado | Rechazada sin detalle interno | A |

### 4.3 Recuperación (REC)
| ID | Escenario | Resultado esperado | Nivel |
|---|---|---|---|
| REC-01 | Solicitar recuperación con correo existente e inexistente | Respuestas uniformes. Solo el existente recibe enlace | A |
| REC-02 | Usar el enlace y fijar una contraseña nueva | Contraseña cambiada. El token queda consumido y solo guarda huella | A |
| REC-03 | Neg. Enlace vencido (1 h provisional), usado o alterado | Rechazo | A |
| REC-04 | Recuperar con sesiones abiertas | Todas las sesiones previas quedan cerradas | A |
| REC-05 | Neg. Tiempo y cabeceras de respuesta | Sin diferencia observable entre cuenta existente e inexistente, dentro de la tolerancia | A |
| REC-06 | Neg. Abrir el enlace con GET (por ejemplo un rastreador de correo) | No consume el token | A |

### 4.4 Roles (ROL)
| ID | Escenario | Resultado esperado | Nivel |
|---|---|---|---|
| ROL-01 | Alumno activa su perfil de profesor | Se crea el perfil sin otra cuenta | A |
| ROL-02 | Neg. Obtener rol de alumno sin invitación aceptada | No es posible. El rol de alumno solo nace al aceptar | A |
| ROL-03 | Persona con ambos roles consulta cada contexto | Cada contexto devuelve solo sus datos | A |
| ROL-04 | Neg. Solicitud a un contexto sin perfil o con contexto falsificado | Respuesta uniforme de rechazo | A |
| ROL-05 | Cambiar de contexto | Sin reautenticar y sin ganar permisos del otro rol | A |
| ROL-06 | Aceptar condiciones al registrarse y al activar el perfil de profesor | Se guarda la versión del texto y la fecha | I |
| ROL-07 | Neg. Activar perfil de profesor con cuenta no verificada | Rechazo | A |
| ROL-08 | Interfaz con dos perfiles | Muestra el rol activo | F |

### 4.5 Invitaciones (INV)
| ID | Escenario | Resultado esperado | Nivel |
|---|---|---|---|
| INV-01 | Profesor crea una invitación | Estado Pendiente y un correo | A |
| INV-02 | Neg. Invitar a un correo con cuenta y a otro sin cuenta | Respuestas uniformes para el profesor | A |
| INV-03 | Estados visibles | Solo Pendiente, Aceptada, Vencida y Cancelada. No existe Rechazada | A |
| INV-04 | Neg. El invitado rechaza | El profesor sigue viendo Pendiente hasta el vencimiento o la cancelación | A |
| INV-05 | Datos y límites | Solo se guarda lo necesario. Los límites son configurables y no revelan si hay cuenta | A |
| INV-06 | Neg. Invitación vencida (14 días provisional) | No se puede aceptar. Se muestra como Vencida | A |
| INV-07 | Neg. Invitar al propio correo | Rechazo | A |
| INV-08 | Cancelar una invitación | Estado Cancelada. El enlace deja de servir | A |
| INV-09 | Ver el enlace de la invitación | Solo quién invita y qué se acepta. Sin revelar si el correo tiene cuenta | A |
| INV-10 | Neg. Aceptar con una cuenta de otro correo o sin verificar | Rechazo | A |
| INV-11 | Aceptar con la cuenta correcta | Exige acción explícita y queda vinculada a esa identidad | A |
| INV-12 | Invitado sin cuenta completa el alta desde el enlace | Se registra con el correo fijado y la cuenta queda verificada. Verificar el correo no concede por sí solo la aceptación | A |
| INV-13 | Neg. Aceptar dos veces | Una sola vinculación (idempotente) | A |
| INV-14 | Neg. Dos aceptaciones en paralelo | Una sola vinculación, sin error interno | I |
| INV-15 | Neg. Enlace usado, alterado o abierto con GET | No consume el token. Solo guarda huella | A |
| INV-16 | Invitar a quien ya tiene vinculación vigente con ese profesor | Solo el profesor recibe esa información | A |
| INV-17 | Neg. Existe cuenta PEND con el mismo correo | PEND no puede aceptar. El enlace no la verifica. Si el titular completa el alta, la cuenta pendiente se sustituye y se descartan sus credenciales (**depende de la aprobación del asunto 2 de los CA**) | A |

### 4.6 Vinculación (VIN)
| ID | Escenario | Resultado esperado | Nivel |
|---|---|---|---|
| VIN-01 | Aceptar crea la vinculación | Una vinculación vigente entre profesor y alumno | A |
| VIN-02 | El profesor finaliza | Efecto inmediato | A |
| VIN-03 | El alumno finaliza | Efecto inmediato | A |
| VIN-04 | Finalizar | La otra parte recibe un aviso básico | A |
| VIN-05 | Tras finalizar, el profesor consulta datos del alumno | Respuesta uniforme de denegación | A |
| VIN-06 | Nueva invitación tras finalizar | Crea una vinculación nueva, sin reactivar la anterior | A |
| VIN-07 | Neg. Finalizar dos veces | Idempotente | A |
| VIN-08 | Neg. Un tercero intenta finalizar | Respuesta uniforme de denegación | A |

### 4.7 Aislamiento (ISO)
| ID | Escenario | Resultado esperado | Nivel |
|---|---|---|---|
| ISO-01 | PROF-A lista alumnos | Solo los suyos | A |
| ISO-02 | Neg. PROF-A consulta a ALU-3 (sin vínculo) | Respuesta uniforme | A |
| ISO-03 | ALU-2 con dos profesores | Cada profesor ve solo lo suyo y nada del otro | A |
| ISO-04 | PROF-A y PROF-B sin relación | Ninguno ve datos del otro | A |
| ISO-05 | Alumno consulta sus datos | Solo los propios | A |
| ISO-06 | Neg. Contexto de ruta sin perfil | Respuesta uniforme | A |
| ISO-07 | Neg. Contexto de ruta falsificado | Respuesta uniforme | A |
| ISO-08 | Neg. Cambiar identificadores en la ruta | Respuesta uniforme | A |
| ISO-09 | Neg. Enviar campos de propiedad en el cuerpo | Se ignoran | A |
| ISO-10 | Neg. Recurso inexistente frente a recurso ajeno | Respuestas idénticas | A |
| ISO-11 | Todo endpoint declarado tiene política explícita | La prueba falla si falta una | U |
| ISO-12 | Endpoints públicos | Coinciden con la lista esperada | A |
| ISO-13 | Identificadores y respuestas | Identificadores opacos, sin datos de más | A |
| ISO-14 | Neg. Endpoint nuevo sin política | Deniega por defecto | A |
| ISO-15 | DUAL en ambos contextos | No hay mezcla de datos | A |

### 4.8 Auditoría (AUD)
| ID | Escenario | Resultado esperado | Nivel |
|---|---|---|---|
| AUD-01 | Cada evento aprobado (D-032 PR-21) | Un registro con actor, contexto, acción, recurso, resultado y fecha | I |
| AUD-02 | Contenido de los registros | Sin contraseñas, tokens ni direcciones de red | I |
| AUD-03 | Intentos fallidos | Van al registro técnico separado | I |
| AUD-04 | Neg. Modificar o borrar un registro de auditoría | No es posible con la cuenta de la aplicación | I |
| AUD-05 | Operación que falla a mitad | El registro y la operación se confirman o se revierten juntos | I |
| AUD-06 | Cobertura | Una prueba compara la lista de eventos aprobados con los registrados | I |

### 4.9 Seguridad de la API (APP)
| ID | Escenario | Resultado esperado | Nivel |
|---|---|---|---|
| APP-01 | Neg. Operación que cambia datos sin token anti-CSRF | Rechazo | A |
| APP-02 | Operación con token válido | Aceptada | A |
| APP-03 | Lecturas (GET) | No cambian estado | A |
| APP-04 | Neg. Error interno provocado | Formato estándar sin trazas ni detalles internos | A |
| APP-05 | Neg. Entradas demasiado largas o mal formadas | Rechazo con validación | A |
| APP-06 | CORS | Desactivado. Un origen ajeno no recibe permisos | A |
| APP-07 | Contrato de la API | El contrato guardado no cambia sin revisión (prueba de diferencia) | A |
| APP-08 | Neg. Texto con caracteres de inyección SQL | Tratado como dato | I |
| APP-09 | Respuestas | Solo los campos necesarios | A |

### 4.10 Correo (MAIL)
| ID | Escenario | Resultado esperado | Nivel |
|---|---|---|---|
| MAIL-01 | Verificación de punta a punta con Mailpit | El mensaje llega y el enlace sirve | E |
| MAIL-02 | Recuperación de punta a punta | Igual | E |
| MAIL-03 | Neg. Configurar un servidor de correo no local en un perfil local | La aplicación no arranca | I |
| MAIL-04 | Nombre del invitador con HTML o guiones | Se escapa en el mensaje | U |
| MAIL-05 | Neg. Mailpit caído | El flujo principal no falla. El mensaje queda pendiente de reintento | I |
| MAIL-06 | Neg. Invitación a cuenta existente y a inexistente | Mismo mensaje visible para el profesor | A |
| MAIL-07 | Invitación de punta a punta y contenido mínimo | Llega con lo necesario y nada más | E |

### 4.11 Extremo a extremo (E2E)
| ID | Escenario | Resultado esperado |
|---|---|---|
| E2E-01 | Profesor se registra, verifica y accede | Llega a su panel |
| E2E-02 | Recuperación de contraseña | Accede con la nueva. La sesión anterior queda cerrada |
| E2E-03 | Profesor invita a NUEVO, que se registra desde el enlace y acepta | Vinculación vigente |
| E2E-04 | Profesor finaliza la vinculación | Alumno informado y profesor sin acceso |
| E2E-05 | Alumno finaliza la vinculación | Profesor informado |
| E2E-06 | Alumno con cuenta acepta una invitación | Vinculación vigente |
| E2E-07 | DUAL activa profesor y cambia de contexto | Rol visible y datos separados |
| E2E-08 | Neg. Fallo de red al guardar | La interfaz indica el fallo y no aparenta haber guardado |
| E2E-09 | Recorrido completo de demostración con datos ficticios | Todo lo anterior en una sola pasada. **Nivel:** E |

### 4.12 Accesibilidad (A11Y), WCAG 2.1 AA
| ID | Escenario | Resultado esperado | Nivel |
|---|---|---|---|
| A11Y-01 | Todos los flujos solo con teclado | Completables | E |
| A11Y-02 | Foco visible y orden lógico, también tras errores | Cumple | E |
| A11Y-03 | Contraste de texto y controles | Cumple AA | X |
| A11Y-04 | Etiquetas de campos | Todos etiquetados | X |
| A11Y-05 | Errores de formulario | Asociados al campo y anunciados | X |
| A11Y-06 | Reflujo a 320 px y zoom del 200 % | Sin pérdida de contenido | E |

### 4.13 Entorno local (ENV)
| ID | Escenario | Resultado esperado | Nivel |
|---|---|---|---|
| ENV-01 | Neg. Arranque sin los secretos requeridos | Falla con mensaje claro | I |
| ENV-02 | Neg. Arranque con valores de plantilla | Falla | I |
| ENV-03 | Modo HTTP en el propio MacBook | Escucha solo en la interfaz local (loopback) | M |
| ENV-04 | Cookies en HTTP | No seguras solo en el propio MacBook | A |
| ENV-05 | Otro dispositivo de la red local | Solo accede por HTTPS con cookies seguras | M |
| ENV-06 | Neg. Escaneo de puertos desde otro dispositivo | Solo el proxy responde. Ni la aplicación, ni la base, ni Mailpit | M |
| ENV-07 | Registros de la aplicación tras los flujos | Sin secretos, contraseñas, tokens ni datos privados. Con identificador de correlación | I |
| ENV-08 | Escaneo de secretos del repositorio | Sin hallazgos | M |
| ENV-09 | Escaneo de dependencias | Sin vulnerabilidades altas o críticas sin decisión documentada | M |
| ENV-10 | Revisión del esquema y de los datos | Solo el inventario de datos aprobado. Todo ficticio | M |
| ENV-11 | Neg. Planillas o datos del sistema de muestra en el repositorio | No hay | M |
| ENV-12 | Neg. Opciones inseguras fuera del perfil local | La aplicación no arranca | I |
| ENV-13 | Construcción desde cero con las versiones fijadas | Reproducible | M |

### 4.14 Base de datos (DB)
| ID | Escenario | Resultado esperado | Nivel |
|---|---|---|---|
| DB-01 | Neg. La cuenta de la aplicación intenta cambiar el esquema | Denegado | I |
| DB-02 | Migraciones con cuenta separada | Solo esa cuenta migra | I |
| DB-03 | Neg. Dos vinculaciones vigentes del mismo par | La base lo impide | I |
| DB-04 | Neg. Dos cuentas con el mismo correo normalizado | La base lo impide | I |
| DB-05 | Migraciones desde una base vacía | Reproducibles y sin errores | I |
| DB-06 | Neg. Columnas de token | Guardan solo la huella, nunca el valor | I |

## 5. Puerta de calidad local
El incremento se considera listo para demostrar cuando: (1) pasan todos los casos U, I, A, F y E sin excepciones; (2) los casos X y M tienen resultado registrado; (3) ENV-08 y ENV-09 no tienen hallazgos pendientes; (4) los resultados están guardados con fecha, versión y entorno. La ejecución es posterior a la autorización de implementación.

## 6. Trazabilidad CA a pruebas
La columna «Pruebas» de `criterios-aceptacion-incremento-1.md` es la fuente. Cada CA-01 a CA-24 tiene al menos un caso. Cada caso de este plan aparece en algún CA o en el mapa de controles. Esa comprobación se revisa al cerrar el documento.

## 7. Pendientes y diferidos
- **Pendiente:** aprobación de este plan por el usuario.
- **Pendiente:** intervalos exactos del retardo y valores definitivos de vencimientos (provisionales).
- **Pendiente:** el demonio de Docker debe estar en ejecución para los casos I.
- **Diferido:** CI/CD y ejecución automática en repositorio remoto.
- **Diferido:** pruebas de carga, de recuperación ante desastres y de retención (G3b).
