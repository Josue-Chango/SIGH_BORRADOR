<%--
    Document   : en_desarrollo
    Author     : josue
    Descripción: Pantalla de notificación del Menú Dinámico: se muestra al
                 pulsar una opción cuyo módulo todavía no existe (las que
                 están «en construcción»). Indica que se está trabajando en
                 ese módulo y permite volver al inicio.
--%>
<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="ec.edu.chango.util.Html"%>
<%@page import="java.net.URLEncoder"%>
<%@page import="java.nio.charset.StandardCharsets"%>
<%
    String ctx = request.getContextPath();
    if (session.getAttribute("usuario") == null) {
        response.sendRedirect(ctx + "/ec/edu/chango/vista/index.jsp");
        return;
    }
    String modulo = request.getParameter("modulo");
    if (modulo == null || modulo.trim().isEmpty()) {
        modulo = "Módulo en desarrollo";
    } else {
        modulo = Html.escape(modulo.trim());
    }
%>
<!DOCTYPE html>
<html lang="es">
    <head>
        <meta name="color-scheme" content="only light">
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title><%= modulo %> | SIGH</title>
        <link rel="stylesheet" href="<%= ctx %>/css/style_JCH.css">
        <link rel="stylesheet" href="<%= ctx %>/css/menu_dinamico.css">
    </head>
    <body class="pagina-menu">
        <%@include file="/ec/edu/chango/vista/menu_barra.jsp" %>

        <header class="encabezado">
            <div class="bienvenida">EN CONSTRUCCI&Oacute;N</div>
            <div class="titulo"><%= modulo %></div>
            <div class="texto">M&oacute;dulo del Men&uacute; Din&aacute;mico &middot; SIGH</div>
        </header>

        <main class="crud-page">
            <section class="crud-card tarjeta-desarrollo" aria-live="polite">
                <div class="icono-desarrollo" aria-hidden="true">&#128679;</div>
                <h2>M&oacute;dulo en desarrollo</h2>
                <p class="desarrollo-texto">
                    <strong><%= modulo %></strong> a&uacute;n no est&aacute; disponible:
                    se est&aacute; trabajando en este m&oacute;dulo y estar&aacute;
                    habilitado en una pr&oacute;xima versi&oacute;n del sistema.
                </p>
                <p class="desarrollo-nota">
                    Mientras tanto puedes usar los dem&aacute;s m&oacute;dulos del men&uacute;.
                </p>
                <div class="form-acciones desarrollo-acciones">
                    <a class="btn-secundario" href="<%= ctx %>/ec/edu/chango/vista/bienvenida.jsp">&larr; Volver al inicio</a>
                    <a class="btn-guardar" href="<%= ctx %>/MenuDinamicoController?accion=menu">Ver men&uacute; de m&oacute;dulos</a>
                </div>
            </section>
        </main>

        <script src="<%= ctx %>/js/menu_barra.js"></script>
    </body>
</html>
