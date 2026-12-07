# ADR-T07 — Entorno y ejecución local
## 1. Estado
**Aprobado.**
Este ADR fue **aprobado expresamente por el usuario el 2026-12-06**. Las secciones que se titulan o redactan como «propuesta» o «recomendación» describen la decisión aprobada. Lo que el ADR declara abierto, las verificaciones técnicas y las selecciones de detalle **siguen pendientes**. La aprobación no autoriza por sí misma la implementación.
- **Fecha de preparación:** 2026-12-06.
- **Aprobación:** aprobado expresamente por el usuario. **Fecha efectiva: 2026-12-06.** Estado final: **Aprobado**.
- **Ajustes y precisiones aprobados:**
  - **Ajuste:** HTTP con cookies no seguras queda permitido exclusivamente para el desarrollo en el propio MacBook, con datos ficticios. Cualquier acceso desde otros dispositivos de la red local debe usar HTTPS y cookies seguras. No se permite el perfil HTTP inseguro para otros dispositivos.
  - El proxy local y la autoridad de certificación de desarrollo se mantienen como propuesta aprobada.
  - **Siguen pendientes:** producto de proxy inverso y herramienta de la autoridad local, comprobar que el servicio de contenedores arranca y la licencia de Docker Desktop, confianza en la autoridad en cada dispositivo, nombres de perfiles y puertos y exposición de la interfaz de correo.
- **Fase:** ARCHITECTURE DESIGN.
- **Restricciones aprobadas:** D-031 (PR-15, PR-16 y requisitos de desarrollo local), D-032 (PR-22, PR-23), ADR-T01, T02, T03, T04, T05, T06 y T10.
## 2. Problema
Hay que ejecutar y demostrar el Incremento 1 en el MacBook con el frontend, el backend y la base de datos como servicios independientes. Otros dispositivos de la misma red local deben poder acceder. Solo hay datos ficticios y nada se expone a Internet. Docker Compose es el enfoque preferente a evaluar, no una decisión irrevocable. No se exige infraestructura de producción.
Problema técnico central, ya anunciado en T06 y T10: la cookie de sesión es segura (solo HTTPS) y la API se sirve desde el mismo origen que la aplicación (sin CORS). Desde un teléfono por HTTP en la red local esa cookie no funcionaría.
**Estado del entorno (verificado el 2026-12-06, sin instalar nada):** MacBook con procesador ARM y 24 GB de memoria. Docker Desktop y su línea de comandos (versión 29.2.1) están presentes. El estado del servicio de contenedores no se comprobó. No están instalados Java, Maven, Gradle, una herramienta de certificados locales ni un proxy inverso. Node 24.23.0 y npm 11.21.3 están instalados con nvm, cuyo alias por defecto sigue en Node 22.
## 3. Recomendación
1. **Dos modos de ejecución, con los mismos servicios:**
   - **Desarrollo (mixto):** PostgreSQL 18 y la captura de correo (ADR-T08) en contenedores con Docker Compose. El backend y el servidor de desarrollo de Angular se ejecutan como procesos del sistema, para recarga rápida y depuración.
   - **Demostración (completo):** todos los servicios (proxy, frontend construido, backend, base de datos, captura de correo) en Compose, con un solo comando. Los datos de demostración se cargan aparte (ADR-T03).
2. **Un único origen.** Un proxy inverso local expone un solo origen: `/` al frontend y `/api` al backend. En desarrollo, el servidor de Angular reenvía `/api` al backend. Es lo que T06 y T10 necesitan para cookies y CSRF sin CORS. **El producto del proxy no se elige aquí:** se decide al implementar, con el criterio de certificados locales simples y configuración legible.
3. **Dos formas de acceso, con una regla estricta.** (a) **HTTP con cookies no seguras: permitido exclusivamente para el desarrollo en el propio MacBook, con datos ficticios.** Ese perfil escucha solo en el propio equipo. (b) **HTTPS con cookies seguras: obligatorio para cualquier acceso desde otros dispositivos de la red local** y para las demostraciones. Los certificados provienen de una **autoridad de certificación local de desarrollo**, de modo que el navegador del MacBook y los dispositivos de demostración que la acepten los confían. El certificado cubre `localhost` y el nombre local del MacBook (no una dirección IP, que cambia). La clave privada de esa autoridad **nunca entra al repositorio** (ADR-T11). La herramienta para generarla se elige al implementar.
4. **Otros dispositivos de la red local.** Solo con HTTPS y cookies seguras: se instala la autoridad local de desarrollo en el dispositivo de demostración (proceso manual, a verificar en cada sistema). **No existe un perfil HTTP inseguro para el acceso desde otros dispositivos.** Un dispositivo que no pueda confiar en esa autoridad no se usa para demostraciones. La aplicación **se niega a arrancar** con cookies no seguras si el perfil no es el local de desarrollo o si escucha en una interfaz distinta del propio equipo.
5. **Exposición de red.** Solo el puerto del proxy escucha en la red local. PostgreSQL, el backend, el servidor de desarrollo y la interfaz de captura de correo escuchan solo en el equipo, salvo una exposición deliberada de la interfaz de correo para demostrar los mensajes. Sin túneles, sin redirección de puertos y sin acceso desde Internet. Se usa una red de confianza.
6. **Motor de contenedores.** Se requiere compatibilidad con Compose y con las pruebas de ADR-T09. Docker Desktop ya está presente. **Sus condiciones de licencia dependen del uso (a verificar).** Los archivos de Compose no deben depender de un motor concreto, de modo que sustituirlo (por ejemplo, por otra herramienta compatible) no obligue a rehacerlos.
7. **Datos.** Solo ficticios (RA-PRI-08). La base local se puede reiniciar y recargar. Los correos usan dominios reservados para pruebas.
8. **No se crea ningún archivo de Compose, Dockerfile ni script en esta fase.**
## 4. Alternativas viables
| Alternativa | Motivo |
|---|---|
| Todo como procesos del sistema, con PostgreSQL instalado en el MacBook | Rápido, pero no reproducible entre equipos y difícil de resetear. Es la alternativa viable si Docker diera problemas |
| Todo en Compose también durante el desarrollo | Reproducible, pero la recarga y la depuración son más lentas |
| Entornos de desarrollo en contenedor | Entorno idéntico, pero más complejidad que este alcance justifica |
| Clúster local de contenedores (Kubernetes local) | Excesivo para un monolito y tres servicios |
| HTTP también para otros dispositivos | **Rechazada** por decisión aprobada: el acceso desde otros dispositivos exige HTTPS y cookies seguras |
| Túneles hacia Internet para probar en teléfonos | Contradice «sin acceso desde Internet» |
| Certificado autofirmado distinto por dispositivo | Advertencias constantes y mala experiencia |
## 5. Consecuencias
**Positivas:** un entorno reproducible con un comando para demostraciones, desarrollo ágil y la misma forma de servir la aplicación en todas partes (un origen, HTTPS). La cookie segura se prueba de verdad.
**Negativas:** hay que instalar una autoridad de certificación local y confiar en ella en los dispositivos de demostración. Hay dos modos que documentar. Docker consume memoria.
## 6. Riesgos y mitigaciones
| Riesgo | Mitigación |
|---|---|
| La confianza en la autoridad local es engorrosa en algunos teléfonos | Documentar el procedimiento por sistema. No hay perfil HTTP de recurso: ese dispositivo no se usa |
| El perfil HTTP de desarrollo queda activo fuera del propio MacBook o accesible desde la red | La aplicación rechaza arrancar con cookies no seguras fuera del perfil local o si escucha fuera del propio equipo (ADR-T11) |
| Exposición accidental de PostgreSQL o del correo en la red | Escucha solo en el equipo por defecto. Revisión de puertos al preparar el entorno |
| La clave de la autoridad local se filtra o se sube al repositorio | Fuera del repositorio. Reglas de ignorado y escaneo (ADR-T11) |
| La dirección IP del MacBook cambia | Certificado y acceso por nombre local |
| Condiciones de licencia de Docker Desktop | Verificar el uso. Mantener Compose independiente del motor |
| Consumo de memoria | Medir durante la preparación del entorno. Hay 24 GB disponibles |
| Cortafuegos del sistema operativo bloquea conexiones | Revisar la configuración al preparar el entorno |
## 7. Pendientes y verificaciones
- Producto de proxy inverso y herramienta de la autoridad local: se eligen al implementar.
- Comprobar que el servicio de contenedores arranca y qué motor se usa. Verificar la licencia de Docker Desktop.
- Cómo se confía en la autoridad local en cada dispositivo de demostración.
- Cómo se garantiza que el perfil HTTP de desarrollo escuche solo en el propio equipo.
- Nombres de los perfiles y puertos. Cómo se recargan los datos ficticios.
- Si la interfaz de captura de correo se expone en la red local.
- Selección de Node 24 al trabajar (nvm conserva Node 22 como alias).
- Herramientas de construcción (Maven y npm): ver decisiones complementarias en `plan-trabajo.md`.
## 8. Dependencias
| ADR | Relación |
|---|---|
| ADR-T04, T06, T10 | Origen único, cookie segura, CSRF y proxy de desarrollo |
| ADR-T02, T03 | Cómo se ejecuta PostgreSQL y se aplican las migraciones |
| ADR-T08 | Captura de correo en el entorno |
| ADR-T09 | Motor de contenedores para pruebas de integración |
| ADR-T11 | Perfiles, claves y credenciales por entorno |
