# Incremento 1 — entidades, flujos y criterios de aceptación (propuesta)
> Fase: ARCHITECTURE DESIGN. **Las decisiones están en `decisiones-producto.md`: D-031 (PR-01 a PR-19) y D-032 (PR-20 a PR-24, aprobadas).** Este documento no las repite.
> Contiene solo lo que sigue como **propuesta pendiente de aprobación**: el modelo conceptual detallado del incremento, los flujos y los criterios de aceptación CA-01 a CA-16 (condición 1 del criterio de salida, D-032 PR-24).
> **Actualización 2026-12-06:** los criterios CA-01 a CA-16 se consolidaron, con el texto precisado y los nuevos CA-17 a CA-24, en `criterios-aceptacion-incremento-1.md` (propuesta pendiente de aprobación). Si se aprueba, prevalece sobre la lista de este documento.
> No selecciona tecnologías ni crea ADR. Las tecnologías aprobadas están en `adr/README.md` (ADR-T01, ADR-T02 y ADR-T04, aprobados el 2026-12-06).
## 1. Qué está aprobado y dónde
| Tema | Dónde |
|---|---|
| Alcance del Incremento 1 (incluye y excluye) | D-032 PR-23 |
| Reglas de invitaciones y vinculación | D-032 PR-20 y D-030 |
| Auditoría mínima | D-032 PR-21 y D-031 PR-12 |
| Valores iniciales provisionales y revisables | D-032 PR-22 |
| Criterio de salida de arquitectura limitado al incremento | D-032 PR-24 |
| Arquitectura base | D-031 |
| Backend, base de datos y frontend | ADR-T01, ADR-T02 y ADR-T04, aprobados el 2026-12-06 (`adr/README.md`) |
## 2. Entidades conceptuales del incremento (propuesta)
Persona (correo único y verificado, nombre visible); Credencial; Perfil de profesor; Perfil de alumno (nace al aceptar la primera invitación); Token de un solo uso (verificación y recuperación); Sesión de acceso; Invitación (estado interno y estado visible para el profesor); Vinculación (vigente o finalizada); Aceptación de condiciones (con versión del texto); Evento de auditoría (D-032 PR-21); Mensaje saliente; Registro técnico de intentos. El perfil de administrador queda reservado y excluyente (no se implementa). El modelo conceptual aprobado es el de D-031 PR-04. Para cada entidad se distinguen tres conceptos diferenciados, coherentes con ADR-T02: **propiedad** (quién es responsable o dueño del registro según su naturaleza funcional), **relación** (los vínculos entre profesores y alumnos) y **autorización** (quién puede consultar o modificar el registro según rol, contexto, vínculo y permisos vigentes). No todo registro pertenece exclusivamente a un profesor o a un único alumno. Ejemplos conceptuales del incremento (no son un modelo físico ni una decisión de tablas): la Persona, su Credencial, sus Perfiles, sus Sesiones de acceso y sus Aceptaciones de condiciones pertenecen a esa persona; la Invitación la emite un profesor, y se dirige a un correo; la Vinculación es una relación entre dos personas y no pertenece de forma exclusiva a ninguna; el Evento de auditoría registra al actor y no pertenece al usuario auditado (RA-AUD-05). Quién puede ver o modificar cada registro lo decide la autorización del backend, no la propiedad. Toda entidad futura declara su propiedad, sus relaciones y su regla de autorización.
## 3. Flujos (propuesta)
1. **Registro y verificación:** respuesta uniforme exista o no el correo. Si ya existe, se avisa al titular. La verificación activa la cuenta y el perfil de profesor.
2. **Activación del perfil de profesor** por una persona con perfil de alumno: acción explícita y autenticada, sin crear otra cuenta.
3. **Invitación y aceptación:** el invitado ve la misma experiencia exista o no su cuenta y acepta con la cuenta cuyo correo verificado coincide. La aceptación es idempotente y crea el perfil de alumno (si no existe) y la vinculación.
4. **Finalización:** cualquiera de las partes finaliza con efecto inmediato y aviso básico. Por ahora no se elimina ningún registro. Es una regla provisional de implementación y no una política de retención (REL-05 abierta).
## 4. Criterios de aceptación propuestos (no aprobados)
| ID | Criterio |
|---|---|
| CA-01 | Un profesor se registra, verifica su correo y accede. Sin verificar no accede |
| CA-02 | Registrar un correo existente produce la misma respuesta visible que uno nuevo |
| CA-03 | Los enlaces de verificación y de recuperación funcionan una sola vez y vencen |
| CA-04 | Los intentos repetidos aumentan el retardo desde el quinto fallo sin bloquear la cuenta de forma permanente |
| CA-05 | Recuperar la contraseña cierra todas las sesiones previas |
| CA-06 | Las sesiones vencen por inactividad y por duración máxima |
| CA-07 | Una persona con perfil de alumno activa su perfil de profesor sin crear otra cuenta. El cambio de contexto muestra el rol activo y no otorga permisos del otro |
| CA-08 | Un contexto falsificado por el cliente se rechaza |
| CA-09 | Invitar al propio correo se rechaza |
| CA-10 | El profesor no puede deducir si un correo tiene cuenta, ni por respuestas, estados ni límites. Un rechazo permanece Pendiente para él |
| CA-11 | Solo la cuenta con el correo verificado invitado acepta. Aceptar dos veces o en paralelo crea una sola vinculación |
| CA-12 | Un alumno con dos profesores: cada profesor ve solo lo suyo |
| CA-13 | Cualquiera de las partes finaliza. El profesor pierde el acceso. Una invitación nueva crea una vinculación nueva |
| CA-14 | Los eventos auditables (PR-12) quedan registrados con la estructura de PR-21, sin datos sensibles ni direcciones de red |
| CA-15 | Queda registrada la aceptación de condiciones con su versión |
| CA-16 | El recorrido completo, incluidos los correos de verificación, recuperación e invitación, se demuestra en el entorno local con datos ficticios y sin proveedor externo de correo |
Los límites de invitaciones se verifican como configurables, sin cifras fijas.
## 5. Pendiente
- Aprobar o corregir los criterios CA-01 a CA-16.
- Plan de pruebas y mapa de controles de D-014 para el incremento.
- ADR restantes (T03, T05 a T12) y las decisiones complementarias de herramientas de construcción del backend y del frontend. ADR-T01, ADR-T02 y ADR-T04 están aprobados.
