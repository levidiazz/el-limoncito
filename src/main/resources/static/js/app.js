/* Sprint 5: cuadro de confirmación propio, con los colores de la plataforma, en lugar del aviso del navegador. */
window.limoncitoConfirmar = function (mensaje, alAceptar, textoBoton) {
    var anterior = document.getElementById("modalConfirmar");
    if (anterior) {
        anterior.remove();
    }
    var modal = document.createElement("div");
    modal.className = "modal fade";
    modal.id = "modalConfirmar";
    modal.tabIndex = -1;
    modal.setAttribute("aria-modal", "true");
    modal.setAttribute("role", "dialog");
    modal.innerHTML = '<div class="modal-dialog modal-dialog-centered"><div class="modal-content">'
        + '<div class="modal-header"><h2 class="modal-title h6"><i class="bi bi-exclamation-triangle me-2"></i>Confirma la acción</h2>'
        + '<button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Cerrar"></button></div>'
        + '<div class="modal-body"></div>'
        + '<div class="modal-footer"><button type="button" class="btn btn-secundario" data-bs-dismiss="modal">Cancelar</button>'
        + '<button type="button" class="btn btn-peligro" data-aceptar></button></div></div></div>';
    modal.querySelector(".modal-body").textContent = mensaje;
    modal.querySelector("[data-aceptar]").textContent = textoBoton || "Sí, continuar";
    document.body.appendChild(modal);
    var instancia = new bootstrap.Modal(modal);
    modal.querySelector("[data-aceptar]").addEventListener("click", function () {
        instancia.hide();
        alAceptar();
    });
    modal.addEventListener("hidden.bs.modal", function () { modal.remove(); });
    instancia.show();
};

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
            if (formulario.dataset.confirmado === "1") {
                delete formulario.dataset.confirmado;
                return;
            }
            evento.preventDefault();
            var boton = evento.submitter;
            window.limoncitoConfirmar(formulario.getAttribute("data-confirmar"), function () {
                formulario.dataset.confirmado = "1";
                if (formulario.requestSubmit) {
                    formulario.requestSubmit(boton || undefined);
                } else {
                    formulario.submit();
                }
            }, formulario.getAttribute("data-confirmar-boton"));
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
                        campoUsuario.dispatchEvent(new Event("validez"));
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

(function () {
    var TAMANOS = [10, 25, 50, 100];
    var CLAVE = "limoncito.filasPorPagina";

    function tamanoGuardado() {
        try {
            var valor = parseInt(window.localStorage.getItem(CLAVE), 10);
            return TAMANOS.indexOf(valor) >= 0 ? valor : 10;
        } catch (e) {
            return 10;
        }
    }

    function guardarTamano(valor) {
        try {
            window.localStorage.setItem(CLAVE, String(valor));
        } catch (e) {
        }
    }

    function esFilaMensaje(fila) {
        return fila.cells.length === 1 && fila.cells[0].colSpan > 1;
    }

    function crearBoton(texto, etiqueta, deshabilitado, activo, accion) {
        var boton = document.createElement("button");
        boton.type = "button";
        boton.className = "btn btn-sm " + (activo ? "btn-principal" : "btn-secundario");
        boton.textContent = texto;
        boton.setAttribute("aria-label", etiqueta);
        if (activo) {
            boton.setAttribute("aria-current", "page");
        }
        boton.disabled = deshabilitado;
        boton.addEventListener("click", accion);
        return boton;
    }

    function paginasVisibles(actual, total) {
        var paginas = [];
        var inicio = Math.max(1, actual - 2);
        var fin = Math.min(total, actual + 2);
        if (inicio > 1) {
            paginas.push(1);
            if (inicio > 2) {
                paginas.push(null);
            }
        }
        for (var i = inicio; i <= fin; i++) {
            paginas.push(i);
        }
        if (fin < total) {
            if (fin < total - 1) {
                paginas.push(null);
            }
            paginas.push(total);
        }
        return paginas;
    }

    function crearSelector(valor, alCambiar) {
        var etiqueta = document.createElement("label");
        etiqueta.className = "paginador-tamano";
        etiqueta.appendChild(document.createTextNode("Mostrar"));
        var selector = document.createElement("select");
        selector.className = "form-select form-select-sm";
        selector.setAttribute("aria-label", "Registros por página");
        TAMANOS.forEach(function (n) {
            var opcion = document.createElement("option");
            opcion.value = String(n);
            opcion.textContent = String(n);
            opcion.selected = n === valor;
            selector.appendChild(opcion);
        });
        selector.addEventListener("change", function () {
            alCambiar(parseInt(selector.value, 10));
        });
        etiqueta.appendChild(selector);
        etiqueta.appendChild(document.createTextNode("por página"));
        return etiqueta;
    }

    function paginarTabla(tabla) {
        var filas = [];
        var cuerpos = Array.prototype.filter.call(tabla.tBodies, function (cuerpo) {
            return Array.prototype.some.call(cuerpo.rows, function (fila) {
                return !esFilaMensaje(fila);
            });
        });
        if (cuerpos.length > 1) {
            filas = cuerpos;
        } else {
            cuerpos.forEach(function (cuerpo) {
                Array.prototype.forEach.call(cuerpo.rows, function (fila) {
                    if (!fila.classList.contains("collapse") && !esFilaMensaje(fila)) {
                        filas.push(fila);
                    }
                });
            });
        }
        if (filas.length === 0) {
            return;
        }
        var colapsables = tabla.querySelectorAll("tbody tr.collapse");
        var tamano = tamanoGuardado();
        var pagina = 1;
        var paginador = document.createElement("div");
        paginador.className = "paginador";
        var contenedor = tabla.parentElement.classList.contains("table-responsive") ? tabla.parentElement : tabla;
        var panel = contenedor.parentElement;
        if (panel && panel.classList.contains("panel") && panel.querySelectorAll("table").length === 1) {
            contenedor = panel;
        }
        contenedor.insertAdjacentElement("afterend", paginador);

        function pintar() {
            var totalPaginas = Math.max(1, Math.ceil(filas.length / tamano));
            pagina = Math.min(Math.max(pagina, 1), totalPaginas);
            var desde = (pagina - 1) * tamano;
            var hasta = Math.min(desde + tamano, filas.length);
            filas.forEach(function (fila, i) {
                fila.hidden = i < desde || i >= hasta;
            });
            Array.prototype.forEach.call(colapsables, function (fila) {
                fila.classList.remove("show");
            });
            paginador.innerHTML = "";
            paginador.appendChild(crearSelector(tamano, function (nuevo) {
                tamano = nuevo;
                guardarTamano(nuevo);
                pagina = 1;
                pintar();
            }));
            var info = document.createElement("span");
            info.className = "paginador-info";
            info.textContent = (desde + 1) + "–" + hasta + " de " + filas.length;
            paginador.appendChild(info);
            var botones = document.createElement("nav");
            botones.className = "paginador-botones";
            botones.setAttribute("aria-label", "Paginación");
            botones.appendChild(crearBoton("‹", "Página anterior", pagina === 1, false, function () {
                pagina--;
                pintar();
            }));
            paginasVisibles(pagina, totalPaginas).forEach(function (n) {
                if (n === null) {
                    var puntos = document.createElement("span");
                    puntos.className = "paginador-puntos";
                    puntos.textContent = "…";
                    botones.appendChild(puntos);
                } else {
                    botones.appendChild(crearBoton(String(n), "Página " + n, false, n === pagina, function () {
                        pagina = n;
                        pintar();
                    }));
                }
            });
            botones.appendChild(crearBoton("›", "Página siguiente", pagina === totalPaginas, false, function () {
                pagina++;
                pintar();
            }));
            paginador.appendChild(botones);
        }

        pintar();
    }

    document.addEventListener("DOMContentLoaded", function () {
        document.querySelectorAll("main table.table:not([data-sin-paginar])").forEach(paginarTabla);
        document.querySelectorAll("[data-paginador-servidor]").forEach(function (contenedor) {
            var selector = contenedor.querySelector("select[name=tamano]");
            if (selector) {
                selector.addEventListener("change", function () {
                    guardarTamano(parseInt(selector.value, 10));
                    selector.form.submit();
                });
            }
        });
    });
})();

(function () {
    var SELECTOR_CAMPOS = "input:not([type=hidden]):not([type=submit]):not([type=button]), select, textarea";

    function etiquetaDe(campo) {
        if (campo.id) {
            var etiqueta = document.querySelector('label[for="' + campo.id + '"]');
            if (etiqueta) {
                return etiqueta;
            }
        }
        return campo.closest("label");
    }

    function esObligatorio(campo) {
        if (campo.required) {
            return true;
        }
        var condicion = campo.getAttribute("data-requerido-si");
        if (condicion) {
            var control = document.querySelector(condicion);
            return control !== null && control.checked;
        }
        return false;
    }

    function estaVacio(campo) {
        if (campo.type === "checkbox" || campo.type === "radio") {
            return false;
        }
        return campo.value.trim() === "";
    }

    function mensajeDe(campo) {
        if (estaVacio(campo)) {
            return "Este campo es obligatorio.";
        }
        if (campo.validity.patternMismatch && campo.getAttribute("data-mensaje-patron")) {
            return campo.getAttribute("data-mensaje-patron");
        }
        return campo.validationMessage || "Revisa este dato.";
    }

    function contenedorError(campo) {
        var contenedor = campo.parentElement;
        var error = contenedor.querySelector(".error-obligatorio");
        if (!error) {
            error = document.createElement("div");
            error.className = "invalid-feedback error-obligatorio";
            campo.insertAdjacentElement("afterend", error);
        }
        return error;
    }

    function marcarError(campo, mensaje) {
        campo.classList.add("is-invalid");
        var servidor = campo.parentElement.querySelector(".invalid-feedback:not(.error-obligatorio)");
        if (servidor && servidor.textContent.trim() !== "") {
            servidor.style.display = "none";
        }
        contenedorError(campo).textContent = mensaje;
    }

    function limpiarError(campo) {
        campo.classList.remove("is-invalid");
        var error = campo.parentElement.querySelector(".error-obligatorio");
        if (error) {
            error.textContent = "";
        }
    }

    function estaCompleto(campo) {
        if (campo.disabled) {
            return false;
        }
        if (!esObligatorio(campo)) {
            return estaVacio(campo) || campo.checkValidity();
        }
        return !estaVacio(campo) && campo.checkValidity();
    }

    function prepararFormulario(formulario) {
        var campos = Array.prototype.filter.call(formulario.querySelectorAll(SELECTOR_CAMPOS), function (campo) {
            return !campo.closest("[data-fuera-de-secuencia]");
        });
        if (campos.length === 0) {
            return;
        }
        campos.forEach(function (campo) {
            var etiqueta = etiquetaDe(campo);
            if (etiqueta && (campo.required || campo.hasAttribute("data-requerido-si"))) {
                etiqueta.classList.add("etiqueta-obligatoria");
            }
        });
        if (!formulario.querySelector(".leyenda-obligatorios")) {
            var leyenda = document.createElement("p");
            leyenda.className = "leyenda-obligatorios";
            leyenda.innerHTML = "Los campos marcados con <span class=\"asterisco\">*</span> son obligatorios. Llénalos en orden: cada campo se habilita al completar el anterior.";
            formulario.insertBefore(leyenda, formulario.firstElementChild);
        }

        function actualizarSecuencia() {
            var bloqueado = false;
            campos.forEach(function (campo) {
                if (bloqueado) {
                    if (!campo.disabled) {
                        campo.disabled = true;
                        campo.setAttribute("data-bloqueado-secuencia", "");
                        campo.title = "Primero completa el campo anterior.";
                    }
                    return;
                }
                if (campo.hasAttribute("data-bloqueado-secuencia")) {
                    campo.disabled = false;
                    campo.removeAttribute("data-bloqueado-secuencia");
                    campo.removeAttribute("title");
                }
                if (!estaCompleto(campo)) {
                    bloqueado = true;
                }
            });
        }

        campos.forEach(function (campo) {
            var revisar = function () {
                if (campo.classList.contains("is-invalid") && estaCompleto(campo)) {
                    limpiarError(campo);
                }
                actualizarSecuencia();
            };
            campo.addEventListener("input", revisar);
            campo.addEventListener("change", revisar);
            campo.addEventListener("validez", revisar);
            campo.addEventListener("blur", function () {
                if (esObligatorio(campo) && estaVacio(campo)) {
                    marcarError(campo, "Este campo es obligatorio.");
                }
            });
        });

        formulario.addEventListener("submit", function (evento) {
            var primero = null;
            campos.forEach(function (campo) {
                if (campo.hasAttribute("data-bloqueado-secuencia")) {
                    campo.disabled = false;
                }
                var valido = esObligatorio(campo) ? !estaVacio(campo) && campo.checkValidity()
                    : estaVacio(campo) || campo.checkValidity();
                if (!valido) {
                    marcarError(campo, mensajeDe(campo));
                    if (primero === null) {
                        primero = campo;
                    }
                } else if (campo.value && typeof campo.value === "string" && campo.type !== "password" && campo.type !== "file") {
                    if (campo.tagName !== "SELECT" && campo.type !== "checkbox") {
                        campo.value = campo.value.trim();
                    }
                }
            });
            if (primero !== null) {
                evento.preventDefault();
                evento.stopImmediatePropagation();
                actualizarSecuencia();
                primero.disabled = false;
                primero.focus();
            }
        }, true);

        actualizarSecuencia();
    }

    document.addEventListener("DOMContentLoaded", function () {
        document.querySelectorAll("form[data-registro]").forEach(prepararFormulario);
    });
})();

(function () {
    var CODIGO39 = {
        "0": "nnnwwnwnn", "1": "wnnwnnnnw", "2": "nnwwnnnnw", "3": "wnwwnnnnn", "4": "nnnwwnnnw",
        "5": "wnnwwnnnn", "6": "nnwwwnnnn", "7": "nnnwnnwnw", "8": "wnnwnnwnn", "9": "nnwwnnwnn",
        "A": "wnnnnwnnw", "B": "nnwnnwnnw", "C": "wnwnnwnnn", "D": "nnnnwwnnw", "E": "wnnnwwnnn",
        "F": "nnwnwwnnn", "G": "nnnnnwwnw", "H": "wnnnnwwnn", "I": "nnwnnwwnn", "J": "nnnnwwwnn",
        "K": "wnnnnnnww", "L": "nnwnnnnww", "M": "wnwnnnnwn", "N": "nnnnwnnww", "O": "wnnnwnnwn",
        "P": "nnwnwnnwn", "Q": "nnnnnnwww", "R": "wnnnnnwwn", "S": "nnwnnnwwn", "T": "nnnnwnwwn",
        "U": "wwnnnnnnw", "V": "nwwnnnnnw", "W": "wwwnnnnnn", "X": "nwnnwnnnw", "Y": "wwnnwnnnn",
        "Z": "nwwnwnnnn", "-": "nwnnnnwnw", ".": "wwnnnnwnn", " ": "nwwnnnwnn", "*": "nwnnwnwnn"
    };

    function dibujar(contenedor) {
        var texto = "*" + contenedor.getAttribute("data-codigo-barras").toUpperCase() + "*";
        var angosta = 2;
        var ancha = 5;
        var x = 0;
        var barras = [];
        for (var i = 0; i < texto.length; i++) {
            var patron = CODIGO39[texto.charAt(i)];
            if (!patron) {
                continue;
            }
            for (var j = 0; j < 9; j++) {
                var ancho = patron.charAt(j) === "w" ? ancha : angosta;
                if (j % 2 === 0) {
                    barras.push('<rect x="' + x + '" y="0" width="' + ancho + '" height="60"/>');
                }
                x += ancho;
            }
            x += angosta;
        }
        contenedor.innerHTML = '<svg viewBox="0 0 ' + x + ' 60" preserveAspectRatio="none" aria-hidden="true" fill="#1a1a1a">'
            + barras.join("") + "</svg>";
    }

    document.addEventListener("DOMContentLoaded", function () {
        document.querySelectorAll("[data-codigo-barras]").forEach(dibujar);
    });
})();

/* ===== Sprint 5: correcciones de las pruebas integrales ===== */
(function () {
    var formSalida = document.getElementById("formSalida");

    // D-09: formularios con cambios sin guardar (HU-1.2b y HU-1.2d).
    var hayCambios = false;
    document.querySelectorAll("form[data-registro]").forEach(function (formulario) {
        formulario.addEventListener("input", function () { hayCambios = true; });
        formulario.addEventListener("change", function () { hayCambios = true; });
        formulario.addEventListener("submit", function () { hayCambios = false; });
    });

    // D-05 y D-06: un formulario se envía una sola vez aunque se pulse dos veces el botón.
    document.addEventListener("submit", function (evento) {
        var formulario = evento.target;
        if (evento.defaultPrevented || (formulario.method || "get").toLowerCase() !== "post") {
            return;
        }
        if (formulario.dataset.enviando === "1") {
            evento.preventDefault();
            return;
        }
        formulario.dataset.enviando = "1";
        setTimeout(function () {
            formulario.querySelectorAll("button[type=submit], input[type=submit]").forEach(function (boton) {
                boton.disabled = true;
                if (boton.tagName === "BUTTON" && !boton.querySelector(".spinner-border")) {
                    boton.insertAdjacentHTML("afterbegin", '<span class="spinner-border spinner-border-sm me-1" aria-hidden="true"></span>');
                }
            });
        }, 0);
    });
    window.addEventListener("pageshow", function () {
        document.querySelectorAll("form[data-enviando]").forEach(function (formulario) {
            delete formulario.dataset.enviando;
            formulario.querySelectorAll("button[type=submit], input[type=submit]").forEach(function (boton) {
                boton.disabled = false;
                var giro = boton.querySelector(".spinner-border");
                if (giro) { giro.remove(); }
            });
        });
    });

    if (!formSalida) {
        return;
    }

    // D-09: al cerrar sesión se avisa si hay una venta sin cobrar o cambios sin guardar (HU-1.2).
    var porInactividad = false;
    formSalida.addEventListener("submit", function (evento) {
        if (porInactividad) {
            return;
        }
        var unidades = parseInt(formSalida.getAttribute("data-carrito") || "0", 10);
        var mensaje = null;
        if (unidades > 0) {
            mensaje = "Hay una venta sin cobrar con " + unidades + (unidades === 1 ? " unidad" : " unidades")
                + " en el carrito. Si cierras sesión, el carrito se perderá. ¿Cerrar sesión?";
        } else if (hayCambios) {
            mensaje = "Tienes datos capturados sin guardar. Si cierras sesión, se perderán. ¿Cerrar sesión?";
        }
        if (mensaje && formSalida.dataset.confirmado !== "1") {
            evento.preventDefault();
            window.limoncitoConfirmar(mensaje, function () {
                formSalida.dataset.confirmado = "1";
                formSalida.submit();
            }, "Cerrar sesión");
        }
    });

    // D-08: la sesión se cierra a los 15 minutos sin actividad; se avisa un minuto antes (HU-1.1).
    var LIMITE = 15 * 60 * 1000;
    var AVISO = 14 * 60 * 1000;
    var ultimaActividad = Date.now();
    var aviso = null;
    var registrarActividad = function () {
        ultimaActividad = Date.now();
        if (aviso) {
            aviso.remove();
            aviso = null;
        }
    };
    ["click", "keydown", "scroll", "touchstart", "mousemove"].forEach(function (tipo) {
        document.addEventListener(tipo, registrarActividad, { passive: true });
    });
    setInterval(function () {
        var inactivo = Date.now() - ultimaActividad;
        if (inactivo >= LIMITE) {
            porInactividad = true;
            var motivo = document.createElement("input");
            motivo.type = "hidden";
            motivo.name = "motivo";
            motivo.value = "inactividad";
            formSalida.appendChild(motivo);
            formSalida.submit();
        } else if (inactivo >= AVISO && !aviso) {
            aviso = document.createElement("div");
            aviso.className = "alert alert-warning aviso-sesion";
            aviso.setAttribute("role", "alert");
            aviso.innerHTML = "<strong>Tu sesión está por cerrarse.</strong> Llevas 14 minutos sin actividad; "
                + "en un minuto se cerrará. Mueve el ratón o pulsa una tecla para seguir trabajando.";
            document.body.appendChild(aviso);
        }
    }, 5000);
})();
