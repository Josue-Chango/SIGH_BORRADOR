<%--
    Document   : menu_dinamico
    Author     : josue
    Descripción: Agregar Opciones a Perfil (proceso del Menú Dinámico, port de
                 la pestaña «Permisos de Menú» de Gestionar.cshtml en .NET):
                 se elige un perfil, se marcan con interruptores las opciones
                 por sistema (acordeones) y se guardan los permisos.
--%>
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
        response.sendRedirect(ctx + "/MenuDinamicoController");
        return;
    }
    boolean noDisponible = Boolean.TRUE.equals(request.getAttribute("datosNoDisponibles"));
    List<Perfil> perfiles = (List<Perfil>) request.getAttribute("perfiles");
    boolean sinPerfiles = perfiles == null || perfiles.isEmpty();
    String csrf = Html.escape(session.getAttribute("menuDinamicoCsrf"));
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta name="color-scheme" content="only light">
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>Agregar Opciones a Perfil | SIGH</title>
        <link rel="stylesheet" href="<%= ctx %>/css/style_JCH.css">
        <link rel="stylesheet" href="<%= ctx %>/css/menu_dinamico.css">
    </head>
    <body class="pagina-menu">
        <%@include file="menu_barra.jsp"%>

        <header class="encabezado">
            <div class="bienvenida">SUBSISTEMA DE SEGURIDAD</div>
            <div class="titulo">Agregar Opciones a Perfil</div>
            <div class="texto">Perfiles y opciones del men&uacute; &middot; SIGH</div>
        </header>

        <main class="crud-page">
            <% if (request.getAttribute("mensajeError") != null) { %>
            <div class="alerta-error" role="alert"><%= Html.escape(request.getAttribute("mensajeError")) %></div>
            <% } if (noDisponible) { %>
            <p><a class="btn-secundario" href="<%= ctx %>/MenuDinamicoController">Reintentar</a></p>
            <% } else { %>
            <div id="mensajeEstado" class="oculto" role="status"></div>

            <section class="crud-card" aria-labelledby="tituloSelector">
                <h2 id="tituloSelector">Agregar opciones al perfil</h2>
                <p class="texto-modulo">
                    Seleccione un perfil y marque las opciones que podr&aacute; ver en el
                    men&uacute;. Lo marcado se asigna con fecha (XEOXP_FECASI) y lo
                    desmarcado se retira l&oacute;gicamente (XEOXP_FECRET), igual que
                    en el m&oacute;dulo .NET.
                </p>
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
                    <a class="btn-secundario" href="<%= ctx %>/MenuDinamicoController?accion=menu">Ver men&uacute; del usuario</a>
                    <button type="button" id="btnGuardar" class="btn-guardar" disabled>Guardar opciones</button>
                </div>
            </section>

            <% if (sinPerfiles) { %>
            <section class="crud-card">
                <p>No hay perfiles registrados. Ejecute el script <code>02_seguridad_datos_prueba.sql</code> y luego <code>08_menu_dinamico_datos.sql</code>.</p>
            </section>
            <% } else { %>
            <section class="crud-card" aria-label="Árbol de opciones">
                <div id="arbolOpciones" class="arbol-opciones">
                    <p class="texto-modulo">Seleccione un perfil para cargar sus opciones.</p>
                </div>
            </section>
            <% } %>
            <% } %>
        </main>

        <input type="hidden" id="csrfMenuDinamico" value="<%= csrf %>">
        <script src="<%= ctx %>/js/menu_dinamico.js"></script>
        <script src="<%= ctx %>/js/menu_barra.js"></script>
    </body>
</html>
