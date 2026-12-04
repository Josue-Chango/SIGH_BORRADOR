package ec.edu.chango.controlador;

import ec.edu.chango.modelo.CuentaDAO;
import ec.edu.chango.util.PermisosMenu;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Cuenta de Usuario del empleado (pestaña del Tab Page de Empleados).
 *
 * Endpoint del formulario de la pestaña «Cuenta de Usuario»: crea el acceso
 * del empleado (XEUSU_USUAR + XEUXP_USUPE con el perfil elegido) o cambia su
 * contraseña. Es trabajo de Seguridad, así que exige la opción
 * «Usuarios (Asignar a Perfil)» (002) asignada al perfil del usuario.
 *
 * GET: vuelve al mantenimiento de empleados (la pestaña se dibuja allí).
 * POST: accion=crearCuenta | accion=cambiarClave; al terminar regresa a la
 * ficha del empleado con mensaje flash.
 *
 * @author josue
 */
@WebServlet(name = "CuentaEmpleadoController", urlPatterns = {"/CuentaEmpleadoController"})
public class CuentaEmpleadoController extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(CuentaEmpleadoController.class.getName());

    /** Mismo token CSRF que el resto de la ficha de empleados. */
    private static final String TOKEN = "empleadoCsrf";
    /** Flash de éxito que lee EmpleadoController (empleadoExito). */
    private static final String FLASH_EXITO = "empleadoExito";
    /** Flash de error que lee EmpleadoController (empleadoError). */
    private static final String FLASH_ERROR = "empleadoError";

    private final CuentaDAO cuentas;

    public CuentaEmpleadoController() { this(new CuentaDAO()); }

    // Permite probar el controlador sin depender del servidor o la base real.
    CuentaEmpleadoController(CuentaDAO cuentas) {
        this.cuentas = cuentas;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws IOException {
        res.sendRedirect(req.getContextPath() + "/EmpleadoController");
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
        if (!"crearCuenta".equals(accion) && !"cambiarClave".equals(accion)) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        String codigo = valor(req, "codigo");
        if (codigo.isEmpty() || !codigo.matches("[A-Za-z0-9-]{1,10}")) {
            redirigirError(req, res, codigo, "Empleado no indicado o código inválido.");
            return;
        }
        String clave = valor(req, "cuentaClave");
        String confirmacion = valor(req, "cuentaClave2");

        String error = validarClave(clave, confirmacion);
        String loginGenerado = null;
        if (error == null && "crearCuenta".equals(accion)) {
            error = crearCuenta(req, codigo, clave);
            if (error == null) {
                // crear() genera el usuario de acceso (amcalero...); se lee
                // para mostrarlo al admin en el mensaje de confirmación.
                loginGenerado = loginDe(codigo);
            }
        } else if (error == null) {
            error = cambiarClave(codigo, clave);
        }

        if (error != null) {
            redirigirError(req, res, codigo, error);
            return;
        }
        if (loginGenerado != null && !loginGenerado.isEmpty()) {
            req.getSession(false).setAttribute(FLASH_EXITO,
                    "Cuenta creada correctamente. Usuario de acceso: "
                    + loginGenerado + " (el empleado inicia sesión con él y su contraseña).");
        } else {
            req.getSession(false).setAttribute(FLASH_EXITO,
                    "Cuenta de usuario creada correctamente. El empleado ya puede iniciar sesión.");
        }
        redirigirAFicha(req, res, codigo);
    }

    private String loginDe(String codigo) {
        try {
            return cuentas.loginDe(codigo);
        } catch (java.sql.SQLException ex) {
            LOG.log(Level.WARNING, "No se pudo leer el usuario generado de " + codigo, ex);
            return null;
        }
    }

    private String crearCuenta(HttpServletRequest req, String codigo, String clave) {
        // Perfil por defecto: USUARIO (acceso básico). El admin lo cambia
        // después en Asignación de Perfiles si el empleado tendrá otro rol.
        String perfil = valor(req, "cuentaPerfil");
        if (perfil.isEmpty()) {
            perfil = "USUARIO";
        }
        try {
            // Contrato de CuentaDAO.crear: devuelve el USUARIO generado si la
            // cuenta se creó (sin espacios, Ej.: amcalero) o un mensaje de
            // error en caso contrario (con espacios).
            String resultado = cuentas.crear(codigo, clave, perfil);
            if (resultado == null) {
                return "No se pudo crear la cuenta.";
            }
            if (resultado.contains(" ")) {
                return resultado; // mensaje de error del DAO
            }
            return null; // éxito; el login lo consulta loginDe()
        } catch (java.sql.SQLException ex) {
            LOG.log(Level.SEVERE, "No se pudo crear la cuenta del empleado " + codigo, ex);
            return "No se pudo crear la cuenta. Revise MySQL y la configuración del aplicativo.";
        }
    }

    private String cambiarClave(String codigo, String clave) {
        try {
            return cuentas.cambiarClave(codigo, clave);
        } catch (java.sql.SQLException ex) {
            LOG.log(Level.SEVERE, "No se pudo cambiar la clave del empleado " + codigo, ex);
            return "No se pudo cambiar la contraseña. Revise MySQL y la configuración del aplicativo.";
        }
    }

    /**
     * Reglas de la clave del esquema: XEUSU_PASWD VARCHAR(16), única,
     * combinando letras y números (misma política del login y los usuarios
     * de prueba, Ej.: Admin123).
     */
    private String validarClave(String clave, String confirmacion) {
        if (clave == null || clave.isEmpty()) {
            return "Ingrese la contraseña de la cuenta.";
        }
        if (clave.length() < 6 || clave.length() > 16) {
            return "La contraseña debe tener entre 6 y 16 caracteres.";
        }
        if (!(clave.matches("(?=.*[A-Za-z])(?=.*\\d).+"))) {
            return "La contraseña debe combinar letras y números (Ej.: Clave2024).";
        }
        if (confirmacion == null || !confirmacion.equals(clave)) {
            return "Las contraseñas no coinciden.";
        }
        return null;
    }

    private void redirigirError(HttpServletRequest req, HttpServletResponse res,
            String codigo, String mensaje) throws IOException {
        LOG.log(Level.WARNING, "Cuenta de empleado rechazada: {0}", mensaje);
        req.getSession(false).setAttribute(FLASH_ERROR, mensaje);
        redirigirAFicha(req, res, codigo);
    }

    private void redirigirAFicha(HttpServletRequest req, HttpServletResponse res,
            String codigo) throws IOException {
        String destino = req.getContextPath() + "/EmpleadoController";
        if (codigo != null && !codigo.isEmpty()) {
            destino += "?accion=editar&codigo="
                    + URLEncoder.encode(codigo, StandardCharsets.UTF_8);
        }
        res.sendRedirect(destino);
    }

    private boolean autenticado(HttpServletRequest req, HttpServletResponse res) throws IOException {
        jakarta.servlet.http.HttpSession sesion = req.getSession(false);
        if (sesion == null || sesion.getAttribute("usuario") == null) {
            res.sendRedirect(req.getContextPath() + "/ec/edu/chango/vista/index.jsp");
            return false;
        }
        // Crear cuentas es trabajo de Seguridad (opción 002 del Menú Dinámico).
        if (PermisosMenu.denegar(req, res, "002")) return false;
        res.setHeader("Cache-Control", "no-store");
        return true;
    }

    private static String valor(HttpServletRequest req, String nombre) {
        String valor = req.getParameter(nombre);
        return valor == null ? "" : valor.trim();
    }
}
