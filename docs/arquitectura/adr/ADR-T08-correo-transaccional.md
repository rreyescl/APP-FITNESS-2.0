# ADR-T08 — Correo transaccional
## 1. Estado
**Aprobado.**
Este ADR fue **aprobado expresamente por el usuario el 2026-12-06**. Las secciones que se titulan o redactan como «propuesta» o «recomendación» describen la decisión aprobada. Lo que el ADR declara abierto, las verificaciones técnicas y las selecciones de detalle **siguen pendientes**. La aprobación no autoriza por sí misma la implementación. **No selecciona proveedor de correo.**
- **Fecha de preparación:** 2026-12-06.
- **Aprobación:** aprobado expresamente por el usuario. **Fecha efectiva: 2026-12-06.** Estado final: **Aprobado**.
- **Ajustes y precisiones aprobados:**
  - Se aprueba tal como estaba propuesto: Mailpit como captura local, puerto de correo con doble en pruebas y bandeja de salida asíncrona. Sin envío de correos reales.
  - **Siguen pendientes:** proveedor real de correo e integración (G3b), motor de plantillas, intervalos de reintento, verificación del módulo de correo de Spring Boot 4.2 y de Mailpit al implementar, y el consentimiento para invitaciones a personas sin cuenta.
- **Fase:** ARCHITECTURE DESIGN.
- **Restricciones aprobadas:** D-031 (PR-19), D-032 (PR-20, PR-23), D-020, RA-DIS-04, RA-OPE-08, ADR-T01, T03, T06, T10 y T07 (aprobado el 2026-12-06).
## 2. Problema
La aplicación envía correo para **verificar cuentas, recuperar contraseñas e invitar alumnos** mediante un servicio especializado (PR-19). Los tres flujos deben poder probarse completamente en local **sin contratar un proveedor** y **sin enviar correos reales** (D-032 PR-23). El envío no debe romper el ciclo principal si falla (RA-DIS-04) ni revelar si una cuenta existe por el tiempo de respuesta (T10).
**Datos verificados el 2026-12-06:** Mailpit 1.34.1 (publicada el 2026-11-30) es un servidor de captura de correo con interfaz web y API, con binarios para macOS ARM. Spring Boot 4.2.0 publica el módulo de correo (`spring-boot-starter-mail`). Las notas de Mailpit mencionan una función de reenvío automático, que **debe permanecer desactivada** para no enviar correos reales.
## 3. Recomendación
1. **Captura local con Mailpit.** La aplicación envía por SMTP estándar a Mailpit, que **guarda los mensajes y no los entrega**. Sirve para demostraciones (interfaz web) y para pruebas de extremo a extremo (API, para leer enlaces).
2. **Abstracción de envío.** Un puerto de correo en el módulo de mensajería, con una implementación SMTP. En pruebas unitarias y de integración se usa un doble en memoria, sin SMTP.
3. **Envío asíncrono con bandeja de salida.** Cada mensaje se guarda en una tabla (con las migraciones de ADR-T03) en la misma transacción que la operación de negocio y un proceso en segundo plano lo envía con reintentos. Así un fallo de correo no rompe el alta, el acceso ni la invitación, y el tiempo de respuesta no revela si la cuenta existe (T10). Los intervalos y límites de reintento se definen al implementar.
4. **Contenido.** Texto y HTML, en español. Los enlaces llevan al frontend (T10) y su URL base se configura. Solo contienen lo necesario: nunca contraseñas ni datos de otras cuentas. La invitación muestra quién invita y qué se acepta, y es idéntica exista o no la cuenta (D-020). El motor de plantillas se elige al implementar.
5. **Protección contra envío real.** En los perfiles locales, de demostración y de prueba, la configuración solo admite el servidor de captura del propio equipo. **La aplicación se niega a arrancar** si apunta a otro servidor en esos perfiles. Se usan direcciones ficticias de dominios reservados para pruebas. Los tokens y los enlaces nunca se escriben en los registros.
6. **Integración con un proveedor real (G3b).** No se selecciona ahora. Se prefiere seguir usando SMTP, para que cambiar de proveedor sea cambiar configuración. Si un proveedor exigiera su API, se evaluaría entonces. Criterios para elegir: entregabilidad, contrato de tratamiento de datos y región, gestión de rebotes y quejas, autenticación del remitente (SPF, DKIM y DMARC), límites de envío, costo y facilidad de salida.
## 4. Alternativas viables
| Alternativa | Motivo |
|---|---|
| GreenMail (servidor de correo dentro de las pruebas en Java) | Útil solo en pruebas automáticas de integración. No sirve para demostraciones. Viable como complemento, no necesario |
| MailHog | Herramienta conocida, pero se considera sin mantenimiento (a verificar). Mailpit la reemplaza |
| Escribir el correo en el registro | No permite probar enlaces de forma realista y arriesga filtrar tokens |
| Servicio de buzón de pruebas de un tercero | Enviaría datos fuera, contra la regla de no transmitir datos del proyecto |
| Cuenta de prueba de un proveedor comercial | Exige contratar y enviar datos a un tercero desde el primer día. Se deja para G3b |
| Envío síncrono dentro de la solicitud | Más simple, pero el fallo del correo rompe el flujo y el tiempo revela la existencia de cuentas |
## 5. Consecuencias
**Positivas:** los tres flujos se prueban completos en local sin proveedor ni envíos reales. Cambiar a un proveedor real no cambia el código del flujo.
**Negativas:** hay una herramienta más en el entorno. La bandeja de salida añade una tabla y un proceso en segundo plano que probar.
## 6. Riesgos y mitigaciones
| Riesgo | Mitigación |
|---|---|
| Un correo real sale desde un entorno local | Validación de arranque, dominios reservados y reenvío automático de la herramienta desactivado |
| Los tokens aparecen en registros o en la bandeja | Nunca se registran. La bandeja local solo contiene datos ficticios |
| Enumeración de cuentas por el tiempo de respuesta | Envío asíncrono y respuestas uniformes (T10) |
| La interfaz de captura queda expuesta en la red local | Escucha solo en el equipo por defecto (ADR-T07) |
| Mensajes duplicados por reintentos | Marcado de estado en la bandeja y enlaces de un solo uso (T10) |
| El correo es un dato personal tratado por un tercero en producción | G3b: contrato y región del proveedor. Invitaciones a no usuarios: RA-PRI-07 |
| Entregabilidad insuficiente en producción | Dominio propio con autenticación de remitente y proveedor adecuado (G3b) |
## 7. Pendientes y verificaciones
- Proveedor real de correo y forma de integración: G3b. **No se elige.**
- Motor de plantillas, formato de los mensajes y textos definitivos.
- Intervalos y límites de los reintentos. Gestión de rebotes en producción.
- Verificar el funcionamiento del módulo de correo de Spring Boot 4.2 y la configuración de Mailpit al implementar.
- Consentimiento y aviso para invitaciones a personas sin cuenta (RA-PRI-07, G3b).
- Límites de invitaciones y de reenvíos: configurables, sin cifras aprobadas (D-032 PR-20).
## 8. Dependencias
| ADR | Relación |
|---|---|
| ADR-T01, ADR-T03 | Módulo de correo de Spring Boot y tabla de la bandeja de salida |
| ADR-T06, ADR-T10 | Enlaces, tokens, respuestas uniformes y flujos de invitación y recuperación |
| ADR-T07 | Cómo se ejecuta y se expone la captura de correo |
| ADR-T09 | Pruebas de extremo a extremo que leen el correo capturado |
| ADR-T11 | Credenciales y configuración de correo por entorno |
