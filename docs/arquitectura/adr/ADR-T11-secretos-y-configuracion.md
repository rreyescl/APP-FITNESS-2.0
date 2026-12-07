# ADR-T11 — Gestión de secretos y configuración
## 1. Estado
**Aprobado.**
Este ADR fue **aprobado expresamente por el usuario el 2026-12-06**. Las secciones que se titulan o redactan como «propuesta» o «recomendación» describen la decisión aprobada. Lo que el ADR declara abierto, las verificaciones técnicas y las selecciones de detalle **siguen pendientes**. La aprobación no autoriza por sí misma la implementación. **No elige proveedor cloud ni gestor de secretos.**
- **Fecha de preparación:** 2026-12-06.
- **Aprobación:** aprobado expresamente por el usuario. **Fecha efectiva: 2026-12-06.** Estado final: **Aprobado**.
- **Ajustes y precisiones aprobados:**
  - Se aprueba tal como estaba propuesto: variables de entorno desde un archivo local no versionado con plantilla ficticia, configuración por perfiles, arranque que falla ante secretos faltantes u opciones inseguras fuera de local, registros sin secretos y frontend sin secretos.
  - **Siguen pendientes:** herramienta de escaneo de secretos, clave de huellas de tokens si ADR-T10 la adopta, cómo se carga el archivo local y los archivos montados, convenciones de nombres, diagnóstico del marco por perfil, y la política de rotación y el mecanismo de producción (G3b). No se elige proveedor.
- **Fase:** ARCHITECTURE DESIGN.
- **Restricciones aprobadas:** D-031 (PR-13, PR-15, PR-16), D-032, RA-SEG-09, RA-AUD-02, RA-PRI-08, ADR-T01, T02, T03, T04 y T10; ADR-T07 y T08 (aprobados el 2026-12-06).
## 2. Problema
Los secretos (credenciales de base de datos, claves y credenciales de correo) no pueden estar en el código ni en el repositorio. Cada entorno necesita configuración propia, las credenciales y los datos sensibles no deben aparecer en los registros, y hay que dejar preparado un mecanismo seguro para producción sin elegir proveedor. El repositorio contiene hoy `legacy/` con datos reales: no debe confundirse nunca con configuración del producto.
## 3. Recomendación
1. **Inventario del Incremento 1.** Contraseña de la cuenta de la aplicación y de la cuenta de migraciones de PostgreSQL (T03). Credenciales de correo, que en local no existen porque la captura no las exige (T08). Una clave para las huellas de tokens, **solo si ADR-T10 adopta huellas con clave** (hoy es un detalle abierto). La clave privada de la autoridad de certificación local de desarrollo (T07). El resto de la configuración (puertos, URL base, vigencias) **no es secreta** y se versiona.
2. **Desarrollo local.** Variables de entorno, tomadas de un **archivo local no versionado** que carga el entorno (por ejemplo, el de Compose o el de arranque del backend). En el repositorio solo hay una **plantilla con valores de ejemplo ficticios**. Los secretos locales se **generan por equipo**, no se comparten y no reutilizan valores de producción.
3. **Configuración por entorno.** Valores base sin secretos en archivos de configuración versionados. Perfiles: `local`, `demo`, `test` y, en el futuro, producción. Las variables de entorno tienen prioridad. Los perfiles no locales no heredan valores de los locales.
4. **Falla al arrancar.** La aplicación comprueba al iniciar que existen los secretos obligatorios, que no son los valores de la plantilla y que las opciones inseguras de local (cookie sin marca de segura, ADR-T07; captura de correo, ADR-T08) **no están activas fuera de local**. Si algo falla, no arranca.
5. **Protección en registros.** Nunca se registran contraseñas, tokens, claves, cabeceras de sesión ni cuerpos de solicitud con credenciales. Los puntos de diagnóstico del marco (por ejemplo, la exposición de configuración o del entorno) quedan desactivados o limitados, y no muestran valores (a verificar al configurar). Los registros son estructurados y llevan un identificador de correlación. Una prueba comprueba la ausencia de secretos en los registros (ADR-T09).
6. **Repositorio.** Reglas de exclusión para archivos de entorno, claves y certificados locales. Escaneo de secretos antes de integrar, ejecutado de forma local. La herramienta se elige al implementar. **No se ejecutan operaciones Git en esta fase.**
7. **El frontend no tiene secretos.** El paquete que recibe el navegador es público. Su configuración solo contiene valores públicos (por ejemplo, una ruta relativa a la API).
8. **Preparación para producción (G3b).** La aplicación recibe sus secretos **solo como variables de entorno o archivos montados**, sin acoplarse a ninguna biblioteca de un gestor concreto. Así cualquier mecanismo que elija G3b puede inyectarlos. Principios: cuentas con privilegios mínimos, separación estricta entre entornos, rotación posible sin cambiar código y registro de quién accede. El proveedor y el mecanismo se deciden en G3b.
## 4. Alternativas viables
| Alternativa | Motivo |
|---|---|
| Solo variables de entorno definidas a mano en la terminal | Simple, pero propensa a errores y poco repetible |
| Archivo local no versionado más variables (recomendada) | Equilibrio de simplicidad y repetibilidad |
| Gestor de claves del sistema operativo o herramientas de carga por directorio | Viable, depende de cada equipo. Puede añadirse sin cambiar el diseño |
| Secretos cifrados dentro del repositorio | Viable, pero exige gestionar las claves de descifrado. Excesivo para el MVP |
| Servidor local de gestión de secretos | Excesivo para un entorno local de un equipo pequeño |
| Gestor de secretos de un proveedor cloud desde ya | Requiere elegir proveedor, contra G3b |
| Valores por defecto en el código | **Rechazada**: contradice RA-SEG-09 y PR-13 |
## 5. Consecuencias
**Positivas:** ningún secreto en el repositorio, entornos separados y cambio de mecanismo en producción sin tocar el código. Los errores de configuración se detectan al arrancar.
**Negativas:** cada equipo debe preparar su archivo local. Las validaciones de arranque hay que mantenerlas y probarlas.
## 6. Riesgos y mitigaciones
| Riesgo | Mitigación |
|---|---|
| Un secreto o una clave de la autoridad local llega al repositorio | Exclusiones, plantilla ficticia y escaneo local |
| Un valor local se reutiliza en otro entorno | Generación por equipo y validación de arranque |
| Un secreto aparece en los registros | Reglas de registro, diagnóstico limitado y prueba específica |
| Opciones inseguras activas fuera de local | Validación de arranque que se niega a iniciar |
| Confundir `legacy/` y sus datos reales con configuración | `legacy/` queda fuera del repositorio del producto. No se usa como fuente |
| Acoplarse a un gestor concreto de secretos | La aplicación solo lee variables y archivos |
| Credenciales de base de datos con demasiado privilegio | Cuentas separadas de aplicación y de migraciones (T03) |
## 7. Pendientes y verificaciones
- Herramienta de escaneo de secretos y cómo se integra antes de confirmar cambios (cuando se autoricen operaciones Git).
- Si ADR-T10 usa huellas con clave: nombre, generación y rotación de esa clave.
- Cómo carga cada herramienta el archivo local y si Spring Boot ofrece una forma específica de leer archivos montados (a verificar).
- Política de rotación y mecanismo de producción: G3b. **No se elige proveedor ni gestor.**
- Convenciones de nombres de variables y de perfiles.
- Verificar qué diagnóstico del marco debe quedar limitado en cada perfil.
## 8. Dependencias
| ADR | Relación |
|---|---|
| ADR-T03 | Cuentas de aplicación y de migraciones |
| ADR-T07 | Perfiles, clave de la autoridad local y opciones locales |
| ADR-T08 | Credenciales de correo y protección contra envío real |
| ADR-T09 | Pruebas de registros sin secretos y escaneo local |
| ADR-T10 | Posible clave de huellas de tokens |
| ADR-T04 | El frontend no recibe secretos |
