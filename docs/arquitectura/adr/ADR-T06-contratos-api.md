# ADR-T06 — Contratos y diseño de API
## 1. Identificador y título
**ADR-T06 — Contratos y diseño de API: REST con JSON, versión en la ruta, errores estándar y contrato OpenAPI.** Segunda ronda de ADR tecnológicos de App Fitness 2.0.
## 2. Estado
**Aprobado.**
Este ADR fue **aprobado expresamente por el usuario el 2026-12-06**, con los ajustes registrados abajo. Las secciones que se titulan o redactan como «propuesta» describen la decisión aprobada. Lo que el ADR declara abierto, las verificaciones técnicas y las decisiones complementarias no aprobadas **siguen pendientes**. La aprobación no autoriza por sí misma la implementación.
- **Fecha de preparación:** 2026-12-06.
- **Aprobación:** aprobado expresamente por el usuario. **Fecha efectiva: 2026-12-06.** Estado final: **Aprobado**.
- **Ajustes y precisiones aprobados:**
  - **Convención aprobada:** nombres técnicos de la API en inglés. Textos visibles, mensajes y experiencia de usuario en español. Ejemplos de rutas: `/api/v1/teacher/...` y `/api/v1/student/...`.
  - **Aclaración aprobada:** el contexto incluido en la ruta no concede permisos. El backend valida identidad, rol activo, vínculo y autorización en cada operación, con autorización centralizada y denegación por defecto.
  - **Siguen pendientes:** catálogo definitivo de endpoints y de códigos de error, verificaciones técnicas (versionado de Spring Framework 7, comportamiento anti-CSRF de Angular, compatibilidad de springdoc), autenticación de clientes nativos, y las decisiones complementarias de herramientas de construcción (no ADR-T12).
- **Fase:** ARCHITECTURE DESIGN.
- **Aprobados que lo condicionan:** ADR-T01, ADR-T02, ADR-T04, D-031 (PR-03, PR-06, PR-07, PR-09, PR-10, PR-11) y D-032.
## 3. Contexto y problema
D-031 aprobó un frontend separado del backend que se comunican mediante contratos API claros, versionados e independientes del frontend, aptos para clientes web y móviles futuros sin duplicar reglas de negocio (PR-06, PR-07, RA-COM-04, RA-COM-05). El backend es la autoridad para permisos, roles y reglas (PR-03). No se decidió cómo se organizan los endpoints, cómo evolucionan, cómo se informan los errores, cómo se paginan los listados, cómo se documenta el contrato ni cómo conviven la sesión con cookies y la protección contra solicitudes entre sitios.
**Estado del entorno técnico (verificado el 2026-12-06):** Spring Boot 4.2.0 gestiona Spring Framework 7.1.0, Spring Security 7.2.0, Jackson 3.1.8 y Hibernate Validator 9.1.6 con Jakarta Validation 3.1.1. springdoc-openapi 3.2.1 (generación de OpenAPI) depende de los módulos de Spring Boot 4. Para el cliente: openapi-typescript 7.13.0 (MIT) y OpenAPI Generator CLI 2.44.0 (Apache-2.0) existen como opciones.
El Incremento 1 expone identidad, sesiones, invitaciones y vínculos. Las demás áreas siguen el mismo patrón.
## 4. Decisión propuesta
1. **Estilo.** API orientada a recursos sobre HTTPS, con JSON, bajo `/api/v1`. Nombres de recursos en inglés, en plural y en minúsculas, con guiones. Acciones que no son altas, lecturas o bajas se modelan como subrecurso de acción (por ejemplo, aceptar una invitación). **Convención aprobada (2026-12-06):** los nombres técnicos de la API (rutas, recursos, campos y códigos) van en **inglés**. Los textos visibles, los mensajes y la experiencia de usuario van en **español** (RA-GLO-03).
2. **Organización por contexto.** El contexto activo (profesor o alumno) se hace **explícito en la ruta**: recursos del contexto de profesor bajo `/api/v1/teacher/...`, del de alumno bajo `/api/v1/student/...`, recursos de la identidad bajo `/api/v1/me/...`, de la cuenta bajo `/api/v1/auth/...` y el acceso público mínimo a una invitación. El servidor valida el contexto en cada solicitud contra los perfiles reales. **El contexto incluido en la ruta no concede permisos:** solo indica desde qué contexto se pide la operación. El backend valida, para cada operación, la identidad, el rol activo, el vínculo y la autorización correspondiente, con autorización centralizada y denegación por defecto (PR-03). Rutas ilustrativas, no definitivas: el catálogo concreto se define con el diseño del Incremento 1. La razón y las alternativas están en ADR-T10.
3. **Versionado.** Versión mayor en la ruta (`v1`). Dentro de una versión solo se hacen cambios **compatibles**: campos nuevos opcionales, endpoints nuevos y valores nuevos documentados. Un cambio incompatible crea `v2`, con convivencia temporal y aviso previo de retirada. Los clientes deben **ignorar campos desconocidos** en las respuestas. Spring Framework 7 ofrece soporte propio de versionado (a verificar). Se usa solo si simplifica la implementación.
4. **Respuestas.** Las respuestas correctas devuelven el recurso directamente, sin sobre adicional, con el código HTTP adecuado. Los listados devuelven una estructura con los elementos y la información de página. Fechas técnicas en ISO 8601 y en UTC. Fechas de planificación como fechas de calendario sin zona (D-024). Identificadores opacos y no adivinables. Campos en camelCase. Enumeraciones como texto.
5. **Errores.** Formato estándar de **detalles de problema** (RFC 9457, tipo `application/problem+json`), que Spring Framework soporta. Cada error incluye un **código estable** legible por máquinas, un texto genérico y, en la validación, la lista de errores por campo, además de un identificador de correlación. Reglas:
   - Sin detalles internos (RA-SEG-11).
   - Respuesta uniforme para recursos inexistentes y para recursos ajenos no autorizados (404), para no revelar su existencia (RA-SEG-10, D-020).
   - Los errores de autenticación no distinguen si la cuenta existe.
   - Se usa 429 con el encabezado de reintento para limitar intentos (ADR-T10).
   El cliente localiza los textos según el código (RA-GLO-03).
6. **Validación de entradas.** Validación sintáctica en el borde con Jakarta Validation y objetos de transferencia explícitos, nunca entidades (ADR-T03). Las reglas de negocio se validan en el servicio de dominio. Límites de tamaño y de longitud en todas las entradas. La validación del cliente es solo comodidad (D-014 §4). Es seguro por diseño: no se admite asignación masiva de campos.
7. **Paginación y filtros.** Listados con **paginación por páginas** (número y tamaño, con tamaño máximo) para colecciones pequeñas y acotadas (invitaciones, alumnos). Para colecciones que crecen con el uso (historial, ejecuciones, auditoría) el contrato admitirá **paginación por cursor**. Ambas pautas se fijan ahora y la segunda se usa cuando llegue el primer historial. Filtros y ordenación solo por campos permitidos, con parámetros simples. No hay lenguaje de consulta genérico.
8. **Autenticación por sesión y cookies.** Todo requiere sesión, salvo una lista explícita de endpoints públicos (cuenta, recuperación, vista mínima de invitación). No hay tokens de acceso en las cabeceras en el MVP. La sesión viaja en una cookie que el navegador envía sola. El detalle de la sesión es ADR-T10. La aplicación y la API se sirven desde **el mismo origen** (el entorno local lo resuelve con un proxy, ADR-T07), de modo que no se necesita CORS. CORS queda desactivado por defecto.
9. **Protección CSRF.** Activa. El servidor entrega un token en una cookie legible por la aplicación web y exige reenviarlo en una cabecera en toda operación que cambie datos. Angular lo hace por sí mismo en solicitudes al mismo origen (a verificar con la documentación de la versión exacta). Los métodos de lectura nunca cambian estado. La cookie de sesión usa SameSite en modo Lax. Las operaciones que cambian datos exigen contenido JSON.
10. **Idempotencia.** Las operaciones críticas son idempotentes por estado: repetir aceptar o finalizar devuelve el mismo resultado (RA-INT-09). No se adopta una cabecera de clave de idempotencia ahora.
11. **Documentación del contrato.** El contrato se describe en **OpenAPI 3** y se genera a partir del código con springdoc, **se guarda en el repositorio** y una prueba falla si el contrato generado cambia sin revisión. Así hay una descripción revisable y estable para clientes futuros. La interfaz de documentación interactiva se activa solo en local y demostración y se desactiva en producción (RA-SEG-10).
12. **Cliente Angular.** Tipos generados del contrato con openapi-typescript y una capa fina de servicios escrita a mano. La generación de clientes completos queda para cuando haya clientes nativos.
13. **Otras convenciones.** Cabecera de correlación en cada respuesta. Respuestas mínimas, sin datos innecesarios (RA-SEG-10). Documentación de cada endpoint con sus códigos de error.
### Qué no decide este ADR
Catálogo definitivo de endpoints. Autenticación de clientes nativos (queda abierta sin impedirla). Detalle de cookies, sesiones, tokens y limitación de intentos (ADR-T10). Proxy, HTTPS y origen único en local (ADR-T07). Herramientas de pruebas de contrato (ADR-T09).
## 5. Alternativas consideradas
| Alternativa | Motivo para no elegirla |
|---|---|
| GraphQL | Autorización por campo difícil de verificar. Mayor complejidad. Riesgo de exponer de más (RA-SEG-10) |
| gRPC | Poco natural para el navegador sin una capa adicional |
| JSON:API, HAL o hipermedia completa | Complejidad sin beneficio para un equipo pequeño |
| Sobre uniforme en todas las respuestas | Redundante con los códigos HTTP. Añade ruido |
| Versionado por cabecera o por fecha | Menos visible y más difícil de depurar. La ruta es explícita |
| Sin versionado explícito | Impide evolucionar sin romper clientes nativos |
| Tokens en cabecera (JWT) | Contradice PR-10 (sesión con estado en servidor). Revocación más difícil |
| Contrato primero (se escribe el contrato y se genera el servidor) | **Alternativa viable.** Una única fuente de verdad y revisión previa, pero añade herramientas de generación. Se prefiere generarlo del código con una prueba de cambios |
| Generación de cliente completo desde el inicio | Pesada. Hay un único cliente web. Se pospone |
| Paginación solo por cursor desde el inicio | Más compleja para listados pequeños |
## 6. Ventajas y desventajas
| Ventajas | Desventajas |
|---|---|
| Sencilla, conocida y probada con las herramientas habituales | Posible sobrecarga de datos en pantallas complejas |
| Errores estándar y estables para clientes presentes y futuros | Disciplina para mantener los códigos de error y el contrato |
| Contrato revisable en el repositorio | El contrato generado depende de las anotaciones |
| Cambios compatibles sin romper clientes | Convivencia de versiones si hay un cambio incompatible |
| Misma API para web y móvil | La autenticación de clientes nativos queda por definir |
## 7. Consecuencias
**Positivas:** una API uniforme, con reglas de seguridad por diseño y un contrato que puede entregarse a otros clientes. Los errores no revelan información.
**Negativas:** hay que mantener el contrato en paralelo al código y respetar la política de compatibilidad. La definición del contexto en la ruta añade un prefijo y alguna duplicación de rutas entre contextos.
## 8. Impacto en seguridad, privacidad y aislamiento multi-tenant
- **Autorización:** cada endpoint pasa por la capa central de autorización (PR-03). La ruta por contexto no concede permisos. Una prueba debe garantizar que **ningún endpoint queda sin clasificar**.
- **Aislamiento:** respuestas uniformes ante recursos ajenos. Identificadores opacos. Sin exponer identificadores internos (RA-SEG-10).
- **CSRF y sesión:** cookie de sesión no legible por la aplicación, token anti-CSRF en cabecera, SameSite Lax y mismo origen.
- **Enumeración de cuentas:** registro, acceso, recuperación e invitación responden igual exista o no la cuenta (D-020, RA-SEG-19, RA-PRI-09).
- **Datos personales:** respuestas mínimas. Sin datos personales en errores ni en registros (RA-AUD-02).
- **Documentación pública:** la interfaz interactiva no se expone en producción.
- **Límites de tamaño** en entradas y en páginas para evitar abuso.
## 9. Impacto en mantenimiento y actualizaciones
- springdoc, Jackson y Jakarta Validation siguen la versión de Spring Boot. Se actualizan con ella (ADR-T12).
- Un cambio incompatible exige una nueva versión mayor y un plan de retirada.
- El contrato guardado hace visibles los cambios en cada revisión.
- La política exacta de convivencia entre versiones se fija cuando exista un cliente nativo.
## 10. Impacto en el desarrollo local desde el MacBook
- La aplicación web y la API se acceden por el mismo origen mediante un proxy de desarrollo (ADR-T07). Es lo que permite que cookies y CSRF funcionen sin CORS.
- La interfaz de documentación interactiva sirve para explorar la API en local.
- Acceder desde otro dispositivo de la red local por HTTP impide que una cookie marcada como segura funcione. Se resuelve en ADR-T07.
- No se crea ningún endpoint ni código en esta fase.
## 11. Compatibilidad con requisitos y decisiones
| Referencia | Compatibilidad |
|---|---|
| D-031 PR-06, PR-07 (separación y API orientada a recursos, versionada) | Cumple |
| D-031 PR-03, PR-11 (autorización y contexto en backend) | Cumple. Contexto explícito en la ruta y validado |
| D-031 PR-09, PR-10 (identidad y sesión en servidor) | Cumple. Sesión por cookie. Sin tokens |
| D-020, RA-SEG-10, RA-SEG-11, RA-PRI-09 (no revelar cuentas, respuestas mínimas) | Cumple |
| D-024 (fechas de planificación de calendario sin zona) | Cumple con fechas sin zona |
| RA-COM-04, RA-COM-05, RA-INT-09, RA-GLO-03 | Compatibles |
No contradice D-001 a D-032 ni los ADR aprobados.
## 12. Riesgos y mitigaciones
| Riesgo | Mitigación |
|---|---|
| El contrato generado del código se desvía de lo que se pretende | Contrato guardado y revisado, y una prueba que falle ante cambios no revisados |
| Rutas por contexto duplican endpoints | Compartir la lógica en los servicios. La duplicación es solo de rutas |
| Angular no envía el token anti-CSRF en algún caso (por ejemplo, URL absoluta de otro origen) | Mismo origen y rutas relativas. Verificar el comportamiento con la versión exacta |
| Clientes nativos futuros necesitan otra forma de autenticación | Queda abierta. La API y las reglas no cambian. Se decide cuando haya cliente nativo |
| Códigos de error inconsistentes | Catálogo único de códigos y pruebas de contrato |
| Soporte de versionado de Spring Framework 7 no verificado | Usar versionado en la ruta de forma explícita si no aporta |
| Compatibilidad de springdoc con la versión exacta de Spring Boot | Verificar antes de iniciar |
| Exceso de datos o paginación mal limitada | Tamaño máximo y respuestas mínimas |
## 13. Versiones y decisiones pendientes
- **Versiones exactas** de Spring Framework, springdoc, Jackson, Jakarta Validation y openapi-typescript: pendientes, se confirman al iniciar.
- **No verificado:** el soporte de versionado de Spring Framework 7, el comportamiento exacto del soporte anti-CSRF de Angular en la versión elegida y la compatibilidad de springdoc con Jackson 3.
- **Convención de nombres:** aprobada el 2026-12-06 (nombres técnicos en inglés, textos visibles en español).
- **Autenticación de clientes nativos:** diferida.
- **Herramientas de construcción:** el gestor de paquetes del frontend y Maven o Gradle son decisiones complementarias pendientes, que no pertenecen a este ADR ni a ADR-T12. Deben resolverse antes del esqueleto del proyecto, porque definen cómo se generan el contrato y los tipos.
## 14. Dependencias con otros ADR
| ADR | Relación |
|---|---|
| ADR-T01, ADR-T04 | Aprobados. Condicionan este ADR |
| ADR-T03 | Las entidades no se exponen. Paginación y filtros se traducen a consultas |
| ADR-T05 | Presentación de errores y estados en la interfaz |
| ADR-T07 | Proxy de desarrollo, mismo origen, HTTPS local |
| ADR-T09 | Pruebas de contrato y de autorización de endpoints |
| ADR-T10 | Sesión, cookies, CSRF, limitación de intentos y contexto |
| ADR-T12 | Versiones de las bibliotecas |
## 15. Criterios que deben verificarse antes de implementar
- [x] El usuario aprueba expresamente este ADR. Aprobado el 2026-12-06.
- [x] Se confirma la convención de nombres y el idioma de rutas y mensajes. Aprobada el 2026-12-06.
- [ ] Se verifica la compatibilidad de springdoc con la versión elegida de Spring Boot y de Jackson.
- [ ] Se verifica el comportamiento anti-CSRF de Angular y se prueba con el proxy de desarrollo.
- [ ] Se aprueba ADR-T10 antes de definir endpoints de cuenta y sesión.
- [ ] Se define el catálogo de códigos de error.
- [ ] Se resuelven las decisiones complementarias de herramientas de construcción.
- [ ] Se acuerda cómo se guarda y se revisa el contrato en el repositorio.
- [ ] G3a verificado para el entorno local con datos ficticios. G3b sigue abierto.
