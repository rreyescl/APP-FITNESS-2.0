# ADR-T01 — Backend: Java 25 LTS y Spring Boot 4.x
## 1. Identificador y título
**ADR-T01 — Backend: Java 25 LTS y Spring Boot 4.x.** Primera ronda de ADR tecnológicos de App Fitness 2.0.
## 2. Estado
**Aprobado.**
Este ADR fue **aprobado expresamente por el usuario el 2026-12-06**, en las decisiones y límites documentados en esta versión revisada. Las secciones que se titulan o redactan como «propuesta» describen la decisión aprobada. La aprobación no autoriza por sí misma la implementación.
- **Fecha de preparación:** 2026-12-05.
- **Revisión:** ajustes de la revisión del usuario incorporados el 2026-12-05 (el estado en ese momento era Propuesto).
- **Aprobación:** aprobado expresamente por el usuario. **Fecha efectiva: 2026-12-06.** Estado final: **Aprobado**.
- **Condiciones y precisiones aprobadas:**
  - La distribución OpenJDK, la versión menor y el parche de Spring Boot y las herramientas de construcción del backend (Maven o Gradle) **permanecen pendientes**.
  - Las decisiones aprobadas no autorizan por sí mismas la implementación.
- **Fase:** ARCHITECTURE DESIGN.
- **Documentos de apoyo:** `comparacion-tecnologica-incremento-1.md` (§2 y §3), `decisiones-producto.md` (D-031, D-032) y `requisitos-arquitectonicos.md`.
## 3. Contexto y problema
Las decisiones D-031 y D-032 fijan principios de arquitectura sin elegir tecnología:
- Monolito modular (PR-01).
- Autorización centralizada con denegación por defecto (PR-03).
- Backend separado del frontend, expuesto por una API orientada a recursos (PR-06, PR-07).
- Identidad propia (PR-09), sesiones con estado en servidor (PR-10) y roles y contexto validados en el backend (PR-11).
- Auditoría, secretos y pruebas de aislamiento (PR-12 a PR-14).

Para construir el Incremento 1 (identidad, autenticación, invitaciones y vinculaciones) y ejecutarlo localmente en el MacBook se necesita elegir el lenguaje y el marco del backend. Tu experiencia profesional es con Java 8, Spring Boot y Angular. Esa experiencia reduce el costo de aprendizaje, pero no es el único criterio.
**Estado del entorno (verificado el 2026-12-05):** el MacBook no tiene una instalación de Java utilizable (el comando `java` no encuentra un entorno de ejecución). Habrá que instalar un JDK antes de implementar. No se instala nada ahora.
## 4. Decisión propuesta
1. **Lenguaje y plataforma:** Java 25 LTS, con una distribución OpenJDK apropiada.
   - Criterios para elegir la distribución (se decide al iniciar la implementación): licencia sin costo para uso comercial, parches de seguridad durante el soporte LTS, certificación de compatibilidad, soporte de macOS con procesadores ARM y disponibilidad de imágenes para contenedores.
   - No se elige un proveedor concreto en este ADR.
   - **El soporte efectivo de Java 25 depende de la distribución OpenJDK que se seleccione posteriormente.** Las fechas de soporte que figuran en §9 provienen de una fuente pública de referencia y pueden diferir según la distribución (parches, duración y condiciones). No se selecciona ahora ninguna distribución ni proveedor.
2. **Marco:** Spring Boot 4.x. La versión menor y el parche se eligen al iniciar la implementación, verificando compatibilidad, estabilidad y soporte vigentes. No se fija aquí ninguna versión menor.
3. **Arquitectura:** monolito modular (PR-01), con módulos funcionales de límites claros (RA-MAN-01). La partición concreta de módulos se define en el modelo de dominio, no en este ADR.
4. **API:** el backend se expone mediante una API orientada a recursos (PR-06, PR-07). El estilo de contrato (escrito primero o generado) queda para ADR-T06.
5. **Identidad y credenciales:** las gestiona App Fitness 2.0 (PR-09). Se usan bibliotecas de seguridad maduras. No se desarrolla criptografía propia ni se reinventan funciones que esas bibliotecas ya ofrecen. La familia Spring Security es la prevista. **Spring Security proporciona mecanismos de seguridad que deben configurarse correctamente, pero no resuelve automáticamente todas las reglas de negocio y políticas de seguridad del proyecto** (por ejemplo: verificación del vínculo y del contexto activo, respuestas uniformes que no revelan si una cuenta existe, reglas de invitación y políticas concretas de sesión). Su configuración detallada, el algoritmo de almacenamiento de contraseñas y la comprobación de contraseñas comprometidas se deciden en ADR-T10.
   - **Retardo progresivo ante intentos fallidos** (D-032 PR-22: desde el quinto fallo): **no se asume que Spring Security lo implemente automáticamente.** Puede requerir lógica adicional de aplicación o una integración (contadores por cuenta y por origen, almacenamiento, expiración y reglas de reinicio). Su diseño se decide en ADR-T10.
6. **Sesiones:** con estado en servidor, con expiración por inactividad y por duración máxima, y revocación (PR-10). Valores iniciales provisionales: D-032 PR-22. El mecanismo de almacenamiento de sesiones se decide en ADR-T10.
7. **Autorización:** centralizada en el backend, con denegación por defecto, validación de rol y contexto activo en cada operación y sin confiar en el frontend (PR-03, PR-11, RA-SEG-23).
8. **Verificación de límites entre módulos:** se exige verificar los límites (RA-MAN-01, RA-MAN-05) con **al menos una** de dos opciones, sin obligar a usar ambas:

| Opción | A favor | En contra |
|---|---|---|
| ArchUnit | Reglas de dependencias escritas como pruebas. Independiente del marco. Baja dependencia | No modela módulos ni genera documentación por sí misma |
| Spring Modulith | Modelo de módulos, verificación y documentación generada. Eventos entre módulos | Más acoplado a Spring. Compatibilidad con Spring Boot 4.x por verificar |

   La elección concreta y su versión se difieren hasta tener la partición de módulos. Orientación preliminar, no vinculante: ArchUnit como mínimo, y evaluar Spring Modulith si se necesitan eventos entre módulos.
9. **Preparación para aplicaciones móviles:** la API no devuelve vistas, las reglas de negocio y de autorización viven en el backend (RA-COM-04, RA-COM-05) y la sesión no depende de un cliente concreto.
### Qué no decide este ADR
Acceso a datos y migraciones (ADR-T03), contrato API (ADR-T06), entorno local (ADR-T07), correo (ADR-T08), herramientas de pruebas (ADR-T09), implementación de la identidad (ADR-T10), secretos (ADR-T11) y política de versiones (ADR-T12). Tampoco decide la herramienta de construcción del backend (Maven o Gradle): corresponde a una decisión complementaria sobre herramientas de construcción del backend, distinta de ADR-T12 (ver §13).
## 5. Alternativas consideradas
| Alternativa | Motivo para no elegirla |
|---|---|
| TypeScript con NestJS | Un solo lenguaje, pero la seguridad y la autorización dependen más de convenciones del equipo y hay menos experiencia previa. Viable, no recomendada |
| C# con ASP.NET Core | Identidad integrada, pero fuera de tu experiencia declarada |
| Kotlin con Spring Boot | Mismo ecosistema con otro lenguaje. Añade un lenguaje sin resolver ningún requisito |
| Quarkus o Micronaut (Java) | Alternativas Java con menor consumo de memoria y arranque rápido. Menor experiencia previa y menos recorrido en identidad propia. No se evaluaron en la comparación inicial. Siguen siendo una opción si se prioriza la memoria |
| Java 21 LTS | Sigue vigente (hasta 2028-09-30, fecha de referencia). Java 25 LTS ofrece un soporte de referencia más largo (hasta 2030-09-30) y es el LTS más reciente. El soporte efectivo de ambos depende de la distribución |
| Spring Boot 4.1 o 3.5 | 4.1 es válida y más probada (soporte OSS hasta 2027-07-31). 3.5 ya no tiene soporte OSS desde 2026-06-30. Se decide la línea al iniciar |
| Microservicios | Descartados por PR-01 |
| Funciones sin servidor | Autorización y sesión de estado más difíciles. Mayor dependencia del proveedor |
## 6. Ventajas y desventajas
| Ventajas | Desventajas |
|---|---|
| Menor distancia con tu experiencia | Salto grande de Java 8 a 25 y de Spring Boot 2 a 4 (ver anexo) |
| Mecanismos de seguridad maduros para identidad propia y sesiones en servidor, que hay que configurar correctamente | Mayor consumo de memoria y arranque más lento que Node |
| Ecosistema de pruebas muy amplio | Ciclo de soporte OSS corto por versión menor: hay que actualizar de forma periódica |
| Soporte LTS largo del lenguaje (Java 25, fecha de referencia 2030-09-30; el soporte efectivo depende de la distribución) | Hay que instalar y mantener un JDK en el MacBook |
| Permite verificar límites entre módulos | Más ceremonia que otras opciones para tareas pequeñas |
## 7. Consecuencias
**Positivas:** el backend queda alineado con PR-01 a PR-14 sin invertir tiempo en aprender un lenguaje nuevo. La identidad propia se apoya en bibliotecas probadas. La API permite cambiar de backend sin tocar los clientes.
**Negativas:** hay que invertir en el aprendizaje de las diferencias (ver anexo) y planificar actualizaciones de Spring Boot cada 6 a 12 meses. La elección condiciona ADR-T03, ADR-T06, ADR-T09 y ADR-T10.
## 8. Impacto en seguridad, privacidad y aislamiento multi-tenant
- **Aislamiento (PR-02):** la autorización centralizada es la barrera principal. Toda consulta recibe el contexto de actor (persona, rol activo). Las respuestas ante recursos ajenos son uniformes. La verificación de módulos reduce el riesgo de saltarse la capa central.
- **Cuentas (PR-09, PR-10):** la familia Spring Security ofrece mecanismos para sesiones revocables y protección contra solicitudes entre sitios, que hay que configurar correctamente. **Los límites y retardos progresivos ante intentos fallidos no se asumen resueltos por el marco** y pueden requerir lógica adicional de aplicación. Tampoco quedan resueltas por el marco las reglas propias del proyecto (contexto, vínculo, no revelar cuentas). El diseño exacto se decide en ADR-T10.
- **Contraseñas comprometidas:** una de las opciones de Spring Security consulta un servicio externo con un fragmento del hash. Eso envía datos fuera de la aplicación y exige autorización expresa o una lista local. Se decide en ADR-T10.
- **Validación en el servidor (D-014 §4):** todas las entradas se validan en el backend.
- **Auditoría (PR-12):** sin credenciales ni datos privados innecesarios en registros (RA-AUD-02).
- **Dependencias:** más dependencias transitivas implican vigilar vulnerabilidades. Se requiere un escáner de dependencias ejecutado localmente (CI/CD no está aprobado).
- **Privacidad (G3a y G3b):** la elección no trata datos con terceros. La comprobación externa de contraseñas sería la excepción.
## 9. Impacto en mantenimiento y actualizaciones
Datos verificados el 2026-12-05 en fuentes públicas. **Las fechas de Java corresponden a una fuente de referencia pública. El soporte efectivo depende de la distribución OpenJDK que se seleccione y no está definido.**

| Elemento | Ciclo de soporte |
|---|---|
| Java 25 LTS | Referencia: hasta 2030-09-30 (soporte extendido hasta 2033-09-30) |
| Java 21 LTS | Referencia: hasta 2028-09-30 |
| Spring Boot 4.2 | Publicada el 2026-11-30. Soporte OSS hasta 2027-12-31. Java 17 a 27 |
| Spring Boot 4.1 | Soporte OSS hasta 2027-07-31 |
| Spring Boot 4.0 | Soporte OSS hasta 2026-12-31 |
| Spring Boot 3.5 | Soporte OSS terminó el 2026-06-30 |

Cada versión menor de Spring Boot recibe soporte OSS unos 13 meses. Esto exige una política de actualización (ADR-T12): parches con regularidad y un cambio de versión menor al menos una vez al año. Spring Boot 4.2.0 es muy reciente: conviene esperar su primer parche o usar 4.1 si la implementación empieza pronto.
## 10. Impacto en el desarrollo local desde el MacBook
- Hay que instalar un JDK 25 con soporte para procesadores ARM y una herramienta de construcción. No se instala nada ahora.
- La aplicación arranca como un proceso Java que se ejecuta directamente. Contenedores solo si el entorno local lo decide (ADR-T07).
- Memoria y arranque son mayores que en Node, pero compatibles con un MacBook.
- Las pruebas de integración con PostgreSQL real en contenedor requieren un motor de contenedores (ADR-T09, ADR-T07).
- La separación de procesos (frontend en otro puerto) exige coordinar cookies y CSRF en desarrollo: ver ADR-T07 y ADR-T10.
## 11. Compatibilidad con requisitos y decisiones
| Referencia | Compatibilidad |
|---|---|
| D-031 PR-01 (monolito modular) | Cumple. Con verificación de límites |
| D-031 PR-03, PR-11 (autorización y contexto) | Cumple. Capa central en el backend |
| D-031 PR-06, PR-07 (separación y API) | Cumple. API orientada a recursos |
| D-031 PR-09, PR-10 (identidad y sesiones) | Cumple con bibliotecas maduras. Detalle en ADR-T10 |
| D-031 PR-12 a PR-14 (auditoría, secretos, pruebas) | Compatible. Detalle en ADR-T09 y ADR-T11 |
| D-031 PR-15 (alojamiento futuro) | Compatible. Aplicación portable. Proveedores postergados |
| D-032 PR-22 (sesiones, contraseñas, retardo) | Valores provisionales aplicables. Intervalos exactos por definir en la implementación. El retardo progresivo puede requerir lógica adicional de aplicación (ADR-T10) |
| D-032 PR-23 (alcance) | Cubre el Incremento 1 |
| RA-SEG-19 a RA-SEG-23, RA-INT-38, RA-AUD-07, RA-MAN-01, RA-MAN-05, RA-COM-04, RA-COM-05 | Cubiertos por la elección, con detalle pendiente en los ADR indicados |
No contradice D-001 a D-032.
## 12. Riesgos y mitigaciones
| Riesgo | Mitigación |
|---|---|
| Salto de Java 8 a 25 y de Spring Boot 2 a 4 | Es un proyecto nuevo, no una migración. Se aprende de forma gradual con las guías oficiales. Se empieza con funciones básicas |
| Ciclo de soporte OSS corto | Política de actualización (ADR-T12). Parches regulares y una versión menor al año |
| Spring Boot 4.2.0 recién publicada | Esperar su primer parche o usar 4.1. Decidir al iniciar |
| Error de seguridad al configurar la identidad propia | Bibliotecas maduras, sin criptografía propia, pruebas específicas (CA-02 a CA-11, PR-14) |
| Asumir que Spring Security resuelve reglas o políticas del proyecto (por ejemplo, el retardo progresivo) | Lista explícita de reglas que requieren lógica propia, definida en ADR-T10 y verificada con pruebas |
| El soporte efectivo de Java 25 depende de la distribución | Elegir la distribución con criterios explícitos y registrar sus condiciones de soporte al iniciar |
| Dependencias vulnerables | Escáner de dependencias y actualizaciones periódicas |
| Mayor consumo de memoria en producción | Dimensionar con datos reales. Alternativas JVM más ligeras existen. Se revisa al preparar producción (G3b) |
| Instalar Java en el MacBook | Tarea de preparación, con la distribución elegida al iniciar |
## 13. Versiones y elementos pendientes de confirmar
- **Versión menor y parche de Spring Boot 4.x:** pendiente. Se elige al iniciar la implementación.
- **Parche de Java 25** y la **distribución OpenJDK:** pendientes. El soporte efectivo se confirma con la distribución elegida.
- Versiones de Spring Security, Spring Framework, Hibernate y Jackson: las fija la versión de Spring Boot elegida.
- Versión de ArchUnit o de Spring Modulith, si se adoptan.
- **Herramienta de construcción del backend (Maven o Gradle):** pendiente. Corresponde a una **decisión complementaria sobre herramientas de construcción del backend**, que todavía no está preparada ni numerada. **No se asigna a ADR-T12**, que trata la política de versiones.
- **Verificado:** Spring Boot 4.2 admite Java 17 a 27. El soporte de las versiones de Spring Boot y de Java son los de §9.
- **No verificado:** los detalles concretos de Spring Boot 4 que se marcan como «a verificar» en el anexo.
## 14. Dependencias con otros ADR
| ADR | Relación |
|---|---|
| ADR-T02 (base de datos) | La plataforma Java debe ser compatible con PostgreSQL 18 |
| ADR-T03 (acceso a datos y migraciones) | Depende de este ADR. JPA, SQL explícito y Flyway son recomendaciones pendientes |
| ADR-T04 (frontend) | La API conecta ambos. Cookies y CSRF coordinan con la seguridad |
| ADR-T06 (contrato API) | Depende de este ADR y de ADR-T04 |
| ADR-T07 (entorno local) | Cómo se ejecuta el backend, la red y HTTPS local |
| ADR-T09 (pruebas) | Herramientas de prueba del backend |
| ADR-T10 (identidad) | Depende de este ADR |
| ADR-T11 (secretos) | Secretos del backend por entorno |
| ADR-T12 (versiones) | Cadencia de actualización (política de versiones, no herramientas de construcción) |
| Decisión complementaria: herramientas de construcción del backend | Maven o Gradle. No preparada ni numerada. Depende de este ADR |
## 15. Criterios que deben verificarse antes de implementar
- [x] El usuario aprueba expresamente este ADR (D-032, PR-24, condición 2). Aprobado el 2026-12-06.
- [ ] Se confirma la versión menor y el parche de Spring Boot 4.x con soporte vigente, y la versión de Java 25 y su distribución.
- [ ] Se comprueba la compatibilidad de Spring Boot con Java 25 y con PostgreSQL 18.
- [ ] Se resuelve la herramienta de construcción mediante la decisión complementaria sobre herramientas de construcción del backend.
- [ ] Se confirma el soporte efectivo de Java 25 con la distribución OpenJDK elegida.
- [ ] Se define dónde y cómo se implementa el retardo progresivo ante intentos fallidos, sin asumir que lo hace Spring Security (ADR-T10).
- [ ] Se instala el JDK en el MacBook, cuando se autorice implementar.
- [ ] Se elige el mecanismo de verificación de límites entre módulos.
- [ ] Se revisan las guías de migración de Spring Boot 3 y 4 para identificar cambios relevantes.
- [ ] Se aprueban ADR-T09 y ADR-T10 antes de implementar la identidad.
- [ ] G3a verificado para el entorno local con datos ficticios. G3b sigue abierto.
## Anexo: el salto desde Java 8 y Spring Boot 2
No se migra código: App Fitness 2.0 es un proyecto nuevo. Los cambios son de aprendizaje y de configuración.
### Java 9 a 25
| Cambio | Relevancia |
|---|---|
| Módulos del lenguaje, encapsulación fuerte de clases internas del JDK | Algunas bibliotecas antiguas dejan de funcionar. Hoy es la norma |
| Retirada de módulos de Java EE del JDK (JAXB y otros) en Java 11 | Hay que declarar dependencias explícitas si se necesitan |
| `var`, expresiones `switch`, bloques de texto, registros (`record`), clases selladas, coincidencia de patrones | Código más corto. No es obligatorio adoptarlo todo de golpe |
| Hilos virtuales (Java 21) | Simplifican la concurrencia. Se evalúan cuando haga falta |
| Codificación UTF-8 por defecto (Java 18) | Menos errores de caracteres |
| Cliente HTTP nativo (Java 11) | Alternativa a bibliotecas externas |
| Gestor de seguridad retirado | Sin impacto en una aplicación nueva |
### Spring Boot 2 a 4
| Cambio | Relevancia |
|---|---|
| Java 17 como mínimo (desde Spring Boot 3) | Obliga a un JDK moderno |
| Espacios de nombres **Jakarta** (`jakarta.*` en lugar de `javax.*`), desde Spring Boot 3 | Todas las bibliotecas deben ser compatibles con Jakarta |
| Spring Security 6 y posteriores | Se retira `WebSecurityConfigurerAdapter`. La configuración se hace con un bean de cadena de filtros y funciones lambda. `authorizeHttpRequests` y `requestMatchers` sustituyen a `authorizeRequests` y `antMatchers`. Seguridad por método con `@EnableMethodSecurity`. Delegación de codificadores de contraseña |
| Hibernate 6 y posteriores | Cambios en HQL, identificadores y tipos |
| Spring Boot 4 (a verificar en las notas de la versión exacta) | Basada en Spring Framework 7 y Spring Security 7. Posibles cambios: módulos de configuración automática más pequeños, Jackson 3, anotaciones de nulabilidad y retirada de elementos obsoletos |
| Observabilidad y métricas | Se sustituye parte de lo conocido por Micrometer |
**Implicaciones de seguridad y mantenimiento:** versiones antiguas dejan de recibir parches (Spring Boot 3.5 ya no los recibe de forma gratuita). La configuración de seguridad moderna es más explícita y favorece la regla «denegar por defecto». Hay que leer las guías de migración de Spring Boot 3 y 4 aunque no se migre código, para no aplicar prácticas obsoletas encontradas en Internet.
