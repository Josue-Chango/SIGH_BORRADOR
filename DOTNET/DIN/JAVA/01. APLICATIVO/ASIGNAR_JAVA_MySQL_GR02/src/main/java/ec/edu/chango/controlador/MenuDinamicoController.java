package ec.edu.chango.controlador;

import ec.edu.chango.modelo.MenuDAO;
import ec.edu.chango.modelo.OpcionMenu;
import ec.edu.chango.modelo.Perfil;
import ec.edu.chango.modelo.PerfilDAO;
import ec.edu.chango.modelo.SistemaMenu;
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
 * Menú Dinámico (Seguridad).
 *
 * Port del módulo de Menú Dinámico del aplicativo .NET (Monster University):
 * pantalla de administración donde se elige un perfil y se marcan con
 * interruptores las opciones del sistema que ese perfil puede ver, guardando
 * los cambios en XEOXP_OPCPE (asignación con fechas, retiro lógico).
 *
 * Acciones GET:
 *  - sin acción: muestra la pantalla menu_dinamico.jsp con el combo de perfiles.
 *  - accion=obtenerArbol: JSON con el árbol Sistema -> Opción y la bandera
 *    «asignado» del perfil indicado (para dibujar los acordeones con AJAX).
 *
 * Acción POST accion=guardarPermisos: guarda la selección del árbol con token
 * CSRF, igual que en el módulo .NET.
 *
 * @author josue
 */
@WebServlet(name = "MenuDinamicoController", urlPatterns = {"/MenuDinamicoController"})
public class MenuDinamicoController extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(MenuDinamicoController.class.getName());
    private static final String VISTA = "/ec/edu/chango/vista/menu_dinamico.jsp";
    private static final String TOKEN = "menuDinamicoCsrf";
    /** Opción del Menú Dinámico que autoriza administrar los permisos. */
    private static final String OPCION_MENU = "003";

    private final PerfilDAO perfiles;
    private final MenuDAO menus;

    public MenuDinamicoController() { this(new PerfilDAO(), new MenuDAO()); }

    // Permite probar el controlador sin depender del servidor o la base real.
    MenuDinamicoController(PerfilDAO perfiles, MenuDAO menus) {
        this.perfiles = perfiles;
        this.menus = menus;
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
        if ("obtenerArbol".equals(accion)) {
            // La administración del menú requiere la opción asignada (Menú Dinámico).
            if (PermisosMenu.denegar(req, res, OPCION_MENU)) return;
            obtenerArbol(req, res);
            return;
        }
        if ("menu".equals(accion)) {
            mostrarMenu(req, res);
            return;
        }
        if (!accion.isEmpty() && !"listar".equals(accion)) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        // La pantalla de permisos también es administración del menú.
        if (PermisosMenu.denegar(req, res, OPCION_MENU)) return;
        try {
            req.setAttribute("perfiles", perfiles.listar());
            req.getRequestDispatcher(VISTA).forward(req, res);
        } catch (SQLException ex) {
            LOG.log(Level.SEVERE, "Error al consultar los perfiles del menú dinámico", ex);
            req.setAttribute("datosNoDisponibles", true);
            req.setAttribute("mensajeError",
                    "No se pudieron cargar los perfiles. Revise MySQL, db.properties y las tablas de Seguridad.");
            res.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            req.getRequestDispatcher(VISTA).forward(req, res);
        }
    }

    /**
     * Página del menú dinámico del usuario (port del Home/Index.cshtml):
     * carga los sistemas y opciones permitidos al usuario en sesión y los
     * entrega a menu_principal.jsp para pintar los accesos.
     */
    private void mostrarMenu(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        ec.edu.chango.modelo.Usuario usuario = (ec.edu.chango.modelo.Usuario)
                req.getSession(false).getAttribute("usuario");
        try {
            java.util.Set<String> codigos = new java.util.HashSet<>();
            if (usuario != null && usuario.getPerfiles() != null) {
                for (ec.edu.chango.modelo.Perfil perfil : usuario.getPerfiles()) {
                    codigos.addAll(menus.codigosDePerfil(perfil.getCodPerfil()));
                }
            }
            req.setAttribute("sistemasMenu", menus.menuDeUsuario(codigos));
            req.getRequestDispatcher("/ec/edu/chango/vista/menu_principal.jsp")
                    .forward(req, res);
        } catch (SQLException ex) {
            LOG.log(Level.SEVERE, "Error al consultar el menú del usuario", ex);
            req.setAttribute("datosNoDisponibles", true);
            req.setAttribute("mensajeError",
                    "No se pudo cargar el menú. Revise MySQL, db.properties y las tablas de Seguridad.");
            res.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            req.getRequestDispatcher("/ec/edu/chango/vista/menu_principal.jsp")
                    .forward(req, res);
        }
    }

    /**
     * Devuelve en JSON el árbol Sistema -> Opción del perfil indicado, igual
     * que el endpoint ObtenerArbolPermisos del módulo .NET.
     */
    private void obtenerArbol(HttpServletRequest req, HttpServletResponse res)
            throws IOException {
        String clavePerfil = valor(req, "idPerfil");
        if (clavePerfil.isEmpty()) {
            escribirJson(res, HttpServletResponse.SC_BAD_REQUEST,
                    "{\"error\": \"Debe seleccionar un perfil.\"}");
            return;
        }
        try {
            List<SistemaMenu> arbol = menus.obtenerArbol(clavePerfil);
            res.setContentType("application/json");
            res.setCharacterEncoding("UTF-8");
            try (PrintWriter out = res.getWriter()) {
                out.print(arbolJson(arbol));
            }
        } catch (SQLException ex) {
            LOG.log(Level.SEVERE, "Error al consultar el árbol de opciones", ex);
            escribirJson(res, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "{\"error\": \"No se pudieron cargar las opciones. Revise MySQL y las tablas de Seguridad.\"}");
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
        if (!"guardarPermisos".equals(valor(req, "accion"))) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        // Guardar permisos es administración del menú.
        if (PermisosMenu.denegar(req, res, OPCION_MENU)) return;

        String clavePerfil = valor(req, "idPerfil");
        List<String> seleccionados = partir(valor(req, "codigos"));

        try {
            boolean exito = menus.guardarPermisos(clavePerfil, seleccionados);
            escribirJson(res, HttpServletResponse.SC_OK, exito
                    ? "{\"success\": true, \"message\": \"Permisos actualizados correctamente. "
                    + "El menú se refleja al recargar las páginas.\"}"
                    : "{\"success\": false, \"message\": \"No se pudieron guardar los permisos.\"}");
        } catch (SQLException ex) {
            LOG.log(Level.SEVERE, "Error al guardar permisos del menú", ex);
            escribirJson(res, HttpServletResponse.SC_OK,
                    "{\"success\": false, \"message\": \"No se pudieron guardar los cambios. "
                    + "Revise MySQL y las tablas de Seguridad.\"}");
        }
    }

    private String arbolJson(List<SistemaMenu> arbol) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < arbol.size(); i++) {
            SistemaMenu sistema = arbol.get(i);
            if (i > 0) sb.append(",");
            sb.append("{")
              .append("\"codigo\":\"").append(escapeJson(sistema.getCodSistema())).append("\",")
              .append("\"nombre\":\"").append(escapeJson(sistema.getNombreSistema())).append("\",")
              .append("\"opciones\": [");
            List<OpcionMenu> opciones = sistema.getOpciones();
            for (int j = 0; j < opciones.size(); j++) {
                OpcionMenu opcion = opciones.get(j);
                if (j > 0) sb.append(",");
                sb.append("{")
                  .append("\"codigo\":\"").append(escapeJson(opcion.getCodOpcion())).append("\",")
                  .append("\"nombre\":\"").append(escapeJson(opcion.getNombreOpcion())).append("\",")
                  .append("\"asignado\":").append(opcion.isAsignado()).append(",")
                  .append("\"enlace\":\"").append(escapeJson(opcion.getEnlace())).append("\"")
                  .append("}");
            }
            sb.append("]}");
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

    /** Separa los códigos enviados en una sola cadena por comas. */
    private static List<String> partir(String cadena) {
        List<String> codigos = new ArrayList<>();
        if (cadena == null || cadena.trim().isEmpty()) {
            return codigos;
        }
        for (String codigo : cadena.split(",")) {
            if (!codigo.trim().isEmpty()) {
                codigos.add(codigo.trim());
            }
        }
        return codigos;
    }

    private boolean autenticado(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession sesion = req.getSession(false);
        if (sesion == null || sesion.getAttribute("usuario") == null) {
            res.sendRedirect(req.getContextPath() + "/ec/edu/chango/vista/index.jsp");
            return false;
        }
        res.setHeader("Cache-Control", "no-store");
        return true;
    }

    private static String valor(HttpServletRequest req, String nombre) {
        String valor = req.getParameter(nombre);
        return valor == null ? "" : valor.trim();
    }
}
