# Mapa de controles de D-014 para el Incremento 1
> Fase: ARCHITECTURE DESIGN. **APROBADO por el desarrollador el 2026-12-06 (D-033)** (D-032, PR-24, condición 3). Traduce los ocho principios de D-014 a controles concretos, el componente responsable y la prueba que los verifica. No cambia decisiones ni requisitos.
> Fecha de preparación: 2026-12-06.
> Referencias: ADR-T01 a T11, `criterios-aceptacion-incremento-1.md` (CA) y `plan-pruebas-incremento-1.md` (pruebas). Los componentes son los módulos del monolito (ADR-T01): **Identidad y acceso**, **Vinculaciones e invitaciones**, **Auditoría**, **Mensajería**, **API**, **Persistencia** y **Frontend**, más el **Entorno y configuración**.
## 1. Los ocho principios
| Principio D-014 | Control concreto | Componente | Prueba | CA |
|---|---|---|---|---|
| **1. Autenticación individual** | Una cuenta por persona y por correo normalizado, con unicidad en la base | Identidad y acceso, Persistencia | DB-04, AUT-01, AUT-02 | CA-01, CA-02 |
| | Verificación obligatoria del correo antes de acceder | Identidad y acceso | AUT-03, AUT-05 | CA-01 |
| | Contraseñas con algoritmo adaptativo, mínimo de 10 caracteres y rechazo de las comprometidas (lista local) | Identidad y acceso | AUT-09, AUT-10 | CA-17 |
| | Sin credenciales compartidas ni valores de acceso por defecto | Entorno y configuración | ENV-01, ENV-02 | CA-23 |
| **2. Aislamiento entre profesores** | Todo dato tiene propiedad definida. El acceso se decide por propiedad, relación y autorización (ADR-T02) | Persistencia, API | ISO-01 a ISO-05 | CA-12, CA-20 |
| | Respuesta uniforme de recurso inexistente ante recursos ajenos. Identificadores opacos | API | ISO-10, ISO-13 | CA-20 |
| | Una persona con dos roles no mezcla contextos | Identidad y acceso, API | ISO-15, ROL-03 | CA-12 |
| | Restricciones en la base que impiden relaciones incoherentes (una vinculación vigente por par) | Persistencia | DB-03 | CA-11, CA-13 |
| **3. Autorización por relación** | Capa central de políticas con denegación por defecto. El acceso del profesor al alumno exige vínculo vigente | API, Vinculaciones e invitaciones | ISO-02, ISO-11, ISO-12, VIN-05 | CA-13, CA-20 |
| | Al finalizar la vinculación el profesor pierde el acceso inmediatamente | Vinculaciones e invitaciones | VIN-02, VIN-03, VIN-05 | CA-13 |
| | El contexto de la ruta no concede permisos. Se valida perfil, rol activo, vínculo y autorización en cada operación | API, Identidad y acceso | ROL-04, ISO-06, ISO-07 | CA-08 |
| | Una prueba exige que todo endpoint tenga política y que los públicos sean la lista esperada | API | ISO-11, ISO-12 | CA-20 |
| **4. Validación en servidor** | El servidor valida identidad, contexto, permisos y entradas en cada solicitud. Nunca confía en el cliente | API | ROL-04, APP-04, APP-05 | CA-08, CA-21 |
| | Objetos de transferencia explícitos. Los campos de propiedad enviados por el cliente se ignoran | API | ISO-09 | CA-20 |
| | Consultas parametrizadas. Entradas con límites de tamaño | API, Persistencia | APP-05, APP-08 | CA-21 |
| | Protección CSRF con token en cabecera. CORS desactivado | API, Frontend | APP-01, APP-02, APP-06 | CA-21 |
| **5. Privacidad y compartición** | En el Incremento 1 **no existe compartición entre profesores**. No hay endpoints de compartición y se verifica que ningún dato de un profesor llega a otro | API | ISO-03, ISO-04 | CA-12 |
| | Datos visibles por cada parte limitados a lo necesario (la invitación solo muestra quién invita y qué se acepta) | API, Frontend | INV-09, ISO-13 | CA-10, CA-19 |
| **6. Trazabilidad** | Auditoría de los eventos aprobados con la estructura mínima, escrita en la misma transacción. Solo añadir | Auditoría, Persistencia | AUD-01, AUD-05, AUD-04 | CA-14 |
| | Sin contraseñas, tokens ni direcciones de red en la auditoría de negocio. Registros técnicos separados | Auditoría | AUD-02, AUD-03 | CA-14 |
| | Registros de la aplicación sin secretos ni datos privados. Identificador de correlación | Entorno y configuración, API | ENV-07 | CA-23 |
| **7. Protección de cuentas** | Recuperación con enlace temporal de un solo uso guardado con huella. Sin revelar si la cuenta existe | Identidad y acceso, Mensajería | REC-01 a REC-06 | CA-02, CA-03 |
| | Retardo progresivo desde el quinto fallo, sin bloqueo permanente | Identidad y acceso | AUT-08 | CA-04 |
| | Sesiones en servidor con expiración por inactividad y duración máxima, revocación, protección contra fijación y cookies protegidas | Identidad y acceso | SES-01 a SES-07 | CA-05, CA-06 |
| | Cierre de todas las sesiones al recuperar la contraseña | Identidad y acceso | REC-04, SES-03 | CA-05 |
| | Segundo factor del administrador: fuera del incremento (sin administración) | — | — | — |
| **8. Minimización de datos** | Solo los datos del inventario de la sección 3. Nada más se solicita ni se guarda | Todos | Revisión del esquema, ENV-10 | CA-18, CA-23 |
| | Sin dirección de red en la auditoría de negocio. Correo de invitados solo para enviar la invitación | Auditoría, Vinculaciones e invitaciones | AUD-02, INV-05 | CA-14, CA-18 |
| | Datos ficticios en todo entorno. Sin planillas ni datos del sistema de muestra en el repositorio | Entorno y configuración | ENV-10, ENV-11 | CA-23 |
## 2. Controles transversales
| Tema | Control | Componente | Prueba | CA |
|---|---|---|---|---|
| Protección en tránsito (RA-SEG-14) | HTTPS con una autoridad de certificación local para cualquier acceso desde otros dispositivos. HTTP con cookies no seguras solo en el propio MacBook, escuchando solo en él | Entorno y configuración | ENV-03 a ENV-06 | CA-23 |
| Secretos (PR-13) | Variables de entorno desde un archivo local no versionado. Arranque que falla ante secretos faltantes o de plantilla. Escaneo de secretos | Entorno y configuración | ENV-01, ENV-02, ENV-08 | CA-23 |
| Correo | Captura local. Rechazo de servidores no locales en los perfiles locales. Escape de contenido | Mensajería | MAIL-03, MAIL-04 | CA-22 |
| Cadena de suministro | Escaneo de dependencias del backend y del frontend. Versiones fijadas por el BOM de Spring Boot y el archivo de bloqueo de npm | Entorno y configuración | ENV-09 | CA-23 |
| Manejo de errores | Formato estándar sin detalles internos | API | APP-04 | CA-21 |
| Base de datos | Cuenta de la aplicación sin permisos de esquema. Cuenta de migraciones aparte. Migraciones reproducibles | Persistencia | DB-01, DB-02, DB-05 | CA-23 |
| Accesibilidad | WCAG 2.1 AA verificable | Frontend | A11Y-01 a A11Y-06 | CA-24 |
## 3. Inventario de datos personales del Incremento 1
Sirve para G3a (RA-PRI-04: localizar los datos de una persona). La retención y los plazos están **pendientes** (SEG-05, REL-05, VPD-16). Los datos de este incremento son ficticios.
| Dato | Contenido | Finalidad | Titular | ¿Localizable por persona? |
|---|---|---|---|---|
| Persona | Correo normalizado, nombre visible, estado de la cuenta, fechas | Identidad y acceso | La persona | Sí, por identificador de persona |
| Credencial | Verificador de contraseña y fecha de cambio. Nunca la contraseña | Autenticación | La persona | Sí |
| Perfiles | Perfil de profesor y de alumno, fechas | Roles | La persona | Sí |
| Sesión de acceso | Identificador de sesión, persona, contexto, fechas. Sin dirección de red | Mantener la sesión | La persona | Sí |
| Token de un solo uso | Solo la huella, propósito, vigencia y fecha de uso | Verificación, recuperación e invitación | La persona o el invitado | Sí, por persona o por correo |
| Invitación | Profesor emisor, correo de destino, estado y fechas | Invitar | El invitado (puede no tener cuenta) y el profesor | Sí, por correo y por emisor |
| Vinculación | Profesor, alumno, estado, fechas, quién finalizó | Relación | Ambas personas | Sí |
| Aceptación de condiciones | Persona, versión del texto, fecha | Cumplimiento | La persona | Sí |
| Evento de auditoría | Persona (identificador, no correo), acción, recurso, resultado y fecha | Trazabilidad | La persona | Sí |
| Registro técnico de intentos | Clave de cuenta normalizada y origen, contadores y ventana. **Contiene dirección de red** | Retardo progresivo | La persona y el origen | Parcial. Retención pendiente |
| Mensaje saliente | Correo de destino, plantilla, estado e intentos | Envío asíncrono | El destinatario | Sí, por correo |
| Registros de la aplicación | Sin datos personales ni secretos | Diagnóstico | — | Verificado por prueba (ENV-07) |
**Exportación y eliminación (G3a):** todo dato se localiza por identificador de persona o por correo. Las operaciones de exportar y eliminar la cuenta con interfaz **quedan fuera del incremento** (D-032), y sus plazos y efectos en G3b (SEG-05).
## 4. Brechas del mapa
- **Retención del registro técnico y de la auditoría:** sin definir. No impide el desarrollo local con datos ficticios. Es condición de G3b.
- **Segundo factor del administrador:** diferido, porque el incremento no incluye administración.
- **Detalles abiertos de ADR-T10** (intervalos del retardo, Argon2id, lista local de contraseñas, duración absoluta de sesión y dos detalles de la opción A): no cambian el control, solo su parametrización.
