#!/usr/bin/env python3
"""Carga datos ficticios de demostración en el entorno LOCAL usando los flujos reales de la API (registro, verificación,
invitación, aceptación y planificaciones). No escribe en la base directamente ni crea cuentas en otros entornos.

Modo por defecto: crea una profesora, un alumno vinculado, una planificación publicada (vigente desde hace 3 días) y
otra en borrador, con tres sesiones y ejercicios del catálogo real (importado con scripts/import-catalog.sh).

Modo --reuse: no crea cuentas ni cambia contraseñas ni vínculos. Inicia sesión con la última pareja guardada en el archivo
de credenciales y le añade una planificación publicada con ejercicios del catálogo real. Las planificaciones existentes
no se tocan.

Credenciales: si existe la variable AF_DEMO_PASSWORD se usa esa contraseña; si no, se genera una aleatoria por cuenta.
Se guardan solo en ~/.local/state/app-fitness/demo-credentials.txt (permiso 600, fuera del repositorio).

Uso (con el entorno en marcha: scripts/local-env.sh http):
  python3 scripts/demo-seed.py            # contra http://127.0.0.1:8080 y Mailpit en 127.0.0.1:8025
  python3 scripts/demo-seed.py --reuse    # reutiliza la última pareja de demo
"""
import datetime, http.cookiejar, json, os, re, secrets, stat, sys, time, urllib.error, urllib.parse, urllib.request

API = os.environ.get("AF_DEMO_API", "http://127.0.0.1:8080")
MAILPIT = "http://127.0.0.1:8025"
if urllib.parse.urlparse(API).hostname not in ("127.0.0.1", "localhost"):
    sys.exit("Por seguridad este script solo funciona contra un backend local (127.0.0.1 o localhost).")

REUSE = "--reuse" in sys.argv[1:]
STATE = os.path.expanduser("~/.local/state/app-fitness")
CREDS = os.path.join(STATE, "demo-credentials.txt")
SUFFIX = secrets.token_hex(2)
TEACHER = f"profesora.demo.{SUFFIX}@example.test"
STUDENT = f"alumno.demo.{SUFFIX}@example.test"
PW_T = os.environ.get("AF_DEMO_PASSWORD") or secrets.token_urlsafe(12)
PW_S = os.environ.get("AF_DEMO_PASSWORD") or secrets.token_urlsafe(12)


class Client:
    def __init__(self):
        self.jar = http.cookiejar.CookieJar()
        self.o = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.jar))
        self.call("GET", "/api/v1/auth/csrf")

    def call(self, method, path, body=None, expect=None):
        x = next((c.value for c in self.jar if c.name == "XSRF-TOKEN"), "")
        r = urllib.request.Request(API + path, data=json.dumps(body).encode() if body is not None else None, method=method)
        r.add_header("Content-Type", "application/json")
        if method != "GET":
            r.add_header("X-XSRF-TOKEN", x)
        try:
            with self.o.open(r) as res:
                raw, code = res.read(), res.status
        except urllib.error.HTTPError as e:
            raw, code = e.read(), e.code
        data = json.loads(raw) if raw else None
        if expect and code != expect:
            sys.exit(f"Falló {method} {path}: {code} {data}")
        return data


def mail_token(to, marker):
    for _ in range(60):
        q = urllib.parse.quote(f'to:"{to}"')
        for m in json.load(urllib.request.urlopen(f"{MAILPIT}/api/v1/search?query={q}"))["messages"]:
            text = json.load(urllib.request.urlopen(f"{MAILPIT}/api/v1/message/{m['ID']}"))["Text"]
            found = re.search(marker + r"#token=([\w-]+)", text)
            if found:
                return found.group(1)
        time.sleep(0.25)
    sys.exit(f"No llegó el correo para {to}. ¿Está Mailpit en marcha?")


def load_catalog(client):
    """Ejercicios activos del catálogo, por nombre exacto (el catálogo real se importa con scripts/import-catalog.sh)."""
    return {e["name"]: e for e in client.call("GET", "/api/v1/teacher/exercises", expect=200)}


def ex(catalog, name, notes=None, **p):
    if name not in catalog:
        sys.exit(f"El ejercicio «{name}» no está en el catálogo activo. Ejecuta antes scripts/import-catalog.sh.")
    return {"exerciseId": catalog[name]["id"], "prescription": p, "notes": notes}


def plan(name, description, start, end, sessions):
    return {"name": name, "description": description, "startDate": start.isoformat(), "endDate": end.isoformat(),
            "blocks": [{"name": "Bloque 1", "weeks": [{"sessions": sessions}]}]}


today = datetime.date.today()


def published_plan(c, name):
    # «side plank rotation» no tiene tutorial en el catálogo: sirve para comprobar que no aparece el enlace.
    return plan(
        name,
        "Tres sesiones por semana. Calienta 10 minutos antes de empezar y descansa 90 segundos entre series. "
        "Toca «Ver tutorial» para ver cómo se hace cada ejercicio.",
        today - datetime.timedelta(days=3), today + datetime.timedelta(days=27),
        [
            {"label": "Día 1 — Piernas", "exercises": [
                ex(c, "back squat", "Baja controlado, 3 segundos", sets=4, reps=8, load_kg=50),
                ex(c, "Deadlift hexagonal bar", None, sets=3, reps=10, load_kg=40),
                ex(c, "Leg curl", None, sets=3, reps=12),
                ex(c, "plancha", None, sets=3, duration_s=40)]},
            {"label": "Día 2 — Empuje y tracción", "exercises": [
                ex(c, "Doble d.b press pecho en banco plano", None, sets=4, reps=8, load_kg=14),
                ex(c, "Seated row", "Espalda neutra", sets=4, reps=10, load_kg=30),
                ex(c, "shoullder press", None, sets=3, reps=10, load_kg=20),
                ex(c, "Curl de bicep de pie con barra Z", None, sets=3, reps=12, load_kg=10)]},
            {"label": "Día 3 — Core", "exercises": [
                ex(c, "russian twist alt", None, sets=3, reps=20),
                ex(c, "side plank rotation", "Sin tutorial: pide indicaciones a tu profesora", sets=3, reps=10),
                ex(c, "plancha lateral", None, sets=3, duration_s=30)]},
        ])


def draft_plan(c):
    return plan(
        "Preparación 10K — enero (borrador)", "Borrador en preparación. El alumno no lo ve.",
        today + datetime.timedelta(days=28), today + datetime.timedelta(days=58),
        [
            {"label": "Fuerza para corredores", "exercises": [ex(c, "hip thrust machine", None, sets=3, reps=12, load_kg=30),
                                                             ex(c, "doble d.b static lunge", None, sets=3, reps=10)]},
            {"label": "Core", "exercises": [ex(c, "plancha", None, sets=3, duration_s=45)]},
        ])


def last_pair():
    """Última pareja guardada (líneas «profesora <email> <contraseña>» y «alumno <email> <contraseña>»)."""
    pair = {}
    try:
        with open(CREDS, encoding="utf-8") as f:
            for line in f:
                parts = line.split()
                if len(parts) == 3 and parts[0] in ("profesora", "alumno"):
                    if parts[0] == "profesora":
                        pair = {}
                    pair[parts[0]] = (parts[1], parts[2])
    except FileNotFoundError:
        pass
    if set(pair) != {"profesora", "alumno"}:
        sys.exit(f"No hay una pareja de demo en {CREDS}. Ejecuta el script sin --reuse para crearla.")
    return pair["profesora"], pair["alumno"]


if REUSE:
    (teacher, pw_t), (student, pw_s) = last_pair()
    t = Client()
    t.call("POST", "/api/v1/auth/sessions", {"email": teacher, "password": pw_t}, 200)
    s = Client()
    s.call("POST", "/api/v1/auth/sessions", {"email": student, "password": pw_s}, 200)
    teacher_name = t.call("GET", "/api/v1/me", expect=200)["displayName"]
    links = [x["linkId"] for x in s.call("GET", "/api/v1/student/teachers", expect=200) if x["displayName"] == teacher_name]
    if not links:
        sys.exit("La pareja guardada ya no está vinculada. No se cambia nada.")
    catalog = load_catalog(t)
    new = published_plan(catalog, f"Fuerza con tutoriales — {datetime.datetime.now():%d/%m %H:%M}")
    p = t.call("POST", f"/api/v1/teacher/students/{links[0]}/plans", new, 201)
    t.call("POST", f"/api/v1/teacher/plans/{p['id']}/publication", {"version": p["latestVersion"], "acknowledgeWarnings": False}, 200)
    shown = s.call("GET", f"/api/v1/student/plans/{p['id']}", expect=200)
    exercises = [e for b in shown["content"]["blocks"] for w in b["weeks"] for x in w["sessions"] for e in x["exercises"]]
    with_tutorial = sum(1 for e in exercises if e.get("tutorialUrl"))
    print(f"Planificación publicada «{new['name']}» para {student} ({len(exercises)} ejercicios, {with_tutorial} con tutorial).")
    print("No se crearon cuentas ni se cambiaron contraseñas ni vínculos.")
    sys.exit(0)

t = Client()
t.call("POST", "/api/v1/auth/registrations", {"email": TEACHER, "displayName": "Laura Méndez (demo)", "password": PW_T, "acceptTerms": True}, 202)
t.call("POST", "/api/v1/auth/email-verifications", {"token": mail_token(TEACHER, "verify-email"), "password": PW_T}, 204)
t.call("POST", "/api/v1/auth/sessions", {"email": TEACHER, "password": PW_T}, 200)
t.call("POST", "/api/v1/teacher/invitations", {"email": STUDENT}, 201)

s = Client()
token = mail_token(STUDENT, "accept-invitation")
s.call("POST", "/api/v1/invitations/registrations", {"token": token, "displayName": "Tomás Ruiz (demo)", "password": PW_S, "acceptTerms": True}, 201)
s.call("POST", "/api/v1/invitations/acceptances", {"token": token}, 200)

link = t.call("GET", "/api/v1/teacher/students", expect=200)[0]["linkId"]
catalog = load_catalog(t)
published = published_plan(catalog, "Fuerza general — diciembre")
draft = draft_plan(catalog)
p1 = t.call("POST", f"/api/v1/teacher/students/{link}/plans", published, 201)
t.call("POST", f"/api/v1/teacher/plans/{p1['id']}/publication", {"version": p1["latestVersion"], "acknowledgeWarnings": False}, 200)
t.call("POST", f"/api/v1/teacher/students/{link}/plans", draft, 201)
visible = s.call("GET", "/api/v1/student/plans", expect=200)
assert [p["name"] for p in visible] == [published["name"]], visible

os.makedirs(STATE, exist_ok=True)
path = CREDS
with open(path, "a", encoding="utf-8") as f:
    os.chmod(path, stat.S_IRUSR | stat.S_IWUSR)
    f.write(f"# {datetime.datetime.now():%Y-%m-%d %H:%M} — datos ficticios, solo entorno local\n")
    f.write(f"profesora  {TEACHER}  {PW_T}\nalumno     {STUDENT}  {PW_S}\n\n")
print("Datos de demostración creados (ficticios):")
print(f"  Profesora: {TEACHER}")
print(f"  Alumno:    {STUDENT}")
print(f"  Planificación publicada: «{published['name']}» y un borrador: «{draft['name']}»")
print(f"Contraseñas guardadas en {path} (solo lectura para tu usuario).")
