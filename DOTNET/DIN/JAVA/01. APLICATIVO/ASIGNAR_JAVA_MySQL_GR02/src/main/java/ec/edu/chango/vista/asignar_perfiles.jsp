<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="ec.edu.chango.modelo.Perfil"%>
<%@page import="ec.edu.chango.util.Html"%>
<%@page import="java.util.List"%>
<%
    String ctx = request.getContextPath();
    if (session.getAttribute("usuario") == null) {
        response.sendRedirect(ctx + "/ec/edu/chango/vista/index.jsp");
        return;
    }
    // La vista recibe sus datos exclusivamente del controlador.
    if (request.getAttribute("perfiles") == null && !Boolean.TRUE.equals(request.getAttribute("datosNoDisponibles"))) {
        response.sendRedirect(ctx + "/AsignarPerfilController");
        return;
    }
    boolean noDisponible = Boolean.TRUE.equals(request.getAttribute("datosNoDisponibles"));
    List<Perfil> perfiles = (List<Perfil>) request.getAttribute("perfiles");
    boolean sinPerfiles = perfiles == null || perfiles.isEmpty();
    String csrf = Html.escape(session.getAttribute("asignarPerfilCsrf"));
%>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta name="color-scheme" content="only light">
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Asignación de Perfiles | SIGH</title>
    <link rel="stylesheet" href="<%= ctx %>/css/style_JCH.css">
    <link rel="stylesheet" href="<%= ctx %>/css/asignar_perfiles.css">
    <%-- Menú Dinámico: estilos de la barra de navegación --%>
    <link rel="stylesheet" href="<%= ctx %>/css/menu_dinamico.css">
</head>
<body>
<%-- Menú Dinámico: barra generada con los permisos del perfil --%>
<%@include file="/ec/edu/chango/vista/menu_barra.jsp" %>
<header class="encabezado">
    <div class="bienvenida">SUBSISTEMA DE SEGURIDAD</div>
    <div class="titulo">Asignación de Perfiles</div>
    <div class="texto">Usuarios y perfiles &middot; SIGH</div>
</header>
<main class="crud-page">
    <% if (request.getAttribute("mensajeError") != null) { %>
    <div class="alerta-error" role="alert"><%= Html.escape(request.getAttribute("mensajeError")) %></div>
    <% } if (noDisponible) { %>
    <p><a class="btn-secundario" href="<%= ctx %>/AsignarPerfilController">Reintentar</a></p>
    <% } else { %>
    <div id="mensajeEstado" class="oculto" role="status"></div>

    <section class="crud-card" aria-labelledby="tituloSelector">
        <h2 id="tituloSelector">Selección de perfil</h2>
        <div class="selector-perfil">
            <label for="cmbPerfil">Perfil</label>
            <select id="cmbPerfil" <%= sinPerfiles ? "disabled" : "" %>>
                <option value="">Seleccione un perfil...</option>
                <% if (perfiles != null) { for (Perfil perfil : perfiles) { %>
                <option value="<%= Html.escape(perfil.getCodPerfil()) %>"><%= Html.escape(perfil.getDescPerfil()) %></option>
                <% } } %>
            </select>
            <span id="lblPerfilInfo" class="ayuda-campo"></span>
        </div>
        <div class="form-acciones">
            <button type="button" id="btnGuardar" class="btn-guardar" <%= sinPerfiles ? "disabled" : "" %>>Guardar cambios</button>
        </div>
    </section>

    <% if (sinPerfiles) { %>
    <section class="crud-card">
        <p>No hay perfiles registrados. Ejecute el script <code>02_seguridad_datos_prueba.sql</code> para cargar los perfiles de prueba.</p>
    </section>
    <% } else { %>
    <section class="crud-card" aria-label="Listas de usuarios">
        <div class="transfer-contenedor">
            <div class="transfer-panel">
                <div class="transfer-cabecera">
                    <span>USUARIOS NO ASIGNADOS</span>
                    <span id="countNoAsignados">0</span>
                </div>
                <input type="text" id="searchIzquierda" class="transfer-busqueda" placeholder="Buscar...">
                <div class="transfer-cuerpo">
                    <table>
                        <thead><tr><th>Nombre</th><th>Perfil</th><th>Estado</th></tr></thead>
                        <tbody id="bodyNoAsignados"></tbody>
                    </table>
                </div>
                <div class="transfer-paginacion">
                    <button type="button" id="btnPrevNoAsig">&lt; Anterior</button>
                    <span id="pageInfoNoAsig">Pág 1/1</span>
                    <button type="button" id="btnNextNoAsig">Siguiente &gt;</button>
                </div>
                <div class="transfer-ayuda">Ctrl+clic: selección múltiple</div>
            </div>

            <div class="transfer-acciones">
                <button type="button" id="btnPasarDerecha" title="Mover seleccionados a la derecha">&gt;</button>
                <button type="button" id="btnPasarTodoDerecha" title="Mover todos a la derecha">&gt;&gt;</button>
                <button type="button" id="btnPasarTodoIzquierda" title="Mover todos a la izquierda">&lt;&lt;</button>
                <button type="button" id="btnPasarIzquierda" title="Mover seleccionados a la izquierda">&lt;</button>
            </div>

            <div class="transfer-panel">
                <div class="transfer-cabecera">
                    <span>USUARIOS ASIGNADOS</span>
                    <span id="countAsignados">0</span>
                </div>
                <input type="text" id="searchDerecha" class="transfer-busqueda" placeholder="Buscar...">
                <div class="transfer-cuerpo">
                    <table>
                        <thead><tr><th>Nombre</th><th>Perfil</th><th>Estado</th></tr></thead>
                        <tbody id="bodyAsignados"></tbody>
                    </table>
                </div>
                <div class="transfer-paginacion">
                    <button type="button" id="btnPrevAsig">&lt; Anterior</button>
                    <span id="pageInfoAsig">Pág 1/1</span>
                    <button type="button" id="btnNextAsig">Siguiente &gt;</button>
                </div>
                <div class="transfer-ayuda">Ctrl+clic: selección múltiple</div>
            </div>
        </div>
        <!--
        <div class="alerta-error" role="alert">
            <strong>Cada usuario puede tener un único perfil activo.</strong>
            Si asigna un usuario que ya posee otro perfil, al guardar se retirará su perfil
            anterior (se marca la fecha de retiro en XEUXP_USUPE) y quedará asociado al nuevo.
        </div>
        -->
    </section>
    <% } %>
    <% } %>
    <p class="volver-inicio"><a href="<%= ctx %>/ec/edu/chango/vista/bienvenida.jsp">&larr; Volver al inicio</a></p>
</main>
<input type="hidden" id="csrf" value="<%= csrf %>">
<% if (!noDisponible && !sinPerfiles) { %>
<script>
// Adaptación del transfer-list.js del módulo recibido a la vista del
// aplicativo: dos listas que se sincronizan con el servidor por AJAX
// (búsqueda y paginación del lado del servidor, 10 por página).
(function () {
    var ctx = '<%= ctx %>';
    var cuerpoNoAsig = document.getElementById('bodyNoAsignados');
    var cuerpoAsig = document.getElementById('bodyAsignados');
    var addedUsers = new Map();   // clave -> usuario mostrado en la derecha
    var removedKeys = new Set();  // claves movidas a la izquierda
    var pagNoAsig = 1, totalPagNoAsig = 1, busqNoAsig = '';
    var pagAsig = 1, totalPagAsig = 1, busqAsig = '';
    var serverNoAsig = [], serverAsig = [];

    function perfilActual() { return document.getElementById('cmbPerfil').value; }

    function escapeHtml(texto) {
        var div = document.createElement('div');
        div.textContent = texto == null ? '' : String(texto);
        return div.innerHTML;
    }

    function mensaje(texto, esError) {
        var caja = document.getElementById('mensajeEstado');
        caja.className = esError ? 'alerta-error' : 'alerta-exito';
        caja.textContent = texto;
        caja.classList.remove('oculto');
        clearTimeout(mensaje.temporizador);
        mensaje.temporizador = setTimeout(function () { caja.classList.add('oculto'); }, 6000);
    }

    function debounce(funcion, retardo) {
        var temporizador = null;
        return function () {
            var contexto = this, argumentos = arguments;
            clearTimeout(temporizador);
            temporizador = setTimeout(function () { funcion.apply(contexto, argumentos); }, retardo);
        };
    }

    function claveDe(u) { return u.claveUsuario; }

    function cargar(url, alRecibir) {
        return fetch(url)
            .then(function (r) {
                if (!r.ok) return r.json().then(function (d) { throw new Error(d.error || 'Error del servidor'); });
                return r.json();
            })
            .then(alRecibir)
            .catch(function (e) { mensaje(e.message || 'Error al consultar el servidor.', true); });
    }

    function cargarNoAsignados(pagina, busqueda) {
        pagNoAsig = pagina; busqNoAsig = busqueda || '';
        var url = ctx + '/AsignarPerfilController?accion=obtenerListas&idPerfil='
            + encodeURIComponent(perfilActual()) + '&pageNoAsig=' + pagina
            + '&searchNoAsig=' + encodeURIComponent(busqNoAsig);
        return cargar(url, function (datos) {
            serverNoAsig = datos.noAsignados;
            totalPagNoAsig = datos.totalPagesNoAsig;
            document.getElementById('pageInfoNoAsig').textContent =
                'Pág ' + datos.pageNoAsig + '/' + totalPagNoAsig + ' (' + datos.totalNoAsignados + ')';
            document.getElementById('btnPrevNoAsig').disabled = (datos.pageNoAsig <= 1);
            document.getElementById('btnNextNoAsig').disabled = (datos.pageNoAsig >= totalPagNoAsig);
            dibujar();
        });
    }

    function cargarAsignados(pagina, busqueda) {
        pagAsig = pagina; busqAsig = busqueda || '';
        var url = ctx + '/AsignarPerfilController?accion=obtenerListas&idPerfil='
            + encodeURIComponent(perfilActual()) + '&pageAsig=' + pagina
            + '&searchAsig=' + encodeURIComponent(busqAsig);
        return cargar(url, function (datos) {
            serverAsig = datos.asignados;
            totalPagAsig = datos.totalPagesAsig;
            document.getElementById('pageInfoAsig').textContent =
                'Pág ' + datos.pageAsig + '/' + totalPagAsig + ' (' + datos.totalAsignados + ')';
            document.getElementById('btnPrevAsig').disabled = (datos.pageAsig <= 1);
            document.getElementById('btnNextAsig').disabled = (datos.pageAsig >= totalPagAsig);
            dibujar();
        });
    }

    function cargarUsuarios() {
        addedUsers.clear();
        removedKeys.clear();
        serverNoAsig = []; serverAsig = [];
        document.getElementById('searchIzquierda').value = '';
        document.getElementById('searchDerecha').value = '';
        if (!perfilActual()) {
            cuerpoNoAsig.innerHTML = '';
            cuerpoAsig.innerHTML = '';
            document.getElementById('countNoAsignados').textContent = '0';
            document.getElementById('countAsignados').textContent = '0';
            document.getElementById('lblPerfilInfo').textContent = '';
            return;
        }
        document.getElementById('lblPerfilInfo').textContent = 'Cargando usuarios...';
        Promise.all([cargarNoAsignados(1), cargarAsignados(1)]).then(function () {
            document.getElementById('lblPerfilInfo').textContent = 'Perfil: ' + seleccionTexto();
        });
    }

    function seleccionTexto() {
        var opcion = document.getElementById('cmbPerfil').selectedOptions[0];
        return opcion ? opcion.textContent : '';
    }

    function dibujar() {
        // No asignados: los que no se movieron a la derecha en esta pantalla.
        var visiblesNo = serverNoAsig.filter(function (u) { return !addedUsers.has(claveDe(u)); });
        // Asignados: los del servidor que no se movieron a la izquierda, más los agregados.
        var visiblesAsig = serverAsig.filter(function (u) { return !removedKeys.has(claveDe(u)); });
        var agregados = Array.from(addedUsers.values()).filter(function (u) {
            if (!busqAsig) return true;
            var patron = busqAsig.toLowerCase();
            return u.nombreCompleto.toLowerCase().indexOf(patron) >= 0
                || u.claveUsuario.toLowerCase().indexOf(patron) >= 0;
        });
        dibujarFilas(visiblesNo, cuerpoNoAsig);
        dibujarFilas(visiblesAsig.concat(agregados), cuerpoAsig);
        document.getElementById('countNoAsignados').textContent = visiblesNo.length;
        document.getElementById('countAsignados').textContent = visiblesAsig.length + agregados.length;
    }

    function dibujarFilas(usuarios, tbody) {
        tbody.innerHTML = '';
        usuarios.forEach(function (u) {
            var tr = document.createElement('tr');
            tr.dataset.clave = escapeHtml(claveDe(u));
            tr.dataset.nombre = escapeHtml(u.nombreCompleto);
            tr.dataset.codigoPersona = escapeHtml(u.codigoPersona || '');
            tr.dataset.perfil = escapeHtml(u.perfilActual || 'Sin perfil');
            tr.dataset.estado = escapeHtml(u.estado || '');
            var etiquetaPerfil = u.perfilActual || 'Sin perfil';
            tr.innerHTML =
                '<td><strong>' + escapeHtml(u.nombreCompleto) + '</strong><br><small>' + escapeHtml(u.codigoPersona) + '</small></td>' +
                '<td>' + escapeHtml(etiquetaPerfil) + '</td>' +
                '<td>' + escapeHtml(u.estado || '') + '</td>';
            tbody.appendChild(tr);
        });
    }

    function seleccionados(tbody) {
        return Array.prototype.slice.call(tbody.querySelectorAll('tr.selected'));
    }

    function mover(filas, desde) {
        filas.forEach(function (tr) {
            var clave = tr.dataset.clave;
            if (desde === 'bodyNoAsignados') {
                if (removedKeys.has(clave)) {
                    removedKeys.delete(clave);
                } else if (!addedUsers.has(clave)) {
                    addedUsers.set(clave, { claveUsuario: clave, nombreCompleto: tr.dataset.nombre,
                        codigoPersona: tr.dataset.codigoPersona, perfilActual: tr.dataset.perfil,
                        estado: tr.dataset.estado });
                }
            } else {
                if (addedUsers.has(clave)) {
                    addedUsers.delete(clave);
                } else if (!removedKeys.has(clave)) {
                    removedKeys.add(clave);
                }
            }
        });
        dibujar();
    }

    // Selección de filas (Ctrl+clic para varias) y doble clic para mover.
    [cuerpoNoAsig, cuerpoAsig].forEach(function (tbody) {
        tbody.addEventListener('click', function (e) {
            var tr = e.target.closest('tr');
            if (!tr) return;
            if (!e.ctrlKey && !e.metaKey) {
                tbody.querySelectorAll('tr.selected').forEach(function (otra) {
                    if (otra !== tr) otra.classList.remove('selected');
                });
            }
            tr.classList.toggle('selected');
        });
        tbody.addEventListener('dblclick', function (e) {
            var tr = e.target.closest('tr');
            if (tr) mover([tr], tbody.id);
        });
    });

    document.getElementById('cmbPerfil').addEventListener('change', cargarUsuarios);

    document.getElementById('btnPasarDerecha').addEventListener('click', function () {
        mover(seleccionados(cuerpoNoAsig), 'bodyNoAsignados');
    });
    document.getElementById('btnPasarTodoDerecha').addEventListener('click', function () {
        mover(Array.prototype.slice.call(cuerpoNoAsig.querySelectorAll('tr')), 'bodyNoAsignados');
    });
    document.getElementById('btnPasarTodoIzquierda').addEventListener('click', function () {
        mover(Array.prototype.slice.call(cuerpoAsig.querySelectorAll('tr')), 'bodyAsignados');
    });
    document.getElementById('btnPasarIzquierda').addEventListener('click', function () {
        mover(seleccionados(cuerpoAsig), 'bodyAsignados');
    });

    document.getElementById('btnPrevNoAsig').addEventListener('click', function () {
        cargarNoAsignados(pagNoAsig - 1, busqNoAsig);
    });
    document.getElementById('btnNextNoAsig').addEventListener('click', function () {
        cargarNoAsignados(pagNoAsig + 1, busqNoAsig);
    });
    document.getElementById('btnPrevAsig').addEventListener('click', function () {
        cargarAsignados(pagAsig - 1, busqAsig);
    });
    document.getElementById('btnNextAsig').addEventListener('click', function () {
        cargarAsignados(pagAsig + 1, busqAsig);
    });

    document.getElementById('searchIzquierda').addEventListener('input', debounce(function () {
        cargarNoAsignados(1, this.value);
    }, 300));
    document.getElementById('searchDerecha').addEventListener('input', debounce(function () {
        cargarAsignados(1, this.value);
    }, 300));

    document.getElementById('btnGuardar').addEventListener('click', function () {
        var boton = this;
        if (!perfilActual()) {
            mensaje('Debe seleccionar un perfil primero.', true);
            return;
        }
        boton.disabled = true;
        boton.textContent = 'Guardando...';
        var cuerpo = new URLSearchParams();
        cuerpo.append('accion', 'guardar');
        cuerpo.append('csrf', document.getElementById('csrf').value);
        cuerpo.append('idPerfil', perfilActual());
        cuerpo.append('add', Array.from(addedUsers.keys()).join(','));
        cuerpo.append('remove', Array.from(removedKeys).join(','));
        fetch(ctx + '/AsignarPerfilController', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
            body: cuerpo.toString()
        }).then(function (r) { return r.json(); })
          .then(function (resultado) {
              if (resultado.success) {
                  mensaje('Asignaciones guardadas correctamente.', false);
                  return cargarUsuarios();
              }
              throw new Error(resultado.message || 'Error al guardar.');
          })
          .catch(function (e) { mensaje(e.message || 'No se pudieron guardar los cambios.', true); })
          .finally(function () {
              boton.disabled = false;
              boton.textContent = 'Guardar cambios';
          });
    });
})();
</script>
<% } %>
<%-- Menú Dinámico: comportamiento de los desplegables --%>
<script src="<%= ctx %>/js/menu_barra.js"></script>
</body>
</html>
