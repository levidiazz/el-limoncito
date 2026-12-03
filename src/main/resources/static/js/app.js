document.addEventListener("DOMContentLoaded", function () {
    document.querySelectorAll("[data-autocerrar]").forEach(function (aviso) {
        var restante = parseInt(aviso.getAttribute("data-autocerrar"), 10) || 5000;
        var inicio = 0;
        var temporizador = null;
        function cerrar() {
            aviso.classList.add("aviso-saliendo");
            setTimeout(function () {
                aviso.remove();
            }, 400);
        }
        function iniciar() {
            inicio = Date.now();
            temporizador = setTimeout(cerrar, restante);
        }
        aviso.addEventListener("mouseenter", function () {
            clearTimeout(temporizador);
            restante -= Date.now() - inicio;
        });
        aviso.addEventListener("mouseleave", iniciar);
        iniciar();
    });
    var ruta = window.location.pathname;
    var enlaces = document.querySelectorAll(".barra-cuerpo a.barra-enlace[href]");
    var mejor = null;
    enlaces.forEach(function (enlace) {
        var destino = new URL(enlace.href, window.location.origin).pathname;
        var coincide = destino === "/" ? ruta === "/" : ruta === destino || ruta.indexOf(destino + "/") === 0;
        if (coincide && (mejor === null || destino.length > mejor.destino.length)) {
            mejor = { enlace: enlace, destino: destino };
        }
    });
    if (mejor !== null) {
        mejor.enlace.classList.add("activo");
        mejor.enlace.setAttribute("aria-current", "page");
    }
    document.querySelectorAll("[data-imprimir]").forEach(function (boton) {
        boton.addEventListener("click", function () {
            window.print();
        });
    });
    var efectivo = document.querySelector("input[data-total]");
    var cambio = document.getElementById("cambio");
    if (efectivo !== null && cambio !== null) {
        var total = parseFloat(efectivo.getAttribute("data-total"));
        var formato = new Intl.NumberFormat("es-MX", { style: "currency", currency: "MXN" });
        efectivo.addEventListener("input", function () {
            var recibido = parseFloat(efectivo.value);
            if (isNaN(recibido)) {
                cambio.textContent = formato.format(0);
                cambio.classList.remove("cifra-alerta");
                return;
            }
            var diferencia = Math.round((recibido - total) * 100) / 100;
            cambio.textContent = diferencia < 0 ? "Faltan " + formato.format(-diferencia) : formato.format(diferencia);
            cambio.classList.toggle("cifra-alerta", diferencia < 0);
        });
    }
    document.querySelectorAll("form[data-confirmar]").forEach(function (formulario) {
        formulario.addEventListener("submit", function (evento) {
            if (!window.confirm(formulario.getAttribute("data-confirmar"))) {
                evento.preventDefault();
            }
        });
    });
    document.querySelectorAll("[data-solo-letras]").forEach(function (campo) {
        var limpiar = function () {
            var limpio = campo.value.replace(/[^\p{L}\s]/gu, "").replace(/\s{2,}/g, " ");
            if (limpio !== campo.value) {
                campo.value = limpio;
            }
        };
        campo.addEventListener("input", limpiar);
        limpiar();
    });
    var campoUsuario = document.querySelector("input[data-verificar-usuario]");
    var estadoUsuario = document.getElementById("estadoUsuario");
    if (campoUsuario !== null && estadoUsuario !== null) {
        var temporizador = null;
        var idActual = campoUsuario.getAttribute("data-id-actual") || "";
        campoUsuario.addEventListener("input", function () {
            clearTimeout(temporizador);
            var valor = campoUsuario.value.trim();
            if (valor === "") {
                estadoUsuario.textContent = "";
                return;
            }
            temporizador = setTimeout(function () {
                var url = "/usuarios/disponible?usuario=" + encodeURIComponent(valor) + (idActual ? "&id=" + idActual : "");
                fetch(url, { credentials: "same-origin" })
                    .then(function (respuesta) { return respuesta.json(); })
                    .then(function (datos) {
                        estadoUsuario.textContent = datos.disponible ? "Nombre de usuario disponible." : "Ese nombre de usuario ya existe.";
                        estadoUsuario.className = "form-text " + (datos.disponible ? "estado-coincide" : "estado-difiere");
                        campoUsuario.setCustomValidity(datos.disponible ? "" : "Ese nombre de usuario ya existe.");
                    })
                    .catch(function () { estadoUsuario.textContent = ""; });
            }, 350);
        });
    }
    var campoPolitica = document.querySelector("input[data-politica-contrasena]");
    var listaPolitica = document.getElementById("politicaContrasena");
    if (campoPolitica !== null && listaPolitica !== null) {
        var marcar = function (regla, cumple, vacio) {
            var item = listaPolitica.querySelector('[data-regla="' + regla + '"]');
            var icono = item.querySelector("i");
            item.classList.toggle("cumple", !vacio && cumple);
            item.classList.toggle("falla", !vacio && !cumple);
            icono.className = "bi " + (vacio ? "bi-circle" : cumple ? "bi-check-circle-fill" : "bi-x-circle-fill");
        };
        var evaluar = function () {
            var v = campoPolitica.value;
            var vacio = v.length === 0;
            marcar("longitud", v.length >= 8 && v.length <= 15, vacio);
            marcar("numero", /\d/.test(v), vacio);
            marcar("especial", /[#$@&]/.test(v), vacio);
            var valida = v.length >= 8 && v.length <= 15 && /\d/.test(v) && /[#$@&]/.test(v);
            campoPolitica.setCustomValidity(vacio || valida ? "" : "La contraseña no cumple la política.");
        };
        campoPolitica.addEventListener("input", evaluar);
        evaluar();
    }
    var campoConfirmacion = document.querySelector("input[data-confirma-contrasena]");
    var estadoConfirmacion = document.getElementById("estadoConfirmacion");
    if (campoConfirmacion !== null && estadoConfirmacion !== null) {
        var principal = document.querySelector(campoConfirmacion.getAttribute("data-confirma-contrasena"));
        var comparar = function () {
            if (campoConfirmacion.value === "") {
                estadoConfirmacion.textContent = "";
                campoConfirmacion.setCustomValidity("");
                return;
            }
            var iguales = campoConfirmacion.value === principal.value;
            estadoConfirmacion.textContent = iguales ? "Las contraseñas coinciden." : "Las contraseñas son diferentes.";
            estadoConfirmacion.className = "form-text " + (iguales ? "estado-coincide" : "estado-difiere");
            campoConfirmacion.setCustomValidity(iguales ? "" : "Las contraseñas son diferentes.");
        };
        campoConfirmacion.addEventListener("input", comparar);
        principal.addEventListener("input", comparar);
    }
    var enlaceNotificaciones = document.getElementById("enlaceNotificaciones");
    if (enlaceNotificaciones !== null) {
        var ultimo = parseInt(enlaceNotificaciones.getAttribute("data-ultimo") || "0", 10);
        var urlNuevas = enlaceNotificaciones.getAttribute("data-url");
        var insignia = document.getElementById("insigniaNotificaciones");
        var contenedor = document.getElementById("contenedorAvisos");
        var enBandeja = window.location.pathname === "/notificaciones";
        var mostrarAviso = function (n) {
            var aviso = document.createElement(n.enlace ? "a" : "div");
            aviso.className = "aviso";
            if (n.enlace) {
                aviso.href = n.enlace;
            }
            var icono = document.createElement("i");
            icono.className = "bi " + n.icono;
            var texto = document.createElement("div");
            var titulo = document.createElement("strong");
            titulo.textContent = n.titulo;
            var mensaje = document.createElement("span");
            mensaje.textContent = n.mensaje;
            texto.appendChild(titulo);
            texto.appendChild(mensaje);
            aviso.appendChild(icono);
            aviso.appendChild(texto);
            contenedor.appendChild(aviso);
            setTimeout(function () { aviso.remove(); }, 9000);
        };
        var consultar = function () {
            fetch(urlNuevas + "?despuesDe=" + ultimo, { credentials: "same-origin", headers: { "Accept": "application/json" } })
                .then(function (respuesta) { return respuesta.ok ? respuesta.json() : null; })
                .then(function (datos) {
                    if (datos === null) {
                        return;
                    }
                    insignia.textContent = datos.pendientes;
                    insignia.classList.toggle("oculto", datos.pendientes === 0);
                    if (datos.nuevas.length > 0) {
                        datos.nuevas.forEach(function (n) {
                            ultimo = Math.max(ultimo, n.id);
                            if (!enBandeja) {
                                mostrarAviso(n);
                            }
                        });
                        if (enBandeja) {
                            window.location.reload();
                        }
                    }
                })
                .catch(function () { });
        };
        setInterval(consultar, 8000);
    }
});
