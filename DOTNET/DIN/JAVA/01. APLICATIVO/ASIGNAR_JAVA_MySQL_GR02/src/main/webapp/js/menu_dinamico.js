/*
    Menú Dinámico: pantalla de administración de permisos.
    Port del script de Gestionar.cshtml (.NET): carga el árbol
    Sistema -> Opción por AJAX, dibuja acordeones con interruptores y
    guarda los permisos del perfil seleccionado.
    Author     : josue
*/
(function () {
    "use strict";

    var urlBase = "MenuDinamicoController";
    var perfilActual = "";
    var arbolCargado = [];

    function $(id) { return document.getElementById(id); }

    function mostrarEstado(mensaje, tipo) {
        var caja = $("mensajeEstado");
        if (!caja) return;
        caja.textContent = mensaje;
        caja.className = tipo === "exito" ? "exito" : "error";
        caja.classList.remove("oculto");
        window.clearTimeout(mostrarEstado._temporizador);
        mostrarEstado._temporizador = window.setTimeout(function () {
            caja.classList.add("oculto");
        }, 5000);
    }

    /* --- FUNCIÓN 1: CARGAR ÁRBOL (GET) --- */
    function cargarArbol(idPerfil) {
        var contenedor = $("arbolOpciones");
        if (!contenedor) return;
        contenedor.innerHTML = "<p class='texto-modulo'>Cargando opciones...</p>";

        fetch(urlBase + "?accion=obtenerArbol&idPerfil=" + encodeURIComponent(idPerfil), {
            headers: { "Cache-Control": "no-store" }
        })
            .then(function (respuesta) {
                if (!respuesta.ok) throw new Error("HTTP " + respuesta.status);
                return respuesta.json();
            })
            .then(function (datos) {
                if (!Array.isArray(datos)) throw new Error("Respuesta inesperada");
                arbolCargado = datos;
                dibujarAcordeones(datos);
            })
            .catch(function () {
                contenedor.innerHTML =
                    "<p class='texto-modulo'>Error al cargar las opciones. Revise MySQL y las tablas de Seguridad.</p>";
            });
    }

    /* --- FUNCIÓN 2: DIBUJAR HTML (ACORDEONES) --- */
    function dibujarAcordeones(sistemas) {
        var contenedor = $("arbolOpciones");
        contenedor.innerHTML = "";

        if (!sistemas.length) {
            contenedor.innerHTML =
                "<p class='texto-modulo'>No hay sistemas ni opciones registrados. Ejecute el script 08_menu_dinamico_datos.sql.</p>";
            return;
        }

        sistemas.forEach(function (sistema) {
            var total = sistema.opciones.filter(function (o) { return o.asignado; }).length;

            var item = document.createElement("div");
            item.className = "arbol-sistema";

            var cabecera = document.createElement("button");
            cabecera.type = "button";
            cabecera.className = "arbol-cabecera";
            cabecera.innerHTML =
                "<span>" + texto(sistema.nombre) + "</span>" +
                "<span class='contador'>" + total + "/" + sistema.opciones.length + " asignadas</span>";

            var cuerpo = document.createElement("div");
            cuerpo.className = "arbol-cuerpo";

            sistema.opciones.forEach(function (opcion) {
                var fila = document.createElement("div");
                fila.className = "arbol-opcion";

                var nombre = document.createElement("span");
                nombre.className = "nombre";
                nombre.innerHTML = "<span class='codigo'>" + texto(opcion.codigo) + "</span>" +
                    texto(opcion.nombre) +
                    (opcion.enlace ? "" : " <span class='sin-enlace'>(sin m&oacute;dulo)</span>");

                var interruptor = document.createElement("label");
                interruptor.className = "switch";
                interruptor.title = opcion.asignado ? "Asignada" : "No asignada";
                interruptor.innerHTML =
                    "<input type='checkbox' class='chk-opcion' value='" + texto(opcion.codigo) + "'" +
                    (opcion.asignado ? " checked" : "") + ">" +
                    "<span class='deslizador'></span>";
                interruptor.querySelector("input").addEventListener("change", function () {
                    actualizarContador(item, sistema);
                });

                fila.appendChild(nombre);
                fila.appendChild(interruptor);
                cuerpo.appendChild(fila);
            });

            cabecera.addEventListener("click", function () {
                var visible = cuerpo.style.display !== "none";
                cuerpo.style.display = visible ? "none" : "block";
            });

            item.appendChild(cabecera);
            item.appendChild(cuerpo);
            contenedor.appendChild(item);
        });
    }

    function actualizarContador(item, sistema) {
        var marcadas = item.querySelectorAll(".chk-opcion:checked").length;
        var total = sistema.opciones.length;
        var contador = item.querySelector(".contador");
        if (contador) contador.textContent = marcadas + "/" + total + " asignadas";
    }

    /* --- FUNCIÓN 3: GUARDAR (POST) --- */
    function guardarPermisos() {
        if (!perfilActual) {
            mostrarEstado("Seleccione un perfil primero.", "error");
            return;
        }
        var codigos = [];
        document.querySelectorAll(".chk-opcion:checked").forEach(function (casilla) {
            codigos.push(casilla.value);
        });

        var csrf = ($("csrfMenuDinamico") || {}).value || "";
        var cuerpo = new URLSearchParams();
        cuerpo.append("accion", "guardarPermisos");
        cuerpo.append("csrf", csrf);
        cuerpo.append("idPerfil", perfilActual);
        cuerpo.append("codigos", codigos.join(","));

        var boton = $("btnGuardar");
        if (boton) boton.disabled = true;

        fetch(urlBase, {
            method: "POST",
            headers: { "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8" },
            body: cuerpo.toString()
        })
            .then(function (respuesta) { return respuesta.json(); })
            .then(function (datos) {
                if (datos.success) {
                    mostrarEstado(datos.message || "Permisos guardados.", "exito");
                } else {
                    mostrarEstado(datos.message || "No se pudieron guardar los permisos.", "error");
                }
            })
            .catch(function () {
                mostrarEstado("Error de comunicaci\u00f3n con el servidor.", "error");
            })
            .finally(function () {
                if (boton) boton.disabled = false;
            });
    }

    function texto(valor) {
        var div = document.createElement("div");
        div.textContent = valor == null ? "" : String(valor);
        return div.innerHTML;
    }

    function iniciar() {
        var combo = $("cmbPerfil");
        var boton = $("btnGuardar");
        if (!combo) return;

        combo.addEventListener("change", function () {
            perfilActual = combo.value;
            if (!perfilActual) {
                $("arbolOpciones").innerHTML =
                    "<p class='texto-modulo'>Seleccione un perfil para cargar sus opciones.</p>";
                boton.disabled = true;
                return;
            }
            boton.disabled = false;
            cargarArbol(perfilActual);
        });

        if (boton) boton.addEventListener("click", guardarPermisos);
    }

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", iniciar);
    } else {
        iniciar();
    }
})();
