package ec.edu.chango.modelo;

import java.io.Serializable;

/**
 * Modelo de una OPCION del menú dinámico (tabla XEOPC_OPCIO).
 *
 * Es el equivalente Java del OpcionMenuDTO del módulo de Menú Dinámico en
 * .NET: la bandera «asignado» indica si el perfil (o el usuario en sesión)
 * tiene la opción activa, y «enlace» es la ruta del aplicativo a la que
 * lleva la opción cuando se dibuja en la barra de menú.
 *
 * @author josue
 */
public class OpcionMenu implements Serializable {

    private static final long serialVersionUID = 1L;

    private String codOpcion;
    private String codSistema;
    private String nombreOpcion;
    /** Sección de la pestaña (Ej.: «Procesos»); vacía si va suelta. */
    private String seccion = "";
    /** true si el perfil consultado tiene la opción asignada y vigente. */
    private boolean asignado;
    /** Ruta interna del aplicativo; null cuando la opción no tiene módulo. */
    private String enlace;

    public OpcionMenu() {
    }

    public OpcionMenu(String codOpcion, String codSistema, String nombreOpcion) {
        this.codOpcion = codOpcion;
        this.codSistema = codSistema;
        this.nombreOpcion = nombreOpcion;
    }

    public String getCodOpcion() {
        return codOpcion;
    }

    public void setCodOpcion(String codOpcion) {
        this.codOpcion = codOpcion;
    }

    public String getCodSistema() {
        return codSistema;
    }

    public void setCodSistema(String codSistema) {
        this.codSistema = codSistema;
    }

    public String getNombreOpcion() {
        return nombreOpcion;
    }

    public void setNombreOpcion(String nombreOpcion) {
        this.nombreOpcion = nombreOpcion;
    }

    public String getSeccion() {
        return seccion != null ? seccion : "";
    }

    public void setSeccion(String seccion) {
        this.seccion = seccion != null ? seccion : "";
    }

    public boolean isAsignado() {
        return asignado;
    }

    public void setAsignado(boolean asignado) {
        this.asignado = asignado;
    }

    public String getEnlace() {
        return enlace;
    }

    public void setEnlace(String enlace) {
        this.enlace = enlace;
    }

    /**
     * Indica si la opción lleva a un módulo real del aplicativo.
     *
     * @return true cuando tiene enlace registrado.
     */
    public boolean tieneEnlace() {
        return enlace != null && !enlace.trim().isEmpty();
    }
}
