package ec.edu.chango.modelo;

import java.io.Serializable;

/**
 * Estado de la CUENTA de usuario de un empleado (tabla XEUSU_USUAR).
 *
 * No expone la contraseña: solo el estado, la fecha de creación y el perfil
 * vigente, para la pestaña «Cuenta de Usuario» del Tab Page de Empleados.
 *
 * @author josue
 */
public class CuentaUsuario implements Serializable {

    private static final long serialVersionUID = 1L;

    private String codEstado;
    private String descEstado;
    private java.util.Date fechaCrea;
    private String login;
    private String codPerfil;
    private String descPerfil;

    public String getLogin() { return login; }
    public void setLogin(String login) { this.login = login; }

    public String getCodEstado() { return codEstado; }
    public void setCodEstado(String codEstado) { this.codEstado = codEstado; }

    public String getDescEstado() { return descEstado; }
    public void setDescEstado(String descEstado) { this.descEstado = descEstado; }

    public java.util.Date getFechaCrea() { return fechaCrea; }
    public void setFechaCrea(java.util.Date fechaCrea) { this.fechaCrea = fechaCrea; }

    public String getCodPerfil() { return codPerfil; }
    public void setCodPerfil(String codPerfil) { this.codPerfil = codPerfil; }

    public String getDescPerfil() { return descPerfil; }
    public void setDescPerfil(String descPerfil) { this.descPerfil = descPerfil; }

    /** true si el estado de la cuenta permite iniciar sesión (ACTIVO). */
    public boolean isActiva() {
        return descEstado != null
                && descEstado.trim().toUpperCase().contains("ACTIV");
    }
}
