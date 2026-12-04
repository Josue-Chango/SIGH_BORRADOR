package ec.edu.chango.modelo;

/**
 * Datos resumidos de un usuario para la pantalla de Asignación de Perfiles.
 *
 * Adaptación del UsuarioDTO del módulo «Asignación de Perfiles» recibido.
 * En este esquema la clave del usuario es XEUSU_PASWD (clave primaria de
 * XEUSU_USUAR y llave foránea de XEUXP_USUPE), no el código de empleado.
 *
 * @author josue
 */
public class UsuarioAsignable {

    /** Clave del usuario (XEUSU_PASWD), llave de XEUXP_USUPE. */
    private final String claveUsuario;
    /** Código de la persona asociada (PEPER_CODIGO). */
    private final String codigoPersona;
    /** Nombre completo: nombres + apellidos de PEPER_PERSO. */
    private final String nombreCompleto;
    /** Descripción del estado (XEEST_DESCRI): ACTIVO, INACTIVO, BLOQUEADO. */
    private final String estado;
    /** Descripción del perfil activo del usuario, o «Sin perfil». */
    private final String perfilActual;

    public UsuarioAsignable(String claveUsuario, String codigoPersona,
            String nombreCompleto, String estado, String perfilActual) {
        this.claveUsuario = claveUsuario;
        this.codigoPersona = codigoPersona;
        this.nombreCompleto = nombreCompleto;
        this.estado = estado;
        this.perfilActual = perfilActual;
    }

    public String getClaveUsuario() {
        return claveUsuario;
    }

    public String getCodigoPersona() {
        return codigoPersona;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public String getEstado() {
        return estado;
    }

    public String getPerfilActual() {
        return perfilActual;
    }
}
