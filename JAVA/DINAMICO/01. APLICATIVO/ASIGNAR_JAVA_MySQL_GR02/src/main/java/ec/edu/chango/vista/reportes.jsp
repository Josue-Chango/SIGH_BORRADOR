<%--
    Document   : reportes
    Author     : josue
    Descripción: Módulo de Reportes (PDF): accesos a los reportes de los
                 tres módulos y a la ficha individual del empleado,
                 seleccionada en un combobox cargado desde la base.
--%>

<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="ec.edu.chango.modelo.Empleado"%>
<%@page import="ec.edu.chango.modelo.EmpleadoDAO"%>
<%@page import="ec.edu.chango.util.Html"%>
<%@page import="java.util.List"%>
<%
    String ctx = request.getContextPath();

    // La página es privada: sin sesión autenticada se vuelve al login.
    if (session.getAttribute("usuario") == null) {
        response.sendRedirect(ctx + "/ec/edu/chango/vista/index.jsp");
        return;
    }

    // Lista de empleados para las fichas individuales. Si la base no
    // responde se muestra el aviso y los reportes generales siguen.
    List<Empleado> empleados = null;
    try {
        empleados = new EmpleadoDAO().listar();
    } catch (Exception exReporte) {
        empleados = null;
    }
%>
<!DOCTYPE html>
<html lang="es">
    <head>
    <meta name="color-scheme" content="only light">
        <meta http-equiv="Content-Type" content="text/html; charset=UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>Reportes | SIGH</title>
        <link rel="stylesheet" href="<%= ctx%>/css/style_JCH.css">
        <%-- Menú Dinámico: estilos de la barra de navegación --%>
        <link rel="stylesheet" href="<%= ctx%>/css/menu_dinamico.css">
    </head>
    <body>
        <%-- Menú Dinámico: barra generada con los permisos del perfil --%>
        <%@include file="/ec/edu/chango/vista/menu_barra.jsp" %>
        <header class="encabezado">
            <div class="bienvenida">SUBSISTEMA DE PERSONAL</div>
            <div class="titulo">Reportes</div>
            <div class="texto">Salidas PDF de los módulos &middot; SIGH</div>
        </header>

        <main class="crud-page">
            <section class="crud-card" aria-labelledby="tituloReportes">
                <h2 id="tituloReportes">Reportes disponibles</h2>

                <div class="acciones-reportes">
                    <a class="btn-reporte" href="<%= ctx %>/ReporteController?r=departamentos" target="_blank" rel="noopener">Reporte de departamentos</a>
                    <a class="btn-reporte" href="<%= ctx %>/ReporteController?r=cargos" target="_blank" rel="noopener">Reporte de cargos</a>
                    <a class="btn-reporte" href="<%= ctx %>/ReporteController?r=empleados" target="_blank" rel="noopener">Reporte de empleados</a>
                </div>

                <h3>Fichas individuales</h3>
                <p class="tp-descripcion">Seleccione el empleado del cual desea ver su ficha.</p>

                <% if (empleados != null && !empleados.isEmpty()) { %>
                <form action="<%= ctx %>/ReporteController" method="get" target="_blank" rel="noopener" class="crud-form">
                    <input type="hidden" name="r" value="ficha">
                    <div class="campo">
                        <label for="codigo">Empleado</label>
                        <select id="codigo" name="codigo" required style="width: 100%;">
                            <option value="">-- Seleccione el empleado --</option>
                            <% for (Empleado emp : empleados) { %>
                            <option value="<%= Html.escape(emp.getCodigo()) %>">
                                <%= Html.escape(emp.getApellidos()) %>, <%= Html.escape(emp.getNombres()) %> (<%= Html.escape(emp.getCodigo()) %>)
                            </option>
                            <% } %>
                        </select>
                    </div>
                    <div class="form-acciones">
                        <button type="submit" class="btn-guardar">Abrir ficha</button>
                    </div>
                </form>
                <% } else if (empleados != null) { %>
                <p class="tp-descripcion">Aún no hay empleados registrados.
                    Regístrelos en el <a href="<%= ctx %>/EmpleadoController">Mantenimiento de Empleados</a>.</p>
                <% } else { %>
                <p class="tp-descripcion">No se pudieron cargar los empleados. Revise que MySQL esté activo
                    y la configuración de db.properties; mientras tanto puede usar el botón «Ficha PDF» del
                    <a href="<%= ctx %>/EmpleadoController">Mantenimiento de Empleados</a>.</p>
                <% } %>
            </section>

            <p class="volver-inicio"><a href="<%= ctx%>/ec/edu/chango/vista/bienvenida.jsp">&larr; Volver al inicio</a></p>
        </main>
        <%-- Menú Dinámico: comportamiento de los desplegables --%>
        <script src="<%= ctx%>/js/menu_barra.js"></script>
    </body>
</html>
