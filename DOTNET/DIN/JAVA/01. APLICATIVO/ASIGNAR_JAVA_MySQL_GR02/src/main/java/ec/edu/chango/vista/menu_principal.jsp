<%--
    Document   : menu_principal
    Author     : josue
    Descripción: Página del Menú Dinámico (port del Home/Index.cshtml del
                 aplicativo .NET): muestra la barra de menú generada desde la
                 base de datos según los permisos del perfil del usuario en
                 sesión. Es un módulo nuevo; no reemplaza a bienvenida.jsp.
--%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="ec.edu.chango.modelo.Usuario"%>
<%@page import="ec.edu.chango.modelo.SistemaMenu"%>
<%@page import="ec.edu.chango.modelo.OpcionMenu"%>
<%@page import="ec.edu.chango.util.Html"%>
<%
    String ctx = request.getContextPath();
    Usuario usuario = (Usuario) session.getAttribute("usuario");
    if (usuario == null) {
        response.sendRedirect(ctx + "/ec/edu/chango/vista/index.jsp");
        return;
    }
    // La vista recibe sus datos exclusivamente del controlador.
    if (request.getAttribute("sistemasMenu") == null && request.getAttribute("mensajeError") == null) {
        response.sendRedirect(ctx + "/MenuDinamicoController?accion=menu");
        return;
    }
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta name="color-scheme" content="only light">
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>Men&uacute; Din&aacute;mico | SIGH</title>
        <link rel="stylesheet" href="<%= ctx %>/css/style_JCH.css">
        <link rel="stylesheet" href="<%= ctx %>/css/menu_dinamico.css">
    </head>
    <body class="pagina-menu">
        <%@include file="menu_barra.jsp"%>

        <header class="encabezado">
            <div class="bienvenida">SUBSISTEMA DE SEGURIDAD</div>
            <div class="titulo">Men&uacute; Din&aacute;mico</div>
            <div class="texto">
                <%= Html.escape(usuario.getNombreCompleto()) %> &middot;
                El men&uacute; de arriba se genera con los permisos de su perfil
            </div>
        </header>

        <main class="crud-page">
            <% if (request.getAttribute("mensajeError") != null) { %>
            <div class="alerta-error" role="alert"><%= Html.escape(request.getAttribute("mensajeError")) %></div>
            <% } if ("1".equals(request.getParameter("sinPermiso"))) { %>
            <div class="alerta-error" role="alert">
                No tiene permisos para ese m&oacute;dulo. Solo puede usar las opciones
                que el administrador asign&oacute; a su perfil en el Men&uacute; Din&aacute;mico.
            </div>
            <% } %>
            <section class="crud-card" aria-labelledby="tituloAccesos">
                <h2 id="tituloAccesos">Accesos permitidos por su perfil</h2>
                <p class="texto-modulo">
                    Estas opciones provienen de las tablas XESIS_SISTE,
                    XEOPC_OPCIO y XEOXP_OPCPE. Config&uacute;relas en la
                    pantalla de gesti&oacute;n de permisos del men&uacute;.
                </p>
                <div class="menu-tarjetas">
                    <%
                        java.util.List<SistemaMenu> sistemas =
                                (java.util.List<SistemaMenu>) request.getAttribute("sistemasMenu");
                        if (sistemas == null || sistemas.isEmpty()) {
                    %>
                    <p class="sin-opciones">
                        Su perfil no tiene opciones de men&uacute; asignadas.
                        Solicite permisos al administrador.
                    </p>
                    <%
                        } else {
                            for (SistemaMenu sistema : sistemas) {
                    %>
                    <div class="menu-grupo">
                        <h3><%= Html.escape(sistema.getNombreSistema()) %></h3>
                        <ul>
                            <%
                                for (OpcionMenu opcion : sistema.getOpciones()) {
                                    if (opcion.tieneEnlace()) {
                            %>
                            <li>
                                <a class="enlace-modulo"
                                   href="<%= ctx + Html.escape(opcion.getEnlace()) %>">
                                    <%= Html.escape(opcion.getNombreOpcion()) %>
                                </a>
                            </li>
                            <%
                                    } else {
                            %>
                            <li>
                                <a class="menu-opcion-futura"
                                   href="<%= ctx %>/ec/edu/chango/vista/en_desarrollo.jsp?modulo=<%= java.net.URLEncoder.encode(opcion.getNombreOpcion(), java.nio.charset.StandardCharsets.UTF_8) %>">
                                    <%= Html.escape(opcion.getNombreOpcion()) %>
                                </a>
                            </li>
                            <%
                                    }
                                }
                            %>
                        </ul>
                    </div>
                    <%
                            }
                        }
                    %>
                </div>
            </section>

            <form action="<%= ctx %>/LogoutController" method="post" class="form-logout">
                <button type="submit" class="btn-logout">Cerrar sesi&oacute;n</button>
            </form>
        </main>

        <script src="<%= ctx %>/js/menu_barra.js"></script>
    </body>
</html>
