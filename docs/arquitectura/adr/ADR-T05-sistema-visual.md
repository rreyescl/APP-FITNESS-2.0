# ADR-T05 — CSS, componentes y sistema de diseño
## 1. Identificador y título
**ADR-T05 — CSS, componentes y sistema de diseño: Angular Material y CDK con tema propio.** Segunda ronda de ADR tecnológicos de App Fitness 2.0.
## 2. Estado
**Aprobado.**
Este ADR fue **aprobado expresamente por el usuario el 2026-12-06**, con los ajustes registrados abajo. Las secciones que se titulan o redactan como «propuesta» describen la decisión aprobada. Lo que el ADR declara abierto, las verificaciones técnicas y las decisiones complementarias no aprobadas **siguen pendientes**. La aprobación no autoriza por sí misma la implementación.
- **Fecha de preparación:** 2026-12-06.
- **Aprobación:** aprobado expresamente por el usuario. **Fecha efectiva: 2026-12-06.** Estado final: **Aprobado**.
- **Ajustes y precisiones aprobados:**
  - **Ajuste:** los componentes compartidos se usan cuando aporten valor real de reutilización, consistencia o mantenimiento. No hay envoltorios propios obligatorios para los componentes de Angular Material.
  - Se mantiene el resto: Angular Material y CDK, tema propio con tokens, componentes de dominio por necesidad (registro de series) y Tailwind opcional.
  - **Siguen pendientes:** identidad de marca, versiones, API de tema de Material 22, licencias de fuentes e iconos, gráficos, calendario y tablas avanzadas, y el gestor de paquetes del frontend (decisión complementaria, no ADR-T12).
- **Fase:** ARCHITECTURE DESIGN.
- **Aprobados que lo condicionan:** ADR-T04 (Angular 22.x, TypeScript y Node.js 24 LTS), D-031 (PR-08), D-032 (PR-22: accesibilidad WCAG 2.1 AA, dispositivo de referencia, navegadores) y D-018.
## 3. Contexto y problema
ADR-T04 aprobó Angular 22.x y registró una dirección visual como contexto: Angular Material y CDK con un tema propio, Tailwind opcional, sin PrimeNG, MUI, Bootstrap, Spartan ni Angular Aria, y sin construir una biblioteca de componentes completa antes de tener necesidades reales. Falta decidir cómo se organizan los estilos y los componentes para que la interfaz sea moderna, diferenciada, accesible y productiva de construir.
Necesidades del producto:
- Alumno mobile-first y profesor y administrador desktop-first (PR-08, D-018).
- Formularios extensos de planificación.
- Accesibilidad WCAG 2.1 AA en los flujos (D-032 PR-22, RA-USA-05).
- Una pantalla de registro de series con interacción táctil, estados de guardado visibles (RA-USA-04) y controles específicos.
- Posible aparición de tablas, calendarios y gráficos en incrementos posteriores.
El Incremento 1 solo necesita pantallas de cuenta, invitaciones y vínculos: formularios, listas, diálogos y navegación.
**Datos verificados el 2026-12-06:** Angular Material y CDK 22.3.2 requieren Angular `^22.0.0` o `^23.0.0`. Su personalización usa Sass (el paquete publica un punto de entrada de tema en Sass y temas precompilados en CSS). Ofrece, entre otros: formularios, selector de fecha y hora, tabla básica, diálogos, menús, navegación lateral, pestañas, pasos, hoja inferior móvil, árbol y autocompletado. No incluye gráficos, calendario de programación ni rejilla de datos avanzada. Tailwind 4.3.5 está admitido por el compilador de Angular.
## 4. Decisión propuesta
1. **Base de componentes:** Angular Material y Angular CDK para los controles estándar (campos de formulario, botones, diálogos, menús, navegación, selector de fechas, pestañas, pasos, hoja inferior). Se usan **directamente** en las plantillas.
2. **Tema propio mediante un único conjunto de tokens de diseño.** La identidad (colores, tipografía, radios, densidad, espaciado) se define **en un solo lugar** como tokens que alimentan a la vez el tema de Angular Material y los componentes propios. Se usan variables CSS. El tema evita el aspecto Material genérico. **La identidad concreta (paleta, tipografía, logotipo) no se decide aquí:** requiere tu aportación de marca.
3. **Organización de estilos:**
   - Un archivo de tema global (tokens y tema de Material).
   - Estilos de cada componente encapsulados en el propio componente.
   - Se personaliza Material solo mediante sus tokens y mecanismos de tema. No se sobrescriben sus estilos internos con selectores profundos. Si hiciera falta, se documenta como excepción.
   - Orden de capas de CSS definido, para que ninguna utilidad adicional pise el tema.
4. **Organización de componentes en tres niveles:**
   - **Estándar:** componentes de Material usados directamente.
   - **Compartidos, cuando aporten valor real:** componentes compartidos o envoltorios **cuando aporten valor real de reutilización, consistencia o mantenimiento** (por ejemplo, un indicador de estado «guardando, guardado, fallido», un diálogo de confirmación, un campo con mensajes de error uniformes). **No hay envoltorios propios obligatorios para los componentes de Angular Material:** se usan directamente salvo que exista ese valor.
   - **De dominio:** componentes propios de una función, dentro de su módulo. El **registro de series** es el candidato claro. Se diseña cuando se aborde esa funcionalidad.
5. **Diseño responsive:** estilos mobile-first para el alumno y desktop-first para profesor y administrador, con puntos de quiebre definidos una vez y el módulo de diseño adaptable del CDK donde se necesite lógica según el tamaño. Guía de diseño (no requisito de WCAG 2.1 AA): objetivos táctiles amplios en el alumno.
6. **Accesibilidad WCAG 2.1 AA:**
   - Material y el CDK aportan una base de teclado, foco y ARIA, pero **no garantizan el cumplimiento de la aplicación.**
   - El tema debe verificar contraste (texto y controles), foco visible, etiquetas y mensajes de error asociados a los campos, reflujo y zoom.
   - Se comprueba con pruebas automatizadas y revisión manual de teclado y lector de pantalla (herramientas en ADR-T09).
7. **Formularios extensos:** formularios reactivos de Angular con campos de Material. Secciones con paneles plegables o pasos. Mensajes de validación uniformes y estado de guardado visible. El patrón se concreta en el diseño de la planificación.
8. **Tailwind CSS: opcional y no instalado al inicio.** Se incorporaría solo si aparece una necesidad concreta repetida de maquetación que el CSS del componente no cubra bien. Si se adopta, hay que definir el orden de capas para que su reinicio de estilos no pise a Material, y se registra como ajuste de este ADR con tu aprobación.
9. **Recursos externos:** tipografías e iconos se sirven **desde la propia aplicación**, sin depender de servicios externos en ejecución. Así se protege la privacidad y las demostraciones funcionan sin Internet. Licencias de las fuentes e iconos por verificar.
10. **Fuera de este ADR:** gráficos, calendario, tablas avanzadas y modo oscuro. No se añade ninguna dependencia para ellos ahora. Se decidirán cuando llegue la función que los necesite, según las opciones ya comparadas.
## 5. Alternativas consideradas
| Alternativa | Motivo para no elegirla |
|---|---|
| Angular Material sin tema propio | Entrega rápida, pero aspecto genérico. No cumple la identidad diferenciada |
| Capa completa de envoltorios sobre cada componente | Máxima independencia, pero es una biblioteca de componentes propia. Costo alto sin necesidad demostrada. Se reserva a casos concretos |
| Tailwind con componentes sin estilo | Mayor control visual, pero mucho trabajo de componentes y de accesibilidad. Excluido por la dirección acordada |
| PrimeNG, MUI, Bootstrap, Spartan, Angular Aria | Excluidos por la dirección acordada |
| Tailwind desde el inicio | Añade una herramienta sin necesidad actual y un riesgo de conflicto con el tema. Se deja opcional |
| Estilos globales sin tokens | Rápido al inicio, difícil de mantener y de cambiar la identidad |
## 6. Ventajas y desventajas
| Ventajas | Desventajas |
|---|---|
| Base accesible y mantenida junto a Angular | El aspecto Material puede notarse si el tema no se trabaja |
| Una sola fuente de verdad para la identidad visual | Requiere definir y mantener los tokens |
| Pocas dependencias y poco código propio | Material no cubre gráficos, calendario ni rejilla avanzada |
| Los componentes propios solo existen donde aportan valor | El registro de series es trabajo propio de diseño y accesibilidad |
| Camino claro para añadir Tailwind si hace falta | La personalización del tema depende de la API de tema de Material, que cambia entre versiones |
## 7. Consecuencias
**Positivas:** interfaz consistente, accesibilidad como punto de partida y menos código que mantener. La identidad se puede cambiar tocando los tokens.
**Negativas:** hay que invertir tiempo de diseño en el tema. Habrá que decidir más adelante gráficos, calendario y tablas avanzadas. Cambiar de biblioteca base implicaría rehacer las plantillas.
## 8. Impacto en seguridad, privacidad y aislamiento multi-tenant
- El frontend no es frontera de seguridad (PR-03). Este ADR no cambia eso.
- **Privacidad:** fuentes e iconos locales evitan peticiones a terceros que revelen la actividad del usuario.
- **Cadena de suministro:** cada dependencia de interfaz suma superficie. Se mantiene el conjunto mínimo y se revisa con el escáner de dependencias.
- **Contenido de terceros:** solo orígenes aprobados (RA-SEG-15). Aplica a vídeos y similares en incrementos posteriores.
- Los componentes no almacenan credenciales ni datos sensibles en el navegador.
## 9. Impacto en mantenimiento y actualizaciones
- Angular Material y CDK se actualizan en paralelo con Angular, con una versión mayor cada seis meses (ADR-T04, ADR-T12).
- La personalización del tema puede requerir cambios al actualizar. Se contiene con un único archivo de tema y sin sobrescrituras profundas.
- Cada envoltorio propio es código que mantener. Por eso solo se crean por necesidad.
- Tailwind, si se adopta, añade su propio ciclo de versiones.
## 10. Impacto en el desarrollo local desde el MacBook
- El uso de Sass para el tema aumenta algo el tiempo de compilación. **Por verificar** en el entorno, junto con la memoria (ADR-T04).
- Fuentes e iconos locales permiten trabajar y demostrar sin Internet.
- Para probar la interfaz móvil desde otros dispositivos hace falta acceso por la red local (ADR-T07).
- No se crean pantallas ni componentes en esta fase.
## 11. Compatibilidad con requisitos y decisiones
| Referencia | Compatibilidad |
|---|---|
| ADR-T04 (dirección visual como contexto) | Cumple. Este ADR la formaliza como propuesta |
| D-031 PR-08, D-018 | Cumple. Mobile-first y desktop-first en una sola aplicación |
| D-032 PR-22 (WCAG 2.1 AA, dispositivo, navegadores) | Cumple como objetivo, con verificación obligatoria |
| RA-USA-04 (estado de acciones visible), RA-USA-05 (accesibilidad), RA-COM-01 a RA-COM-03, RA-GLO-03 (textos externalizados) | Compatibles |
No contradice D-001 a D-032 ni los ADR aprobados.
## 12. Riesgos y mitigaciones
| Riesgo | Mitigación |
|---|---|
| Aspecto genérico de Material | Tema propio con tokens. Revisión visual temprana, con tu aportación de marca |
| La API de tema de Material cambia entre versiones | Un solo archivo de tema. Verificar la documentación de la versión exacta al iniciar |
| La accesibilidad automática no basta | Revisión manual obligatoria. Verificar el contraste del tema |
| Conflicto de estilos si se añade Tailwind | Orden de capas definido. Adopción solo con aprobación |
| Crecimiento no controlado de envoltorios | Regla: solo cuando aporten valor real de reutilización, consistencia o mantenimiento |
| Faltan gráficos, calendario y tablas avanzadas | Decidir al llegar la función. Ya hay opciones comparadas. No se añaden dependencias antes |
| Licencias de fuentes e iconos | Verificar antes de empaquetarlas |
| Rendimiento de compilación y de carga en móvil | Medir durante la preparación del entorno y con el dispositivo de referencia (D-032) |
## 13. Versiones y decisiones pendientes
- **Versiones de Angular Material y CDK:** 22.3.2 en la fecha de consulta. Se confirman al iniciar, junto con Angular.
- **Tailwind:** 4.3.5 en la fecha de consulta. Solo si se adopta.
- **Identidad de marca** (paleta, tipografía, logotipo): pendiente de tu aportación.
- **Gestor de paquetes del frontend:** decisión complementaria pendiente, que no pertenece a este ADR ni a ADR-T12. Conviene resolverla **antes de crear el esqueleto del frontend**, porque afecta a la instalación de Material, CDK y Sass.
- **No verificado:** detalles de la API de tema de Angular Material 22 y licencias de fuentes e iconos.
## 14. Dependencias con otros ADR
| ADR | Relación |
|---|---|
| ADR-T04 | Aprobado. Condiciona este ADR |
| ADR-T06 (contrato API) | La interfaz consume los errores y estados definidos por el contrato |
| ADR-T07 (entorno local) | Acceso desde otros dispositivos para probar la interfaz móvil |
| ADR-T09 (pruebas) | Pruebas de accesibilidad y de interfaz |
| ADR-T12 (versiones) | Cadencia de actualización de Material, CDK y Tailwind |
| Decisión complementaria: herramientas de construcción del frontend | Gestor de paquetes |
## 15. Criterios que deben verificarse antes de implementar
- [x] El usuario aprueba expresamente este ADR. Aprobado el 2026-12-06.
- [ ] Se define la identidad de marca (paleta, tipografía, logotipo).
- [ ] Se confirma la versión de Angular Material y CDK y se lee la guía de tema de esa versión.
- [ ] Se verifica el contraste del tema para WCAG 2.1 AA.
- [ ] Se define el orden de capas de CSS y la política de excepciones a las sobrescrituras.
- [ ] Se resuelve el gestor de paquetes del frontend.
- [ ] Se verifican licencias de fuentes e iconos y se decide cómo se empaquetan.
- [ ] Se mide el rendimiento de compilación en el MacBook.
- [ ] Se aprueba ADR-T09 para la estrategia de pruebas de accesibilidad.
- [ ] G3a verificado para el entorno local con datos ficticios. G3b sigue abierto.
