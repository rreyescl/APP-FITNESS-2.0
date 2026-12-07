# Selecciones técnicas de detalle del Incremento 1
> Fase: ARCHITECTURE DESIGN. **APROBADO por el desarrollador el 2026-12-06 (D-033)** (D-032, PR-24, condición 2). No reabren ningún ADR ni crean un ADR nuevo. No se instaló nada.
> Fecha de verificación: 2026-12-06, con consultas públicas y comandos de solo lectura. Las versiones se deben **volver a comprobar al crear el esqueleto**, porque cambian.

## 1. Resumen de recomendaciones
| Tema | Recomendación | Alternativa | Estado |
|---|---|---|---|
| Distribución OpenJDK 25 | **Eclipse Temurin 25** | Amazon Corretto 25 | Recomendada |
| Spring Boot | **4.2.x, preferiblemente su primer parche** | 4.1.3 | Recomendada |
| Angular | **22.3.x** con TypeScript 6.0.x | — | Recomendada |
| Proxy HTTPS y CA local | **Caddy con su CA interna** | mkcert con proxy aparte | Recomendada |
| Motor de plantillas | **Thymeleaf** | Mustache | Recomendada |
| Escáner de secretos | **gitleaks** | — | Recomendada |
| Escáner de dependencias | **OSV-Scanner y `npm audit`** | Trivy, OWASP Dependency-Check | Recomendada |

## 2. OpenJDK 25
| Distribución | Versión verificada | Soporte de referencia |
|---|---|---|
| **Eclipse Temurin 25** | 25.0.5.1+2 | Hasta 2033-09-30 |
| Amazon Corretto 25 | — | Hasta 2032-10-31 |
| Azul Zulu 25 | — | Hasta 2033-09-30 (extendido a 2035) |
| BellSoft Liberica 25 | — | Hasta 2031-09-30 (extendido a 2034) |

**Recomiendo Temurin:** gobierno neutral, pasa las pruebas de compatibilidad (TCK), soporte largo y binarios para macOS ARM. Corretto es una alternativa válida. Todas son gratuitas para este uso. Se fija la versión de parche en el archivo de herramientas del proyecto al crear el esqueleto. Instalación: pendiente de autorización.

## 3. Versiones de Spring Boot y Angular
### Spring Boot
- Existe **4.2.0** (sin parche), publicada el 2026-11-30, con soporte de código abierto hasta 2027-12-31.
- **4.1.3** es la última de la serie 4.1, con soporte hasta 2027-07-31.
- **Recomiendo 4.2.x.** Conviene esperar a su primer parche (4.2.1) o confirmar que no hay problemas conocidos en 4.2.0 antes de fijarla. Si el primer parche tarda, **4.1.3** es la alternativa estable, a cambio de menos meses de soporte.
- Boot 4.2 admite Java 17 a 27 y Maven 3.6.3 o superior. Cumple ADR-T01 y la decisión de Maven.
- **La lista de versiones de Boot 4.2.0 gestiona** (no se fijan a mano): Spring Framework 7.1.0, Spring Security 7.2.0, Spring Session 4.2.0, Hibernate ORM 7.4.15, Flyway 12.11.0, Testcontainers 2.0.5, JUnit 6.1.3, Jackson 3.1.8 y HikariCP 7.1.0.

### Angular
- **Angular 22.3.2** con CLI 22.3.0, Angular Material y CDK 22.3.2.
- **TypeScript:** Angular exige `>=6.0 <6.1`. El último de esa serie es **6.0.3**. Existe TypeScript 7.0.2, **no compatible**: no usarlo.
- **Node:** Angular exige `^22.22.3 || ^24.15.0 || >=26`. El instalado, **v24.23.0, cumple**. Se mantiene Node 24 LTS (decisión aprobada).
- **Pruebas:** Vitest 5.1.2, Playwright 1.65.2 y axe-core 4.14.1 (ADR-T09).

## 4. Proxy HTTPS y autoridad certificadora local
**Recomiendo Caddy 2.11.9** (Apache-2.0, activo) con su autoridad certificadora interna, como único proceso que escucha en la red local (ADR-T07). Un solo producto cumple las dos funciones y su configuración es corta.
- **Alternativa:** mkcert 1.4.4 (BSD-3-Clause) más un proxy aparte. Casi sin mantenimiento: última versión 2022-04-26, último cambio 2024-08-13.
- **Riesgos a documentar y controlar:**
  - La clave raíz de la CA es sensible. No entra al repositorio ni se copia a otros dispositivos.
  - A otros dispositivos se instala **solo el certificado raíz** y solo para la demostración.
  - Al terminar una demostración se **desinstala** la CA de esos dispositivos.
  - El perfil HTTPS usa cookies seguras (ADR-T07). El modo HTTP con cookies no seguras queda solo en el propio MacBook.
- Esta selección **sustituye cualquier mención de un «perfil de demostración» sin cookie segura** en T06 y T10, como ya establece T07.

## 5. Motor de plantillas de correo
**Recomiendo Thymeleaf** (el starter de Boot 4.2.0 existe). **Sí es necesario:** el nombre de quien invita es dato introducido por un usuario, y hay que **escapar el HTML automáticamente**. También da textos en español mediante archivos de mensajes. **Se rechaza construir el texto a mano.**
- **Alternativa:** Mustache, más simple, con escape por defecto. Sirve si se prefiere menos funciones.
- Se prueba con MAIL-04.

## 6. Escáneres
| Función | Recomendación | Licencia | Alternativas |
|---|---|---|---|
| Secretos en el repositorio | **gitleaks 8.30.1** | MIT | — |
| Dependencias | **OSV-Scanner 2.7.1** sobre el `pom.xml` y el archivo de bloqueo de npm, más **`npm audit`** | Apache-2.0 | Trivy 0.77.0 (útil al construir imágenes), OWASP Dependency-Check 12.1.0 (última versión de 2025-02, más pesado) |

**Consulta externa (steering §5):** los escáneres en línea envían coordenadas de paquetes (nombre y versión, no código) a servicios externos, y `npm audit` consulta el registro de npm. Esto requiere tu autorización. Recomiendo el **modo sin conexión** de OSV-Scanner, con su base descargada, **a verificar** antes de aprobarlo. gitleaks trabaja localmente. Ninguno envía datos personales, porque el repositorio no los contiene.
Se prueban con ENV-08 y ENV-09.

## 7. Qué se te pide aprobar
Una sola decisión conjunta sobre esta tabla (sección 1), o los ajustes que quieras. Mientras tanto, nada se instala. La aprobación de estas selecciones no autoriza la implementación.
