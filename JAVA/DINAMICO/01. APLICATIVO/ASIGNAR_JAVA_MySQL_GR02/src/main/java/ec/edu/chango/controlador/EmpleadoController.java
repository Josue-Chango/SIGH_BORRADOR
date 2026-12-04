package ec.edu.chango.controlador;

import ec.edu.chango.modelo.Empleado;
import ec.edu.chango.modelo.EmpleadoAcademico;
import ec.edu.chango.modelo.EmpleadoFamiliar;
import ec.edu.chango.modelo.EmpleadoDAO;
import ec.edu.chango.util.PermisosMenu;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Mantenimiento de Empleados con Tab Page (réplica del Tab Page del
 * proyecto .NET GR02). La ficha tiene un marco superior con foto,
 * apellidos y nombres, y tres pestañas: Datos Generales, Datos
 * Académicos (subtabla) y Datos Familiares (subtabla).
 *
 * Misma política de acceso, CSRF y PRG que CargoController.
 */
@WebServlet(name = "EmpleadoController", urlPatterns = {"/EmpleadoController"})
@MultipartConfig(fileSizeThreshold = 1024 * 1024,
        maxFileSize = 1024L * 1024 * 5,
        maxRequestSize = 1024L * 1024 * 12)
public class EmpleadoController extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(EmpleadoController.class.getName());
    private static final String VISTA = "/ec/edu/chango/vista/empleado.jsp";
    private static final String TOKEN = "empleadoCsrf";
    /** Opción del Menú Dinámico que autoriza este módulo (Empleados). */
    private static final String OPCION_MENU = "007";
    private static final String MENSAJE_FLASH = "empleadoExito";

    /**
     * Carpeta externa donde se guardan las fotos subidas (fuera del WAR):
     * sobreviven a los redeploys y se evita getRealPath, que Payara no
     * resuelve cuando la ruta de despliegue contiene espacios.
     */
    private static final Path CARPETA_FOTOS = Paths.get(
            System.getProperty("user.home"), "SIGH_GR02", "fotos_empleados");

    /** Tipos de sangre aceptados en la pestaña Datos Generales. */
    private static final Set<String> TIPOS_SANGRE
            = Set.of("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");

    /** Parentescos aceptados en la pestaña Datos Familiares. */
    private static final Set<String> PARENTESCOS
            = Set.of("PADRE", "MADRE", "CONYUGE", "HIJO/A", "HERMANO/A", "OTRO");

    private final EmpleadoDAO empleados;

    public EmpleadoController() { this(new EmpleadoDAO()); }

    // Permite probar el controlador sin depender del servidor o la base real.
    EmpleadoController(EmpleadoDAO empleados) {
        this.empleados = empleados;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!autenticado(req, res)) return;
        HttpSession sesion = req.getSession(false);
        if (sesion.getAttribute(TOKEN) == null) {
            sesion.setAttribute(TOKEN, UUID.randomUUID().toString());
        }
        Object mensaje = sesion.getAttribute(MENSAJE_FLASH);
        sesion.removeAttribute(MENSAJE_FLASH);
        req.setAttribute("mensajeExito", mensaje);
        // Flash de error de la pestaña «Cuenta de Usuario» (CuentaEmpleadoController).
        Object mensajeErrorFlash = sesion.getAttribute("empleadoError");
        sesion.removeAttribute("empleadoError");
        req.setAttribute("mensajeError", mensajeErrorFlash);
        try {
            String accion = valor(req, "accion");
            if ("editar".equals(accion)) {
                Empleado empleado = empleados.buscarPorCodigo(valor(req, "codigo"));
                if (empleado == null) {
                    req.setAttribute("mensajeError", "No se encontró el empleado solicitado.");
                } else {
                    req.setAttribute("empleado", empleado);
                    req.setAttribute("modoEdicion", true);
                }
            } else if (!accion.isEmpty() && !"listar".equals(accion) && !"nuevo".equals(accion)) {
                res.sendError(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }
            if (!"editar".equals(accion)) {
                // Ficha nueva: el código se asigna automáticamente; la vista
                // lo muestra de solo lectura junto al texto de ayuda.
                req.setAttribute("codigoSugerido", empleados.siguienteCodigo());
            }
            mostrar(req, res);
        } catch (SQLException ex) {
            fallo(req, res, ex);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!autenticado(req, res)) return;
        Object token = req.getSession(false).getAttribute(TOKEN);
        if (token == null || !token.equals(req.getParameter("csrf"))) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "Formulario vencido. Recargue la página.");
            return;
        }
        String accion = valor(req, "accion");
        if (!"guardar".equals(accion) && !"eliminar".equals(accion)) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        boolean edicion = "editar".equals(valor(req, "modo"));
        String codigo = valor(req, "codigo");
        try {
            if ("eliminar".equals(accion)) {
                if (empleados.eliminar(codigo)) {
                    eliminarArchivoFoto(codigo);
                    confirmar(req, res, "Empleado eliminado correctamente.");
                } else {
                    req.setAttribute("mensajeError", "El empleado que intenta eliminar ya no existe.");
                    mostrar(req, res);
                }
                return;
            }
            if (!"nuevo".equals(valor(req, "modo")) && !edicion) {
                res.sendError(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }
            // El formulario de la ficha envía la foto junto con todas las pestañas.
            Empleado empleado = construirEmpleado(req);
            if (!edicion) {
                // Política del módulo: el código de persona nunca se digita. En
                // creación lo recalcula el servidor (siguiente código libre en la
                // base) e ignora el valor que llegue del formulario (anti-manipulación).
                empleado.setCodigo(empleados.siguienteCodigo());
            }
            String error = validar(empleado, edicion);
            if (error == null) {
                try {
                    guardarArchivoFoto(req, empleado);
                } catch (IOException exFoto) {
                    LOG.log(Level.WARNING, "No se pudo guardar la foto del empleado", exFoto);
                    error = "No se pudo guardar la foto indicada. Revise el formato (JPG o PNG).";
                }
            }
            if (error == null) {
                boolean guardado = edicion ? empleados.actualizar(empleado) : empleados.insertar(empleado);
                if (!guardado) {
                    error = "No se pudo guardar: el empleado ya no existe o no se modificó.";
                }
            }
            if (error != null) {
                req.setAttribute("mensajeError", error);
                req.setAttribute("empleado", empleado);
                req.setAttribute("modoEdicion", edicion);
                mostrar(req, res);
                return;
            }
            confirmar(req, res, "Ficha del empleado guardada correctamente.");
        } catch (SQLException ex) {
            LOG.log(Level.SEVERE, "Error al modificar un empleado", ex);
            req.setAttribute("mensajeError", mensajeBD(ex));
            try {
                mostrar(req, res);
            } catch (SQLException consulta) {
                fallo(req, res, consulta);
            }
        }
    }

    private void mostrar(HttpServletRequest req, HttpServletResponse res)
            throws SQLException, ServletException, IOException {
        req.setAttribute("empleados", empleados.listar());
        req.setAttribute("generos", empleados.listarGeneros());
        req.setAttribute("estadosCiviles", empleados.listarEstadosCiviles());
        req.getRequestDispatcher(VISTA).forward(req, res);
    }

    /** Arma el empleado con los campos del marco, las pestañas y las subtablas. */
    private Empleado construirEmpleado(HttpServletRequest req) {
        Empleado empleado = new Empleado();
        empleado.setCodigo(valor(req, "codigo"));
        empleado.setApellidos(valor(req, "apellidos"));
        empleado.setNombres(valor(req, "nombres"));
        empleado.setFechaNacimiento(leerFecha(valor(req, "fechaNacimiento")));
        empleado.setCodigoGenero(valor(req, "genero"));
        empleado.setCodigoEstadoCivil(valor(req, "estadoCivil"));
        empleado.setPeso(leerPeso(valor(req, "peso")));
        empleado.setTipoSangre(valor(req, "tipoSangre").toUpperCase());
        // Si no se sube una foto nueva, se conserva la ruta actual de la ficha.
        empleado.setFoto(valor(req, "fotoActual"));
        empleado.setAcademicos(leerAcademicos(req));
        empleado.setFamiliares(leerFamiliares(req));
        return empleado;
    }

    /**
     * Lee la subtabla de Datos Académicos. Las filas completamente vacías
     * se descartan; las incompletas se conservan para que validar() pida
     * completarlas.
     */
    private List<EmpleadoAcademico> leerAcademicos(HttpServletRequest req) {
        String[] niveles = req.getParameterValues("acaNivel");
        String[] instituciones = req.getParameterValues("acaInstitucion");
        String[] titulos = req.getParameterValues("acaTitulo");
        List<EmpleadoAcademico> academicos = new ArrayList<>();
        if (niveles == null) {
            return academicos;
        }
        for (int i = 0; i < niveles.length; i++) {
            String nivel = textoSeguro(niveles, i);
            String institucion = textoSeguro(instituciones, i);
            String titulo = textoSeguro(titulos, i);
            if (nivel.isEmpty() && institucion.isEmpty() && titulo.isEmpty()) {
                continue; // Fila vacía: no se guarda.
            }
            academicos.add(new EmpleadoAcademico(nivel, institucion, titulo));
        }
        return academicos;
    }

    /** Igual que leerAcademicos, pero para la subtabla de Datos Familiares. */
    private List<EmpleadoFamiliar> leerFamiliares(HttpServletRequest req) {
        String[] personas = req.getParameterValues("famPersona");
        String[] nombres = req.getParameterValues("famNombres");
        String[] fechas = req.getParameterValues("famFecha");
        List<EmpleadoFamiliar> familiares = new ArrayList<>();
        if (personas == null) {
            return familiares;
        }
        for (int i = 0; i < personas.length; i++) {
            String persona = textoSeguro(personas, i);
            String nombre = textoSeguro(nombres, i);
            String fecha = textoSeguro(fechas, i);
            if (persona.isEmpty() && nombre.isEmpty() && fecha.isEmpty()) {
                continue; // Fila vacía: no se guarda.
            }
            LocalDate fechaNacimiento = fecha.isEmpty() ? null : leerFecha(fecha);
            familiares.add(new EmpleadoFamiliar(persona, nombre, fechaNacimiento));
        }
        return familiares;
    }

    /** Aplica las reglas de negocio de la ficha. Devuelve null si todo está bien. */
    private String validar(Empleado empleado, boolean edicion) throws SQLException {
        if (empleado.getCodigo().isEmpty()) {
            return "No hay códigos disponibles: la tabla peper_perso ya tiene todos los "
                    + "códigos posibles (P + 9 dígitos).";
        }
        if (!empleado.getCodigo().matches("[A-Za-z0-9-]{1,10}")) {
            return "El código asignado no es válido (hasta 10 letras, números o guiones).";
        }
        if (empleado.getApellidos().isEmpty() || empleado.getApellidos().length() > 50) {
            return "Ingrese los apellidos del empleado (entre 1 y 50 caracteres).";
        }
        if (empleado.getNombres().isEmpty() || empleado.getNombres().length() > 50) {
            return "Ingrese los nombres del empleado (entre 1 y 50 caracteres).";
        }
        if (empleado.getFechaNacimiento() == null
                || empleado.getFechaNacimiento().isAfter(LocalDate.now())) {
            return "Ingrese una fecha de nacimiento válida (no puede ser futura).";
        }
        if (empleado.getCodigoGenero().isEmpty()) {
            return "Seleccione el sexo del empleado.";
        }
        if (!empleado.getTipoSangre().isEmpty() && !TIPOS_SANGRE.contains(empleado.getTipoSangre())) {
            return "El tipo de sangre indicado no es válido.";
        }
        for (EmpleadoAcademico academico : empleado.getAcademicos()) {
            if (academico.getNivel().isEmpty() || academico.getInstitucion().isEmpty()
                    || academico.getTitulo().isEmpty()) {
                return "En Datos Académicos complete nivel, institución y título de cada fila, "
                        + "o deje la fila vacía para descartarla.";
            }
            if (academico.getNivel().length() > 50 || academico.getInstitucion().length() > 100
                    || academico.getTitulo().length() > 100) {
                return "En Datos Académicos se excedió el tamaño permitido de algún campo.";
            }
        }
        for (EmpleadoFamiliar familiar : empleado.getFamiliares()) {
            if (familiar.getPersona().isEmpty() || familiar.getNombres().isEmpty()
                    || familiar.getFechaNacimiento() == null) {
                return "En Datos Familiares complete persona, apellidos y nombres, y fecha de "
                        + "nacimiento de cada fila, o deje la fila vacía para descartarla.";
            }
            if (familiar.getNombres().length() > 100) {
                return "En Datos Familiares los apellidos y nombres no pueden superar 100 caracteres.";
            }
        }
        if (edicion && !empleados.existe(empleado.getCodigo())) {
            return "El empleado que intenta editar ya no existe.";
        }
        if (!edicion && empleados.existe(empleado.getCodigo())) {
            return "Ya existe una persona registrada con ese código.";
        }
        return null;
    }

    /**
     * Guarda la foto subida en la carpeta externa con el nombre
     * {codigo}.jpg. La imagen siempre se convierte a JPG y la ruta
     * relativa se deja en el empleado para que la vista la muestre como
     * foto de perfil y la ficha PDF la pueda leer.
     */
    private void guardarArchivoFoto(HttpServletRequest req, Empleado empleado)
            throws ServletException, IOException {
        Part parte = req.getPart("foto");
        if (parte == null || parte.getSize() == 0) {
            return; // Sin foto nueva: se conserva la actual.
        }
        BufferedImage imagen = ImageIO.read(parte.getInputStream());
        if (imagen == null) {
            throw new IOException("El archivo adjuntado no es una imagen válida.");
        }
        Path destino = carpetaFotosExternas().resolve(empleado.getCodigo() + ".jpg");
        ImageIO.write(imagen, "jpg", destino.toFile());
        empleado.setFoto("fotos_empleados/" + destino.getFileName().toString());
    }

    /**
     * Carpeta real de las fotos subidas; la crea si no existe.
     * Es pública estática para que FotoController (servicio de imágenes)
     * y ReporteController (ficha PDF) lean los mismos archivos.
     */
    public static Path carpetaFotosExternas() throws IOException {
        Files.createDirectories(CARPETA_FOTOS);
        return CARPETA_FOTOS;
    }

    /** Borra la foto del empleado eliminado. Falla en silencio: es limpieza secundaria. */
    private void eliminarArchivoFoto(String codigo) {
        if (codigo == null || codigo.isEmpty()) {
            return;
        }
        try {
            Files.deleteIfExists(CARPETA_FOTOS.resolve(codigo + ".jpg"));
        } catch (IOException | SecurityException ex) {
            LOG.log(Level.WARNING, "No se pudo borrar la foto del empleado " + codigo, ex);
        }
    }

    private void confirmar(HttpServletRequest req, HttpServletResponse res, String mensaje)
            throws IOException {
        req.getSession(false).setAttribute(MENSAJE_FLASH, mensaje);
        res.sendRedirect(req.getContextPath() + "/EmpleadoController");
    }

    // Forward directo: una caída de MySQL no produce un bucle de redirecciones.
    private void fallo(HttpServletRequest req, HttpServletResponse res, SQLException ex)
            throws ServletException, IOException {
        LOG.log(Level.SEVERE, "Error al consultar empleados", ex);
        req.setAttribute("datosNoDisponibles", true);
        req.setAttribute("mensajeError", "No se pudieron cargar los datos. Revise MySQL, db.properties y la tabla peper_perso.");
        res.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        req.getRequestDispatcher(VISTA).forward(req, res);
    }

    static String mensajeBD(SQLException ex) {
        for (SQLException causa = ex; causa != null; causa = causa.getNextException()) {
            if (causa.getErrorCode() == 1062) return "Ya existe una persona con ese código o cédula.";
            if (causa.getErrorCode() == 1451) return "No se puede eliminar el empleado porque está vinculado a otros registros.";
            if (causa.getErrorCode() == 1452) return "El sexo o el estado civil seleccionado ya no existe en el catálogo.";
        }
        return "No se pudo completar la operación. Revise la conexión y la tabla peper_perso.";
    }

    private boolean autenticado(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession sesion = req.getSession(false);
        if (sesion == null || sesion.getAttribute("usuario") == null) {
            res.sendRedirect(req.getContextPath() + "/ec/edu/chango/vista/index.jsp");
            return false;
        }
        // El módulo solo se usa si el perfil del usuario tiene la opción asignada.
        if (PermisosMenu.denegar(req, res, OPCION_MENU)) return false;
        res.setHeader("Cache-Control", "no-store");
        return true;
    }

    private static LocalDate leerFecha(String valor) {
        if (valor == null || valor.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(valor);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    /** Devuelve el peso como double; Double.NaN si el texto no es un peso válido. */
    private static double leerPeso(String valor) {
        if (valor == null || valor.isEmpty()) {
            return 0;
        }
        try {
            return Double.parseDouble(valor.replace(',', '.'));
        } catch (NumberFormatException ex) {
            return Double.NaN;
        }
    }

    private static String textoSeguro(String[] valores, int indice) {
        return indice < valores.length && valores[indice] != null ? valores[indice].trim() : "";
    }

    private static String valor(HttpServletRequest req, String nombre) {
        String valor = req.getParameter(nombre);
        return valor == null ? "" : valor.trim();
    }
}
