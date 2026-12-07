#!/usr/bin/env python3
"""Humo de contrato (solo local, datos ficticios): recorre los endpoints que usa el frontend a través del servidor de
desarrollo de Angular (proxy /api) y comprueba que las respuestas tienen los campos que esperan los modelos de
frontend/src/app/core/models.ts. Requiere: backend en el perfil local, Mailpit en 127.0.0.1:8025 y `ng serve`."""
import http.cookiejar, json, os, re, sys, time, urllib.error, urllib.request, uuid

BASE = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:4200"
MAILPIT = "http://127.0.0.1:8025"
RUN = uuid.uuid4().hex[:6]
SPEC = json.load(open(os.path.join(os.path.dirname(__file__), "..", "backend", "openapi", "openapi-v1.json")))
OBSERVED = []  # (método, ruta, estado) de cada respuesta correcta, para compararla con el contrato guardado


def documented(method, path, status):
    """El estado 2xx observado figura en el contrato para esa operación (las rutas con {id} se comparan como plantilla)."""
    for template, ops in SPEC["paths"].items():
        if re.fullmatch(re.sub(r"\{[^}]+\}", "[^/]+", template), path) and method.lower() in ops:
            return str(status) in ops[method.lower()]["responses"]
    return False


class Client:
    def __init__(self):
        self.jar = http.cookiejar.CookieJar()
        self.opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.jar))

    def xsrf(self):
        return next((c.value for c in self.jar if c.name == "XSRF-TOKEN"), "")

    def call(self, method, path, body=None):
        data = json.dumps(body).encode() if body is not None else None
        req = urllib.request.Request(BASE + path, data=data, method=method)
        req.add_header("Content-Type", "application/json")
        if method != "GET":
            req.add_header("X-XSRF-TOKEN", self.xsrf())  # igual que el HttpClient de Angular
        try:
            with self.opener.open(req) as r:
                raw = r.read().decode()
                OBSERVED.append((method, path.split("?")[0], r.status))
                return r.status, (json.loads(raw) if raw else None)
        except urllib.error.HTTPError as e:
            raw = e.read().decode()
            return e.code, (json.loads(raw) if raw else None)


def need(cond, msg):
    if not cond:
        print("FALLO:", msg)
        sys.exit(1)
    print("ok:", msg)


def keys(obj, expected, label):
    need(set(expected) <= set(obj), f"{label} tiene {sorted(expected)} (recibido {sorted(obj)})")


def mail_token(to):
    for _ in range(40):
        msgs = json.load(urllib.request.urlopen(MAILPIT + "/api/v1/messages"))["messages"]
        for m in msgs:
            if any(t["Address"] == to for t in m["To"]):
                text = json.load(urllib.request.urlopen(MAILPIT + "/api/v1/message/" + m["ID"]))["Text"]
                found = re.search(r"token=([\w-]+)", text)
                if found:
                    return found.group(1)
        time.sleep(0.25)
    raise SystemExit("sin correo para " + to)


pw = "una-clave-larga-de-demo-" + RUN
teacher_email, student_email = f"profe.{RUN}@example.test", f"alumna.{RUN}@example.test"
t, s = Client(), Client()
t.call("GET", "/api/v1/auth/csrf")
st, _ = t.call("POST", "/api/v1/auth/registrations", {"email": teacher_email, "displayName": "Profe Humo", "password": pw, "acceptTerms": True})
need(st == 202, "registro 202")
tok = mail_token(teacher_email)
st, lookup = t.call("POST", "/api/v1/auth/email-verifications/lookups", {"token": tok})
need(st == 200 and lookup == {"requiresNewPassword": False}, "lookup de verificación sin contraseña nueva")
st, _ = t.call("POST", "/api/v1/auth/email-verifications", {"token": tok, "password": pw})
need(st == 204, "verificación 204")
st, me = t.call("POST", "/api/v1/auth/sessions", {"email": teacher_email, "password": pw})
need(st == 200, "login 200"); keys(me, ["personId", "displayName", "profiles"], "login")
st, me = t.call("GET", "/api/v1/me"); need(me["profiles"] == ["TEACHER"], "/me con perfil de profesor")
st, inv = t.call("POST", "/api/v1/teacher/invitations", {"email": student_email})
need(st == 201, "invitación 201"); keys(inv, ["id", "email", "status", "expiresAt", "createdAt"], "invitación")
st, lst = t.call("GET", "/api/v1/teacher/invitations?page=0&size=50")
need(st == 200 and lst[0]["status"] == "PENDING", "lista de invitaciones con estado PENDING")
token = mail_token(student_email)
s.call("GET", "/api/v1/auth/csrf")
st, pub = s.call("POST", "/api/v1/invitations/lookups", {"token": token})
need(st == 200, "lookup público"); keys(pub, ["teacherDisplayName", "invitedEmail", "expiresAt"], "invitación pública")
s.call("GET", "/api/v1/auth/csrf")
st, reg = s.call("POST", "/api/v1/invitations/registrations", {"token": token, "displayName": "Alumna Humo", "password": pw, "acceptTerms": True})
need(st == 201, "alta desde invitación 201 con sesión")
st, me = s.call("GET", "/api/v1/me"); need(me["profiles"] == [], "sin perfiles hasta aceptar")
st, acc = s.call("POST", "/api/v1/invitations/acceptances", {"token": token})
need(st == 200, "aceptación 200"); keys(acc, ["outcome", "linkId", "teacherDisplayName"], "aceptación")
st, me = s.call("GET", "/api/v1/me"); need(me["profiles"] == ["STUDENT"], "perfil de alumno tras aceptar")
st, students = t.call("GET", "/api/v1/teacher/students")
need(st == 200 and len(students) == 1, "el profesor ve un alumno"); keys(students[0], ["linkId", "displayName", "since"], "alumno")
st, one = t.call("GET", "/api/v1/teacher/students/" + students[0]["linkId"]); need(st == 200, "detalle de vinculación")
st, teachers = s.call("GET", "/api/v1/student/teachers")
need(st == 200 and len(teachers) == 1, "el alumno ve un profesor"); keys(teachers[0], ["linkId", "displayName", "since"], "profesor")
st, body = s.call("GET", "/api/v1/teacher/students"); need(st == 404 and body["code"] == "not_found", "el alumno no entra al contexto de profesor (404 uniforme)")
st, body = t.call("GET", "/api/v1/teacher/students/" + str(uuid.uuid4())); need(st == 404 and body["code"] == "not_found", "vinculación inexistente o ajena: 404 uniforme")
st, _ = t.call("POST", "/api/v1/teacher/students/" + students[0]["linkId"] + "/termination", {}); need(st == 204, "finalizar 204")
st, after = t.call("GET", "/api/v1/teacher/students"); need(after == [], "tras finalizar el profesor no ve al alumno")
st, body = Client().call("POST", "/api/v1/auth/sessions", {"email": teacher_email, "password": "mala-clave-1234"})
need(st == 403 and body["code"] == "csrf_invalid", "sin token anti-CSRF el servidor rechaza (el cliente Angular lo envía solo)")
st, _ = t.call("DELETE", "/api/v1/auth/sessions/current"); need(st == 204, "cierre de sesión 204")
st, body = t.call("GET", "/api/v1/me"); need(st == 401 and body["code"] == "unauthenticated", "tras cerrar sesión, 401")
undocumented = [o for o in OBSERVED if not documented(*o)]
need(not undocumented, f"las {len(OBSERVED)} respuestas correctas observadas figuran en backend/openapi/openapi-v1.json {undocumented}")
print("Contrato verificado.")
