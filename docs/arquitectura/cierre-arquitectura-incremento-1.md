# Cierre de ARCHITECTURE DESIGN del Incremento 1
> **Actualización (D-033, 2026-12-06):** el desarrollador aprobó los documentos de cierre y autorizó IMPLEMENTATION — INCREMENTO 1. G3a **no está verificado físicamente** y se verifica durante la implementación local. Las tablas siguientes son la línea base previa a esa autorización. Los riesgos pendientes y diferidos se conservan. Fase vigente: IMPLEMENTATION — INCREMENTO 1.
> Fecha: 2026-12-06.
> Consolida el estado de las 8 condiciones de D-032 (PR-24), la verificación documental de G3a y la matriz de riesgos. G3a se verifica **solo por documentos**: no hay código, no se ha ejecutado ninguna prueba y no hay entorno en ejecución.

## 1. Estado de las 8 condiciones de PR-24
| # | Condición | Estado |
|---|---|---|
| 1 | Alcance y criterios aprobados | Alcance aprobado (PR-23). **CA-01 a CA-24 propuestos** en `criterios-aceptacion-incremento-1.md`. **Falta tu aprobación** |
| 2 | Tecnologías y ADR aprobados | ADR T01 a T11 aprobados. Selecciones de detalle **recomendadas, sin aprobar** (`selecciones-tecnicas-incremento-1.md`) |
| 3 | D-014 traducido a controles | **Propuesto** en `mapa-controles-d014-incremento-1.md`. Falta tu aprobación |
| 4 | Plan de pruebas aprobado | **Propuesto** en `plan-pruebas-incremento-1.md` (14 grupos, sin ejecutar). Falta tu aprobación |
| 5 | G3a verificado | **Verificado documentalmente** con brechas (sección 2). No hay verificación física |
| 6 | G3b documentado | Documentado y **abierto** (sección 4). No se considera satisfecho |
| 7 | Riesgos y áreas diferidas revisados | **Matriz propuesta** (sección 3). Falta tu revisión |
| 8 | Autorización expresa de implementación | **No otorgada** |

## 2. Verificación documental de G3a
G3a: desarrollar y demostrar localmente, con datos ficticios, con controles de privacidad, autenticación, autorización y aislamiento. Cada fila indica dónde está definido el control y la prueba que lo comprobará. **«Diseñado» significa que hay decisión y prueba definida. No significa implementado ni probado.**

| Capacidad | Definida en | Prueba | Estado documental |
|---|---|---|---|
| Desarrollo local reproducible | ADR-T07, ADR-T01, ADR-T04, decisiones de §11.1 del plan | ENV-13 | Diseñado. **JDK, Maven y Docker en ejecución no disponibles hoy** |
| Demostración local con datos ficticios | D-032 PR-23, ADR-T09 | E2E-09, ENV-10, ENV-11 | Diseñado |
| Acceso desde otros dispositivos con HTTPS | ADR-T07, selección de Caddy | ENV-05, ENV-06 | Diseñado. Producto de proxy **sin aprobar** |
| Autenticación individual y verificación | ADR-T10, CA-01, CA-17 | AUT-01 a AUT-11 | Diseñado |
| Protección de cuentas y recuperación | ADR-T10, CA-02 a CA-05 | AUT-08, REC-01 a REC-06 | Diseñado. Intervalos del retardo sin definir |
| Sesiones | ADR-T10, CA-06 | SES-01 a SES-07 | Diseñado |
| Autorización centralizada con denegación por defecto | D-031, ADR-T06, ADR-T10 | ISO-11, ISO-12, ISO-14 | Diseñado |
| Roles y contexto sin permisos | D-019, ADR-T06, CA-07, CA-08 | ROL-01 a ROL-08 | Diseñado |
| Invitaciones y vinculación | D-032 PR-20, ADR-T10 (opción A), CA-09 a CA-13, CA-18, CA-19 | INV-01 a INV-17, VIN-01 a VIN-08 | Diseñado. **Dos detalles de la opción A sin aprobar** |
| Aislamiento multi-tenant | D-014, ADR-T02, CA-12, CA-20 | ISO-01 a ISO-15, DB-03 | Diseñado |
| Auditoría mínima | D-032 PR-21, CA-14 | AUD-01 a AUD-06 | Diseñado. Retención sin definir |
| Seguridad de la API | ADR-T06, CA-21 | APP-01 a APP-09 | Diseñado |
| Correo local sin proveedor externo | ADR-T08, CA-22 | MAIL-01 a MAIL-07 | Diseñado |
| Secretos y configuración | ADR-T11, CA-23 | ENV-01, ENV-02, ENV-08, ENV-12 | Diseñado |
| Privacidad: datos mínimos y localizables | D-014 §8, inventario del mapa | ENV-07, ENV-10 | Diseñado. Exportar y eliminar con interfaz **fuera del incremento** |
| Accesibilidad | ADR-T05, CA-24 | A11Y-01 a A11Y-06 | Diseñado |

**Resultado:** el diseño cubre todas las capacidades de G3a. **No se puede declarar G3a satisfecho:** ninguna prueba se ha ejecutado y el entorno no existe.

### Brechas reales
1. **Demonio de Docker detenido** (verificado). Bloquea PostgreSQL de prueba, Mailpit y los casos I.
2. **JDK y Maven sin instalar.** Se resuelven con la autorización de implementación y la aprobación de las selecciones.
3. **Pruebas sin escribir ni ejecutar.**
4. **Selecciones de detalle sin aprobar** (JDK, versiones, Caddy, Thymeleaf, escáneres).
5. **Dos detalles de la opción A de ADR-T10 sin aprobar:** inicio de sesión tras el alta desde el enlace y tratamiento de la cuenta existente sin verificar. INV-12 e INV-17 dependen de ello. Nota: CA-19 dice que verificar el control del correo no inicia sesión, y la recomendación es iniciar sesión **al completar el alta** con contraseña propia. Son compatibles, pero conviene confirmarlo al aprobar.
6. **Parámetros de ADR-T10 sin definir:** intervalos del retardo, parámetros de Argon2id y lista local de contraseñas comunes.
7. **Escaneo de dependencias con consulta externa:** requiere tu autorización o el modo sin conexión, a verificar.
8. **Menciones desfasadas de un «perfil de demostración»** con cookie no segura en ADR-T06 y T10. ADR-T07 las supera. No se modifican los ADR aprobados. El índice y este cierre dejan constancia.
9. **Retención del registro técnico y de la auditoría sin definir.** No impide G3a con datos ficticios. Es condición de G3b.

## 3. Matriz de riesgos
**Mitigado en diseño** no significa eliminado: la mitigación existe como decisión y prueba, sin ejecutar.

| ID | Riesgo | Estado | Mitigación o motivo |
|---|---|---|---|
| R-01 | Fuga entre profesores o alumnos por autorización incompleta | **Mitigado en diseño** | Autorización central con denegación por defecto, ISO-01 a ISO-15, DB-03 |
| R-02 | Enumeración de cuentas por registro, acceso, recuperación o invitación | **Mitigado y medido (2026-12-06)** | Respuestas uniformes, AUT-02, AUT-07, REC-01, REC-05, INV-02, MAIL-06 |
| R-03 | Secuestro de cuenta por registro previo del correo | **Mitigado y probado (2026-12-06, D-034 y D-035)** | La cuenta pendiente es intocable. La reanudación exige contraseña nueva. El enlace original exige la contraseña del registro, con 5 intentos como máximo. Las invitaciones no afectan a cuentas pendientes. Pruebas: `PendingAccountTest`, `OriginalLinkVerificationTest`, `InvitationFlowTest`, E2E-01b y E2E-01c. **Residual:** quien controla el buzón y conoce la contraseña del tercero, porque se la dio el tercero, puede activarla. Es un caso consentido y no un ataque |
| R-04 | Tokens reutilizables, interceptables o consumidos por rastreadores | **Mitigado en diseño** | Huella, un solo uso, vencimiento y consumo solo por acción explícita. AUT-04, REC-06, INV-15 |
| R-05 | Fuerza bruta de contraseñas | **Pendiente** | Principio definido (AUT-08). Intervalos y lista de contraseñas por definir |
| R-06 | Sesiones robadas, fijadas o sin revocación | **Mitigado y probado (2026-12-06)** | SES-01 a 07. Carrera entre recuperación e inicio de sesión corregida con la generación de la credencial (`SessionRaceTest`) |
| R-07 | CSRF o exposición por CORS | **Mitigado en diseño** | APP-01, APP-02, APP-06 |
| R-08 | Secretos o datos reales en el repositorio | **Mitigado en diseño** | ADR-T11, gitleaks recomendado (sin aprobar), ENV-08, ENV-10, ENV-11 |
| R-09 | CA local y claves raíz comprometidas o olvidadas en dispositivos | **Pendiente** | Controles documentados (selecciones, sección 4). Depende de la disciplina de uso y de aprobar Caddy |
| R-10 | Exposición del entorno local en la red (base, Mailpit, aplicación) | **Mitigado en diseño** | Solo el proxy escucha en la red. ENV-03, ENV-06 |
| R-11 | Dependencias vulnerables | **Mitigado a la fecha (2026-12-06)** | npm audit y OSV-Scanner: 0 vulnerabilidades (626 paquetes). Hay que repetirlo periódicamente (ADR-T12 pendiente) |
| R-12 | Entorno incapaz de ejecutar pruebas | **Mitigado provisionalmente** | JDK instalado. PostgreSQL y Mailpit por Homebrew. Docker y Compose sin verificar (ADR-T07) |
| R-13 | Tecnología nueva con poca documentación (Spring 7, Jackson 3, Angular 22, TypeScript 6) | **Pendiente** | Probar el recorrido de menor a mayor riesgo en el esqueleto. Las pruebas del plan lo detectan pronto |
| R-14 | Los criterios o las pruebas no cubren un caso crítico | **Pendiente** | Revisión del usuario de CA, mapa y plan. Trazabilidad en la sección 6 del plan de pruebas |
| R-15 | Auditoría con datos personales o alterable | **Mitigado en diseño** | AUD-02, AUD-04 |
| R-16 | Retención, eliminación y exportación de datos sin política | **Diferido (G3b)** | SEG-05, REL-05, VPD-16. Datos ficticios en el incremento |
| R-17 | Administración sin segundo factor | **Diferido** | Sin administración en el incremento |
| R-18 | Rendimiento, escalabilidad, observabilidad y operación en producción | **Diferido (G3b)** | Fuera del incremento |
| R-19 | Infraestructura, región, cumplimiento y proveedores | **Diferido (G3b)** | Fuera del incremento |
| R-20 | Sobre-diseñar para incrementos futuros | **Mitigado en diseño** | Alcance de PR-23 y exclusiones de los CA |
| R-21 | Datos del sistema de muestra enviados a herramientas externas | **Mitigado en diseño** | Steering §5 y ENV-11. Los escáneres no reciben datos personales |
| R-22 | Mapeo JSONB con Jackson 3 | **Diferido** | Se verifica antes del Incremento 2 |
| R-23 | Mantener las herramientas actualizadas (ADR-T12 no preparado) | **Diferido** | Puede aprobarse durante el Incremento 1 |

## 4. G3b: sigue abierto
Documentado en D-031, D-032 y SEG-05. Incluye infraestructura y región de producción, operación y observabilidad, retención y eliminación, cumplimiento, segundo factor administrativo, CI/CD y proveedores externos. **No se satisface por implicación** ni por completar el Incremento 1.

## 5. Qué falta para que puedas autorizar el Incremento 1
**Decisiones tuyas (todas con recomendación concreta en los documentos):**
1. Aprobar **CA-01 a CA-24** (`criterios-aceptacion-incremento-1.md`), incluidos los dos detalles de la opción A y los valores provisionales.
2. Aprobar el **mapa de controles de D-014** (`mapa-controles-d014-incremento-1.md`).
3. Aprobar el **plan de pruebas** (`plan-pruebas-incremento-1.md`).
4. Aprobar las **selecciones técnicas** (`selecciones-tecnicas-incremento-1.md`) y decidir el modo de escaneo de dependencias (sin conexión, o con consulta externa autorizada).
5. Revisar la **matriz de riesgos** (sección 3).
6. Otorgar la **autorización expresa** para cerrar ARCHITECTURE DESIGN del Incremento 1, cambiar de fase e iniciar la implementación acotada (condición 8). Se actualizará entonces la gobernanza.

**Comprobaciones materiales previas al esqueleto** (no requieren decisión): arrancar el demonio de Docker, confirmar la licencia de Docker Desktop e instalar el JDK elegido, cuando se autorice.

**Lo que no queda como bloqueo del esqueleto:** parámetros de ADR-T10, identidad de marca, catálogo de endpoints y códigos de error. Se resuelven antes de la función que los necesita.
