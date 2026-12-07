# Índice de ADR — App Fitness 2.0
> Fase: ARCHITECTURE DESIGN (sin cambio). Este índice refleja el estado de los ADR.
> La aprobación de un ADR no autoriza por sí misma la implementación (D-032, PR-24).
## ADR aprobados (11)
| ADR | Título | Estado | Fecha efectiva de aprobación | Archivo |
|---|---|---|---|---|
| ADR-T01 | Backend: Java 25 LTS y Spring Boot 4.x | **Aprobado** | 2026-12-06 | `ADR-T01-backend.md` |
| ADR-T02 | Base de datos: PostgreSQL 18.x | **Aprobado** | 2026-12-06 | `ADR-T02-base-de-datos.md` |
| ADR-T03 | Acceso a datos y migraciones: JPA/Hibernate con SQL explícito y Flyway | **Aprobado** | 2026-12-06 | `ADR-T03-acceso-a-datos-y-migraciones.md` |
| ADR-T04 | Frontend: Angular 22.x, TypeScript y Node.js 24 LTS | **Aprobado** | 2026-12-06 | `ADR-T04-frontend.md` |
| ADR-T05 | Sistema visual: Angular Material y CDK con tema propio | **Aprobado** | 2026-12-06 | `ADR-T05-sistema-visual.md` |
| ADR-T06 | Contratos API: REST con JSON, errores estándar y OpenAPI | **Aprobado** | 2026-12-06 | `ADR-T06-contratos-api.md` |
| ADR-T07 | Entorno y ejecución local | **Aprobado** | 2026-12-06 | `ADR-T07-entorno-local.md` |
| ADR-T08 | Correo transaccional | **Aprobado** | 2026-12-06 | `ADR-T08-correo-transaccional.md` |
| ADR-T09 | Estrategia de pruebas | **Aprobado** | 2026-12-06 | `ADR-T09-estrategia-de-pruebas.md` |
| ADR-T10 | Identidad y sesiones: Spring Security con sesiones en servidor | **Aprobado** | 2026-12-06 | `ADR-T10-identidad-y-sesiones.md` |
| ADR-T11 | Gestión de secretos y configuración | **Aprobado** | 2026-12-06 | `ADR-T11-secretos-y-configuracion.md` |
**No preparado:** ADR-T12 (política de versiones). No es imprescindible para comenzar (`../plan-trabajo.md` §11.2).
## Decisiones complementarias aprobadas (2026-12-06, no pertenecen a ADR-T12)
Registradas en `../plan-trabajo.md` §11.1: **Maven 3.x con Maven Wrapper** para el backend, **npm 11.x** para el frontend y **Node.js 24 LTS fijado** para el proyecto. No se instalaron herramientas ni se crearon wrappers.
## Convenciones y precisiones aprobadas
- **ADR-T05:** componentes compartidos cuando aporten valor real de reutilización, consistencia o mantenimiento. No hay envoltorios propios obligatorios para los componentes de Angular Material.
- **ADR-T06:** nombres técnicos de la API en inglés. Textos visibles, mensajes y experiencia de usuario en español. El contexto de la ruta (`/api/v1/teacher/...`, `/api/v1/student/...`) no concede permisos: el backend valida identidad, rol activo, vínculo y autorización en cada operación.
- **ADR-T10:** opción A para invitaciones. El enlace enviado al correo invitado demuestra el control de ese correo, cuyo destino queda fijado. Si el correo ya pertenece a una cuenta, la aceptación se vincula a esa identidad autenticada y con correo verificado.
- **ADR-T07:** HTTP con cookies no seguras solo para desarrollo en el propio MacBook, con datos ficticios. Cualquier acceso desde otros dispositivos de la red local usa HTTPS y cookies seguras. No hay perfil HTTP inseguro para otros dispositivos. **Esta regla prevalece sobre las menciones de un «perfil de demostración» sin marca de segura en los apartados de entorno local de ADR-T06 y ADR-T10.**
## Pendiente dentro de lo aprobado
- **ADR-T01:** distribución OpenJDK, versión menor y parche de Spring Boot.
- **ADR-T02:** versión menor y parche de PostgreSQL 18. Esquema físico sin diseñar.
- **ADR-T03:** versiones de Hibernate, Flyway y controlador. Verificar el mapeo JSONB con Jackson 3 antes del Incremento 2.
- **ADR-T04:** versión menor y parche de Angular, TypeScript compatible, Angular Material y CDK. Node 24.23.0 y npm 11.21.3 instalados. nvm conserva Node 22 como alias predeterminado. Fijar Node 24 para el proyecto está aprobado y se implementa en el esqueleto.
- **ADR-T05:** identidad de marca, versiones, licencias de fuentes e iconos, y gráficos, calendario y tablas avanzadas.
- **ADR-T06:** catálogo de endpoints y de códigos de error, y verificaciones técnicas (versionado de Spring Framework 7, anti-CSRF de Angular, compatibilidad de springdoc). Autenticación de clientes nativos.
- **ADR-T07:** producto de proxy inverso y herramienta de la autoridad local, servicio de contenedores y licencia de Docker Desktop, confianza en la autoridad en cada dispositivo, perfiles y puertos.
- **ADR-T08:** proveedor real de correo (G3b), motor de plantillas, reintentos, verificación de Spring Mail y Mailpit.
- **ADR-T09:** plan de pruebas del incremento, Testcontainers 2.x, ArchUnit o Spring Modulith, herramientas de análisis de dependencias y de secretos.
- **ADR-T10:** intervalos del retardo progresivo, parámetros de Argon2id, lista local de contraseñas comprometidas, comprobación de la duración absoluta de sesión y dos detalles de la opción A.
- **ADR-T11:** herramienta de escaneo de secretos, clave de huellas de tokens (si T10 la adopta), carga del archivo local, rotación y mecanismo de producción (G3b).
- **Selecciones de detalle:** distribución OpenJDK, versiones menores y parches de todo lo anterior.
## Registro de aprobaciones
| Fecha | Aprobación |
|---|---|
| 2026-12-06 | Aprobación expresa del usuario de ADR-T01, ADR-T02 y ADR-T04, en las decisiones y límites de sus versiones revisadas |
| 2026-12-06 | Aprobación expresa del usuario de ADR-T03, ADR-T05, ADR-T06 y ADR-T10, con los ajustes registrados en cada ADR |
| 2026-12-06 | Aprobación expresa del usuario de ADR-T07 (con el ajuste de HTTP solo en el propio MacBook), ADR-T08, ADR-T09 y ADR-T11, y de las decisiones complementarias Maven 3.x con Maven Wrapper, npm 11.x y Node.js 24 LTS fijado |
