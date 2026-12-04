package ec.edu.chango.controlador;

import ec.edu.chango.modelo.Perfil;
import ec.edu.chango.modelo.PerfilDAO;
import ec.edu.chango.modelo.Usuario;
import ec.edu.chango.modelo.UsuarioAsignable;
import ec.edu.chango.modelo.UsuarioPerfilDAO;
import ec.edu.chango.util.PermisosMenu;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Asignación de Perfiles (Seguridad).
 *
 * Adaptación del AsignacionPerfilesServlet del módulo recibido: pantalla con
 * dos listas (usuarios asignados y no asignados al perfil seleccionado) que
 * se mueven entre sí y se guardan con «Guardar Cambios». Las listas llegan
 * por AJAX (JSON) con búsqueda y paginación, igual que en el módulo original.
 *
 * En este esquema la clave del usuario es XEUSU_PASWD (PK de XEUSU_USUAR y
 * llave de XEUXP_USUPE). Se conserva la política de acceso del resto del
 * aplicativo: sesión iniciada, sin distinción de permisos por perfil, con
 * token contra envíos desde otros sitios.
 *
 * @author josue
 */
@WebServlet(name = "AsignarPerfilController", urlPatterns = {"/AsignarPerfilController"})
public class AsignarPerfilController extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(AsignarPerfilController.class.getName());
    private static final String VISTA = "/ec/edu/chango/vista/asignar_perfiles.jsp";
    private static final String TOKEN = "asignarPerfilCsrf";
    /** Opción del Menú Dinámico que autoriza este módulo (Asignar Perfiles). */
    private static final String OPCION_MENU = "002";
    private static final int LIMITE_PAGINA = 10;

    private final PerfilDAO perfiles;
    private final UsuarioPerfilDAO asignaciones;

    public AsignarPerfilController() { this(new PerfilDAO(), new UsuarioPerfilDAO()); }

    // Permite probar el controlador sin depender del servidor o la base real.
    AsignarPerfilController(PerfilDAO perfiles, UsuarioPerfilDAO asignaciones) {
        this.perfiles = perfiles;
        this.asignaciones = asignaciones;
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

        String accion = valor(req, "accion");
        if ("obtenerListas".equals(accion)) {
            obtenerListas(req, res);
            return;
        }
        if (!accion.isEmpty() && !"listar".equals(accion)) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        try {
            req.setAttribute("perfiles", perfiles.listar());
            req.getRequestDispatcher(VISTA).forward(req, res);
        } catch (SQLException ex) {
            LOG.log(Level.SEVERE, "Error al consultar perfiles", ex);
            req.setAttribute("datosNoDisponibles", true);
            req.setAttribute("mensajeError", "No se pudieron cargar los datos. Revise MySQL, db.properties y las tablas de Seguridad.");
            res.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            req.getRequestDispatcher(VISTA).forward(req, res);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        req.setCharacterEncoding("UTF-8");
        if (!autenticado(req, res)) return;
        Object token = req.getSession(false).getAttribute(TOKEN);
        if (token == null || !token.equals(req.getParameter("csrf"))) {
            escribirJson(res, HttpServletResponse.SC_FORBIDDEN,
                    "{\"success\": false, \"message\": \"Formulario vencido. Recargue la página.\"}");
            return;
        }
        if (!"guardar".equals(valor(req, "accion"))) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        String clavePerfil = valor(req, "idPerfil");
        List<String> agregar = partir(valor(req, "add"));
        List<String> retirar = partir(valor(req, "remove"));

        // Protección contra el auto-bloqueo: el usuario con sesión activa
        // no puede quitarse el perfil que está usando (misma regla del módulo
        // recibido, que impide quitarse el perfil ADMIN a sí mismo). La sesión
        // guarda al usuario sin su contraseña (decisión del login existente),
        // así que se reconocen sus claves por el código de persona.
        Usuario logueado = (Usuario) req.getSession(false).getAttribute("usuario");
        String codigoPersona = logueado != null && logueado.getPersona() != null
                ? logueado.getPersona().getCodigoPersona() : null;
        if (codigoPersona != null && logueado.getPerfiles() != null) {
            try {
                boolean esSuPerfil = logueado.getPerfiles().stream()
                        .anyMatch(p -> p.getCodPerfil() != null && p.getCodPerfil().equals(clavePerfil));
                if (esSuPerfil) {
                    for (String clave : retirar) {
                        if (codigoPersona.equals(asignaciones.personaDeClave(clave))) {
                            escribirJson(res, HttpServletResponse.SC_OK,
                                    "{\"success\": false, \"message\": \"No está permitido quitarse a sí mismo el perfil activo "
                                    + "para evitar el auto-bloqueo.\"}");
                            return;
                        }
                    }
                }
            } catch (SQLException ex) {
                LOG.log(Level.SEVERE, "No se pudo verificar el usuario de sesión", ex);
                escribirJson(res, HttpServletResponse.SC_OK,
                        "{\"success\": false, \"message\": \"No se pudo verificar la sesión. Revise MySQL e intente de nuevo.\"}");
                return;
            }
        }

        try {
            boolean exito = asignaciones.guardarCambiosAsignacion(clavePerfil, agregar, retirar);
            escribirJson(res, HttpServletResponse.SC_OK, exito
                    ? "{\"success\": true}"
                    : "{\"success\": false, \"message\": \"No se pudieron guardar las asignaciones.\"}");
        } catch (SQLException ex) {
            LOG.log(Level.SEVERE, "Error al guardar asignaciones de perfil", ex);
            escribirJson(res, HttpServletResponse.SC_OK,
                    "{\"success\": false, \"message\": \"No se pudieron guardar los cambios. Revise MySQL y las tablas de Seguridad.\"}");
        }
    }

    /**
     * Devuelve en JSON las dos listas (asignados y no asignados) del perfil
     * indicado, cada una con su paginación, igual que el endpoint
     * accion=obtenerListas del módulo recibido.
     */
    private void obtenerListas(HttpServletRequest req, HttpServletResponse res)
            throws IOException {
        String clavePerfil = valor(req, "idPerfil");
        if (clavePerfil.isEmpty()) {
            escribirJson(res, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"error\": \"Debe seleccionar un perfil.\"}");
            return;
        }
        try {
            Pagina asignados = pagina(req, "pageAsig", "searchAsig");
            Pagina noAsignados = pagina(req, "pageNoAsig", "searchNoAsig");

            List<UsuarioAsignable> listaAsignados = asignaciones.obtenerUsuariosAsignados(
                    clavePerfil, asignados.busqueda, asignados.offset, LIMITE_PAGINA);
            int totalAsignados = asignaciones.contarUsuariosAsignados(clavePerfil, asignados.busqueda);

            List<UsuarioAsignable> listaNoAsignados = asignaciones.obtenerUsuariosNoAsignados(
                    clavePerfil, noAsignados.busqueda, noAsignados.offset, LIMITE_PAGINA);
            int totalNoAsignados = asignaciones.contarUsuariosNoAsignados(clavePerfil, noAsignados.busqueda);

            res.setContentType("application/json");
            res.setCharacterEncoding("UTF-8");
            try (PrintWriter out = res.getWriter()) {
                out.print("{");
                out.print("\"asignados\": " + listaJson(listaAsignados) + ",");
                out.print("\"pageAsig\": " + asignados.numero + ",");
                out.print("\"totalPagesAsig\": " + paginas(totalAsignados) + ",");
                out.print("\"totalAsignados\": " + totalAsignados + ",");
                out.print("\"noAsignados\": " + listaJson(listaNoAsignados) + ",");
                out.print("\"pageNoAsig\": " + noAsignados.numero + ",");
                out.print("\"totalPagesNoAsig\": " + paginas(totalNoAsignados) + ",");
                out.print("\"totalNoAsignados\": " + totalNoAsignados);
                out.print("}");
            }
        } catch (SQLException ex) {
            LOG.log(Level.SEVERE, "Error al consultar usuarios del perfil", ex);
            escribirJson(res, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "{\"error\": \"No se pudieron cargar los usuarios. Revise MySQL y las tablas de Seguridad.\"}");
        }
    }

    private static final class Pagina {
        final int numero;
        final int offset;
        final String busqueda;

        Pagina(int numero, int offset, String busqueda) {
            this.numero = numero;
            this.offset = offset;
            this.busqueda = busqueda;
        }
    }

    private Pagina pagina(HttpServletRequest req, String parametro, String parametroBusqueda) {
        int numero = 1;
        try {
            numero = Integer.parseInt(valor(req, parametro));
        } catch (NumberFormatException ignorada) {
            // Página 1 cuando el parámetro no es un número.
        }
        if (numero < 1) numero = 1;
        return new Pagina(numero, (numero - 1) * LIMITE_PAGINA, valor(req, parametroBusqueda));
    }

    private static int paginas(int total) {
        return Math.max(1, (int) Math.ceil((double) total / LIMITE_PAGINA));
    }

    private String listaJson(List<UsuarioAsignable> lista) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < lista.size(); i++) {
            UsuarioAsignable u = lista.get(i);
            if (i > 0) sb.append(",");
            sb.append("{")
              .append("\"claveUsuario\":\"").append(escapeJson(u.getClaveUsuario())).append("\",")
              .append("\"codigoPersona\":\"").append(escapeJson(u.getCodigoPersona())).append("\",")
              .append("\"nombreCompleto\":\"").append(escapeJson(u.getNombreCompleto())).append("\",")
              .append("\"estado\":\"").append(escapeJson(u.getEstado())).append("\",")
              .append("\"perfilActual\":\"").append(escapeJson(u.getPerfilActual())).append("\"")
              .append("}");
        }
        return sb.append("]").toString();
    }

    private static String escapeJson(String texto) {
        if (texto == null) return "";
        return texto.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "");
    }

    private void escribirJson(HttpServletResponse res, int estado, String cuerpo)
            throws IOException {
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
        res.setStatus(estado);
        try (PrintWriter out = res.getWriter()) {
            out.print(cuerpo);
        }
    }

    /** Separa las claves enviadas en una sola cadena por comas. */
    private static List<String> partir(String cadena) {
        List<String> claves = new ArrayList<>();
        if (cadena == null || cadena.trim().isEmpty()) {
            return claves;
        }
        for (String clave : cadena.split(",")) {
            if (!clave.trim().isEmpty()) {
                claves.add(clave.trim());
            }
        }
        return claves;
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

    private static String valor(HttpServletRequest req, String nombre) {
        String valor = req.getParameter(nombre);
        return valor == null ? "" : valor.trim();
    }
}
