# Criterios de aceptación del Incremento 1 — propuesta final
> Fase: ARCHITECTURE DESIGN. **APROBADO por el desarrollador el 2026-12-06 (D-033)** (D-032, PR-24, condición 1). No cambia requisitos ni decisiones aprobadas.
> Fecha de preparación: 2026-12-06.
> Consolida CA-01 a CA-16 de `propuesta-incremento-1.md` y añade CA-17 a CA-24, **derivados de lo ya aprobado** (D-001, D-019, D-020, D-030, D-031, D-032 y los ADR T01 a T11). Si apruebas este documento, prevalece sobre la lista de `propuesta-incremento-1.md`.
> Los códigos de prueba (AUT, SES, REC, ROL, INV, VIN, ISO, AUD, APP, MAIL, E2E, A11Y, ENV, DB) están definidos en `plan-pruebas-incremento-1.md`.
## 1. Alcance y lectura
- **Alcance:** el aprobado en D-032 PR-23: identidad, autenticación, seguridad, invitaciones y vinculaciones. Excluye funcionalidades deportivas, administración de plataforma, segundo factor administrativo, producción y datos reales.
- **Valores provisionales:** los de D-032 PR-22 (verificación 24 h, recuperación 1 h, invitación 14 días, sesión de 14 días de inactividad y 30 de duración máxima, retardo desde el quinto fallo, contraseña de al menos 10 caracteres) son **revisables**. Los criterios verifican el comportamiento, no fijan los valores como definitivos.
- **Un criterio se cumple** cuando todas sus pruebas pasan en el entorno local con datos ficticios. Ninguno se ha ejecutado todavía.
## 2. Criterios CA-01 a CA-16 (consolidados)
| ID | Criterio | Origen | Pruebas |
|---|---|---|---|
| CA-01 | Un profesor se registra, verifica su correo con un enlace y accede. La cuenta no verificada no accede. La verificación activa la cuenta y el perfil de profesor | D-001, D-032 PR-23, RA-SEG-19 | AUT-01, AUT-03, AUT-05, E2E-01 |
| CA-02 | Registro, acceso y recuperación dan la misma respuesta visible (estado, contenido y cabeceras) exista o no la cuenta | D-001, D-020, RA-SEG-19, RA-PRI-09 | AUT-02, AUT-07, REC-01, REC-05 |
| CA-03 | Los enlaces de verificación, recuperación e invitación son de un solo uso, vencen, se guardan solo con su huella y no se consumen con una consulta GET | D-032 PR-22, ADR-T10, RA-SEG-13 | AUT-04, REC-02, REC-06, INV-15 |
| CA-04 | Los intentos fallidos aumentan el retardo desde el quinto fallo sin bloquear la cuenta de forma permanente. Se aplica igual a cuentas inexistentes y se responde con indicación de reintento. Los intervalos exactos se definen en la implementación | D-001, D-032 PR-22, ADR-T10 | AUT-08 |
| CA-05 | Recuperar la contraseña cierra todas las sesiones de acceso previas de esa persona | D-001, RA-SEG-19 | REC-04, SES-03 |
| CA-06 | Las sesiones vencen por inactividad y por duración máxima (valores provisionales), se pueden revocar, cambian de identificador al iniciar sesión y usan cookies HttpOnly, SameSite Lax y Secure en HTTPS | D-031 PR-10, D-032 PR-22, ADR-T10 | SES-01 a SES-07 |
| CA-07 | Una persona con perfil de alumno activa su perfil de profesor sin crear otra cuenta. La interfaz muestra el rol activo y cambiar de contexto no pide reautenticar ni concede permisos del otro rol | D-019, D-032 PR-23, RA-SEG-22 | ROL-01, ROL-05, ROL-08, E2E-07 |
| CA-08 | El contexto de la ruta (`/api/v1/teacher/...`, `/api/v1/student/...`) **no concede permisos**. Una solicitud con un contexto para el que la persona no tiene perfil, o con un contexto falsificado, se rechaza con la respuesta uniforme | ADR-T06, ADR-T10, RA-SEG-02, RA-SEG-03 | ROL-03, ROL-04, ISO-06, ISO-07 |
| CA-09 | Invitar al propio correo se rechaza. El rol de alumno solo se obtiene al aceptar una invitación | D-001 §3, D-019, D-032 PR-20 | ROL-02, INV-07 |
| CA-10 | El profesor no puede deducir si un correo tiene cuenta, ni por respuestas, estados, mensajes ni límites. Un rechazo permanece Pendiente para el profesor hasta el vencimiento o la cancelación | D-020, D-032 PR-20, RA-PRI-09 | INV-02, INV-04, INV-09, MAIL-06 |
| CA-11 | Solo la cuenta autenticada con correo verificado igual al invitado acepta. La aceptación es explícita e idempotente. Aceptar dos veces o en paralelo crea una sola vinculación | D-032 PR-20, RA-SEG-13, RA-INT-09, RA-INT-38 | INV-10, INV-11, INV-13, INV-14 |
| CA-12 | Aislamiento: un alumno con dos profesores, o dos profesores sin relación, no ven nada del otro. Una persona con ambos roles no mezcla sus datos entre contextos | D-002, D-014, D-019, RA-SEG-06 | ISO-03 a ISO-05, ISO-15 |
| CA-13 | Cualquiera de las partes finaliza la vinculación con efecto inmediato y la otra recibe un aviso básico. El profesor pierde el acceso a los datos del alumno. Una nueva invitación crea una vinculación nueva. Finalizar dos veces es idempotente | D-030, RA-INT-37, RA-SEG-05 | VIN-02 a VIN-07, E2E-04, E2E-05 |
| CA-14 | Los eventos auditables aprobados quedan registrados con actor, rol o contexto, acción, recurso, resultado y fecha y hora, sin contraseñas, tokens ni direcciones de red. Los intentos fallidos van a un registro técnico separado | D-031 PR-12, D-032 PR-21, RA-AUD-07 | AUD-01 a AUD-06 |
| CA-15 | La aceptación de condiciones queda registrada con la versión del texto, tanto al registrarse como al activar el perfil de profesor | D-032 PR-23, RA-PRI-10 | ROL-06 |
| CA-16 | El recorrido completo (registro, verificación, acceso, recuperación, invitación, aceptación y finalización) se demuestra en el entorno local con datos ficticios, con el correo capturado y sin proveedor externo | D-032 PR-23, D-031 | E2E-01 a E2E-09 |
## 3. Criterios nuevos CA-17 a CA-24 (derivados de lo aprobado)
| ID | Criterio | Origen | Pruebas |
|---|---|---|---|
| CA-17 | Contraseñas: mínimo de 10 caracteres, sin reglas arbitrarias de composición, longitud máxima razonable, rechazo de contraseñas comunes o comprometidas de la lista local, almacenamiento con un algoritmo adaptativo y recifrado al iniciar sesión | D-001, D-032 PR-22, ADR-T10 | AUT-09, AUT-10 |
| CA-18 | Invitaciones: el profesor ve los estados Pendiente, Aceptada, Vencida y Cancelada y no existe el estado Rechazada. Una invitación vence y se puede cancelar. Los límites son configurables y no hay cifras fijas. Si ya existe una vinculación vigente con esa persona, se informa solo al profesor | D-032 PR-20 | INV-01, INV-03, INV-05, INV-06, INV-08, INV-16 |
| CA-19 | Opción A de invitaciones: el enlace demuestra el control del correo invitado, que queda fijado y no se puede cambiar. Quien no tiene cuenta se registra con ese correo y su cuenta queda verificada. Quien ya tiene cuenta debe autenticarse y la aceptación se vincula a esa identidad. Verificar el control del correo no inicia sesión | ADR-T10 (opción A, 2026-12-06) | INV-09, INV-11, INV-12, INV-17 |
| CA-20 | Acceso indebido: cambiar identificadores en la ruta o en el cuerpo, usar recursos de otra persona o de otro profesor, o recursos inexistentes produce la misma respuesta uniforme. Todo endpoint tiene una política explícita y los públicos son solo los esperados. Las respuestas contienen solo lo necesario | D-014 §2 a §4, ADR-T06, RA-SEG-10, RA-SEG-11, RA-SEG-23 | ISO-01, ISO-02, ISO-08 a ISO-14, APP-09 |
| CA-21 | Seguridad de la API: toda operación que cambia datos exige el token anti-CSRF. Las lecturas no cambian estado. Los errores usan el formato estándar sin detalles internos. Las entradas se validan con límites de tamaño. CORS está desactivado. El contrato guardado no cambia sin revisión | ADR-T06, ADR-T10 | APP-01 a APP-08 |
| CA-22 | Correo: los tres flujos funcionan de punta a punta con la captura local, sin enviar correos reales. Los mensajes contienen solo lo necesario y escapan el contenido introducido por usuarios. Un fallo del correo no rompe el flujo principal. La aplicación no arranca con un servidor de correo no local en los perfiles locales | D-031 PR-19, D-032 PR-23, ADR-T08 | MAIL-01 a MAIL-07 |
| CA-23 | Entorno local seguro: HTTP con cookies no seguras solo en el propio MacBook y escuchando solo en él. Cualquier otro dispositivo de la red local accede por HTTPS con cookies seguras. Solo el proxy escucha en la red local. La aplicación no arranca sin secretos, con valores de plantilla o con opciones inseguras fuera del perfil local. No hay secretos ni datos reales en el repositorio ni en los registros | ADR-T07, ADR-T11, RA-PRI-08 | ENV-01 a ENV-13 |
| CA-24 | Interfaz: los flujos del incremento cumplen WCAG 2.1 AA (teclado, foco, contraste, etiquetas, mensajes de error asociados, reflujo). Cada acción informa su estado (en curso, guardado, fallido) y un fallo nunca aparenta haber guardado | D-032 PR-22, RA-USA-04, RA-USA-05, ADR-T05 | A11Y-01 a A11Y-06, E2E-08 |
## 4. Correspondencia con la lista anterior
| Anterior | Ahora |
|---|---|
| CA-01 a CA-06 | CA-01 a CA-06, con el texto precisado (sesión, huella de tokens, uniformidad de la recuperación) |
| CA-07, CA-08 | CA-07, CA-08 (contexto de la ruta que no concede permisos) |
| CA-09 a CA-16 | CA-09 a CA-16, con el texto precisado |
| — | CA-17 a CA-24, nuevos |
## 5. Asuntos que requieren tu aprobación
1. **Aprobar el conjunto CA-01 a CA-24.** CA-17 a CA-24 se derivan de lo aprobado, pero no estaban numerados.
2. **Dos detalles de la opción A (ADR-T10), con mi recomendación:**
   - **Inicio de sesión tras el alta desde el enlace:** recomiendo **iniciar sesión automáticamente** al completar el alta, porque la persona acaba de fijar su contraseña. Aceptar la invitación sigue exigiendo un clic explícito.
   - **Cuenta existente con el mismo correo todavía sin verificar:** recomiendo que **no pueda aceptar** y que el enlace **no la verifique**. ~~Si el titular completa el alta desde el enlace, la cuenta pendiente se sustituye y se descartan sus credenciales anteriores.~~ **Reemplazado por D-034 (2026-12-06):** una cuenta pendiente nunca se sustituye ni se modifica. Así se evita que alguien registre antes el correo de otra persona y se apropie de la cuenta.
3. **Revisión de valores provisionales** (CA-03, CA-06, CA-18). Siguen siendo revisables.
4. **CA-04:** el criterio verifica el principio. Los intervalos exactos se definen al implementar, como indica D-032.
## 6. Fuera de los criterios
Funcionalidades deportivas, administración de plataforma, segundo factor, producción, proveedores externos de autenticación, notificaciones push, bloqueo de profesores por el invitado y políticas de retención y eliminación (REL-05, SEG-05).
