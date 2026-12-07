# App Fitness 2.0 — entorno local (Incremento 1)
Solo datos ficticios. `legacy/` es referencia y no forma parte del producto. Estado y decisiones: `docs/estado-actual-proyecto.md`.

## 1. Requisitos (una sola vez)
- JDK Temurin 25 en `~/.jdks/jdk-25.0.5.1+2` y Node 24 (`nvm use`, ver `.nvmrc`) con npm 11.
- PostgreSQL 18 y Mailpit (provisionales con Homebrew mientras Docker Desktop no esté habilitado) y Caddy:
  `brew services start postgresql@18` y `mailpit --listen 127.0.0.1:8025 --smtp 127.0.0.1:1025`.
- Bases `af_dev`, `af_test` y `af_e2e`, todas con dueño `af_migrator`. La cuenta `af_app` no tiene permisos de esquema:
  ```
  psql -d postgres -c "create role af_migrator login password '...'" -c "create role af_app login password '...'"
  for db in af_dev af_test af_e2e; do psql -d postgres -c "create database $db owner af_migrator"
    psql -d $db -c "revoke all on schema public from public" -c "grant usage on schema public to af_app" -c "alter schema public owner to af_migrator"; done
  ```
- Copiar `.env.example` a `.env.local` (lo ignora Git) y completar las contraseñas. La aplicación no arranca con valores de plantilla, con secretos ausentes, con la misma cuenta para la aplicación y las migraciones, ni con opciones inseguras fuera del perfil local.
- Dependencias: `cd frontend && npm ci && npx playwright install chromium webkit`.

## 2. Arrancar
| Modo | Comando | Dirección | Uso |
|---|---|---|---|
| HTTP | `scripts/local-env.sh http` | http://localhost:4200 | Solo este MacBook. Cookies no seguras. Todo escucha solo en 127.0.0.1 |
| HTTPS | `scripts/local-env.sh https` | https://IP-del-Mac:8443 (también `https://localhost:8443` y `https://NOMBRE.local:8443`) | Otros dispositivos de la red local. Cookies seguras. Solo Caddy escucha en la red |

`scripts/local-env.sh stop` detiene todo. Los correos se ven en http://127.0.0.1:8025.

## 2.1 Demo: planificaciones (datos ficticios)
1. Arranque: `set -a; source .env.local; set +a` y `scripts/local-env.sh http`.
2. Importe el catálogo real de ejercicios (una vez, o cuando cambie el archivo): `scripts/import-catalog.sh`.
   - Lee `legacy/data/Entrenamientos/SISTEMA/EJERCICIOS.XLSX` sin modificarlo y lo carga en la base local `af_dev`.
   - Es idempotente: repetirlo no duplica ejercicios ni cambia planificaciones existentes.
3. Cargue los datos de demostración con `python3 scripts/demo-seed.py`. El script:
   - Crea, con los flujos reales, una profesora y un alumno vinculado.
   - Crea una planificación **publicada** de 3 sesiones (vigente desde hace 3 días) y otra en **borrador**.
   - Genera contraseñas aleatorias y las guarda **solo** en `~/.local/state/app-fitness/demo-credentials.txt`, con permiso 600 y fuera del repositorio.
   - Si prefiere fijar usted la contraseña: `AF_DEMO_PASSWORD='…' python3 scripts/demo-seed.py`.
   - Puede ejecutarse varias veces: cada vez crea una pareja nueva.
   - Con `--reuse` no crea cuentas: añade una planificación publicada con tutoriales a la última pareja guardada.
   - Se niega a funcionar contra un backend que no sea local.
4. Profesora (escritorio): abra http://localhost:4200 con el correo y la contraseña de `profesora` del archivo de credenciales. En el editor, el buscador marca «Con tutorial» y la vista previa muestra «Ver tutorial».
5. Alumno (vista móvil): abra otra ventana de incógnito con la vista de teléfono de las herramientas de desarrollo, o use el modo HTTPS (§5) desde un teléfono real, con los datos de `alumno`.

 (solo en dispositivos de prueba)
`scripts/local-env.sh ca` muestra la ruta del **certificado raíz** (`root.crt`). Su clave privada está en `~/.local/share/app-fitness`, fuera del repositorio. **Nunca la copie.**
- **iPhone o iPad:** envíe `root.crt` por AirDrop. Instálelo en Ajustes > General > VPN y gestión de dispositivos. Después actívelo en Ajustes > General > Información > Ajustes de confianza de certificados.
- **Android:** Ajustes > Seguridad > Cifrado y credenciales > Instalar un certificado > Certificado de CA.
- **Este Mac (opcional):** `security add-trusted-cert -r trustRoot -k ~/Library/Keychains/login.keychain-db "$(scripts/local-env.sh ca)"`.

Al terminar las demostraciones, elimine el certificado de cada dispositivo.

## 4. Probar
```
set -a; source .env.local; set +a
cd backend && ./mvnw test                         # integración con PostgreSQL real (af_test)
cd frontend && npx ng test --watch=false           # unitarias y de componentes
cd frontend && npx playwright test                 # E2E y accesibilidad contra el stack real (af_e2e); arranca y detiene sus servidores
scripts/local-env.sh https && scripts/verify-https.sh   # HTTPS, cookies, CSRF y puertos expuestos
scripts/local-env.sh http && python3 scripts/contract-smoke.py   # contrato real frente a backend/openapi/openapi-v1.json
gitleaks dir backend/src --no-banner --redact      # secretos (local)
```
Contrato OpenAPI: `backend/openapi/openapi-v1.json`. Si un cambio es intencional y está revisado, se actualiza con `./mvnw test -Dtest=OpenApiContractTest -Dopenapi.update=true`.

## 5. Prueba en un dispositivo físico (ENV-05), en una sola sesión
Preparado el 2026-12-06:
- **Certificados emitidos por Caddy:** para la IP del Mac en la red local, su nombre `.local` y `localhost`.
- **Red:** Caddy escucha en `*:8443` y el firewall de macOS está desactivado. Si lo activa, permita las conexiones entrantes de `caddy`.
- **Cambios de IP:** si la IP cambia, `scripts/local-env.sh https` emite el certificado de la IP nueva. Use la que imprime el script.

Pasos:
1. En el Mac, con `.env.local` cargado, ejecute `scripts/local-env.sh https`. Anote la dirección que imprime, con la forma `https://<IP-del-Mac>:8443`. Los enlaces de los correos usan esa misma dirección.
2. Compruebe la huella de la CA en el Mac: `openssl x509 -in "$(scripts/local-env.sh ca)" -noout -fingerprint -sha256`. El 2026-12-06 era `75:08:E5:B5:83:FA:02:5A:FB:CB:32:AB:C1:CC:2C:41:BD:5D:10:F5:07:21:21:D6:0B:10:DA:46:52:D1:D0:59`.
3. Envíe **solo** `root.crt` al dispositivo, por AirDrop o correo a usted mismo. Nunca envíe la clave privada.
4. **iPhone o iPad:**
   1. Abra el archivo y vaya a Ajustes > Perfil descargado > Instalar.
   2. Active la confianza total en Ajustes > General > Información > Ajustes de confianza de certificados > «Caddy Local Authority – 2026 ECC Root».
   3. Compare la huella SHA-256 que muestra el perfil con la del paso 2.
5. **Android:** vaya a Ajustes > Seguridad > Cifrado y credenciales > Instalar un certificado > Certificado de CA, y elija `root.crt`. Chrome confía en las CA instaladas por el usuario.
6. En el dispositivo, conectado a la misma red, abra la dirección del paso 1 en Safari o Chrome. Debe verse el candado y ningún aviso de certificado.
7. Regístrese con un correo ficticio. Abra el enlace desde Mailpit (en el Mac, http://127.0.0.1:8025) escribiendo la dirección en el dispositivo, inicie sesión y recorra Alumnos, Invitaciones y Mi perfil. Si la sesión se mantiene al navegar, la cookie `Secure` funciona: por HTTP no se enviaría. Cierre la sesión.
8. Compruebe que `http://IP:8443` y `http://IP:8080` **no** abren la aplicación.
9. Al terminar, elimine el certificado del dispositivo y ejecute `scripts/local-env.sh stop`.

Anote el dispositivo, el sistema operativo, el navegador y el resultado de los pasos 6 a 8.

## 6. Revisión con VoiceOver (CA-24)
- **Ya verificado automáticamente:** axe WCAG 2.1 AA, contraste, recorrido con teclado, foco visible, foco atrapado en los diálogos, reflujo a 320 px y texto al 200 %.
- **Corregido el 2026-12-06:**
  - Tras enviar un formulario, el foco pasa al mensaje de resultado.
  - El error de la casilla de condiciones queda asociado a la casilla.
  - El nombre de la cabecera se anuncia como «Sesión iniciada como…».
  - El botón «Detalle» indica qué fila controla.
  - El diálogo es modal y su mensaje lo describe.

**Mac:** active VoiceOver con Cmd+F5 y navegue con VO (Ctrl+Opción) + flechas. **iPhone:** Ajustes > Accesibilidad > VoiceOver; desplace con un dedo y active con doble toque.

Recorra y anote, en cada paso, si lo que oye coincide con lo esperado:
1. **Inicio de sesión:**
   1. Se anuncia el título «Iniciar sesión».
   2. Los campos se leen con su etiqueta y como obligatorios.
   3. Al enviar vacío se leen los errores.
   4. Con una contraseña errónea se anuncia el mensaje de error.
2. **Registro:**
   1. Se lee la ayuda de la contraseña.
   2. Sin marcar las condiciones se anuncia el error asociado a la casilla.
   3. Al enviar, se lee el mensaje «Si el correo puede usarse…».
3. **Verificación reanudada:** se lee el aviso de contraseña nueva. Tras confirmar se anuncia «Tu correo quedó confirmado».
4. **Profesor, Alumnos:**
   1. Con el rotor, los encabezados y los enlaces de navegación tienen nombres claros.
   2. «Saltar al contenido» es el primer elemento.
5. **Invitaciones:**
   1. La tabla se lee con sus encabezados (Correo, Estado, Vence, Acciones).
   2. «Reenviar a …» y «Cancelar invitación a …» incluyen el correo.
   3. «Detalle» anuncia si está expandido.
6. **Diálogo de cancelar o finalizar:**
   1. Se lee el título y el mensaje.
   2. El foco no sale del diálogo.
   3. Escape lo cierra y vuelve al botón.
7. **Selector de contexto** (cuenta con dos roles): se anuncia «Cambiar de contexto», con Profesor y Alumno como opciones y cuál está seleccionada.
8. **Alumno, Mis profesores (iPhone):** se lee el botón «Finalizar vinculación con …». Tras confirmar se anuncia el aviso de finalización.
9. **Invitación pública:** se lee quién invita, el correo y el vencimiento. Los botones «Ya tengo cuenta», «Crear cuenta» y «Rechazar» tienen nombres claros.
