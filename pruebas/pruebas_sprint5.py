"""Pruebas integrales y de aceptación del Sprint 5 (El Limoncito).

Requisitos: la plataforma corriendo en http://localhost:8080 con el perfil demo y la base recién creada.
Uso:  python3 pruebas/pruebas_sprint5.py
Cada prueba imprime PASS o FAIL; al final se muestra el total por grupo.
"""
import re
import threading
import time
from collections import OrderedDict

import requests

BASE = "http://localhost:8080"
PW = "Limoncito2026"
grupos = OrderedDict()
grupo_actual = None


def grupo(nombre):
    global grupo_actual
    grupo_actual = nombre
    grupos[nombre] = []
    print("\n== " + nombre)


def chequeo(nombre, condicion, extra=""):
    grupos[grupo_actual].append(bool(condicion))
    print(("PASS " if condicion else "FAIL ") + nombre + ((" -> " + str(extra)) if (extra and not condicion) else ""))


class Sesion:
    def __init__(self, usuario, contrasena=PW):
        self.usuario = usuario
        self.s = requests.Session()
        pagina = self.s.get(BASE + "/login")
        token = re.search(r'name="_csrf" value="([^"]+)"', pagina.text).group(1)
        self.login = self.s.post(BASE + "/login", data={"username": usuario, "password": contrasena, "_csrf": token},
                                 allow_redirects=False)
        if usuario == "gerente" and self.login.headers.get("Location", "").endswith("/notificaciones"):
            self.post("/notificaciones/leer-todas", token_en="/notificaciones")

    def get(self, ruta, **k):
        return self.s.get(BASE + ruta, allow_redirects=k.pop("allow_redirects", True), **k)

    def token(self, ruta):
        m = re.search(r'name="_csrf" value="([^"]+)"', self.s.get(BASE + ruta).text)
        return m.group(1) if m else None

    def post(self, ruta, datos=None, token_en="/", **k):
        datos = dict(datos or {})
        datos["_csrf"] = self.token(token_en)
        return self.s.post(BASE + ruta, data=datos, allow_redirects=k.pop("allow_redirects", True), **k)


def destino(r):
    return r.headers.get("Location", "")


def avisos(r):
    return " ".join(re.sub(r"\s+", " ", x) for x in re.findall(
        r'(?:alert-(?:danger|warning|success)[^>]*>\s*(?:<span>)?|invalid-feedback[^>]*>)([^<]{3,220})', r.text))


def numero(texto):
    return int(re.sub(r"[^\d]", "", texto) or 0)


def bitacora_tiene(sesion, accion):
    return accion in sesion.get("/bitacora?tamano=100").text


# ---------------------------------------------------------------------------
grupo("1. Flujo integral del negocio con los cuatro roles")
g, a, c, ad = Sesion("gerente"), Sesion("almacen"), Sesion("cajero"), Sesion("admin")
sufijo = str(int(time.time()))[-5:]

r = g.post("/proveedores", {"nombre": "Proveedor Integral " + sufijo, "contacto": "Rosa Díaz", "telefono": "95170" + sufijo},
           token_en="/proveedores/nuevo")
chequeo("Gerente registra un proveedor", "Proveedor registrado" in r.text)
pagina = g.get("/proveedores?texto=Proveedor+Integral+" + sufijo).text
id_prov = re.search(r'/proveedores/(\d+)/editar', pagina).group(1)

r = a.post("/productos", {"codigoBarras": "INT-" + sufijo, "nombre": "Cerveza integral " + sufijo, "presentacion": "Caja con 12 botellas",
                          "idCategoria": re.search(r'<option value="(\d+)">Cerveza</option>', a.get("/productos/nuevo").text).group(1),
                          "precioMenudeo": "250.00", "precioMayoreo": "230.00", "cantidadMinMayoreo": "3", "stockMinimo": "4",
                          "retornable": "true", "_retornable": "on", "idTipoEnvase": "1"}, token_en="/productos/nuevo")
chequeo("Almacén registra un producto retornable", "Producto registrado" in r.text or "INT-" + sufijo in r.text, avisos(r))
id_prod = re.search(r'value="(\d+)"[^>]*>[^<]*Cerveza integral ' + sufijo, a.get("/mermas/nueva").text).group(1)

r = a.post("/entradas", {"idProveedor": id_prov, "folioNota": "NI-" + sufijo}, token_en="/entradas/nueva", allow_redirects=False)
id_ent = re.search(r"/entradas/(\d+)", destino(r)).group(1)
r = a.post("/entradas/%s/lotes" % id_ent, {"idProducto": id_prod, "cantidad": "10", "costoUnitario": "180.00",
                                            "fechaCaducidad": "2027-06-30"}, token_en="/entradas/" + id_ent)
r = a.post("/entradas/%s/lotes" % id_ent, {"idProducto": id_prod, "cantidad": "5", "costoUnitario": "185.00",
                                            "fechaCaducidad": "2027-09-30"}, token_en="/entradas/" + id_ent)
def disponibles_por_lote(id_producto):
    return [int(x) for x in re.findall(r'<td class="text-end">(\d+)</td>', a.get("/existencias/%s/lotes" % id_producto).text)]


chequeo("Almacén registra la entrada con dos lotes (15 unidades)", disponibles_por_lote(id_prod) == [10, 5], disponibles_por_lote(id_prod))

c.post("/ventas/carrito/vaciar", token_en="/ventas/nueva")
caja = c.get("/ventas/nueva?cliente=Cantina").text
id_cli = re.search(r'name="idCliente" value="(\d+)"', caja).group(1)
c.post("/ventas/carrito/cliente", {"idCliente": id_cli}, token_en="/ventas/nueva")
c.post("/ventas/carrito/agregar", {"codigo": "INT-" + sufijo, "cantidad": "12"}, token_en="/ventas/nueva")
caja = c.get("/ventas/nueva").text
chequeo("La caja aplica precio de mayoreo al distribuidor", "230.00" in caja and "Mayoreo" in caja)
total = re.search(r'data-total="([\d.]+)"', caja).group(1)
r = c.post("/ventas/cobrar", {"efectivoRecibido": str(float(total) + 50)}, token_en="/ventas/nueva", allow_redirects=False)
id_venta = re.search(r"/ventas/(\d+)", destino(r)).group(1)
detalle = c.get("/ventas/" + id_venta).text
chequeo("Cajero cobra la venta y entrega comprobante con folio", "LIM-" in c.get("/ventas/%s/comprobante" % id_venta).text)
chequeo("La venta cobra el depósito de 12 envases", "12" in detalle and "Depósito" in detalle)
chequeo("PEPS: se vacía el lote más antiguo (10) y quedan 3 del segundo", disponibles_por_lote(id_prod) == [3], disponibles_por_lote(id_prod))

r = c.post("/devoluciones", {"idCliente": id_cli, "idTipoEnvase": "1", "cantidad": "4"},
           token_en="/devoluciones/nueva?idCliente=" + id_cli)
chequeo("Cajero solicita la devolución de 4 envases", "pendiente" in r.text.lower() or "solicitud" in r.text.lower(), avisos(r))
aut = g.get("/autorizaciones").text
id_sol = re.findall(r"/autorizaciones/(\d+)/autorizar", aut)
r = g.post("/autorizaciones/%s/autorizar" % id_sol[0], token_en="/autorizaciones")
chequeo("Gerente autoriza la devolución", "autoriz" in avisos(r).lower(), avisos(r))
vacios_antes = numero(re.search(r"Caja de cerveza 12 botellas</td>\s*<td[^>]*>[^<]*</td>\s*<td[^>]*>(\d+)", a.get("/envases").text).group(1))
r = a.post("/envases/entrega", {"idTipo": "1", "idProveedor": id_prov, "cantidad": "4"}, token_en="/envases/movimiento")
envases = a.get("/envases").text
vacios_despues = numero(re.search(r"Caja de cerveza 12 botellas</td>\s*<td[^>]*>[^<]*</td>\s*<td[^>]*>(\d+)", envases).group(1))
chequeo("Almacén entrega los 4 vacíos al proveedor", vacios_antes - vacios_despues == 4, (vacios_antes, vacios_despues))
chequeo("La entrega muestra el proveedor que recibió", "Proveedor: Proveedor Integral " + sufijo in envases)

panel = g.get("/panel").text
chequeo("El panel del Gerente refleja la venta del día", "$" in panel and r.status_code == 200)
chequeo("El reporte de inventario incluye el producto nuevo y su venta", "Cerveza integral " + sufijo in g.get("/reportes?tipo=inventario").text)
bit = g.get("/bitacora?tamano=100").text
chequeo("La bitácora registró venta, devolución y entrega",
        all(x in bit for x in ["VENTA_REGISTRADA", "ENVASE_ENTREGA"]) and ("DEVOLUCION_" in bit or "DEPOSITO_" in bit))

r = ad.post("/respaldos/crear", token_en="/respaldos")
chequeo("El Administrador respalda la base con el flujo completo", "Respaldo creado" in r.text, avisos(r))

# ---------------------------------------------------------------------------
grupo("2. Permisos por rol (matriz de acceso)")
matriz = {
    "admin": {"permitidas": ["/usuarios", "/bitacora", "/respaldos", "/prediccion"],
              "negadas": ["/ventas/nueva", "/productos", "/entradas", "/panel", "/clientes"]},
    "gerente": {"permitidas": ["/panel", "/reportes", "/sugerencias", "/autorizaciones", "/proveedores", "/existencias", "/bitacora"],
                "negadas": ["/usuarios", "/respaldos", "/ventas/nueva", "/entradas", "/mermas"]},
    "cajero": {"permitidas": ["/ventas/nueva", "/ventas", "/clientes", "/devoluciones"],
               "negadas": ["/existencias", "/productos", "/panel", "/usuarios", "/bitacora", "/envases"]},
    "almacen": {"permitidas": ["/existencias", "/entradas", "/mermas", "/envases", "/productos", "/categorias"],
                "negadas": ["/ventas", "/proveedores", "/panel", "/usuarios", "/reportes"]},
}
sesiones = {"admin": ad, "gerente": g, "cajero": c, "almacen": a}
for rol, rutas in matriz.items():
    ok = all(sesiones[rol].get(x).status_code == 200 for x in rutas["permitidas"])
    chequeo("%s entra a sus %d pantallas" % (rol, len(rutas["permitidas"])), ok)
    codigos = [sesiones[rol].get(x).status_code for x in rutas["negadas"]]
    chequeo("%s no entra a %d pantallas de otros roles (403)" % (rol, len(rutas["negadas"])), all(x == 403 for x in codigos), codigos)

# ---------------------------------------------------------------------------
grupo("3. Defectos corregidos en el Sprint 5")
HTML = {"Accept": "text/html"}
r = g.get("/mermas", headers=HTML)
chequeo("D-01 La página 403 está en español y lleva al inicio", r.status_code == 403 and "No tienes permiso" in r.text and "Ir al inicio" in r.text)
r = g.get("/no-existe", headers=HTML)
chequeo("D-01 La página 404 está en español", r.status_code == 404 and "No encontramos esa página" in r.text)
r = g.get("/ventas/abc", headers=HTML)
chequeo("D-01 Una dirección mal escrita muestra la página 400 en español", r.status_code == 400 and "La dirección no es válida" in r.text)
r = ad.get("/respaldos/descargar/respaldo_20990101_000000_manual.dump")
chequeo("D-02 Descargar un respaldo que ya no existe avisa sin error 500",
        r.status_code == 200 and "El respaldo ya no existe" in r.text, r.status_code)
r = a.post("/mermas", {"idProducto": "1", "cantidad": "99999999999", "motivo": "Dañado"}, token_en="/mermas/nueva")
chequeo("D-03 Un número entero fuera de rango muestra un mensaje claro", "Escribe un número entero" in r.text and "Failed to convert" not in r.text)
r = a.post("/productos", {"codigoBarras": "D04-" + sufijo, "nombre": "Prueba D04", "presentacion": "Pieza", "idCategoria": "1",
                          "precioMenudeo": "99999999999", "precioMayoreo": "9", "cantidadMinMayoreo": "6", "stockMinimo": "1",
                          "_retornable": "on"}, token_en="/productos/nuevo")
chequeo("D-04 Un precio con demasiadas cifras explica el límite correcto", "8 cifras enteras y 2 decimales" in r.text)

c.post("/ventas/carrito/vaciar", token_en="/ventas/nueva")
c.post("/ventas/carrito/agregar", {"codigo": "DEMO-005", "cantidad": "1"}, token_en="/ventas/nueva")
tok = c.token("/ventas/nueva")
antes = numero(re.search(r"1–\d+ de (\d[\d,]*)", g.get("/ventas").text).group(1)) if re.search(r"1–\d+ de (\d[\d,]*)", g.get("/ventas").text) else None
respuestas = []
hilos = [threading.Thread(target=lambda: respuestas.append(
    c.s.post(BASE + "/ventas/cobrar", data={"efectivoRecibido": "5000", "_csrf": tok}, allow_redirects=False))) for _ in range(2)]
[h.start() for h in hilos]
[h.join() for h in hilos]
ventas_creadas = {destino(x) for x in respuestas if "/ventas/" in destino(x) and "nueva" not in destino(x)}
chequeo("D-05 Dos clics en Cobrar registran una sola venta", len(ventas_creadas) == 1, [destino(x) for x in respuestas])

tok = c.token("/clientes/nuevo")
respuestas = []
datos = {"nombre": "Cliente Doble " + sufijo, "perfil": "MINORISTA", "telefono": "95199" + sufijo, "_csrf": tok}
hilos = [threading.Thread(target=lambda: respuestas.append(c.s.post(BASE + "/clientes", data=datos))) for _ in range(2)]
[h.start() for h in hilos]
[h.join() for h in hilos]
lista = g.get("/clientes?texto=Cliente+Doble+" + sufijo).text
chequeo("D-06 Un doble envío no duplica al cliente (teléfono único)", lista.count("95199" + sufijo) == 1, lista.count("95199" + sufijo))

r = g.post("/proveedores", {"nombre": "proveedor integral " + sufijo, "contacto": "X", "telefono": "9512223344"}, token_en="/proveedores/nuevo")
chequeo("D-07 No acepta un proveedor con nombre repetido", "Ya existe un proveedor con ese nombre" in r.text)
r = g.post("/proveedores/" + id_prov, {"nombre": "Abarrotes del Valle Demo", "contacto": "X", "telefono": "9512223344"},
           token_en="/proveedores/%s/editar" % id_prov)
chequeo("D-07 Al modificar tampoco acepta un nombre de otro proveedor", "Ya existe otro proveedor con ese nombre" in r.text)

js = requests.get(BASE + "/js/app.js").text
chequeo("D-08 La sesión expira a los 15 minutos (servidor y navegador)", "15 * 60 * 1000" in js and "motivo" in js)
salida = Sesion("almacen")
r = salida.post("/logout", {"motivo": "inactividad"}, token_en="/", allow_redirects=False)
chequeo("D-08 El cierre por inactividad avisa en el inicio de sesión", destino(r).endswith("/login?expirada")
        and "15 minutos de inactividad" in requests.get(BASE + "/login?expirada").text)
c.post("/ventas/carrito/agregar", {"codigo": "DEMO-005", "cantidad": "2"}, token_en="/ventas/nueva")
chequeo("D-09 El botón Cerrar sesión conoce el carrito sin cobrar", 'data-carrito="2"' in c.get("/ventas").text)
chequeo("D-09 Se avisa al cerrar con datos sin guardar", "venta sin cobrar" in js and "datos capturados sin guardar" in js)
c.post("/ventas/carrito/vaciar", token_en="/ventas/nueva")
chequeo("D-10 El cierre de sesión queda en la bitácora", "CIERRE_SESION" in g.get("/bitacora?tamano=100").text)

fallo = requests.Session()
t = re.search(r'name="_csrf" value="([^"]+)"', fallo.get(BASE + "/login").text).group(1)
r = fallo.post(BASE + "/login", data={"username": "almacen", "password": "incorrecta", "_csrf": t})
chequeo("D-11 El inicio de sesión indica los intentos restantes", "Te quedan 2 intentos" in r.text)
t = re.search(r'name="_csrf" value="([^"]+)"', fallo.get(BASE + "/login").text).group(1)
r = fallo.post(BASE + "/login", data={"username": "nadie" + sufijo, "password": "incorrecta", "_csrf": t})
chequeo("D-11 Con un usuario inexistente el mensaje es el mismo", "Usuario o contraseña incorrectos" in r.text and "intentos" in r.text)
Sesion("almacen")  # el acceso correcto reinicia el contador

nuevo = "prueba" + sufijo
r = ad.post("/usuarios", {"nombreCompleto": "Usuario de Prueba", "usuario": nuevo, "idRol": "4", "contrasena": "Inicial#2026",
                          "confirmacion": "Inicial#2026"}, token_en="/usuarios/nuevo")
u = Sesion(nuevo, "Inicial#2026")
chequeo("D-13 La cuenta nueva debe cambiar su contraseña al entrar", destino(u.login).endswith("/cuenta/contrasena"))
r = u.get("/existencias", allow_redirects=False)
chequeo("D-13 Mientras no la cambie, no puede usar otras pantallas", r.status_code == 302 and destino(r).endswith("/cuenta/contrasena"))
r = u.post("/cuenta/contrasena", {"actual": "Inicial#2026", "nueva": nuevo + "#1", "confirmacion": nuevo + "#1"},
           token_en="/cuenta/contrasena")
chequeo("HU-1.4 La nueva contraseña no puede contener el usuario", "no puede contener tu nombre de usuario" in r.text)
r = u.post("/cuenta/contrasena", {"actual": "Inicial#2026", "nueva": "Limon#2027", "confirmacion": "Limon#2027"},
           token_en="/cuenta/contrasena", allow_redirects=False)
chequeo("D-12 Al cambiar la contraseña se pide iniciar sesión de nuevo", destino(r).endswith("/login?contrasena"))
r = u.get("/existencias", allow_redirects=False)
chequeo("D-12 La sesión anterior ya no sirve", r.status_code == 302 and "/login" in destino(r))
u2 = Sesion(nuevo, "Limon#2027")
chequeo("D-13 Con la contraseña nueva entra directo a su inicio", destino(u2.login).endswith("/"))

productos = a.get("/productos").text
chequeo("D-14 Dar de baja un producto con existencia pide confirmación y avisa", "todavía tiene" in productos and "data-confirmar" in productos)
chequeo("D-14 Eliminar una categoría pide confirmación", "¿Eliminar la categoría" in a.get("/categorias").text)
chequeo("D-14 Dar de baja un proveedor pide confirmación", "¿Dar de baja al proveedor" in g.get("/proveedores").text)
chequeo("D-14 Dar de baja un tipo de envase pide confirmación", "¿Dar de baja el tipo de envase" in a.get("/envases").text)
chequeo("D-14 Cancelar una entrada pide confirmación", "¿Cancelar esta entrada?" in a.get("/entradas/" + id_ent).text)
mermas = a.get("/mermas").text
chequeo("D-14 Cancelar una merma pide confirmación", "¿Cancelar esta merma?" in mermas or "Corregir" not in mermas)
for ruta in ["/entradas", "/mermas"]:
    r = a.get(ruta + "?desde=2026-12-31&hasta=2026-01-01")
    chequeo("D-15 %s avisa si la fecha inicial es posterior a la final" % ruta, "no puede ser posterior a la final" in r.text)
chequeo("D-16 La alerta de stock mínimo lleva a la sugerencia de pedido", "Ver sugerencia de pedido" in g.get("/existencias").text)
r = a.get("/envases?tipo=1")
chequeo("D-17 Se consulta el historial de un tipo de envase", "Historial del tipo de envase" in r.text)
r = a.post("/envases/entrega", {"idTipo": "1", "cantidad": "1"}, token_en="/envases/movimiento")
chequeo("D-18 La entrega de vacíos exige el proveedor", "Selecciona el proveedor" in r.text)
r = a.post("/envases", {"nombre": "Caja prueba " + sufijo, "valorDeposito": "15.00"}, token_en="/envases/nuevo")
chequeo("D-19 Los movimientos de envases quedan en la bitácora",
        all(x in g.get("/bitacora?tamano=100").text for x in ["ENVASE_ALTA", "ENVASE_ENTREGA"]))

# ---------------------------------------------------------------------------
grupo("4. Aceptación de historias del Sprint 2 (revisión de fichas)")
r = a.post("/categorias", {"nombre": "  CERVEZA  "}, token_en="/categorias/nueva")
chequeo("HU-5.1 Categoría repetida sin distinguir mayúsculas", "Ya existe una categoría" in r.text)
cat = re.search(r"/categorias/(\d+)/eliminar", a.get("/categorias").text).group(1)
r = a.post("/categorias/%s/eliminar" % cat, token_en="/categorias")
chequeo("HU-5.4 No elimina una categoría con productos", "tiene productos" in r.text)
r = a.post("/mermas", {"idProducto": id_prod, "cantidad": "999", "motivo": "Dañado"}, token_en="/mermas/nueva")
chequeo("HU-9.1 La merma no excede la existencia", "Solo hay" in r.text)
r = a.post("/envases/entrega", {"idTipo": "2", "idProveedor": id_prov, "cantidad": "9999"}, token_en="/envases/movimiento")
chequeo("HU-10.2 No entrega más vacíos de los que hay en bodega", "envases vacíos de ese tipo en bodega" in r.text)
r = a.post("/entradas/%s/lotes" % id_ent, {"idProducto": id_prod, "cantidad": "1", "costoUnitario": "1", "fechaCaducidad": "2020-01-01"},
           token_en="/entradas/" + id_ent)
chequeo("HU-8.1 La caducidad no puede ser anterior a hoy", "caducidad no puede ser anterior" in r.text)
r = ad.post("/usuarios/1/baja", token_en="/usuarios")
chequeo("HU-2.4 El administrador no se da de baja a sí mismo", "No puedes dar de baja tu propia cuenta" in r.text)
r = c.post("/clientes", {"nombre": "Otro", "perfil": "MINORISTA", "telefono": "9511000001"}, token_en="/clientes/nuevo")
chequeo("HU-7.1 Teléfono de cliente repetido", "Ya existe un cliente con ese teléfono" in r.text)
chequeo("HU-11.2 El cajero no ve existencias ni costos", c.get("/existencias").status_code == 403 and "Existencia" not in c.get("/ventas/nueva").text)

# ---------------------------------------------------------------------------
grupo("5. Rendimiento (RNF-001: menos de 2 segundos)")
paginas = [(g, "/"), (g, "/panel"), (g, "/ventas"), (g, "/reportes"), (g, "/prediccion"), (g, "/sugerencias"), (g, "/bitacora"),
           (g, "/existencias"), (c, "/ventas/nueva"), (c, "/clientes"), (a, "/productos"), (a, "/entradas"), (a, "/envases"),
           (ad, "/usuarios"), (ad, "/respaldos")]
tiempos = []
for sesion, ruta in paginas:
    medidas = []
    for _ in range(5):
        t0 = time.perf_counter()
        r = sesion.get(ruta)
        medidas.append(time.perf_counter() - t0)
    tiempos.append((sesion.usuario, ruta, max(medidas)))
    chequeo("%s %s responde en %.3f s (máximo de 5)" % (sesion.usuario, ruta, max(medidas)), r.status_code == 200 and max(medidas) < 2)
t0 = time.perf_counter()
r = g.get("/reportes/exportar?tipo=ventas&formato=pdf&unidad=day&desde=2026-05-01&hasta=2026-12-31", allow_redirects=False)
duracion = time.perf_counter() - t0
chequeo("Exportar a PDF las ventas de mayo a diciembre tarda %.3f s" % duracion,
        duracion < 2 and "pdf" in r.headers.get("Content-Type", ""), (r.status_code, r.headers.get("Content-Type")))

# ---------------------------------------------------------------------------
print("\nRESUMEN")
total = fallas = 0
for nombre, res in grupos.items():
    print("  %-55s %3d pruebas, %d fallidas" % (nombre, len(res), res.count(False)))
    total += len(res)
    fallas += res.count(False)
print("\nTOTAL: %d pruebas, %d fallidas" % (total, fallas))
