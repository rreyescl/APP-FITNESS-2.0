# Comparación tecnológica para el Incremento 1 — App Fitness 2.0
> Fase: ARCHITECTURE DESIGN. **Documento de comparación.** Las decisiones de los once ADR T01 a T11, excepto T12, están **aprobadas desde el 2026-12-06** (índice vigente: `adr/README.md`). El resto de recomendaciones de este documento **no está aprobado**. No autoriza programar.
> Las «recomendaciones» son propuestas para tu revisión, salvo las que coinciden con los once ADR aprobados el 2026-12-06. Una tecnología solo queda seleccionada cuando apruebes expresamente el ADR correspondiente (gobernanza §8 y §10).
> Restricciones de entrada: D-031 (PR-01 a PR-19) y D-032 (PR-20 a PR-24). No se reabren. Se usan como criterios de compatibilidad.
## ADR aprobados el 2026-12-06 (tres rondas)
El usuario aprobó expresamente los once ADR siguientes con fecha 2026-12-06 (`adr/README.md`). Los ADR aprobados prevalecen sobre las recomendaciones de este documento.
| ADR | Decisión aprobada | Estado |
|---|---|---|
| ADR-T01 | Java 25 LTS + Spring Boot 4.x | **Aprobado (2026-12-06)** |
| ADR-T02 | PostgreSQL 18.x | **Aprobado (2026-12-06)** |
| ADR-T03 | Acceso a datos y migraciones: JPA/Hibernate con SQL explícito y Flyway | **Aprobado (2026-12-06)** |
| ADR-T04 | Angular 22.x + TypeScript, con Node.js 24 LTS para desarrollo y construcción | **Aprobado (2026-12-06)** |
| ADR-T05 | Sistema visual: Angular Material y CDK con tema propio | **Aprobado (2026-12-06)** |
| ADR-T06 | Contratos API: REST con JSON, errores estándar y OpenAPI | **Aprobado (2026-12-06)** |
| ADR-T07 | Entorno local: Compose mixto, proxy local y HTTPS con autoridad de desarrollo (HTTP solo en el propio MacBook) | **Aprobado (2026-12-06)** |
| ADR-T08 | Correo transaccional: captura local con Mailpit y bandeja de salida | **Aprobado (2026-12-06)** |
| ADR-T09 | Estrategia de pruebas | **Aprobado (2026-12-06)** |
| ADR-T10 | Identidad y sesiones: Spring Security con sesiones en servidor | **Aprobado (2026-12-06)** |
| ADR-T11 | Gestión de secretos y configuración | **Aprobado (2026-12-06)** |
**Decisiones complementarias aprobadas** (no asignadas a ADR-T12): Maven 3.x con Maven Wrapper, npm 11.x y Node.js 24 LTS fijado (`plan-trabajo.md` §11.1). ADR-T12 no está preparado.
Siguen pendientes dentro de lo aprobado: la distribución OpenJDK, las versiones menores y parches, y los detalles que cada ADR declara abiertos (ver `adr/README.md`). Las herramientas de construcción son decisiones complementarias aprobadas (Maven 3.x con Maven Wrapper, npm 11.x y Node.js 24 LTS fijado; `plan-trabajo.md` §11.1).
Dirección visual aprobada en ADR-T05 (2026-12-06): Angular Material y Angular CDK con un tema propio. Tailwind CSS es opcional y no es una dependencia obligatoria desde el comienzo. No se incorporan PrimeNG, MUI, Bootstrap, Spartan ni Angular Aria. No se construye una biblioteca de componentes propia completa antes de identificar necesidades reales. El registro de series es un candidato claro a componente propio. **§5.6 se alineó con esta dirección al aprobarse ADR-T05 (2026-12-06).**
Entorno verificado: Node.js v24.23.0 y npm v11.21.3, administrados con nvm. nvm mantiene Node 22 como alias predeterminado: hay que seleccionar Node 24 al trabajar en el proyecto. No hay un JDK utilizable instalado; se instalará, cuando se autorice implementar, con la distribución OpenJDK que se elija. No se instala ni se actualiza nada ahora.
## 0. Fuentes y fecha de las versiones
Versiones consultadas el 2026-12-05 en fuentes públicas (endoflife.date, registro npm y GitHub). No se envió ningún dato del proyecto. Lo marcado **(verificado)** salió de esas consultas. Lo marcado **(a verificar)** es conocimiento general que debe comprobarse al aprobar el ADR.
| Componente | Versión actual y ciclo de soporte (verificado) |
|---|---|
| Java | 25 LTS (soporte hasta 2030-09-30). 21 LTS (hasta 2028-09-30). 17 LTS (hasta 2026-09-30). 27 recién publicada, sin LTS |
| Spring Boot | 4.2.0 (publicada el 2026-11-30, soporte OSS hasta 2027-12-31, Java 17 a 27). 4.1.3 (hasta 2027-07-31). 4.0.10 (hasta 2026-12-31). 3.5.16 (soporte OSS terminó el 2026-06-30) |
| Angular | 22.3.2 (publicada el 2026-06-03, fin de vida 2028-06-30). 21.2.27 (hasta 2027-06-30). Exige Node ^22.22.3, ^24.15.0 o >=26, y TypeScript >=6.0 <6.1 (según el paquete de compilación 22.3.0) |
| Node.js (solo herramientas de construcción) | 26 (LTS desde 2026-10-28, hasta 2029-04-30). 24 LTS (hasta 2028-04-30). 22 (hasta 2027-04-30) |
| PostgreSQL | 18.7 (soporte hasta 2030-11-14). 17.12 (hasta 2029-11-08). 19.0 publicada el 2026-11-19 |
| React | 19.3.1 |
| Angular Material y CDK | 22.3.2. Requiere Angular ^22 o ^23 |
| PrimeNG | 22.1.6. Requiere Angular ^22.1 |
| Tailwind CSS | 4.3.5. El paquete de compilación de Angular lo admite (versiones 2, 3 y 4) |
| Bootstrap | 5.3.9 |
| MUI (Material UI) | 9.6.0. Requiere React 17 a 19 |
| Spartan (componentes sin estilo para Angular) | 1.11.2. Requiere Angular >=21 <23 |
| Angular Aria (primitivas accesibles) | 22.3.2. Requiere Angular ^22 o ^23 |
| NG-ZORRO / Taiga UI | 22.2.1 / 5.35.0 |
| Chart.js / Apache ECharts / FullCalendar (envoltorio Angular) | 4.6.2 / 6.1.0 / 7.1.5 (Angular 16 a 22) |
| Playwright / axe-core / Vitest | 1.65.2 / 4.14.1 / 5.1.2 |
| Mailpit | 1.34.1 (publicada el 2026-11-30, con binarios para macOS ARM) |
**Consecuencia para el diseño:** los ciclos de soporte son cortos. Spring Boot da soporte OSS durante unos 13 meses por versión menor, y Angular publica una versión mayor cada seis meses. Cualquier opción exige una política de actualización periódica (ADR-T12).
## 1. Criterios y escala
Los diez criterios de tu solicitud: (1) ventajas y desventajas, (2) aprendizaje y desarrollo, (3) mantenimiento, (4) seguridad, (5) escalabilidad, (6) costos locales y de producción, (7) ejecución y demostración en MacBook, (8) compatibilidad con la arquitectura aprobada, (9) integración con apps Android/iOS por API, (10) riesgos, dependencia y sustitución.
Las valoraciones (Alta, Media, Baja) son mi juicio cualitativo, no medidas. **Contexto asumido:** el usuario tiene experiencia profesional con Java 8, Spring Boot, Angular, bases de datos y nube. No se especifica el tamaño del equipo, así que asumo un equipo pequeño. La experiencia reduce el costo de aprendizaje, pero no se usa como único criterio.
## 2. Backend
### 2.1 Alternativas
| Alternativa | Por qué se incluye |
|---|---|
| **A. Java + Spring Boot** | Experiencia del usuario. Seguridad y sesiones maduras. Encaja con el monolito modular |
| **B. TypeScript + NestJS (Node.js)** | Mismo lenguaje que el frontend. Estructura modular por diseño |
| **C. C# + ASP.NET Core** | Identidad integrada y buenos valores de seguridad por defecto |
| Variante: Kotlin + Spring Boot | Mismo ecosistema que A con otro lenguaje. No se profundiza: añade un lenguaje sin resolver ningún requisito |
| Descartadas | Python (Django o FastAPI) y Go: sin ventaja concreta para este incremento ni experiencia declarada |
### 2.2 Comparación
| Criterio | A. Spring Boot (Java) | B. NestJS (TypeScript) | C. ASP.NET Core |
|---|---|---|---|
| Ventajas | Seguridad madura: contraseñas con algoritmos adaptativos, sesiones en servidor, protección CSRF, autorización por método y regla «denegar todo salvo lo permitido». Ecosistema de pruebas muy amplio. Posibilidad de verificar límites entre módulos | Un solo lenguaje de extremo a extremo. Tipos compartidos con el frontend. Arranque y consumo de memoria menores | Identidad integrada con confirmación de correo, política de contraseñas y retardo de intentos. Rendimiento alto |
| Desventajas | Mayor consumo de memoria y arranque más lento. Cambio grande respecto de Java 8 | Seguridad y autorización dependen más de bibliotecas y convenciones de equipo. Acceso a datos y migraciones menos uniformes | Fuera de la experiencia declarada. Ecosistema distinto del frontend |
| Aprendizaje | **Bajo a medio.** Se conserva Spring. Hay un salto de Java 8 a 25 y de Spring Boot 2 a 4: espacio de nombres `jakarta`, configuración de seguridad con funciones lambda, sin `WebSecurityConfigurerAdapter`, registros (`record`) y otras mejoras que no hace falta adoptar de golpe | Medio. Node y TypeScript son nuevos en el backend | Alto |
| Mantenimiento | Ciclo de soporte OSS corto por versión menor: hay que actualizar cada 6 a 12 meses | Ecosistema muy dinámico, con más rotación de dependencias | Ciclo previsible, ligado a versiones LTS de la plataforma |
| Seguridad | Alta | Media (depende del uso disciplinado de bibliotecas) | Alta |
| Escalabilidad | Alta. Más memoria por instancia | Alta para operaciones de entrada y salida. Menos adecuada para trabajo intensivo de CPU | Alta |
| Costos | Local: sin costo. Producción: más memoria por instancia que B | Local: sin costo. Producción: instancias más pequeñas | Local: sin costo. Producción: comparable a A |
| MacBook | Muy buena (JDK en ARM). Reinicio algo lento, mitigable | Muy buena | Buena |
| Arquitectura aprobada | Cumple PR-01 a PR-14. Spring Modulith o ArchUnit pueden verificar los límites entre módulos (a verificar) | Cumple. Los módulos se verifican con convenciones propias | Cumple |
| Clientes Android/iOS | Neutral: API orientada a recursos y descrita formalmente | Neutral | Neutral |
| Riesgo y sustitución | Bajo. El contrato API permite cambiar el backend sin tocar los clientes | Medio | Medio |
### 2.3 Puntos específicos de la alternativa A (a verificar al decidir)
- **Versión de Java:** 25 LTS es la más reciente con soporte largo. 21 LTS es más veterana (hasta 2028-09). Spring Boot 4.2 admite de Java 17 a 27.
- **Versión de Spring Boot:** 4.2 es la línea vigente, publicada hace pocos días. 4.1.3 está más probada y su soporte llega hasta 2027-07-31. 3.5 ya no tiene soporte OSS. La elección final depende de cuándo empiece la implementación.
- **Contraseñas comprometidas:** Spring Security ofrece una comprobación que consulta un servicio externo con un fragmento del hash (a verificar). Eso envía datos fuera de la aplicación. Habría que autorizarlo expresamente o usar una lista local.
- **Distribución del JDK:** se prefieren distribuciones OpenJDK. Las condiciones de licencia de otras distribuciones se revisan antes de decidir.
### 2.4 Recomendación (aprobada como ADR-T01 el 2026-12-06)
**A. Java LTS + Spring Boot.** Cumple lo aprobado con la menor distancia, y reduce el riesgo de implementar mal la identidad propia (PR-09). El costo es el mayor consumo de memoria y la política de actualizaciones. B es la alternativa válida si priorizas un solo lenguaje. C no se recomienda para este incremento. Quedan pendientes la distribución OpenJDK, la versión menor y el parche de Spring Boot y las herramientas de construcción del backend.
## 3. Acceso a datos y migraciones (parte de las ADR de persistencia)
| Tema | Alternativas | Observación |
|---|---|---|
| Acceso a datos | JPA con Hibernate; SQL tipado (jOOQ); JDBC directo con Spring | JPA es lo más conocido por el usuario. Conviene SQL explícito para consultas de comparación y aislamiento. Una mezcla es razonable |
| Migraciones (PR-18) | Flyway (SQL versionado); Liquibase (cambios declarativos) | Flyway es más simple y cercano a «scripts versionados y revisados». Liquibase ayuda con varios motores, que no es el caso |
## 4. Frontend
### 4.1 Alternativas
| Alternativa | Por qué se incluye |
|---|---|
| **A. Angular 22 + TypeScript** | Experiencia del usuario. Marco completo |
| **B. React 19 + TypeScript (con Vite)** | Mayor ecosistema. Camino natural a React Native |
| Otras (Vue, Svelte) | Se descartan para este incremento: sin experiencia declarada y sin ventaja concreta frente a A y B |
### 4.2 Comparación
| Criterio | A. Angular | B. React |
|---|---|---|
| Ventajas | Marco completo (enrutamiento, formularios reactivos, inyección de dependencias, pruebas). Estructura uniforme. Formularios extensos con buen soporte. Compilador oficial con soporte de Tailwind, Vitest y service worker (verificado en sus dependencias) | Ecosistema de componentes y librerías muy grande. Flexibilidad |
| Desventajas | Versiones mayores cada 6 meses, con actualizaciones frecuentes. Más ceremonia | Hay que elegir enrutamiento, formularios y estado. Menos uniformidad entre proyectos |
| Aprendizaje | **Bajo** (experiencia previa; salto de versión a revisar) | Medio |
| Mantenimiento | Actualizaciones guiadas por herramienta oficial | Ecosistema fragmentado, más decisiones propias |
| Seguridad | Protección contra inyección de contenido por defecto | Comparable con disciplina |
| Escalabilidad | Alta | Alta |
| Costos | Local: sin costo. Producción: solo contenido estático | Igual |
| MacBook | Muy buena | Muy buena |
| Compatibilidad con la arquitectura | Cumple PR-06 a PR-08 | Cumple |
| Apps móviles futuras | Aplicación instalable con service worker (soportada). Envoltorio nativo con Capacitor o similar reutilizando la web (a verificar). Reutiliza la API | React Native comparte lenguaje y lógica, no la interfaz. Misma API |
| Riesgo y sustitución | Medio: cambiar de marco implica reescribir la interfaz. La API aislada lo limita | Medio, igual |
**Recomendación aprobada como ADR-T04 el 2026-12-06: A. Angular.** Aprovecha tu experiencia, y los formularios extensos de planificación son su punto fuerte. B es la alternativa válida si valoras más el ecosistema y un camino a React Native.
**Versión:** Angular 22 (la más reciente con soporte hasta 2028-06-30), con Node 24 LTS como entorno de desarrollo y construcción (aprobado en ADR-T04; Node 26 LTS no fue la opción elegida). Las bibliotecas de interfaz evaluadas ya declaran compatibilidad con Angular 22 (ver §5).
**Pruebas del frontend:** el compilador oficial de Angular 22 admite Vitest (>=4.0.8 o 5) y todavía Karma. Vitest es la opción coherente con las versiones vigentes.
## 5. CSS, componentes y sistema de diseño
### 5.1 Qué es cada cosa
- **Tailwind CSS** (4.3.5) es un framework de utilidades CSS. No trae componentes.
- **Angular CDK** (22.3.2) ofrece comportamientos accesibles sin estilo (superposiciones, foco, listas, arrastrar y soltar, tablas base). **Angular Aria** (22.3.2) ofrece patrones accesibles sin estilo; su madurez está por verificar.
- **Angular Material** (22.3.2) son componentes con estilos, construidos sobre el CDK.
- **PrimeNG** (22.1.6) es una biblioteca de más de 90 componentes con temas.
- **Spartan** (1.11.2) son primitivas sin estilo para Angular más componentes de plantilla que se copian al proyecto, con Tailwind.
- **Bootstrap** (5.3.9) es CSS con componentes genéricos. Solo como referencia.
- **MUI** (9.6.0) es una biblioteca de componentes para **React**, no para Angular.
- Otras para Angular, sin profundizar: **NG-ZORRO** (estilo Ant Design, 22.2.1) y **Taiga UI** (5.35.0).
### 5.2 Licencias y dependencia (verificado)
- **Angular Material, CDK, Aria, Tailwind, Spartan, Bootstrap, MUI núcleo:** licencia MIT.
- **PrimeNG:** la versión comunitaria es MIT. Las versiones con sufijo `-lts` tienen una licencia comercial propia. Su manifiesto declara «ver LICENSE.md» y depende de un administrador de licencias. Hay que fijar que se usa solo la versión comunitaria y vigilar cambios de licencia.
- **MUI X:** la rejilla de datos básica es MIT. La versión Pro tiene licencia no MIT.
### 5.3 Comparación
| Criterio | Angular Material | PrimeNG | Tailwind + base accesible (CDK, Aria, Spartan) | Bootstrap (referencia) | MUI (React) |
|---|---|---|---|---|---|
| 1. Calidad y consistencia visual | Alta. Estilo Material reconocible | Alta. Varios temas | Depende de nuestro diseño. Puede ser muy alta o inconsistente | Media. Aspecto genérico | Alta. Estilo Material |
| 2. Personalización e identidad propia | Media a alta (variables de tema Material 3). Se nota su origen | Alta (temas por variables, modo sin estilo) | **Muy alta**. Control total | Media (variables Sass). Aspecto reconocible | Alta (sistema de temas) |
| 3. Componentes | Formularios, selector de fecha y hora, tabla básica, diálogos, menús, navegación lateral, pasos, hoja inferior móvil, pestañas, árbol (verificado en sus exportaciones). **Sin gráficos, sin calendario de programación, sin rejilla avanzada** | Más de 90, con tabla de datos avanzada y envoltorio de gráficos (a verificar) | Pocos o ninguno propio. Hay que añadir selector de fecha, tabla, diálogo, menú, selección, avisos, gráficos y calendario | Componentes básicos. Lo avanzado exige bibliotecas adicionales | Amplio. Rejilla avanzada y fechas en MUI X, parte de pago |
| 4. Accesibilidad y teclado | **Alta** (CDK, mantenida por el equipo de Angular) | Media a alta (declara cumplimiento). Se verifica con pruebas | Media a alta si se usa base accesible. Baja si todo se hace a mano | Media | Alta a media-alta |
| 5. Mobile-first y responsive | Media. Orientada a escritorio, con hoja inferior y densidad ajustable | Media | **Alta**. Utilidades responsive y control de tamaños táctiles | Alta (rejilla mobile-first) | Media a alta |
| 6. Facilidad con Angular o React | Muy alta | Alta | Alta (Angular admite Tailwind de serie). Spartan, media | Alta | Solo React |
| 7. Compatibilidad con versiones actuales | Sí: Angular 22 y 23 | Sí: Angular 22.1 | Tailwind 4 y Spartan (Angular 21 a 22) sí. Aria: Angular 22 y 23 | CSS agnóstico | Sí: React 17 a 19 |
| 8. Mantenimiento y ecosistema | Alto: sigue las versiones de Angular | Medio a alto: empresa comercial, con ofertas de pago y versiones de soporte con licencia | Tailwind: empresa. Spartan: comunidad más joven (riesgo medio). Aria: nueva | Estable, evolución lenta | Alto: empresa, con parte de pago |
| 9. Curva de aprendizaje y productividad | Alta productividad en formularios y paneles | **Muy alta** en paneles de datos | Menor productividad inicial. Más trabajo propio | Alta | Alta |
| 10. Dependencia y sustitución | Moderada. Se reduce con una capa propia | **Alta** por la cantidad de componentes y la licencia | Baja dependencia de estilos. **Alto costo de mantener componentes propios** | Baja | Alta (ligada a React) |
### 5.4 Cobertura de las necesidades de App Fitness 2.0
| Necesidad | Material | PrimeNG | Tailwind + base accesible |
|---|---|---|---|
| Panel de profesor (escritorio) | Buena: navegación lateral, tablas, diálogos | Muy buena: tablas con filtros y orden | Hay que construir la estructura |
| Alumno mobile-first | Aceptable. Hoja inferior. Se personaliza | Aceptable | **Mejor control** |
| Formularios extensos de planificación | Muy buena (campos, pasos, paneles) | Muy buena | Hay que construir los controles |
| Calendarios y programación | Selector de fechas. Vista de calendario con FullCalendar (7.1.5, Angular 16 a 22) o propia | Igual | Igual |
| Tablas y catálogos | Tabla básica. Rejilla avanzada con CDK o una biblioteca | Muy buena | Biblioteca de tablas o propia |
| Gráficos de progreso | Chart.js (4.6.2) o ECharts (6.1.0), independientes de la biblioteca de interfaz | Envoltorio incluido para Chart.js (a verificar) | Chart.js o ECharts |
| Registro de series, repeticiones, cargas y RPE | **Componente propio** en cualquier opción | **Componente propio** | **Componente propio** |
| Navegación sencilla y accesible | Buena | Buena | Depende de la base accesible |
**Nota sobre el calendario:** D-024 y D-025 descartan agendas por hora y reservas. El «calendario» del producto es una vista de fechas con el orden sugerido de sesiones (D-026), no un planificador horario. Una vista de calendario sencilla puede bastar y se decide con el diseño de la planificación.
**Nota sobre el registro de series:** es la pantalla más importante de la experiencia del alumno y ninguna biblioteca la resuelve. Necesita un componente propio con entradas numéricas táctiles grandes, copia de la serie anterior, selector de RPE y estado visible «guardando, guardado, fallido» (RA-USA-04). Esto favorece una capa propia de diseño sobre cualquier base.
### 5.5 Cómo se resolverían las interfaces (conceptual, sin prototipo)
- **Profesor, escritorio:** estructura con navegación lateral y barra superior. Listas de alumnos y catálogo en tablas con filtros. Editor de planificación con bloques, semanas y sesiones en paneles plegables y formularios reactivos, con arrastrar y soltar (CDK) para ordenar. Gráficos de progreso en la vista de supervisión.
- **Alumno, móvil:** navegación inferior, tarjetas de sesión, una barra persistente «Iniciar entrenamiento» y «Finalizar entrenamiento», y el registro de series como componente propio de pantalla completa. Hojas inferiores para elegir lugar y alternativas.
- **Con Material:** los controles estándar salen de Material y la personalización se hace con variables de tema. Con **PrimeNG:** el tema se define con un preset propio y las tablas salen casi hechas. Con **Tailwind y base accesible:** cada control se construye y se estiliza a mano sobre primitivas accesibles.
### 5.6 Recomendación para CSS, componentes y sistema de diseño (aprobada como ADR-T05 el 2026-12-06)
> **Nota (2026-12-06):** esta sección se alineó con ADR-T05, aprobado el 2026-12-06, que prevalece. Antes recomendaba envoltorios propios para todos los componentes y Tailwind como parte fija. Ambas cosas quedaron sustituidas.
**Dirección aprobada (ADR-T05): Angular Material y Angular CDK con un tema propio definido por tokens de diseño, con componentes compartidos solo cuando aporten valor real y Tailwind CSS opcional.**
1. **Tema propio:** la identidad visual (colores, tipografía, radios, densidad) se define en un único conjunto de tokens que alimenta el tema de Material y los componentes propios.
2. **Angular Material (con el CDK)** para formularios, diálogos, menús, selector de fechas y pasos, por su accesibilidad y por mantenerse en paralelo a Angular. Los componentes de Material se usan directamente.
3. **Componentes compartidos o envoltorios** solo cuando aporten valor real de reutilización, consistencia o mantenimiento. **No hay envoltorios propios obligatorios para todos los componentes de Angular Material.**
4. **Componentes de dominio propios** donde haya una necesidad funcional concreta. El registro de series es el candidato claro.
5. **Tailwind CSS:** opcional y no instalado al inicio. Se incorporaría solo ante una necesidad concreta y con aprobación.
6. **Gráficos, tablas avanzadas y calendario:** se deciden cuando llegue la función que los necesite (a partir del Incremento 2). No se añade ninguna dependencia antes.
**Por qué:** equilibra accesibilidad, productividad y diferenciación con poco código propio. El costo es definir y mantener el tema y los pocos componentes propios que se justifiquen.
**Antecedente (alternativas excluidas por la dirección acordada):** PrimeNG (versión comunitaria) con un preset propio daba más componentes de datos con menos código, a cambio de mayor dependencia y licencia a vigilar. Tailwind con una base sin estilo (Spartan, CDK o Aria) logra la identidad más propia con mucho más trabajo de componentes y de accesibilidad. Bootstrap solo fue referencia. Con React, la equivalente sería MUI o componentes sin estilo con Tailwind, con las mismas reservas.
## 6. Base de datos
### 6.1 Alternativas
| Alternativa | Valoración |
|---|---|
| **PostgreSQL** (18 o 17) | Transacciones y restricciones sólidas. Índices únicos parciales (por ejemplo, una sola vinculación vigente por par). Datos semiestructurados nativos para versiones y parámetros (PR-05). Seguridad a nivel de fila disponible como segunda barrera para PR-02 (a verificar). Sin costo de licencia |
| MySQL o MariaDB | Motores relacionales maduros y viables. **Tienen diferencias de capacidades** respecto de PostgreSQL en índices únicos parciales y seguridad a nivel de fila: según información general, no ofrecen de forma nativa lo mismo, y suelen emularse con alternativas (vistas con privilegios, columnas generadas, índices sobre expresiones). El soporte de datos JSON existe con diferencias entre ambos. **Estos detalles comparativos no están verificados en fuentes oficiales para las versiones vigentes.** PostgreSQL se eligió por ofrecer esas capacidades de forma directa |
| SQL Server | Muy completo. En MacBook solo corre en contenedor y con restricciones. Licencia en producción |
| SQLite o H2 | Para pruebas rápidas. Las diferencias de dialecto ocultan errores de aislamiento y de unicidad, así que no se recomiendan como base de pruebas de seguridad |
### 6.2 Recomendación (aprobada como ADR-T02 el 2026-12-06)
**PostgreSQL 18** (soporte hasta 2030-11). La 19 acaba de publicarse y conviene esperar a que madure. La 17 es la alternativa conservadora. Las pruebas de integración usan el mismo motor, no un sustituto.
## 7. Entorno de desarrollo local
Requisito aprobado (D-031): frontend, backend y base de datos como servicios independientes, accesibles desde el MacBook y desde otros dispositivos de la red local. Docker Compose es un enfoque preferente a evaluar.
| Alternativa | Ventajas | Desventajas |
|---|---|---|
| **A. Docker Compose para todo** | Arranque reproducible con un comando. Igual en cualquier equipo. Buena para demostraciones | Consume memoria en el MacBook. Recarga de código más lenta. Depende de un motor de contenedores |
| **B. Ejecución directa** (JDK, Node y PostgreSQL instalados) | Recarga más rápida. Menos recursos | Instalación manual. Riesgo de diferencias entre equipos |
| **C. Mixta: contenedores solo para base de datos y correo, aplicación en el sistema** | Recarga rápida y dependencias reproducibles. Compose completo para demostraciones | Dos modos que documentar |
| D. Entornos de desarrollo en contenedor (devcontainers) | Entorno idéntico | Más complejidad para este alcance |
**Recomendación aprobada como ADR-T07 (2026-12-06): C.** Compose para las dependencias en el día a día y un perfil de Compose completo para las demostraciones. Cumple D-031. El motor de contenedores puede ser Docker Desktop o una alternativa. Hay que revisar las condiciones de licencia de Docker Desktop según el uso (a verificar).
**Punto importante, acceso desde otros dispositivos (resuelto en ADR-T07, 2026-12-06):** los navegadores tratan `localhost` como contexto seguro, pero no una dirección de red local sobre HTTP, y una cookie de sesión segura (PR-10) no funcionaría por HTTP desde un teléfono. Regla aprobada: HTTP con cookies no seguras solo para el desarrollo en el propio MacBook, con datos ficticios. Cualquier acceso desde otros dispositivos de la red local usa HTTPS y cookies seguras, con una autoridad de certificación local de desarrollo. No hay perfil HTTP inseguro para otros dispositivos.
## 8. Correo electrónico
### 8.1 Pruebas locales
| Alternativa | Ventajas | Desventajas |
|---|---|---|
| **A. Mailpit** (1.34.1) | Servidor SMTP de captura con interfaz web y API. Binarios para macOS ARM y contenedor. Mantenido (verificado) | Herramienta adicional |
| B. GreenMail | Biblioteca Java que simula SMTP dentro de las pruebas de integración | Sin interfaz para demostraciones |
| C. MailHog | Conocido | Considerado sin mantenimiento (a verificar) |
| D. Escribir el correo en el registro | Sin dependencias | No sirve para probar enlaces de forma realista. Riesgo de filtrar enlaces en registros |
**Recomendación aprobada como ADR-T08 (2026-12-06): A**, con la API de captura para las pruebas automáticas de extremo a extremo (verificación, recuperación e invitación). Usa el protocolo SMTP estándar, así que la aplicación no cambia al pasar a un proveedor real. D-032 PR-23 exige probar los tres flujos completos en local sin proveedor externo.
### 8.2 Qué exigiría integrar un proveedor real (G3b)
- Selección del proveedor, que será un encargado del tratamiento de datos personales (contrato, región y transferencias).
- Dominio propio con autenticación del remitente (SPF, DKIM y DMARC).
- Gestión de rebotes y quejas, plantillas y límites de envío.
- Cola con reintentos para que un fallo no bloquee el ciclo P0 (RA-DIS-04).
- Secretos por entorno (PR-13) y un entorno de prueba sin envío real a personas.
## 9. Pruebas
| Nivel | Herramientas (aprobadas como ADR-T09, 2026-12-06) | Observación |
|---|---|---|
| Unitarias backend | JUnit con AssertJ y Mockito | Reglas de estados de invitación y vinculación |
| Integración backend | Spring Boot Test con PostgreSQL real en contenedor (Testcontainers) | Requiere un motor de contenedores. Evita los falsos positivos de una base sustituta |
| API | MockMvc o cliente HTTP real contra la aplicación levantada. Contrato descrito formalmente | Se decide entre contrato escrito primero o generado del código (ADR-T06) |
| Autenticación, autorización y aislamiento | Matriz parametrizada de actor, recurso y acción. Pruebas negativas de manipulación de identificadores, contexto falsificado, sesión revocada, CSRF y tokens reutilizados o vencidos | Núcleo de PR-14. Se ejecuta contra la base real |
| Límites entre módulos | Verificación de dependencias (ArchUnit o Spring Modulith, a verificar) | Cumple PR-01 |
| Unitarias frontend | Vitest (compatible con Angular 22) | |
| Componentes | Testing Library para Angular (compatible con Angular >=21, verificado) | |
| Flujos completos | Playwright (1.65.2) con la API de captura de correo | Cubre registro, invitación, aceptación y finalización |
| Accesibilidad | axe-core (4.14.1) integrado con Playwright, más revisión manual de teclado y lector de pantalla | La automatización solo detecta una parte de los problemas. La revisión manual es necesaria |
| Seguridad de dependencias y secretos | Escáner de dependencias y de secretos ejecutados localmente | CI/CD no está aprobado (D-032) |
## 10. Propuestas de combinación
### Opción A — recomendada (parcialmente aprobada)
**Java 25 LTS + Spring Boot 4.2 (o 4.1) + PostgreSQL 18 + Angular 22 (TypeScript) + capa de diseño propia sobre Angular CDK con Angular Material (Tailwind opcional) + Chart.js o ECharts + entorno mixto con Docker Compose + Mailpit + JUnit, Testcontainers, Vitest, Playwright y axe-core.**
- **Aprobado el 2026-12-06:** el backend (ADR-T01), la base de datos (ADR-T02), el acceso a datos y las migraciones (ADR-T03), el frontend con su entorno de construcción (ADR-T04), el sistema visual (ADR-T05), los contratos API (ADR-T06), el entorno local con Docker Compose (ADR-T07), Mailpit (ADR-T08), las herramientas de pruebas (ADR-T09), la identidad y las sesiones (ADR-T10) y los secretos (ADR-T11). **No aprobados:** los demás elementos de esta combinación, como los detalles que cada ADR declara abiertos.
- **Por qué:** maximiza el aprovechamiento de tu experiencia, cubre las decisiones aprobadas con la mayor seguridad integrada y mantiene reversibles el frontend y las bibliotecas gracias a la API y a la capa de diseño propia.
- **Riesgos y compromisos:** salto de Java 8 a 25 y de Spring Boot 2 a 4; ciclo de soporte corto que exige actualizar cada 6 a 12 meses; mantenimiento de una capa de diseño; mayor memoria que Node en producción; Docker en el MacBook.
### Opción B — alternativa viable (no elegida)
**Java 25 LTS + Spring Boot 4.2 + PostgreSQL 18 + React 19 (TypeScript, con Vite) + Tailwind 4 con componentes accesibles sin estilo (o MUI) + el mismo entorno local, correo y pruebas.**
- **Por qué:** conserva el backend de menor riesgo y abre el camino a React Native y a un ecosistema de componentes mayor.
- **Riesgos y compromisos:** pierdes tu experiencia en Angular. Hay que elegir enrutamiento, formularios y estado. Los formularios extensos de planificación requieren más decisiones propias. MUI añade dependencia de pago para rejillas avanzadas.
### Otras combinaciones evaluadas
- **C. NestJS + Angular + PostgreSQL:** un solo lenguaje, menor memoria. Menos seguridad integrada y menor experiencia previa. Viable, no recomendada para este incremento.
- **D. ASP.NET Core + Angular:** buena identidad integrada, pero fuera de tu experiencia. No recomendada.
## 11. Tabla comparativa consolidada
| Criterio | A. Spring + Angular + PostgreSQL | B. Spring + React + PostgreSQL | C. NestJS + Angular + PostgreSQL |
|---|---|---|---|
| Aprendizaje y desarrollo | Bajo | Medio | Medio |
| Seguridad de identidad propia (PR-09 y PR-10) | Alta (funciones integradas) | Alta | Media |
| Formularios extensos de planificación | Muy buena | Buena | Muy buena |
| Mantenimiento | Actualizaciones periódicas de dos marcos | Actualizaciones de Spring y de un ecosistema fragmentado | Un solo lenguaje, más rotación de dependencias |
| Escalabilidad | Alta | Alta | Alta |
| Costo local | Sin costo de licencia | Sin costo de licencia | Sin costo de licencia |
| Costo en producción (referencia, sin definir proveedor) | Mayor memoria en el backend | Igual que A | Menor memoria |
| MacBook | Muy buena | Muy buena | Muy buena |
| Compatibilidad con lo aprobado | Total | Total | Total |
| Apps Android/iOS por API | Neutral. Capacitor posible con la web | Neutral. React Native como camino | Neutral. Capacitor posible |
| Riesgo y sustitución | Bajo en el backend, medio en el frontend | Bajo en el backend, medio en el frontend | Medio en ambos |
## 12. Qué requeriría ADR y aprobación expresa
Los ADR T01 a T11, excepto T12, fueron aprobados el 2026-12-06 (`adr/README.md`). T12 no está preparado y requeriría tu aprobación expresa.
| ADR | Contenido | Depende de |
|---|---|---|
| ADR-T01 | Lenguaje, marco y versión del backend. **Aprobado 2026-12-06** | Ninguno |
| ADR-T02 | Motor de base de datos y versión. **Aprobado 2026-12-06** | ADR-T01 |
| ADR-T03 | Acceso a datos y migraciones (PR-18). **Aprobado 2026-12-06** | ADR-T01, ADR-T02 |
| ADR-T04 | Marco del frontend y versión. **Aprobado 2026-12-06** | Ninguno |
| ADR-T05 | CSS, componentes y sistema de diseño. **Aprobado 2026-12-06** | ADR-T04 |
| ADR-T06 | Contrato API: escrito primero o generado, y clientes (PR-07). **Aprobado 2026-12-06** | ADR-T01, ADR-T04 |
| ADR-T07 | Entorno local: Compose, ejecución directa o mixto. HTTPS local y acceso desde la red. **Aprobado 2026-12-06** | ADR-T01, ADR-T02, ADR-T04 |
| ADR-T08 | Correo local y abstracción (PR-19). **Aprobado 2026-12-06** | ADR-T01 |
| ADR-T09 | Estrategia y herramientas de pruebas. **Aprobado 2026-12-06** | ADR-T01 a ADR-T04 |
| ADR-T10 | Implementación de la identidad: sesiones, almacenamiento de contraseñas, comprobación de contraseñas comprometidas y detalles criptográficos (PR-09, PR-10). **Aprobado 2026-12-06** | ADR-T01, ADR-T03 |
| ADR-T11 | Gestión local de secretos (PR-13). **Aprobado 2026-12-06** | ADR-T07 |
| ADR-T12 | Política de versiones y actualización de dependencias | ADR-T01, ADR-T04 |
Las herramientas de construcción son **decisiones complementarias aprobadas el 2026-12-06**, distintas de ADR-T12 (que trata la política de versiones): Maven 3.x con Maven Wrapper, npm 11.x y Node.js 24 LTS fijado (`plan-trabajo.md` §11.1).
Además, el mapa de controles de D-014 y el plan de pruebas (D-032, condiciones 3 y 4) son documentos aparte, no ADR.
**Estado de las rondas:** las tres rondas (T01 a T11, excepto T12) están aprobadas desde el 2026-12-06. ADR-T12 sin preparar.
## 13. Riesgos y supuestos de esta comparación
| Riesgo o supuesto | Efecto |
|---|---|
| Versiones recién publicadas (Spring Boot 4.2.0, PostgreSQL 19, Java 27) | Conviene esperar el primer parche o elegir la línea anterior |
| Ciclo de soporte corto de Spring Boot y Angular | Exige una política de actualización (ADR-T12) |
| Acceso desde la red local sobre HTTP | Las cookies seguras no funcionarían. Resuelto en ADR-T07: HTTPS y cookies seguras para otros dispositivos. HTTP solo en el propio MacBook |
| Comprobación de contraseñas comprometidas con servicio externo | Envía datos fuera. Requiere autorización o una lista local |
| Licencia de PrimeNG (versiones LTS con licencia comercial) | Fijar la versión comunitaria y vigilar cambios |
| Madurez de Spartan y Angular Aria | Verificar antes de depender de ellas |
| La automatización de accesibilidad no basta | Revisión manual obligatoria |
| El tamaño del equipo no está definido | Supuesto de equipo pequeño |
| Valoraciones cualitativas | Son juicio mío. Se pueden contrastar con una evaluación breve si autorizas implementación |
| Docker en el MacBook | Consumo de memoria y condiciones de licencia a revisar |
