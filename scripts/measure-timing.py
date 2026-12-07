#!/usr/bin/env python3
"""Mide si las respuestas «uniformes» se distinguen por el tiempo (REC-05, AUT-02, AUT-07, INV-02, INV-09).
Solo local y con datos ficticios, contra un backend que use la base af_e2e. Uso:
  set -a; source .env.local; set +a
  java -jar backend/target/app-fitness-backend-*.jar --spring.profiles.active=local --server.port=18080 \
       --spring.datasource.url=jdbc:postgresql://localhost:5432/af_e2e --spring.flyway.url=jdbc:postgresql://localhost:5432/af_e2e \
       --af.tokens.resend-cooldown=0s --af.tokens.resend-daily-limit=100000 --af.invitations.resend-cooldown=0s \
       --af.invitations.daily-limit=100000 --af.invitations.max-pending=100000 &
  python3 scripts/measure-timing.py [N]
Los límites se desactivan para medir el peor caso (siempre se emite un enlace). El registro técnico de intentos se
vacía entre mediciones de acceso para que el retardo progresivo no interfiera."""
import http.cookiejar, json, os, random, statistics, subprocess, sys, time, urllib.error, urllib.request, uuid

B = "http://127.0.0.1:18080"
N = int(sys.argv[1]) if len(sys.argv) > 1 else 40
PW = "clave-de-medicion-larga-1"
PSQL = "/opt/homebrew/opt/postgresql@18/bin/psql"


def sql(q):
    env = {**os.environ, "PGPASSWORD": os.environ["AF_DB_MIGRATOR_PASSWORD"]}
    return subprocess.run([PSQL, "-h", "localhost", "-U", os.environ["AF_DB_MIGRATOR_USER"], "-d", "af_e2e", "-Atqc", q],
                          env=env, check=True, capture_output=True, text=True).stdout.strip()


class C:
    def __init__(self):
        self.jar = http.cookiejar.CookieJar()
        self.o = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.jar))
        self.call("GET", "/api/v1/auth/csrf")

    def call(self, m, p, body=None):
        x = next((c.value for c in self.jar if c.name == "XSRF-TOKEN"), "")
        r = urllib.request.Request(B + p, data=json.dumps(body).encode() if body is not None else None, method=m)
        r.add_header("Content-Type", "application/json")
        if m != "GET":
            r.add_header("X-XSRF-TOKEN", x)
        t = time.perf_counter()
        try:
            with self.o.open(r) as res:
                raw = res.read(); code = res.status
        except urllib.error.HTTPError as e:
            raw = e.read(); code = e.code
        return code, (time.perf_counter() - t) * 1000, (json.loads(raw) if raw else None)


def mailtoken(to, kind="verify-email"):
    for _ in range(60):
        ms = json.load(urllib.request.urlopen(f"http://127.0.0.1:8025/api/v1/search?query=to:%22{to}%22"))["messages"]
        for m in ms:
            t = json.load(urllib.request.urlopen(f"http://127.0.0.1:8025/api/v1/message/{m['ID']}"))["Text"]
            if kind in t:
                return t.split("token=")[1].split()[0].split("&")[0]
        time.sleep(0.2)
    raise SystemExit("sin correo " + to)


def tag(x): return f"{x}.{uuid.uuid4().hex[:8]}@timing.e2e.example.test"


def measure(name, cases, before=None):
    """cases: {variante: función que devuelve (código, ms)}; se intercalan al azar para repartir el ruido."""
    samples = {k: [] for k in cases}
    codes = {k: set() for k in cases}
    order = [k for k in cases for _ in range(N)]
    random.shuffle(order)
    for k in list(cases)[:1] * 3:  # calentamiento
        cases[k]()
    for k in order:
        if before: before()
        code, ms = cases[k]()
        samples[k].append(ms); codes[k].add(code)
    base = statistics.median(next(iter(samples.values())))
    print(f"\n{name} (n={N} por variante)")
    for k, v in samples.items():
        v.sort()
        print(f"  {k:<38} códigos={sorted(codes[k])} mediana={statistics.median(v):7.1f} ms  p10={v[int(.1*len(v))]:7.1f}  p90={v[int(.9*len(v))-1]:7.1f}  Δmediana={statistics.median(v)-base:+7.1f} ms")
    return samples


c = C()
# Cuentas de referencia: una activa y una pendiente.
active, pending = tag("activa"), tag("pendiente")
for e in (active, pending):
    c.call("POST", "/api/v1/auth/registrations", {"email": e, "displayName": "Medición", "password": PW, "acceptTerms": True})
c.call("POST", "/api/v1/auth/email-verifications", {"token": mailtoken(active), "password": PW})

print("Fecha:", time.strftime("%Y-%m-%d %H:%M:%S %z"), "| backend:", B)
reset = lambda: sql("TRUNCATE login_throttle")
measure("Registro (AUT-02)", {
    "correo nuevo": lambda: c.call("POST", "/api/v1/auth/registrations", {"email": tag("nuevo"), "displayName": "X", "password": PW, "acceptTerms": True})[:2],
    "cuenta activa existente": lambda: c.call("POST", "/api/v1/auth/registrations", {"email": active, "displayName": "X", "password": PW, "acceptTerms": True})[:2],
    "cuenta pendiente existente": lambda: c.call("POST", "/api/v1/auth/registrations", {"email": pending, "displayName": "X", "password": PW, "acceptTerms": True})[:2],
})
measure("Inicio de sesión fallido (AUT-07)", {
    "cuenta inexistente": lambda: c.call("POST", "/api/v1/auth/sessions", {"email": tag("nadie"), "password": "otra-clave-cualquiera-9"})[:2],  # gitleaks:allow (contraseña ficticia de medición)
    "contraseña errónea (cuenta activa)": lambda: c.call("POST", "/api/v1/auth/sessions", {"email": active, "password": "otra-clave-cualquiera-9"})[:2],  # gitleaks:allow (contraseña ficticia de medición)
    "cuenta pendiente (contraseña correcta)": lambda: c.call("POST", "/api/v1/auth/sessions", {"email": pending, "password": PW})[:2],
}, before=reset)
measure("Solicitud de recuperación (REC-01, REC-05)", {
    "cuenta inexistente": lambda: c.call("POST", "/api/v1/auth/password-recoveries", {"email": tag("nadie")})[:2],
    "cuenta activa (emite enlace)": lambda: c.call("POST", "/api/v1/auth/password-recoveries", {"email": active})[:2],
    "cuenta pendiente": lambda: c.call("POST", "/api/v1/auth/password-recoveries", {"email": pending})[:2],
})

# Invitaciones: un profesor invita a correos con y sin cuenta (cuentas ficticias creadas por SQL).
teacher = tag("profesor")
c.call("POST", "/api/v1/auth/registrations", {"email": teacher, "displayName": "Profe Medición", "password": PW, "acceptTerms": True})
c.call("POST", "/api/v1/auth/email-verifications", {"token": mailtoken(teacher), "password": PW})
t = C()
t.call("POST", "/api/v1/auth/sessions", {"email": teacher, "password": PW})
with_account = []
for i in range(N + 3):
    e = tag("con-cuenta")
    sql(f"INSERT INTO person (id,email_normalized,display_name,status,created_at,updated_at,verified_at) VALUES (gen_random_uuid(),'{e}','Con Cuenta','ACTIVE',now(),now(),now())")
    with_account.append(e)
wa = iter(with_account)
tokens = {"con cuenta": [], "sin cuenta": []}


def invite(kind):
    e = next(wa) if kind == "con cuenta" else tag("sin-cuenta")
    code, ms, _ = t.call("POST", "/api/v1/teacher/invitations", {"email": e})
    tokens[kind].append(e)
    return code, ms


measure("Crear invitación (INV-02)", {"correo con cuenta": lambda: invite("con cuenta"), "correo sin cuenta": lambda: invite("sin cuenta")})
looks = {k: [mailtoken(e, "accept-invitation") for e in v[:N]] for k, v in tokens.items()}
it = {k: iter(v * 2) for k, v in looks.items()}
measure("Ver invitación (INV-09)", {
    "invitado con cuenta": lambda: C().call("POST", "/api/v1/invitations/lookups", {"token": next(it["con cuenta"])})[:2],
    "invitado sin cuenta": lambda: C().call("POST", "/api/v1/invitations/lookups", {"token": next(it["sin cuenta"])})[:2],
})
