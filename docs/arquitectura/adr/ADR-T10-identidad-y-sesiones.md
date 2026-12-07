# ADR-T10 — Identidad, autenticación y sesiones
## 1. Identificador y título
**ADR-T10 — Identidad, autenticación y sesiones: Spring Security con sesiones en servidor.** Segunda ronda de ADR tecnológicos de App Fitness 2.0.
## 2. Estado
**Aprobado.**
Este ADR fue **aprobado expresamente por el usuario el 2026-12-06**, con los ajustes registrados abajo. Las secciones que se titulan o redactan como «propuesta» describen la decisión aprobada. Lo que el ADR declara abierto, las verificaciones técnicas y las decisiones complementarias no aprobadas **siguen pendientes**. La aprobación no autoriza por sí misma la implementación.
- **Fecha de preparación:** 2026-12-06.
- **Aprobación:** aprobado expresamente por el usuario. **Fecha efectiva: 2026-12-06.** Estado final: **Aprobado**.
- **Ajustes y precisiones aprobados:**
  - **Opción A aprobada para invitaciones:** el enlace enviado al correo invitado demuestra el control de ese correo, cuyo destino queda fijado y no puede cambiarse durante la aceptación. Si el correo ya pertenece a una cuenta, la aceptación se vincula a esa identidad autenticada y con correo verificado.
  - Se mantienen la aceptación explícita e idempotente y las reglas de D-020 y D-032. Se diferencia la verificación del control del correo de la autenticación de la cuenta. Los tokens se guardan con su huella, con expiración y, cuando corresponde, de un solo uso.
  - **Siguen pendientes:** intervalos del retardo progresivo, parámetros y dependencia de Argon2id, origen de la lista local de contraseñas comprometidas, dónde se comprueba la duración absoluta de la sesión, los dos detalles de la opción A (inicio de sesión tras el alta y cuenta con correo sin verificar), segundo factor y sesiones administrativas, cookie segura en red local (ADR-T07), retención y las herramientas de construcción (no ADR-T12).
- **Fase:** ARCHITECTURE DESIGN.
- **Aprobados que lo condicionan:** ADR-T01 (Java 25 LTS y Spring Boot 4.x), ADR-T02 (PostgreSQL 18.x), ADR-T04 (Angular), D-001 y sus complementos, D-014, D-019, D-020, D-030, D-031 (PR-03, PR-09 a PR-14) y D-032 (PR-20 a PR-23).
## 3. Contexto y problema
Las reglas de negocio de identidad ya están aprobadas. Este ADR **no las reabre**: las consolida y decide solo cómo implementarlas. La tabla separa lo que ya está decidido de lo que este ADR propone y de lo que sigue abierto.
### 3.1 Ya decidido (no se reabre)
| Tema | Decisión | Fuente |
|---|---|---|
| Cuentas | Una persona, una cuenta y un correo. Identidad propia gestionada por App Fitness 2.0 | D-001, D-019, D-031 PR-09 |
| Correo | Verificación obligatoria. Recuperación con enlace temporal de un solo uso. No se revela si un correo está registrado. Al recuperar se cierran las sesiones | D-001 (complemento USR-05), RA-SEG-19 |
| Intentos | Límites progresivos sin bloqueo permanente. Retardo desde el quinto fallo | D-001, D-032 PR-22 |
| Contraseñas | Mínimo inicial de 10 caracteres, sin reglas arbitrarias de composición, rechazo de contraseñas comprometidas, sin rotación periódica | D-001, D-032 PR-22 |
| Sesiones | Con estado en servidor, con expiración por inactividad y duración máxima, revocables. Provisional: 14 días de inactividad y 30 de duración máxima | D-031 PR-10, D-032 PR-22 |
| Valores de enlaces | Verificación 24 horas, recuperación 1 hora, invitación 14 días (provisionales y revisables) | D-032 PR-22 |
| Roles y contexto | Roles profesor y alumno en una identidad. Selector visible. Contexto validado en el backend. Cambio sin reautenticar. Administrador exclusivo y separado | D-019 (complemento USR-07), D-031 PR-11 |
| Activación | El alumno activa el perfil de profesor de forma explícita. El rol de alumno solo se obtiene por invitación | D-019, D-032 PR-23 |
| Invitaciones | El profesor no puede inferir si existe una cuenta. Experiencia equivalente para el invitado. Acepta una cuenta con correo verificado que coincide. Aceptación explícita e idempotente. Estados Pendiente, Aceptada, Vencida, Cancelada. Un rechazo sigue Pendiente para el profesor. Se rechaza invitar al propio correo | D-020, D-032 PR-20 |
| Verificación en invitaciones | **Opción A aprobada el 2026-12-06:** el enlace enviado al correo invitado demuestra el control de ese correo, cuyo destino queda fijado y no puede cambiarse durante la aceptación | Aprobación del usuario de este ADR |
| Vínculos | Cualquiera de las partes finaliza de forma unilateral. Una nueva invitación crea otro vínculo | D-030 |
| Auditoría | Eventos y estructura mínima aprobados. Sin direcciones de red en la auditoría de negocio. Registros técnicos separados. Sin plazo de retención definido | D-031 PR-12, D-032 PR-21, RA-AUD-07 |
| Seguridad | Autorización centralizada, denegación por defecto, backend como autoridad. Pruebas de aislamiento | D-031 PR-03, PR-14 |
| Bibliotecas | Bibliotecas maduras. Sin criptografía propia | D-031 PR-09, ADR-T01 |
| Segundo factor | Obligatorio para administradores, fuera del Incremento 1 | D-001, D-032 PR-23 |
### 3.2 Decisiones técnicas que este ADR propone (§4)
Biblioteca y almacén de sesiones. Algoritmo y parámetros de contraseñas. Comprobación de contraseñas comprometidas. Formato y gestión de tokens. Retardo progresivo. Cookies, CSRF y expiración absoluta. Transporte del contexto. Estructura de la autorización centralizada. Auditoría técnica.
### 3.3 Sigue abierto (§13)
Intervalos exactos del retardo, sesiones y segundo factor administrativos, autorización de servicios externos, retención, cómo se prueban las cookies seguras en red local.
**Datos verificados el 2026-12-06 en la lista de versiones de Spring Boot 4.2.0:** Spring Security 7.2.0, Spring Session 4.2.0, Spring Framework 7.1.0, Tomcat 11.0.27, Jackson 3.1.8, Hibernate Validator 9.1.6.
## 4. Decisión propuesta
1. **Marco de seguridad:** Spring Security (versión gestionada por Spring Boot). Es la familia prevista en ADR-T01. **Proporciona mecanismos que hay que configurar correctamente y no resuelve por sí sola las reglas del proyecto** (respuestas uniformes, vínculos, contexto, invitaciones, retardo progresivo, expiración absoluta).
2. **Almacén de sesiones:** sesiones en servidor guardadas en la propia base PostgreSQL mediante Spring Session con almacenamiento JDBC. Permite **revocar todas las sesiones de una persona** (recuperación de contraseña, finalización de sesión forzada) y sobrevivir a reinicios sin añadir otro componente. Sus tablas se crean con las migraciones (ADR-T03).
3. **Inicio de sesión:** endpoint propio de la API con correo y contraseña. Al iniciar sesión se **cambia el identificador de sesión** (protección contra fijación). Cerrar sesión invalida la sesión en el servidor.
4. **Contraseñas:** codificador delegante de Spring Security con **Argon2id** como algoritmo por defecto, con parámetros calibrados en el hardware de destino siguiendo la guía vigente de OWASP, y con compatibilidad con algoritmos anteriores para permitir el recifrado al iniciar sesión. Si el algoritmo exige una biblioteca adicional (a verificar, por ejemplo Bouncy Castle), esa dependencia se aprueba al elegirla, y la alternativa es **bcrypt**, ya incluida en el marco. Longitud mínima de 10 caracteres y un máximo razonable para evitar abusos. No se desarrolla criptografía propia.
5. **Contraseñas comprometidas:** el marco ofrece una comprobación que consulta un servicio externo enviando un fragmento del hash (**a verificar en la versión 7.2**). Eso envía datos fuera de la aplicación. **No se activa sin tu autorización expresa.** Para el Incremento 1 se propone una **lista local** de contraseñas comunes o comprometidas. El origen y la licencia de esa lista están por decidir. El servicio externo puede evaluarse para producción (G3b).
6. **Tokens de verificación, recuperación e invitación:** valores aleatorios de 256 bits generados con un generador seguro del JDK, codificados para URL, **guardados solo con su huella** (nunca en claro), de un solo uso, con vencimiento (24 horas, 1 hora y 14 días, provisionales), vinculados a su propósito y cuenta, y comparados en tiempo constante. Se invalidan al usarse y al emitir uno nuevo del mismo tipo. **No se usan tokens autocontenidos (JWT).** Los tokens no son recuperables en texto claro. Cuando corresponde, el token es de un solo uso: consultar la página de una invitación no lo consume, y sí la aceptación o el rechazo.
7. **Enlaces por correo:** abren una **página del frontend**. La operación se confirma con una solicitud POST, nunca por una solicitud GET con efectos, para que los analizadores de correo que siguen enlaces no consuman el token. Aceptar una invitación exige un clic explícito del usuario autenticado.
8. **Respuestas uniformes:** registro, acceso y recuperación responden igual (estado, contenido y tiempo aproximado) exista o no la cuenta. El correo se envía de forma asíncrona (ADR-T08) para no revelar la existencia por el tiempo. En el acceso se calcula el hash también para cuentas inexistentes.
9. **Retardo progresivo (D-032 PR-22):** **lógica propia de la aplicación**, no una función automática del marco. Contadores de fallos en un almacén técnico, separado de la auditoría de negocio, con clave de cuenta normalizada y origen, y un tope por origen. Se aplican igual a cuentas inexistentes. Cuando corresponde esperar, se responde 429 con el tiempo de reintento, **sin bloquear hilos ni la cuenta de forma permanente**. Se reinicia con un acceso correcto o al pasar la ventana. Los intervalos exactos requieren definición técnica durante la implementación. La dirección de red solo está en el registro técnico, con retención por definir y sin figurar en la auditoría de negocio.
10. **Cookie de sesión:** no legible por la aplicación, solo por HTTPS, SameSite en modo Lax (Strict impediría ver la sesión al llegar desde el enlace de un correo), ruta raíz y sin dominio explícito. El prefijo de nombre de cookie más estricto solo es posible con HTTPS. En local por HTTP el comportamiento lo decide ADR-T07.
11. **Expiración:** la inactividad (14 días provisional) la gestiona el almacén de sesiones. **La duración máxima absoluta (30 días provisional) no es automática:** requiere comprobar la fecha de creación de la sesión en cada solicitud. Cierre explícito por el usuario y por recuperación de contraseña. Varias sesiones simultáneas permitidas. La pantalla para ver y cerrar sesiones queda fuera del Incremento 1.
12. **CSRF:** protección activa, con token en una cookie legible y reenvío en cabecera, y también en acceso y cierre de sesión (ADR-T06). Se confirma la contraseña actual al cambiarla (práctica estándar, propuesta que requiere tu confirmación).
13. **Contexto y autorización centralizada.** El contexto activo viaja **en la ruta de la API** (`teacher`, `student`, `me`), que el servidor valida contra los perfiles reales y registra en la auditoría. Es explícito en cada solicitud, no hay estado oculto en la sesión y varias pestañas pueden usar contextos distintos. La autorización se decide en una capa central de políticas de la aplicación, con **denegación por defecto**: solo una lista explícita de endpoints es pública y una prueba exige que todo endpoint tenga una política. Spring Security aporta además una comprobación de perfil a nivel de ruta como defensa en profundidad.
14. **Perfiles:** el perfil de profesor se activa con una acción explícita, con cuenta verificada y aceptación de condiciones con su versión. El perfil de alumno se crea al aceptar la primera invitación. El administrador queda como perfil reservado y excluyente, sin implementarse.
15. **Invitaciones y vínculos:** la aceptación y la creación del vínculo ocurren en una sola transacción, son explícitas e idempotentes por la restricción de unicidad (ADR-T03) y respetan D-020 y D-032 (PR-20). Se compara el correo normalizado de la cuenta verificada con el invitado. Se rechaza que el invitador y el aceptante sean la misma persona. Si hay un vínculo vigente con ese profesor, se informa solo a ese profesor. Los límites son configurables y sin cifras fijas.
    - **Opción A aprobada (2026-12-06):** el enlace enviado al correo invitado **demuestra el control de ese correo**. El correo de destino queda **fijado** y **no puede cambiarse durante la aceptación**.
    - **Si el correo ya pertenece a una cuenta,** la aceptación se vincula a **esa identidad autenticada y con correo verificado**. Una cuenta de otro correo no puede aceptar.
    - **Si la persona no tiene cuenta,** se registra con el correo fijo. Al completar el alta, la cuenta queda verificada por el propio enlace.
    - **Verificar el control del correo no es autenticar la cuenta.** El enlace prueba que quien lo abre controla el buzón. No inicia sesión ni sustituye la contraseña. Para aceptar una invitación hace falta una sesión autenticada de la cuenta correspondiente.
    - Rechazar o aceptar es una acción explícita del usuario. Las reglas ya aprobadas de invitaciones y vínculos no se modifican.
16. **Auditoría:** eventos de PR-12 con la estructura de PR-21, en una tabla de solo añadir, escrita en la **misma transacción** que la operación. Identifica a la persona por su identificador, no por el correo. Sin credenciales ni tokens. Los intentos fallidos van al registro técnico.
17. **Privacidad (G3a):** datos mínimos, identificador de persona como eje para localizar y exportar datos, aceptación de condiciones con versión, y solo datos ficticios en desarrollo y demostraciones.
### Qué no decide este ADR
Reglas de negocio aprobadas. Segundo factor y alta de administradores (USR-08, USR-10). Proveedores externos de autenticación (USR-04). Retención. Servicio de correo (ADR-T08). Entorno local y HTTPS (ADR-T07). Secretos (ADR-T11).
## 5. Alternativas consideradas
| Alternativa | Motivo para no elegirla |
|---|---|
| Servidor de identidad separado (por ejemplo, uno autoalojado) | Contradice PR-09 (identidad gestionada por la propia aplicación) y añade un componente que operar |
| Proveedor de identidad gestionado | Descartado en D-031 PR-09. Terceros tratarían credenciales antes de G3b |
| Tokens JWT sin estado | Contradice PR-10. Revocación difícil |
| Servidor de autorización OAuth2 propio | Excesivo para el MVP. Se reconsidera para clientes nativos o proveedores externos |
| Sesiones en memoria del contenedor web | Se pierden al reiniciar. Revocar por persona es difícil |
| Redis u otro almacén de sesiones | Componente adicional sin necesidad en el MVP |
| Tabla de sesiones propia | Reinventa lo que Spring Session ofrece |
| bcrypt como algoritmo principal | **Alternativa viable.** Incluida en el marco, pero limita la longitud útil de la contraseña y es menos resistente que Argon2id |
| Contexto en una cabecera por solicitud | Funciona, pero es un dato fácil de omitir y no queda en la ruta ni en los registros |
| Contexto guardado en la sesión | Estado oculto. Problemas con varias pestañas |
| Limitación de intentos con una biblioteca en memoria | No persiste ni sirve con más de una instancia. Se evalúa si hiciera falta en producción |
| Límite de intentos por proxy inverso | Útil en producción (G3b). No sustituye la lógica de cuenta |
| Passkeys o WebAuthn | Evolución futura. Fuera de alcance |
## 6. Ventajas y desventajas
| Ventajas | Desventajas |
|---|---|
| Control total de las reglas de D-019 y D-020 | Más responsabilidad de seguridad en nuestras manos |
| Mecanismos maduros para sesión, CSRF y contraseñas | El marco no resuelve reglas del proyecto: hay que construirlas y probarlas |
| Sesiones revocables sin otro componente | La duración absoluta y el retardo progresivo son lógica propia |
| Sin dependencia de terceros antes de G3b | Más superficie que probar (PR-14) |
| Camino abierto a clientes nativos y proveedores externos | Autenticación nativa y segundo factor por diseñar |
## 7. Consecuencias
**Positivas:** una implementación coherente con todo lo aprobado, centrada en bibliotecas maduras. Las reglas anti-enumeración y de invitación se concentran en un solo módulo.
**Negativas:** hay que escribir y probar la lógica propia (retardo, expiración absoluta, tokens, uniformidad). Las pruebas de seguridad son parte obligatoria del incremento.
## 8. Impacto en seguridad, privacidad y aislamiento multi-tenant
- **Aislamiento:** el contexto en la ruta y la capa central de políticas hacen que cada operación valide persona, perfil, vínculo y permisos (PR-03, ADR-T02). Las respuestas uniformes evitan revelar la existencia de recursos ajenos.
- **Cuentas:** huellas de tokens, contraseñas con algoritmo adaptativo, sesiones revocables, protección contra fijación, CSRF y SameSite.
- **Enumeración:** tiempo, estado y contenido uniformes en registro, acceso, recuperación e invitación.
- **Privacidad:** la dirección de red es un dato personal y se limita a un registro técnico con retención pendiente (G3b). Los registros no contienen secretos.
- **Cadena de suministro:** dependencias de seguridad actualizadas con el marco.
- **Riesgos del marco:** una configuración incorrecta puede ser peor que no tener el marco. Se mitiga con pruebas específicas y revisión.
## 9. Impacto en mantenimiento y actualizaciones
- Spring Security, Spring Session y Spring Boot se actualizan en conjunto, cada 6 a 12 meses (ADR-T12). Spring Security 7 cambia varias API respecto de las versiones que conoces (ADR-T01, anexo).
- Los parámetros de Argon2id se revisan con el tiempo y el hardware. El codificador delegante permite migrar sin invalidar las cuentas.
- El catálogo de eventos de auditoría y de códigos de error crece con el producto.
## 10. Impacto en el desarrollo local desde el MacBook
- No requiere componentes adicionales: usa PostgreSQL y el correo local de ADR-T08.
- **Cookie segura y red local:** una cookie marcada como segura no funciona por HTTP desde otra dirección de red. Probar desde otro dispositivo exige HTTPS local o un perfil de demostración sin esa marca (ADR-T07). Es una decisión de ADR-T07 y no se resuelve aquí.
- Los correos de verificación, recuperación e invitación se prueban con el correo local, sin proveedor externo (D-032 PR-23).
- Las contraseñas y los datos son ficticios.
## 11. Compatibilidad con requisitos y decisiones
| Referencia | Compatibilidad |
|---|---|
| D-001 (complemento USR-05), D-014 §7, RA-SEG-08, RA-SEG-19, RA-SEG-20 | Cumple |
| D-019, RA-SEG-22 (roles y contexto) | Cumple |
| D-020, RA-PRI-09, RA-INT-38 (invitaciones sin revelar cuentas) | Cumple |
| D-030, RA-INT-37 (finalización de vínculos) | Cumple |
| D-031 PR-03, PR-09 a PR-14, RA-SEG-23 | Cumple |
| D-032 PR-20 a PR-23, RA-AUD-07 | Cumple |
| ADR-T01, ADR-T02, ADR-T04 | Cumple. Usa Spring Security, PostgreSQL y el cliente Angular |
No contradice D-001 a D-032 ni los ADR aprobados.
## 12. Riesgos y mitigaciones
| Riesgo | Mitigación |
|---|---|
| Asumir que Spring Security resuelve reglas del proyecto (retardo, expiración absoluta, uniformidad) | Lista explícita de lógica propia (§4) y pruebas específicas |
| Enumeración de cuentas por tiempo o por mensajes | Respuestas uniformes, correo asíncrono y cálculo de hash para cuentas inexistentes |
| Bloqueo de la cuenta de una víctima por intentos de un atacante | Retardo sin bloqueo permanente, clave por cuenta y origen y tope por origen |
| Token consumido por un analizador de correo | Páginas del frontend y confirmación por POST. Aceptación con clic explícito |
| Cookie segura inutilizable en red local por HTTP | Decidir en ADR-T07 (HTTPS local o perfil de demostración) |
| Duración absoluta de sesión ignorada | Comprobación propia de la fecha de creación y prueba específica |
| Dirección de red como dato personal | Solo en el registro técnico, retención por definir en G3b |
| Dependencia adicional para Argon2id | Aprobar al elegirla, o usar bcrypt |
| Consulta externa de contraseñas comprometidas | Desactivada sin autorización. Lista local |
| Contexto sin validar | Validación en la capa central y prueba de endpoints sin política |
## 13. Versiones y decisiones pendientes
- **Versiones** de Spring Security, Spring Session y demás: las fija Spring Boot al iniciar la implementación.
- **No verificado:** disponibilidad y dependencias del codificador Argon2id y de la comprobación de contraseñas comprometidas en Spring Security 7.2, el indexado por persona de las sesiones JDBC y los parámetros recomendados vigentes de Argon2id.
- **Intervalos exactos del retardo progresivo:** requieren definición técnica durante la implementación (D-032).
- **Verificación del alumno que se registra desde una invitación** (D-001, lectura a confirmar): **opción A aprobada el 2026-12-06** (ver §4, punto 15). **Siguen pendientes dos detalles de diseño:** si tras el alta se inicia sesión automáticamente o se pide iniciar sesión, y qué ocurre cuando existe una cuenta con ese correo todavía sin verificar. En ambos casos se mantiene la regla aprobada de que acepta una cuenta autenticada con correo verificado que coincide.
- **Lista local de contraseñas comprometidas:** origen y licencia pendientes. Servicio externo: solo con autorización expresa.
- **Segundo factor y sesiones administrativas:** fuera del Incremento 1 (USR-08, USR-10).
- **Cookie y HTTPS en local:** ADR-T07.
- **Retención de registros técnicos y de la auditoría:** pendiente (G3b, VPD-16).
- **Herramientas de construcción del backend y del frontend:** decisiones complementarias pendientes, que no pertenecen a este ADR ni a ADR-T12. Deben resolverse antes de crear el esqueleto del proyecto.
## 14. Dependencias con otros ADR
| ADR | Relación |
|---|---|
| ADR-T01, ADR-T02, ADR-T04 | Aprobados. Condicionan este ADR |
| ADR-T03 | Tablas de sesiones, tokens, auditoría y registro técnico creadas con migraciones. Unicidad para idempotencia |
| ADR-T05 | Pantallas de acceso, recuperación e invitación |
| ADR-T06 | Rutas por contexto, errores, 429, CSRF y cookies |
| ADR-T07 | HTTPS local, proxy y acceso desde la red local |
| ADR-T08 | Envío asíncrono de correos y captura local |
| ADR-T09 | Pruebas de autenticación, autorización, aislamiento y enumeración |
| ADR-T11 | Secretos y credenciales |
| ADR-T12 | Cadencia de actualización de las bibliotecas de seguridad |
## 15. Criterios que deben verificarse antes de implementar
- [x] El usuario aprueba expresamente este ADR. Aprobado el 2026-12-06.
- [x] Se confirma la verificación del alumno registrado desde una invitación (opción A). Aprobada el 2026-12-06.
- [ ] Se definen los dos detalles pendientes de la opción A (inicio de sesión tras el alta y cuenta con correo sin verificar).
- [ ] Se verifican el algoritmo y los parámetros de contraseñas y la dependencia necesaria.
- [ ] Se decide el origen de la lista local de contraseñas comprometidas.
- [ ] Se verifica el índice de sesiones por persona y la revocación de todas las sesiones.
- [ ] Se define dónde se comprueba la duración máxima absoluta de la sesión.
- [ ] Se definen los intervalos del retardo progresivo y dónde se almacenan los contadores.
- [ ] Se aprueban ADR-T06 y ADR-T07 antes de definir cookies y CSRF en la práctica.
- [ ] Se prueba que todo endpoint tiene una política y que los públicos son los esperados.
- [ ] Se prepara el plan de pruebas de seguridad y aislamiento (ADR-T09).
- [ ] G3a verificado para el entorno local con datos ficticios. G3b sigue abierto.
