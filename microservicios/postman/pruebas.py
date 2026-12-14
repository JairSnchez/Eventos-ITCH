"""Ejecuta los casos de prueba contra el API Gateway y genera la colección de Postman con los mismos casos.
Uso:  python postman/pruebas.py   (desde la carpeta microservicios, con el sistema levantado sobre una base limpia)"""
import datetime, json, pathlib, sys, urllib.error, urllib.request

AQUI = pathlib.Path(__file__).parent
env = dict(l.strip().split("=", 1) for l in (AQUI.parent / ".env").read_text().splitlines() if "=" in l and not l.startswith("#"))
BASE = f"http://localhost:{env.get('GATEWAY_PORT', '8090')}"
V = {"hoy": datetime.date.today().isoformat(), "claveAdmin": env["ADMIN_PASSWORD"], "clavePrueba": "Prueba12345"}
C = []  # (carpeta, nombre, método, ruta, token, cuerpo, esperado, guardar)

def caso(carpeta, nombre, metodo, ruta, esperado, token=None, cuerpo=None, guardar=None):
    C.append((carpeta, nombre, metodo, ruta, token, cuerpo, esperado, guardar))

def cuenta(usuario, rol):
    return {"nombre": usuario.capitalize() + " de Prueba", "correo": usuario + "@example.com",
            "username": usuario, "password": "{{clavePrueba}}", "rol": rol}

def login(usuario, clave="{{clavePrueba}}"):
    return {"username": usuario, "password": clave}

def evento(titulo, cupo, espacio=1):
    return {"titulo": titulo, "descripcion": "Evento de prueba", "idCategoria": 1, "idEspacio": espacio,
            "fechaInicio": "{{hoy}}", "fechaFin": "{{hoy}}", "horaInicio": "00:00", "horaFin": "23:59", "cupo": cupo}

A = "Usuarios (ms-usuarios)"
caso(A, "Registrar estudiante", "POST", "/api/auth/registro", 201, cuerpo=cuenta("anita", "ESTUDIANTE"), guardar={"idAna": "id"})
caso(A, "Registro con usuario repetido", "POST", "/api/auth/registro", 400, cuerpo=cuenta("anita", "ESTUDIANTE"))
caso(A, "Registro con correo no válido", "POST", "/api/auth/registro", 400, cuerpo={**cuenta("beto", "ESTUDIANTE"), "correo": "no-es-correo"})
caso(A, "Registrar segundo estudiante", "POST", "/api/auth/registro", 201, cuerpo=cuenta("beto", "ESTUDIANTE"), guardar={"idBeto": "id"})
caso(A, "Registrar docente", "POST", "/api/auth/registro", 201, cuerpo=cuenta("olga", "DOCENTE"), guardar={"idOlga": "id"})
caso(A, "Login del administrador", "POST", "/api/auth/login", 200, cuerpo=login("admin", "{{claveAdmin}}"), guardar={"admin": "token"})
caso(A, "Login con contraseña incorrecta", "POST", "/api/auth/login", 401, cuerpo=login("anita", "incorrecta1"))
caso(A, "Login de estudiante", "POST", "/api/auth/login", 200, cuerpo=login("anita"), guardar={"ana": "token"})
caso(A, "Login del segundo estudiante", "POST", "/api/auth/login", 200, cuerpo=login("beto"), guardar={"beto": "token"})
caso(A, "Consultar mi perfil", "GET", "/api/usuarios/yo", 200, "ana")
caso(A, "Listar usuarios sin token", "GET", "/api/usuarios", 401)
caso(A, "Listar usuarios como estudiante", "GET", "/api/usuarios", 403, "ana")
caso(A, "Listar usuarios como admin", "GET", "/api/usuarios", 200, "admin")
caso(A, "Consultar un usuario", "GET", "/api/usuarios/{{idAna}}", 200, "admin")
caso(A, "Consultar usuario inexistente", "GET", "/api/usuarios/9999", 404, "admin")
caso(A, "Cambiar rol a organizador", "PUT", "/api/usuarios/{{idOlga}}", 200, "admin",
     {"nombre": "Olga de Prueba", "correo": "olga@example.com", "rol": "ORGANIZADOR", "activo": True})
caso(A, "Login del organizador", "POST", "/api/auth/login", 200, cuerpo=login("olga"), guardar={"olga": "token"})
caso(A, "Registrar cuenta temporal", "POST", "/api/auth/registro", 201, cuerpo=cuenta("temporal", "ESTUDIANTE"), guardar={"idTemporal": "id"})
caso(A, "Desactivar cuenta", "DELETE", "/api/usuarios/{{idTemporal}}", 204, "admin")

E = "Catálogos y eventos (ms-eventos)"
caso(E, "Listar categorías", "GET", "/api/categorias", 200)
caso(E, "Consultar una categoría", "GET", "/api/categorias/1", 200)
caso(E, "Crear categoría sin permiso", "POST", "/api/categorias", 403, "ana", {"nombre": "Ciencia"})
caso(E, "Crear categoría", "POST", "/api/categorias", 201, "admin", {"nombre": "Ciencia"}, {"idCategoria": "id"})
caso(E, "Actualizar categoría", "PUT", "/api/categorias/{{idCategoria}}", 200, "admin", {"nombre": "Ciencia y tecnología"})
caso(E, "Eliminar categoría", "DELETE", "/api/categorias/{{idCategoria}}", 204, "admin")
caso(E, "Listar espacios", "GET", "/api/espacios", 200)
caso(E, "Consultar un espacio", "GET", "/api/espacios/1", 200)
caso(E, "Crear espacio", "POST", "/api/espacios", 201, "admin", {"nombre": "Sala de juntas", "capacidad": 20}, {"idEspacio": "id"})
caso(E, "Actualizar espacio", "PUT", "/api/espacios/{{idEspacio}}", 200, "admin", {"nombre": "Sala de juntas", "capacidad": 25})
caso(E, "Eliminar espacio", "DELETE", "/api/espacios/{{idEspacio}}", 204, "admin")
caso(E, "Listar eventos", "GET", "/api/eventos", 200)
caso(E, "Clima de un evento (API externo)", "GET", "/api/eventos/1/clima", 200)
caso(E, "Clima de un evento inexistente", "GET", "/api/eventos/9999/clima", 404)
caso(E, "Consultar evento inexistente", "GET", "/api/eventos/9999", 404)
caso(E, "Crear evento como estudiante", "POST", "/api/eventos", 403, "ana", evento("Sin permiso", 5))
caso(E, "Crear evento", "POST", "/api/eventos", 201, "olga", evento("Conferencia de IA", 1), {"idEvento": "id"})
caso(E, "Crear evento en espacio ocupado", "POST", "/api/eventos", 400, "olga", evento("Choque de horario", 5))
caso(E, "Cupo mayor que la capacidad", "POST", "/api/eventos", 400, "olga", evento("Demasiado cupo", 999))
caso(E, "Actualizar evento", "PUT", "/api/eventos/{{idEvento}}", 200, "olga", evento("Conferencia de Inteligencia Artificial", 1))
caso(E, "Consultar un evento", "GET", "/api/eventos/{{idEvento}}", 200)

I = "Inscripciones (ms-inscripciones)"
caso(I, "Inscribirse", "POST", "/api/inscripciones", 201, "ana", {"idEvento": "{{idEvento}}"}, {"idIns": "id", "codigo": "codigo"})
caso(I, "Inscripción repetida", "POST", "/api/inscripciones", 400, "ana", {"idEvento": "{{idEvento}}"})
caso(I, "Inscribirse con cupo lleno (lista de espera)", "POST", "/api/inscripciones", 201, "beto", {"idEvento": "{{idEvento}}"}, {"idInsBeto": "id"})
caso(I, "Inscribirse a un evento inexistente", "POST", "/api/inscripciones", 404, "ana", {"idEvento": 9999})
caso(I, "Mis inscripciones", "GET", "/api/inscripciones/mias", 200, "ana")
caso(I, "Inscritos de un evento", "GET", "/api/inscripciones/evento/{{idEvento}}", 200, "olga")
caso(I, "Inscritos sin permiso", "GET", "/api/inscripciones/evento/{{idEvento}}", 403, "ana")
caso(I, "Ver mi código QR", "GET", "/api/inscripciones/{{idIns}}/qr", 200, "ana")
caso(I, "Ver el QR de otra persona", "GET", "/api/inscripciones/{{idIns}}/qr", 403, "beto")
caso(I, "Constancia sin asistencia", "POST", "/api/constancias", 400, "ana", {"idInscripcion": "{{idIns}}"})
caso(I, "Registrar asistencia", "POST", "/api/asistencias", 201, "olga", {"codigo": "{{codigo}}"})
caso(I, "Asistencia repetida", "POST", "/api/asistencias", 400, "olga", {"codigo": "{{codigo}}"})
caso(I, "Código de asistencia inexistente", "POST", "/api/asistencias", 404, "olga", {"codigo": "no-existe"})
caso(I, "Asistencias del evento", "GET", "/api/asistencias/evento/{{idEvento}}", 200, "olga")
caso(I, "Emitir constancia", "POST", "/api/constancias", 201, "ana", {"idInscripcion": "{{idIns}}"}, {"idConstancia": "id"})
caso(I, "Descargar constancia en PDF", "GET", "/api/constancias/{{idConstancia}}/pdf", 200, "ana")
caso(I, "Cancelar inscripción", "DELETE", "/api/inscripciones/{{idIns}}", 204, "ana")
caso(I, "Lista de espera promovida", "GET", "/api/inscripciones/mias", 200, "beto")
caso(E, "Cancelar evento", "DELETE", "/api/eventos/{{idEvento}}", 204, "olga")
caso(I, "Inscribirse a un evento cancelado", "POST", "/api/inscripciones", 400, "ana", {"idEvento": "{{idEvento}}"})

def sustituir(texto):
    for k, v in V.items():
        texto = texto.replace("{{" + k + "}}", str(v))
    return texto

def ejecutar():
    resultados, fallos = [], 0
    for carpeta, nombre, metodo, ruta, token, cuerpo, esperado, guardar in C:
        cab = {"Content-Type": "application/json"}
        if token:
            cab["Authorization"] = "Bearer " + V[token]
        datos = sustituir(json.dumps(cuerpo)).encode() if cuerpo else None
        try:
            with urllib.request.urlopen(urllib.request.Request(BASE + sustituir(ruta), datos, cab, method=metodo), timeout=30) as r:
                codigo, resp = r.status, r.read()
        except urllib.error.HTTPError as e:
            codigo, resp = e.code, e.read()
        js = json.loads(resp) if resp[:1] in (b"{", b"[") else None
        if guardar and js and codigo == esperado:
            V.update({var: js[campo] for var, campo in guardar.items()})
        extra = js.get("mensaje", "") if isinstance(js, dict) and codigo >= 400 else ""
        if nombre == "Lista de espera promovida" and js[0]["estado"] != "INSCRITO":
            codigo, extra = -1, "no se promovió"
        ok = codigo == esperado
        fallos += not ok
        resultados.append({"carpeta": carpeta, "nombre": nombre, "metodo": metodo, "ruta": ruta, "esperado": esperado, "obtenido": codigo, "mensaje": extra})
        print(("OK   " if ok else "FALLA"), codigo, metodo, ruta, "-", nombre, extra)
    (AQUI / "resultados.json").write_text(json.dumps(resultados, ensure_ascii=False, indent=1), encoding="utf-8")
    print(f"\n{len(C) - fallos} de {len(C)} casos correctos")
    return fallos

def coleccion():
    carpetas = {}
    for carpeta, nombre, metodo, ruta, token, cuerpo, esperado, guardar in C:
        guion = [f"pm.test('Responde {esperado}', () => pm.response.to.have.status({esperado}));"]
        for var, campo in (guardar or {}).items():
            guion.append(f"if (pm.response.code === {esperado}) pm.collectionVariables.set('{var}', pm.response.json().{campo});")
        pet = {"method": metodo, "url": "{{gateway}}" + ruta, "header": []}
        if token:
            pet["auth"] = {"type": "bearer", "bearer": [{"key": "token", "value": "{{" + token + "}}", "type": "string"}]}
        if cuerpo:
            pet["header"] = [{"key": "Content-Type", "value": "application/json"}]
            pet["body"] = {"mode": "raw", "raw": json.dumps(cuerpo, ensure_ascii=False, indent=2)}
        carpetas.setdefault("flujo", []).append({"name": f"{len(carpetas.get('flujo', [])) + 1:02d} {nombre}", "request": pet,
                                                 "event": [{"listen": "test", "script": {"exec": guion, "type": "text/javascript"}}]})
    previo = "pm.collectionVariables.set('hoy', new Date().toLocaleDateString('sv-SE'));"
    col = {"info": {"name": "Eventos ITCH - microservicios", "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json"},
           "event": [{"listen": "prerequest", "script": {"exec": [previo], "type": "text/javascript"}}],
           "variable": [{"key": "gateway", "value": "http://localhost:8090"}, {"key": "claveAdmin", "value": ""}, {"key": "clavePrueba", "value": "Prueba12345"}],
           "item": carpetas["flujo"]}
    (AQUI / "EventosITCH.postman_collection.json").write_text(json.dumps(col, ensure_ascii=False, indent=1), encoding="utf-8")

coleccion()
sys.exit(1 if ejecutar() else 0)
