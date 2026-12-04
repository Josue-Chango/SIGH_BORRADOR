package ec.edu.chango.util;

import ec.edu.chango.modelo.MenuDAO;
import ec.edu.chango.modelo.Perfil;
import ec.edu.chango.modelo.Usuario;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Control de acceso por opciones del Menú Dinámico.
 *
 * Los módulos del aplicativo están ligados a una opción del menú
 * (XEOPC_OPCIO) a través de EnlacesMenu. Con esta clase cada controlador
 * verifica, en cada petición, que el usuario en sesión tenga la opción
 * asignada a su perfil (permisos vigentes en XEOXP_OPCPE): así un rol solo
 * puede usar los módulos que el administrador le haya dado.
 *
 * Si la base no responde se deniega el acceso por precaución (fail-closed).
 *
 * @author josue
 */
public final class PermisosMenu {

    private static final Logger LOG = Logger.getLogger(PermisosMenu.class.getName());

    /** Atributo de sesión con los códigos permitidos al usuario (Set<String>). */
    public static final String ATRIBUTO_PERMISOS = "permisosMenu";

    private PermisosMenu() {
    }

    /**
     * Indica si el usuario en sesión tiene la opción de menú asignada a
     * alguno de sus perfiles activos.
     *
     * Igual que en el módulo .NET (UsuarioSesion.Permisos), los permisos se
     * leen de la instantánea guardada en la sesión al iniciar sesión
     * (atributo «permisosMenu»). Si la sesión no la tiene (sesiones abiertas
     * antes de este módulo) se consulta la base; si la base no responde se
     * deniega por precaución (fail-closed). Los cambios de permisos del
     * administrador se aplican cuando los usuarios vuelven a iniciar sesión.
     *
     * @param request petición con la sesión del usuario.
     * @param codigoOpcion código XEOPC_CODIGO de la opción del módulo.
     * @return true si algún perfil del usuario tiene la opción vigente.
     */
    public static boolean puede(HttpServletRequest request, String codigoOpcion) {
        if (codigoOpcion == null || codigoOpcion.isEmpty()) {
            return false;
        }
        HttpSession sesion = request.getSession(false);
        Usuario usuario = sesion != null ? (Usuario) sesion.getAttribute("usuario") : null;
        if (usuario == null || usuario.getPerfiles() == null) {
            return false;
        }

        Object instantanea = sesion != null ? sesion.getAttribute(ATRIBUTO_PERMISOS) : null;
        if (instantanea instanceof Set) {
            return ((Set<?>) instantanea).contains(codigoOpcion);
        }

        // Sesiones abiertas antes de este módulo: consultar la base.
        try {
            MenuDAO menus = new MenuDAO();
            Set<String> codigos = new HashSet<>();
            for (Perfil perfil : usuario.getPerfiles()) {
                codigos.addAll(menus.codigosDePerfil(perfil.getCodPerfil()));
            }
            return codigos.contains(codigoOpcion);
        } catch (SQLException ex) {
            LOG.log(Level.SEVERE, "No se pudo verificar los permisos del usuario", ex);
            return false;
        }
    }

    /**
     * Bloquea la petición si el usuario no tiene la opción asignada,
     * redirigiéndolo a su menú con el aviso correspondiente.
     *
     * @return true cuando se denegó el acceso (el controlador debe abortar).
     */
    public static boolean denegar(HttpServletRequest request, HttpServletResponse response,
            String codigoOpcion) throws IOException {
        if (puede(request, codigoOpcion)) {
            return false;
        }
        response.sendRedirect(request.getContextPath()
                + "/MenuDinamicoController?accion=menu&sinPermiso=1");
        return true;
    }
}
