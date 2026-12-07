# ADR-T04 — Frontend: Angular 22.x, TypeScript y Node.js 24 LTS
## 1. Identificador y título
**ADR-T04 — Frontend: Angular 22.x con TypeScript y Node.js 24 LTS para desarrollo y construcción.** Primera ronda de ADR tecnológicos de App Fitness 2.0.
## 2. Estado
**Aprobado.**
Este ADR fue **aprobado expresamente por el usuario el 2026-12-06**, en las decisiones y límites documentados en esta versión revisada. Las secciones que se titulan o redactan como «propuesta» describen la decisión aprobada. La aprobación no autoriza por sí misma la implementación.
- **Fecha de preparación:** 2026-12-05.
- **Revisión:** ajustes de la revisión del usuario incorporados el 2026-12-05 (el estado en ese momento era Propuesto).
- **Aprobación:** aprobado expresamente por el usuario. **Fecha efectiva: 2026-12-06.** Estado final: **Aprobado**.
- **Condiciones y precisiones aprobadas:**
  - La versión menor y el parche de Angular, la versión compatible de TypeScript, Angular Material y CDK y el gestor de paquetes del frontend **se concretarán al preparar la implementación**.
  - Node.js v24.23.0 y npm v11.21.3 están instalados en el entorno actual. nvm conserva Node 22 como alias predeterminado y se seleccionará Node 24 al trabajar en este proyecto.
  - La dirección Angular Material, CDK y tema propio **sigue siendo contexto para ADR-T05**, no una aprobación anticipada de ese ADR. Tailwind permanece opcional.
  - Las decisiones aprobadas no autorizan por sí mismas la implementación.
- **Fase:** ARCHITECTURE DESIGN.
- **Documentos de apoyo:** `comparacion-tecnologica-incremento-1.md` (§4 y §5), `decisiones-producto.md` (D-031, D-032) y `requisitos-arquitectonicos.md`.
## 3. Contexto y problema
D-031 aprueba una aplicación web responsive como cliente del MVP (PR-08), mobile-first para alumnos y desktop-first para profesores y administradores, separada del backend y comunicada solo mediante contratos API (PR-06, PR-07). La separación debe permitir aplicaciones Android o iOS futuras con la misma API, sin duplicar reglas de negocio (RA-COM-04, RA-COM-05).
Falta elegir el marco del frontend, el lenguaje y el entorno de construcción. Tu experiencia es con Angular. Los formularios extensos de planificación son una necesidad central del producto.
**Estado del entorno (verificado el 2026-12-05, sin instalar ni actualizar nada):**
- Node.js **v24.23.0** y npm **v11.21.3**, administrados con nvm.
- La versión instalada **satisface** el requisito de Node 24 de Angular 22 (`^24.15.0`; Angular 22 exige `^22.22.3`, `^24.15.0` o `>=26`).
- Observación de entorno: el alias por defecto de nvm sigue apuntando a la línea 22, de modo que una terminal sin seleccionar versión no usa Node 24. Hay que seleccionar Node 24 al trabajar. Es una comprobación de entorno, no una actualización pendiente.
- Memoria y rendimiento de compilación en el MacBook son **aspectos por verificar** durante la preparación del entorno. No están comprobados.

## 4. Decisión propuesta
1. **Marco:** Angular 22.x. La versión menor y el parche se eligen al iniciar la implementación, con la última estable y compatible con soporte vigente.
2. **Lenguaje:** TypeScript en la versión compatible con Angular. El compilador 22.3.0 declara TypeScript `>=6.0 <6.1`. La versión exacta se fija al iniciar.
3. **Entorno de desarrollo y construcción:** Node.js **24 LTS**, con versión `^24.15.0` o posterior de esa línea para cumplir Angular 22. El entorno dispone de Node v24.23.0 y npm v11.21.3 (nvm), que cumplen el requisito. Node se usa solo para desarrollo y construcción. En ejecución se sirven archivos estáticos.
4. **Estilo de aplicación:** aplicación web en el navegador, sin renderizado en servidor en el Incremento 1. La aplicación solo se usa con sesión iniciada, no necesita posicionamiento en buscadores, y el renderizado en servidor añadiría un componente de servidor que PR-06 y PR-15 no requieren. Si más adelante hiciera falta, se reevalúa.
5. **Comunicación:** solo mediante la API del backend (PR-06, PR-07). Ninguna regla de negocio ni de autorización reside solo en el cliente (RA-COM-04). El frontend no es una frontera de seguridad (PR-03).
6. **Responsive y por perfil (PR-08):** diseño mobile-first para el alumno y desktop-first para profesor y administrador, en una única aplicación y con las mismas cuentas (D-018).
7. **Aplicaciones móviles futuras:** reutilizan la misma API. Esta decisión no selecciona la tecnología móvil. Las opciones se evaluarán cuando corresponda.
8. **Compatibilidad de navegadores:** últimas dos versiones mayores de los navegadores principales de escritorio y móvil (D-032 PR-22, valor provisional).
9. **Accesibilidad:** objetivo WCAG 2.1 AA en los flujos del incremento (D-032 PR-22, RA-USA-05). Se comprueba con pruebas automatizadas y revisión manual cuando se autorice implementar.
### Dirección visual acordada (dependencia conceptual con ADR-T05)
Esta sección **no crea ni aprueba ADR-T05**. Registra la dirección acordada como condición de contexto.
- **Angular Material** como base de componentes estándar.
- **Angular CDK** para comportamientos y utilidades complementarias.
- **Tema visual propio** para identidad, colores, tipografía, radios, densidad y adaptación responsive.
- **Tailwind CSS** queda como **herramienta opcional**, no como dependencia obligatoria desde el comienzo.
- **No se incorporan** PrimeNG, MUI, Bootstrap, Spartan ni Angular Aria como dependencias adicionales.
- **No se construye** una biblioteca de componentes propia completa antes de identificar necesidades reales.
- Los **componentes propios** se justifican por necesidades funcionales concretas. El **registro de series de entrenamiento** es un candidato claro: requiere interacciones táctiles, estados de guardado y controles específicos que ninguna biblioteca resuelve.
- No se crean prototipos, pantallas ni componentes.
**Compatibilidad verificada el 2026-12-05:** Angular Material y CDK 22.3.2 requieren Angular `^22.0.0` o `^23.0.0`. Tailwind 4 está admitido por el compilador de Angular.
**Efecto sobre la comparación:** esta dirección sustituye la recomendación de §5.6 de la comparación, que incluía Tailwind como parte fija. Esa comparación se actualizó con una nota.
### Qué no decide este ADR
Sistema de diseño y CSS (ADR-T05), contrato API (ADR-T06), entorno local, HTTPS y proxy de desarrollo (ADR-T07), herramientas de pruebas (ADR-T09), política de versiones (ADR-T12). Tampoco decide el **gestor de paquetes del frontend** (npm u otro): queda pendiente y corresponde a una **decisión complementaria sobre herramientas de construcción del frontend**, distinta de ADR-T12 (que trata la política de versiones). Esa decisión no está preparada ni numerada. Hoy hay npm 11.21.3 instalado, lo que no equivale a elegirlo.
## 5. Alternativas consideradas
| Alternativa | Motivo para no elegirla |
|---|---|
| React 19 con TypeScript | Ecosistema mayor y camino a React Native. Pierdes tu experiencia en Angular. Hay que elegir enrutamiento, formularios y estado. Es la alternativa viable |
| Vue o Svelte | Sin experiencia declarada ni ventaja concreta para este incremento |
| Angular 21 | Sigue con soporte (hasta 2027-06-30). Angular 22 ofrece soporte más largo (hasta 2028-06-30) |
| Node.js 26 LTS | Admitido por Angular 22. Es LTS desde 2026-10-28 y recién entra en esa fase. Node 24 LTS es más veterano |
| Node.js 22 | Angular 22 exige una versión `^22.22.3` de esa línea y su soporte termina el 2027-04-30. La línea 24 tiene soporte más largo |
| Renderizado en servidor | No aporta valor en una aplicación con sesión. Añade componente de servidor |
| Aplicación nativa desde el inicio | Fuera del alcance (D-018, PR-08) |
## 6. Ventajas y desventajas
| Ventajas | Desventajas |
|---|---|
| Aprovecha tu experiencia con Angular | Una versión mayor cada seis meses obliga a actualizar con frecuencia |
| Marco completo con formularios reactivos, enrutamiento e inyección de dependencias, adecuado para formularios extensos | Más ceremonia que otras opciones |
| Compilador oficial con soporte de Tailwind, Vitest y service worker | Requiere seleccionar Node 24 en cada sesión de trabajo mientras el alias por defecto de nvm apunte a otra línea |
| Angular Material y CDK siguen las versiones de Angular | Angular Material no cubre gráficos, calendario de programación ni rejilla avanzada (se resuelve más adelante) |
| Separación limpia con el backend por API | Dos artefactos que construir y desplegar (PR-06) |
## 7. Consecuencias
**Positivas:** menor costo de aprendizaje, estructura uniforme y buen soporte de formularios. Una API única sirve a web y a clientes móviles futuros. La dirección visual limita las dependencias y el número de bibliotecas.
**Negativas:** hay que mantener actualizaciones frecuentes de Angular y de Angular Material. Un tema visual propio sobre Angular Material exige trabajo de diseño para evitar el aspecto genérico. Cambiar de marco más adelante implicaría reescribir la interfaz, limitado por la API aislada.
## 8. Impacto en seguridad, privacidad y aislamiento multi-tenant
- El frontend no es frontera de seguridad. El backend valida rol, contexto y permisos en cada operación (PR-03, PR-11).
- El contexto activo lo declara el cliente y el servidor lo verifica. Cambiar de contexto no pide volver a autenticar.
- **Sesión y protección contra solicitudes entre sitios:** con sesiones en cookie (PR-10), el frontend debe coordinarse con el backend (cookies y token anti-CSRF). El detalle se decide en ADR-T10 y ADR-T07.
- **Contenido de terceros:** solo orígenes aprobados (RA-SEG-15).
- Angular protege contra inyección de contenido por defecto. Hay que evitar desactivar esas protecciones.
- **Datos personales:** el frontend no guarda credenciales ni datos sensibles en almacenamiento persistente del navegador (lección V3 del sistema de muestra).
- **Dependencias de npm:** superficie de ataque de la cadena de suministro. Requiere bloqueo de versiones, revisión de dependencias y un escáner ejecutado localmente.
- Solo datos ficticios en demostraciones.
## 9. Impacto en mantenimiento y actualizaciones
Datos verificados el 2026-12-05:

| Elemento | Ciclo de soporte |
|---|---|
| Angular 22 (22.3.2) | Fin de vida 2028-06-30 |
| Angular 21 (21.2.27) | Fin de vida 2027-06-30 |
| Node.js 24 LTS | Hasta 2028-04-30 |
| Node.js 26 LTS | Hasta 2029-04-30 |
| Node.js 22 | Hasta 2027-04-30 |

Angular publica una versión mayor cada seis meses. Cada una recibe soporte unos 18 meses. Hay que planificar una actualización mayor al año, como mínimo, con la herramienta de actualización oficial. Angular Material y CDK se actualizan junto con Angular. La política exacta se decide en ADR-T12.
## 10. Impacto en el desarrollo local desde el MacBook
- Node v24.23.0 y npm v11.21.3 ya están instalados con nvm y cumplen el requisito de Angular 22. Hay que seleccionar Node 24 al trabajar, porque el alias por defecto de nvm apunta a otra línea. No se ejecuta ninguna instalación ni actualización.
- El servidor de desarrollo de Angular se ejecuta como proceso aparte, normalmente en otro puerto. Eso implica coordinar el origen, las cookies y CSRF con el backend (ADR-T07, ADR-T10).
- Para probar desde otros dispositivos de la red local hay que exponer el servidor de desarrollo y resolver HTTPS local (ADR-T07). Una cookie de sesión marcada como segura no funciona por HTTP desde otra dirección de red.
- **Por verificar:** el consumo de memoria y el rendimiento de compilación de Angular en el MacBook no están comprobados. Se miden durante la preparación del entorno, cuando se autorice implementar.
## 11. Compatibilidad con requisitos y decisiones
| Referencia | Compatibilidad |
|---|---|
| D-031 PR-06, PR-07 (frontend separado, API) | Cumple |
| D-031 PR-08 (web responsive, mobile-first y desktop-first) | Cumple |
| D-031 PR-03 (el frontend no es frontera de seguridad) | Cumple |
| D-018 (web responsive, evolución nativa) | Cumple |
| D-032 PR-22 (idioma, accesibilidad, navegadores, dispositivo de referencia) | Cumple como valores provisionales |
| D-032 PR-23 (alcance del Incremento 1) | Cubre registro, acceso, contexto, invitaciones y vinculaciones |
| RA-COM-01 a RA-COM-05, RA-USA-04, RA-USA-05, RA-GLO-03 (textos externalizados) | Compatibles |
No contradice D-001 a D-032.
## 12. Riesgos y mitigaciones
| Riesgo | Mitigación |
|---|---|
| Trabajar por error con una versión de Node que no cumple Angular 22 (alias por defecto de nvm en otra línea) | Seleccionar Node 24 al trabajar y comprobar la versión al iniciar el entorno. Fijar la versión requerida en la documentación del proyecto |
| Memoria y rendimiento de compilación en el MacBook sin comprobar | Verificar durante la preparación del entorno. Ajustar el entorno si hace falta |
| Actualizaciones frecuentes de Angular y de sus bibliotecas | Política de versiones (ADR-T12). Actualizar al menos una vez al año |
| Aspecto genérico de Angular Material | Tema propio. Diseño visual desde el inicio. Evaluación breve cuando se autorice implementar |
| Material no cubre gráficos, calendario ni tablas avanzadas | Se decide al llegar a esas pantallas (Incremento 2 en adelante). No se añaden dependencias antes |
| Accesibilidad solo verificable en parte con herramientas automáticas | Revisión manual de teclado y lector de pantalla (WCAG 2.1 AA) |
| Cookies y CSRF entre procesos en desarrollo | Resolver en ADR-T07 y ADR-T10 |
| Cadena de suministro de npm | Bloqueo de versiones y escáner de dependencias |
| Versiones de TypeScript restringidas por Angular (`>=6.0 <6.1`) | Confirmar al iniciar |
## 13. Versiones pendientes de confirmar
- **Versión menor y parche de Angular 22.x:** pendiente. Se elige al iniciar la implementación, con la última estable y compatible.
- **Versión de TypeScript:** debe cumplir el requisito de Angular. Verificado en el compilador 22.3.0: `>=6.0 <6.1`.
- **Node.js y npm:** v24.23.0 y v11.21.3 instalados y verificados el 2026-12-05. Cumplen el mínimo `^24.15.0` de Angular 22.
- **Versiones de Angular Material y CDK:** 22.3.2 en la fecha de consulta, a confirmar al iniciar.
- Tailwind 4, solo si se adopta: 4.3.5 en la fecha de consulta.
- **Gestor de paquetes del frontend:** pendiente. Corresponde a la decisión complementaria sobre herramientas de construcción del frontend, no a ADR-T12.
- **No verificado:** el comportamiento de funciones concretas de Angular 22 (estilo de componentes, formularios). Se confirmará con la documentación de la versión exacta.
## 14. Dependencias con otros ADR
| ADR | Relación |
|---|---|
| ADR-T01 (backend) | La API y la sesión conectan ambos |
| ADR-T05 (CSS, componentes y sistema de diseño) | Depende de este ADR. La dirección visual de §4 es contexto, no decisión |
| ADR-T06 (contrato API) | Depende de este ADR y de ADR-T01. Define cómo el frontend consume la API |
| ADR-T07 (entorno local) | Servidor de desarrollo, proxy, HTTPS local, acceso desde la red |
| ADR-T09 (pruebas) | Pruebas de frontend, flujos completos y accesibilidad |
| ADR-T10 (identidad) | Sesión, cookies y protección CSRF desde el cliente |
| ADR-T12 (versiones) | Cadencia de actualización (política de versiones, no herramientas de construcción) |
| Decisión complementaria: herramientas de construcción del frontend | Gestor de paquetes y herramientas de construcción. No preparada ni numerada. Depende de este ADR |
## 15. Criterios que deben verificarse antes de implementar
- [x] El usuario aprueba expresamente este ADR (D-032, PR-24, condición 2). Aprobado el 2026-12-06.
- [ ] Se confirma que se usa Node 24 (v24.23.0 o posterior de la línea que cumpla `^24.15.0`) y no otra línea instalada.
- [ ] Se verifican el consumo de memoria y el rendimiento de compilación en el MacBook.
- [ ] Se confirma la versión de Angular 22.x, su TypeScript y la de Angular Material y CDK.
- [ ] Se aprueba ADR-T05 antes de adoptar un sistema de diseño.
- [ ] Se acuerda cómo se prueban cookies, CSRF y HTTPS local desde otros dispositivos.
- [ ] Se define el plan de accesibilidad: pruebas automatizadas y revisión manual.
- [ ] Se acuerda el gestor de paquetes mediante la decisión complementaria sobre herramientas de construcción del frontend, y la política de bloqueo de dependencias.
- [ ] G3a verificado para el entorno local con datos ficticios. G3b sigue abierto.
