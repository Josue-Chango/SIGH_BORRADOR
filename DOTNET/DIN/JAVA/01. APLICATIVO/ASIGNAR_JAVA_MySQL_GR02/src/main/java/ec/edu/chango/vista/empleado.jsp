<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@page import="ec.edu.chango.modelo.Empleado"%>
<%@page import="ec.edu.chango.modelo.EmpleadoAcademico"%>
<%@page import="ec.edu.chango.modelo.EmpleadoFamiliar"%>
<%@page import="ec.edu.chango.modelo.Catalogo"%>
<%@page import="ec.edu.chango.util.Html"%>
<%@page import="java.util.List"%>
<%@page import="java.util.ArrayList"%>
<%@page import="java.net.URLEncoder"%>
<%@page import="java.nio.charset.StandardCharsets"%>
<%
    String ctx = request.getContextPath();
    if (session.getAttribute("usuario") == null) {
        response.sendRedirect(ctx + "/ec/edu/chango/vista/index.jsp");
        return;
    }
    // La vista recibe sus datos exclusivamente del controlador.
    if (request.getAttribute("empleados") == null && !Boolean.TRUE.equals(request.getAttribute("datosNoDisponibles"))) {
        response.sendRedirect(ctx + "/EmpleadoController");
        return;
    }
    Empleado formulario = (Empleado) request.getAttribute("empleado");
    if (formulario == null) {
        formulario = new Empleado();
    }
    boolean edicion = Boolean.TRUE.equals(request.getAttribute("modoEdicion"));
    String codigoSugerido = (String) request.getAttribute("codigoSugerido");
    if (!edicion && (formulario.getCodigo() == null || formulario.getCodigo().isEmpty())
            && codigoSugerido != null) {
        formulario.setCodigo(codigoSugerido);
    }
    boolean noDisponible = Boolean.TRUE.equals(request.getAttribute("datosNoDisponibles"));
    List<Empleado> empleados = (List<Empleado>) request.getAttribute("empleados");
    List<Catalogo> generos = (List<Catalogo>) request.getAttribute("generos");
    if (generos == null) generos = new ArrayList<>();
    List<Catalogo> estadosCiviles = (List<Catalogo>) request.getAttribute("estadosCiviles");
    if (estadosCiviles == null) estadosCiviles = new ArrayList<>();
    List<EmpleadoAcademico> academicos = formulario.getAcademicos();
    if (academicos == null) academicos = new ArrayList<>();
    List<EmpleadoFamiliar> familiares = formulario.getFamiliares();
    if (familiares == null) familiares = new ArrayList<>();
    String csrf = Html.escape(session.getAttribute("empleadoCsrf"));
    String[] tiposSangre = {"O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-"};
    String[] parentescos = {"PADRE", "MADRE", "CONYUGE", "HIJO/A", "HERMANO/A", "OTRO"};
    String[] parentescosTexto = {"Padre", "Madre", "Cónyuge", "Hijo/a", "Hermano/a", "Otro"};
    String fotoActual = formulario.getFoto() == null ? "" : formulario.getFoto();
    boolean tieneFoto = !fotoActual.isEmpty();

    // Pestaña «Cuenta de Usuario»: visible solo para quien tenga la opción
    // 002 (Usuarios Asignar a Perfil) y con empleado ya guardado.
    boolean puedeCuentas = ec.edu.chango.util.PermisosMenu.puede(request, "002");
    ec.edu.chango.modelo.CuentaUsuario cuenta = null;
    boolean errorCuenta = false;
    String usuarioPrevisto = "";
    if (puedeCuentas && edicion) {
        try {
            cuenta = new ec.edu.chango.modelo.CuentaDAO().buscar(formulario.getCodigo());
            if (cuenta == null) {
                // Vista previa del usuario de acceso que se le asignará.
                usuarioPrevisto = new ec.edu.chango.modelo.CuentaDAO()
                        .previsualizarLogin(formulario.getNombres(), formulario.getApellidos());
            }
        } catch (java.sql.SQLException exCuenta) {
            errorCuenta = true;
        }
    }
%>
<!DOCTYPE html>
<html lang="es">
<head>
    <meta name="color-scheme" content="only light">
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Empleados | SIGH</title>
    <link rel="stylesheet" href="<%= ctx %>/css/style_JCH.css">
    <link rel="stylesheet" href="<%= ctx %>/css/tabpage.css">
    <%-- Menú Dinámico: estilos de la barra de navegación --%>
    <link rel="stylesheet" href="<%= ctx %>/css/menu_dinamico.css">
</head>
<body>
<%-- Menú Dinámico: barra generada con los permisos del perfil --%>
<%@include file="/ec/edu/chango/vista/menu_barra.jsp" %>
<header class="encabezado">
    <div class="bienvenida">SUBSISTEMA DE PERSONAL</div>
    <div class="titulo">Mantenimiento de Empleados</div>
    <div class="texto">Ficha con Tab Page &middot; SIGH</div>
</header>
<main class="crud-page">
    <% if (request.getAttribute("mensajeExito") != null) { %>
    <div class="alerta-exito" role="status"><%= Html.escape(request.getAttribute("mensajeExito")) %></div>
    <% } if (request.getAttribute("mensajeError") != null) { %>
    <div class="alerta-error" role="alert"><%= Html.escape(request.getAttribute("mensajeError")) %></div>
    <% } if (noDisponible) { %>
    <p><a class="btn-secundario" href="<%= ctx %>/EmpleadoController">Reintentar</a></p>
    <% } else { %>

    <%-- ================= MARCO DE LA FICHA (fuera del tab page) ================= --%>
    <section class="crud-card" aria-labelledby="tituloMarco">
        <h2 id="tituloMarco"><%= edicion ? "Editar ficha del empleado" : "Nueva ficha de empleado" %></h2>
        <p class="tp-descripcion">Marco de página: identificación del empleado con foto, apellidos y
            nombres. El detalle se organiza en pestañas más abajo.</p>
        <form action="<%= ctx %>/EmpleadoController" method="post" enctype="multipart/form-data" class="crud-form">
            <input type="hidden" name="accion" value="guardar">
            <input type="hidden" name="csrf" value="<%= csrf %>">
            <input type="hidden" name="modo" value="<%= edicion ? "editar" : "nuevo" %>">
            <input type="hidden" name="fotoActual" value="<%= Html.escape(fotoActual) %>">

            <div class="tp-marco-cuerpo">
                <div class="tp-marco-foto">
                    <% if (tieneFoto) { %>
                    <img class="tp-foto" id="tpFotoImg" src="<%= Html.escape(Html.urlFoto(ctx, fotoActual)) %>"
                         alt="Foto del empleado">
                    <div class="tp-foto-placeholder" id="tpFotoSf" aria-hidden="true" style="display:none;">S/F</div>
                    <% } else { %>
                    <div class="tp-foto-placeholder" id="tpFotoSf" aria-hidden="true">S/F</div>
                    <img class="tp-foto" id="tpFotoImg" src="" alt="" style="display:none;">
                    <% } %>
                    <label for="tpFotoInput">Foto de perfil (opcional)</label>
                    <input type="file" id="tpFotoInput" name="foto" accept="image/*">
                    <small class="ayuda-campo">JPG o PNG. Se guarda como JPEG con el código de la persona como nombre.</small>
                </div>
                <div class="tp-marco-campos">
                    <div class="campo">
                        <label for="codigo">Código de persona</label>
                        <input type="text" id="codigo" name="codigo" readonly
                               value="<%= Html.escape(formulario.getCodigo() == null ? "" : formulario.getCodigo()) %>"
                               placeholder="Ej.: P000000001">
                        <small class="ayuda-campo"><%= edicion
                            ? "El código no se puede modificar."
                            : "Código asignado automáticamente: es el siguiente código libre en la base de datos." %></small>
                    </div>
                    <div class="campo">
                        <label for="apellidos">Apellidos</label>
                        <input type="text" id="apellidos" name="apellidos" maxlength="50" required
                               value="<%= Html.escape(formulario.getApellidos()) %>" placeholder="Apellidos completos">
                    </div>
                    <div class="campo">
                        <label for="nombres">Nombres</label>
                        <input type="text" id="nombres" name="nombres" maxlength="50" required
                               value="<%= Html.escape(formulario.getNombres()) %>" placeholder="Nombres completos">
                    </div>
                </div>
            </div>

            <%-- ================= TAB PAGE (3 pestañas) ================= --%>
            <div class="tp-tabpage">
                <nav class="tp-tabs" role="tablist" aria-label="Secciones de la ficha">
                    <button type="button" class="tp-pill tp-activa" data-panel="panelGenerales" role="tab">
                        Datos Generales
                    </button>
                    <button type="button" class="tp-pill" data-panel="panelAcademicos" role="tab">
                        Datos Académicos
                    </button>
                    <button type="button" class="tp-pill" data-panel="panelFamiliares" role="tab">
                        Datos Familiares
                    </button>
                    <% if (puedeCuentas) { %>
                    <button type="button" class="tp-pill" data-panel="panelCuenta" role="tab">
                        Cuenta de Usuario
                    </button>
                    <% } %>
                </nav>

                <div class="tp-contenido">
                    <%-- ---- Pestaña 1: Datos Generales ---- --%>
                    <section id="panelGenerales" class="tp-panel tp-activa" role="tabpanel">
                        <h3>Datos Generales</h3>
                        <p class="tp-descripcion">Sexo, peso, estado civil y tipo de sangre del empleado.</p>
                        <div class="tp-rejilla">
                            <div class="campo">
                                <label for="fechaNacimiento">Fecha de nacimiento <span class="obligatorio">*</span></label>
                                <input type="date" id="fechaNacimiento" name="fechaNacimiento" required
                                       value="<%= formulario.getFechaNacimiento() == null ? "" : formulario.getFechaNacimiento().toString() %>">
                            </div>
                            <div class="campo">
                                <label for="genero">Sexo <span class="obligatorio">*</span></label>
                                <select id="genero" name="genero" required>
                                    <option value="">-- Seleccione --</option>
                                    <% for (Catalogo genero : generos) { %>
                                    <option value="<%= Html.escape(genero.getCodigo()) %>"
                                        <%= genero.getCodigo().equals(formulario.getCodigoGenero()) ? "selected" : "" %>>
                                        <%= Html.escape(genero.getDescri()) %>
                                    </option>
                                    <% } %>
                                </select>
                            </div>
                            <div class="campo">
                                <label for="peso">Peso (kg)</label>
                                <input type="number" id="peso" name="peso" min="1" max="500" step="0.01"
                                       value="<%= formulario.getPeso() > 0 ? formulario.getPeso() : "" %>"
                                       placeholder="Ej.: 68.5">
                            </div>
                            <div class="campo">
                                <label for="estadoCivil">Estado civil</label>
                                <select id="estadoCivil" name="estadoCivil">
                                    <option value="">-- Seleccione --</option>
                                    <% for (Catalogo estado : estadosCiviles) { %>
                                    <option value="<%= Html.escape(estado.getCodigo()) %>"
                                        <%= estado.getCodigo().equals(formulario.getCodigoEstadoCivil()) ? "selected" : "" %>>
                                        <%= Html.escape(estado.getDescri()) %>
                                    </option>
                                    <% } %>
                                </select>
                            </div>
                            <div class="campo">
                                <label for="tipoSangre">Tipo de sangre</label>
                                <select id="tipoSangre" name="tipoSangre">
                                    <option value="">-- Seleccione --</option>
                                    <% for (String tipo : tiposSangre) { %>
                                    <option value="<%= tipo %>"
                                        <%= tipo.equals(formulario.getTipoSangre()) ? "selected" : "" %>><%= tipo %></option>
                                    <% } %>
                                </select>
                            </div>
                        </div>
                    </section>

                    <%-- ---- Pestaña 2: Datos Académicos (subtabla) ---- --%>
                    <section id="panelAcademicos" class="tp-panel" role="tabpanel">
                        <h3>Datos Académicos</h3>
                        <p class="tp-descripcion">Subtabla de estudios del empleado: agregue una fila por
                            cada nivel, institución y título.</p>
                        <table class="tp-grilla">
                            <thead>
                                <tr><th>Nivel</th><th>Institución</th><th>Título</th><th></th></tr>
                            </thead>
                            <tbody id="cuerpoAcademica" data-plantilla="plantillaAcademica">
                                <% for (EmpleadoAcademico academico : academicos) { %>
                                <tr>
                                    <td><input type="text" name="acaNivel" maxlength="50" value="<%= Html.escape(academico.getNivel()) %>" placeholder="Ej.: Licenciado"></td>
                                    <td><input type="text" name="acaInstitucion" maxlength="100" value="<%= Html.escape(academico.getInstitucion()) %>" placeholder="Ej.: Escuela Politécnica Nacional"></td>
                                    <td><input type="text" name="acaTitulo" maxlength="100" value="<%= Html.escape(academico.getTitulo()) %>" placeholder="Ej.: Licenciado en Informática"></td>
                                    <td class="tp-celda-accion"><button type="button" class="tp-quitar" title="Quitar fila">X</button></td>
                                </tr>
                                <% } %>
                            </tbody>
                        </table>
                        <template id="plantillaAcademica">
                            <tr>
                                <td><input type="text" name="acaNivel" maxlength="50" placeholder="Ej.: Licenciado"></td>
                                <td><input type="text" name="acaInstitucion" maxlength="100" placeholder="Ej.: Escuela Politécnica Nacional"></td>
                                <td><input type="text" name="acaTitulo" maxlength="100" placeholder="Ej.: Licenciado en Informática"></td>
                                <td class="tp-celda-accion"><button type="button" class="tp-quitar" title="Quitar fila">X</button></td>
                            </tr>
                        </template>
                        <div class="tp-acciones-grilla">
                            <button type="button" class="btn-secundario tp-agregar"
                                    data-grilla="cuerpoAcademica" data-plantilla="plantillaAcademica">+ Agregar estudio</button>
                        </div>
                    </section>

                    <%-- ---- Pestaña 3: Datos Familiares (subtabla) ---- --%>
                    <section id="panelFamiliares" class="tp-panel" role="tabpanel">
                        <h3>Datos Familiares</h3>
                        <p class="tp-descripcion">Subtabla de familiares: persona (parentesco), apellidos
                            y nombres, y fecha de nacimiento.</p>
                        <table class="tp-grilla">
                            <thead>
                                <tr><th>Persona</th><th>Apellidos y nombres</th><th>Fecha de nacimiento</th><th></th></tr>
                            </thead>
                            <tbody id="cuerpoFamilia" data-plantilla="plantillaFamilia">
                                <% for (EmpleadoFamiliar familiar : familiares) { %>
                                <tr>
                                    <td>
                                        <select name="famPersona">
                                            <% for (int i = 0; i < parentescos.length; i++) { %>
                                            <option value="<%= parentescos[i] %>"
                                                <%= parentescos[i].equals(familiar.getPersona()) ? "selected" : "" %>><%= parentescosTexto[i] %></option>
                                            <% } %>
                                        </select>
                                    </td>
                                    <td><input type="text" name="famNombres" maxlength="100" value="<%= Html.escape(familiar.getNombres()) %>" placeholder="Ej.: PERALTA LÓPEZ CARLOS"></td>
                                    <td><input type="date" name="famFecha" value="<%= familiar.getFechaNacimiento() == null ? "" : familiar.getFechaNacimiento().toString() %>"></td>
                                    <td class="tp-celda-accion"><button type="button" class="tp-quitar" title="Quitar fila">X</button></td>
                                </tr>
                                <% } %>
                            </tbody>
                        </table>
                        <template id="plantillaFamilia">
                            <tr>
                                <td>
                                    <select name="famPersona">
                                        <option value="PADRE">Padre</option>
                                        <option value="MADRE">Madre</option>
                                        <option value="CONYUGE">Cónyuge</option>
                                        <option value="HIJO/A">Hijo/a</option>
                                        <option value="HERMANO/A">Hermano/a</option>
                                        <option value="OTRO">Otro</option>
                                    </select>
                                </td>
                                <td><input type="text" name="famNombres" maxlength="100" placeholder="Ej.: PERALTA LÓPEZ CARLOS"></td>
                                <td><input type="date" name="famFecha"></td>
                                <td class="tp-celda-accion"><button type="button" class="tp-quitar" title="Quitar fila">X</button></td>
                            </tr>
                        </template>
                        <div class="tp-acciones-grilla">
                            <button type="button" class="btn-secundario tp-agregar"
                                    data-grilla="cuerpoFamilia" data-plantilla="plantillaFamilia">+ Agregar familiar</button>
                        </div>
                    </section>

                    <%-- ---- Pestaña 4: Cuenta de Usuario ---- --%>
                    <% if (puedeCuentas) { %>
                    <section id="panelCuenta" class="tp-panel" role="tabpanel">
                        <h3>Cuenta de Usuario</h3>
                        <%--
                            Nota técnica (comentada a petición del usuario):
                            «Acceso del empleado al sistema (tablas XEUSU_USUAR,
                            XEUSU_LOGIN y XEUXP_USUPE). El usuario de acceso se genera
                            con las iniciales de sus nombres y su primer apellido
                            (Ej.: Adonny Mateo Calero → amcalero); si ya existe se
                            agrega un número (amcalero2, amcalero3...).»
                        --%>

                        <% if (!edicion) { %>
                        <p class="tp-descripcion">
                            Guarde primero la ficha del empleado para poder crear su cuenta.
                        </p>
                        <% } else if (errorCuenta) { %>
                        <p class="tp-descripcion">
                            No se pudo verificar la cuenta. Revise MySQL y las tablas de Seguridad.
                        </p>
                        <% } else if (cuenta == null) { %>
                        <%--
                            IMPORTANTE: estos campos NO van dentro de un <form>
                            propio (no se pueden anidar formularios; el navegador
                            ignoraría el formulario interno). Se asocian con el
                            atributo form= al formulario externo formCuentaCrear,
                            definido al final del main, fuera del formulario
                            grande de la ficha.
                        --%>
                        <div class="crud-form">
                            <div class="tp-rejilla">
                                <div class="campo">
                                    <label>Usuario de acceso que se le asignar&aacute;</label>
                                    <input type="text" value="<%= Html.escape(usuarioPrevisto) %>" readonly
                                           title="Se genera con las iniciales de sus nombres y su apellido; si ya existe se agrega un n&uacute;mero.">
                                </div>
                                <div class="campo">
                                    <label for="cuentaClave">Contrase&ntilde;a <span class="obligatorio">*</span></label>
                                    <input type="password" id="cuentaClave" name="cuentaClave" form="formCuentaCrear" maxlength="16" required
                                           placeholder="6 a 16, letras y n&uacute;meros (Ej.: Clave2024)"
                                           autocomplete="new-password">
                                </div>
                                <div class="campo">
                                    <label for="cuentaClave2">Confirmar contrase&ntilde;a <span class="obligatorio">*</span></label>
                                    <input type="password" id="cuentaClave2" name="cuentaClave2" form="formCuentaCrear" maxlength="16" required
                                           placeholder="Repita la contrase&ntilde;a"
                                           autocomplete="new-password">
                                </div>
                            </div>
                            <%--
                                Nota técnica (comentada a petición del usuario):
                                «La cuenta se crea por defecto con el perfil USUARIO
                                (acceso básico); si el empleado tendrá otro rol, cámbielo
                                aquí o después en Asignación de Perfiles. La contraseña
                                no puede repetirse entre cuentas (es la clave de acceso
                                del esquema).»
                            --%>
                            <div class="form-acciones">
                                <button type="submit" class="btn-guardar" form="formCuentaCrear">Crear cuenta</button>
                            </div>
                        </div>
                        <% } else { %>
                        <div class="tp-rejilla cuenta-datos">
                            <dl class="dl-usuario">
                                <dt>Usuario de acceso</dt>
                                <dd><strong><%= Html.escape(cuenta.getLogin() == null || cuenta.getLogin().isEmpty()
                                        ? "—" : cuenta.getLogin()) %></strong></dd>
                                <dt>Estado</dt>
                                <dd>
                                    <span class="estado-badge <%= cuenta.isActiva() ? "estado-activo" : "estado-inactivo"%>">
                                        <%= Html.escape(cuenta.getDescEstado() == null ? cuenta.getCodEstado() : cuenta.getDescEstado()) %>
                                    </span>
                                </dd>
                                <dt>Creada el</dt>
                                <dd><%= cuenta.getFechaCrea() == null ? "—" :
                                        new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", new java.util.Locale("es","EC")).format(cuenta.getFechaCrea()) %></dd>
                                <dt>Perfil actual</dt>
                                <dd><%= Html.escape(cuenta.getDescPerfil() == null
                                        ? (cuenta.getCodPerfil() == null ? "Sin perfil" : cuenta.getCodPerfil())
                                        : cuenta.getDescPerfil() + " (" + cuenta.getCodPerfil() + ")") %></dd>
                            </dl>
                        </div>
                        <div class="crud-form">
                            <div class="tp-rejilla">
                                <div class="campo">
                                    <label for="cuentaClave">Nueva contrase&ntilde;a <span class="obligatorio">*</span></label>
                                    <input type="password" id="cuentaClave" name="cuentaClave" form="formCuentaClave" maxlength="16" required
                                           placeholder="6 a 16, letras y n&uacute;meros"
                                           autocomplete="new-password">
                                </div>
                                <div class="campo">
                                    <label for="cuentaClave2">Confirmar contrase&ntilde;a <span class="obligatorio">*</span></label>
                                    <input type="password" id="cuentaClave2" name="cuentaClave2" form="formCuentaClave" maxlength="16" required
                                           placeholder="Repita la contrase&ntilde;a"
                                           autocomplete="new-password">
                                </div>
                            </div>
                            <div class="form-acciones">
                                <button type="submit" class="btn-guardar" form="formCuentaClave">Cambiar contrase&ntilde;a</button>
                            </div>
                        </div>
                        <p class="tp-descripcion">
                            Para cambiar el perfil de esta cuenta use
                            <a href="<%= ctx %>/AsignarPerfilController">Asignaci&oacute;n de Perfiles</a>.
                        </p>
                        <% } %>
                    </section>
                    <% } %>
                </div>
            </div>

            <div class="form-acciones">
                <button class="btn-guardar" type="submit"><%= edicion ? "Guardar cambios de la ficha" : "Guardar ficha" %></button>
                <% if (edicion) { %>
                <a class="btn-secundario" href="<%= ctx %>/EmpleadoController">Cancelar</a>
                <a class="btn-reporte" target="_blank" rel="noopener" href="<%= ctx %>/ReporteController?r=ficha&amp;codigo=<%= Html.escape(URLEncoder.encode(formulario.getCodigo(), StandardCharsets.UTF_8)) %>">Ficha PDF guardada</a>
                <% } %>
            </div>
        </form>

        <%--
            Formularios externos de la pestaña «Cuenta de Usuario» (HTML5 form=):
            van fuera del formulario grande de la ficha porque no se pueden
            anidar <form>; los campos visibles de la pestaña se les asocian con
            el atributo form="..." y así el envío llega a CuentaEmpleadoController.
        --%>
        <% if (puedeCuentas && edicion && !errorCuenta) { %>
        <form id="formCuentaCrear" action="<%= ctx %>/CuentaEmpleadoController" method="post" style="display:none"
              onsubmit="return validarClaveCuenta(this);" autocomplete="off">
            <input type="hidden" name="accion" value="crearCuenta">
            <input type="hidden" name="csrf" value="<%= csrf %>">
            <input type="hidden" name="codigo" value="<%= Html.escape(formulario.getCodigo()) %>">
            <input type="hidden" name="cuentaPerfil" value="USUARIO">
        </form>
        <form id="formCuentaClave" action="<%= ctx %>/CuentaEmpleadoController" method="post" style="display:none"
              onsubmit="return validarClaveCuenta(this);" autocomplete="off">
            <input type="hidden" name="accion" value="cambiarClave">
            <input type="hidden" name="csrf" value="<%= csrf %>">
            <input type="hidden" name="codigo" value="<%= Html.escape(formulario.getCodigo()) %>">
        </form>
        <% } %>
    </section>

    <%-- ================= LISTADO DE EMPLEADOS ================= --%>
    <section class="crud-card" aria-labelledby="tituloListado">
        <h2 id="tituloListado">Empleados registrados</h2>
        <div class="acciones-reportes">
            <a class="btn-reporte" href="<%= ctx %>/ReporteController?r=empleados" target="_blank" rel="noopener">Reporte PDF de empleados</a>
        </div>
        <p role="status"><%= empleados == null ? 0 : empleados.size() %> empleado(s) encontrado(s).</p>
        <div class="tabla-contenedor">
            <table>
                <thead>
                    <tr><th>Foto</th><th>Código</th><th>Apellidos y nombres</th><th>Sexo</th><th>Estado civil</th><th>Acciones</th></tr>
                </thead>
                <tbody>
                    <% if (empleados == null || empleados.isEmpty()) { %>
                    <tr><td colspan="6" class="tabla-vacia">No hay empleados registrados.</td></tr>
                    <% } else { for (Empleado empleado : empleados) {
                        String enlace = ctx + "/EmpleadoController?accion=editar&codigo="
                            + URLEncoder.encode(empleado.getCodigo(), StandardCharsets.UTF_8);
                        String fotoFila = empleado.getFoto();
                    %>
                    <tr>
                        <td class="tp-celda-foto">
                            <% if (fotoFila != null && !fotoFila.trim().isEmpty()) { %>
                            <img class="tp-mini-foto" src="<%= Html.escape(Html.urlFoto(ctx, fotoFila)) %>" alt="Foto de <%= Html.escape(empleado.getNombres()) %>">
                            <% } else { %>
                            <span class="tp-mini-placeholder">S/F</span>
                            <% } %>
                        </td>
                        <td><%= Html.escape(empleado.getCodigo()) %></td>
                        <td><strong><%= Html.escape(empleado.getApellidos()) %></strong>, <%= Html.escape(empleado.getNombres()) %></td>
                        <td><%= Html.escape(empleado.getDescriGenero() == null ? "—" : empleado.getDescriGenero()) %></td>
                        <td><%= Html.escape(empleado.getDescriEstadoCivil() == null ? "—" : empleado.getDescriEstadoCivil()) %></td>
                        <td class="celda-acciones">
                            <a class="btn-editar" href="<%= Html.escape(enlace) %>">Editar</a>
                            <a class="btn-reporte" href="<%= ctx %>/ReporteController?r=ficha&amp;codigo=<%= Html.escape(URLEncoder.encode(empleado.getCodigo(), StandardCharsets.UTF_8)) %>" target="_blank" rel="noopener">Ficha PDF</a>
                            <form action="<%= ctx %>/EmpleadoController" method="post" class="form-eliminar"
                                  onsubmit="return confirm('¿Eliminar este empleado, sus datos académicos y familiares y su cuenta de usuario (si tiene)?');">
                                <input type="hidden" name="accion" value="eliminar">
                                <input type="hidden" name="csrf" value="<%= csrf %>">
                                <input type="hidden" name="modo" value="editar">
                                <input type="hidden" name="codigo" value="<%= Html.escape(empleado.getCodigo()) %>">
                                <button type="submit" class="btn-eliminar">Eliminar</button>
                            </form>
                        </td>
                    </tr>
                    <% } } %>
                </tbody>
            </table>
        </div>
    </section>
    <% } %>
    <p class="volver-inicio"><a href="<%= ctx %>/ec/edu/chango/vista/bienvenida.jsp">&larr; Volver al inicio</a></p>
</main>
<script src="<%= ctx %>/js/tabpage.js"></script>
<script>
    // Pestaña «Cuenta de Usuario»: validaciones del navegador. El servidor
    // (CuentaEmpleadoController) vuelve a validar todo.
    function validarClaveCuenta(formulario) {
        var clave = formulario.elements["cuentaClave"];
        var confirmacion = formulario.elements["cuentaClave2"];
        var perfil = formulario.elements["cuentaPerfil"];
        var errores = [];

        if (perfil && !perfil.value) {
            errores.push("Seleccione el perfil de la cuenta.");
        }
        if (!clave.value) {
            errores.push("Ingrese la contraseña.");
        } else {
            if (clave.value.length < 6 || clave.value.length > 16) {
                errores.push("La contraseña debe tener entre 6 y 16 caracteres.");
            } else if (!(/[A-Za-z]/.test(clave.value) && /\d/.test(clave.value))) {
                errores.push("La contraseña debe combinar letras y números.");
            }
        }
        if (clave.value !== confirmacion.value) {
            errores.push("Las contraseñas no coinciden.");
        }

        if (errores.length) {
            alert("Corrija lo siguiente:\n\u2022 " + errores.join("\n\u2022 "));
            return false;
        }
        return true;
    }
</script>
<%-- Menú Dinámico: comportamiento de los desplegables --%>
<script src="<%= ctx %>/js/menu_barra.js"></script>
</body>
</html>
