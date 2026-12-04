<%--
    Document   : menu_barra.jsp
    Author     : josue
    Descripción: Fragmento del Menú Dinámico (port del _Layout.cshtml del
                 aplicativo .NET). Dibuja la barra de navegación leyendo de la
                 base de datos los sistemas (XESIS_SISTE) y opciones
                 (XEOPC_OPCIO) permitidas al usuario en sesión, según los
                 permisos vigentes de sus perfiles (XEOXP_OPCPE / XEUXP_USUPE).
                 Se incluye de forma estática en las páginas nuevas del
                 aplicativo; las páginas existentes no se modifican.
                 La extensión es .jsp porque el pom solo empaqueta *.jsp.
--%>
<%@page import="ec.edu.chango.modelo.MenuDAO"%>
<%@page import="ec.edu.chango.modelo.SistemaMenu"%>
<%@page import="ec.edu.chango.modelo.OpcionMenu"%>
<%@page import="ec.edu.chango.modelo.Usuario"%>
<%@page import="ec.edu.chango.modelo.Perfil"%>
<%@page import="ec.edu.chango.util.Html"%>
<%@page import="java.util.List"%>
<%@page import="java.util.LinkedHashSet"%>
<%@page import="java.util.Set"%>
<%
    // 1. Usuario en sesión (las páginas que incluyen este fragmento ya
    //    validaron la sesión; aquí solo se recupera para pintar el menú).
    Usuario usuarioMenu = (Usuario) session.getAttribute("usuario");

    List<SistemaMenu> menuSistemas = new java.util.ArrayList<>();
    if (usuarioMenu != null) {
        try {
            MenuDAO menuDAO = new MenuDAO();
            // 2. Permisos del usuario: instantánea de la sesión (guardada en el
            //    login, igual que el UsuarioSesion.Permisos del .NET). Las
            //    sesiones abiertas antes de este módulo se consultan en vivo.
            Set<String> codigosPermitidos =
                    (Set<String>) session.getAttribute(ec.edu.chango.util.PermisosMenu.ATRIBUTO_PERMISOS);
            if (codigosPermitidos == null) {
                codigosPermitidos = new LinkedHashSet<>();
                if (usuarioMenu.getPerfiles() != null) {
                    for (Perfil perfil : usuarioMenu.getPerfiles()) {
                        if (perfil.getCodPerfil() != null) {
                            codigosPermitidos.addAll(menuDAO.codigosDePerfil(perfil.getCodPerfil()));
                        }
                    }
                }
            }
            // 3. Solo los sistemas con al menos una opción permitida.
            menuSistemas = menuDAO.menuDeUsuario(codigosPermitidos);
        } catch (Exception ex) {
            // Si MySQL no responde se muestra el menú vacío en lugar de romper la página.
            java.util.logging.Logger.getLogger("menuDinamico")
                    .log(java.util.logging.Level.SEVERE, "No se pudo cargar el menú dinámico", ex);
            menuSistemas = new java.util.ArrayList<>();
        }
    }
%>
<nav class="menu-dinamico">
    <div class="menu-marca">
        <a href="<%= ctx %>/ec/edu/chango/vista/bienvenida.jsp">SIGH</a>
    </div>
    <ul class="menu-sistemas">
        <%
            for (SistemaMenu sistema : menuSistemas) {
        %>
        <li class="menu-sistema">
            <button type="button" class="menu-desplegable">
                <%= Html.escape(sistema.getNombreSistema()) %>
                <span class="menu-flecha">&#9662;</span>
            </button>
            <ul class="menu-opciones">
                <%
                    // Opciones agrupadas por sección (Administración de
                    // tablas básicas, Procesos, Reportes...). Las sueltas
                    // (sección vacía) van primero, sin título.
                    String seccionActual = null;
                    for (OpcionMenu opcion : sistema.getOpciones()) {
                        String seccion = opcion.getSeccion();
                        if (!seccion.isEmpty() && !seccion.equals(seccionActual)) {
                            seccionActual = seccion;
                %>
                <li class="menu-seccion-titulo"><%= Html.escape(seccion) %></li>
                <%
                        } else if (seccion.isEmpty() && seccionActual != null) {
                            seccionActual = null;
                        }
                        if (opcion.tieneEnlace()) {
                %>
                <li><a href="<%= ctx + Html.escape(opcion.getEnlace()) %>"><%= Html.escape(opcion.getNombreOpcion()) %></a></li>
                <%
                        } else {
                %>
                <li><a class="menu-opcion-futura" title="M&oacute;dulo en desarrollo"
                       href="<%= ctx %>/ec/edu/chango/vista/en_desarrollo.jsp?modulo=<%= java.net.URLEncoder.encode(opcion.getNombreOpcion(), java.nio.charset.StandardCharsets.UTF_8) %>"><%= Html.escape(opcion.getNombreOpcion()) %></a></li>
                <%
                        }
                    }
                %>
            </ul>
        </li>
        <%
            }
        %>
        <li class="menu-sistema menu-derecha">
            <button type="button" class="menu-desplegable">
                <%= Html.escape(usuarioMenu != null ? usuarioMenu.getNombreCompleto() : "") %>
                <span class="menu-flecha">&#9662;</span>
            </button>
            <ul class="menu-opciones menu-opciones-derecha">
                <li>
                    <span class="menu-usuario-info">
                        <%
                            if (usuarioMenu != null && usuarioMenu.getPerfiles() != null) {
                                for (Perfil perfil : usuarioMenu.getPerfiles()) {
                        %>
                        <small><%= Html.escape(perfil.getCodPerfil()) %></small>
                        <%
                                }
                            }
                        %>
                    </span>
                </li>
                <li><a href="<%= ctx %>/LogoutController">Cerrar sesi&oacute;n</a></li>
            </ul>
        </li>
    </ul>
</nav>
