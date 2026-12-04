package ec.edu.chango.modelo;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Modelo del apartado SISTEMA del menú dinámico (tabla XESIS_SISTE).
 *
 * Cada sistema agrupa varias opciones de menú (XEOPC_OPCIO). Es el equivalente
 * Java del SistemaMenuDTO del módulo de Menú Dinámico en .NET: un sistema se
 * dibuja como un grupo (acordeón / menú desplegable) y sus opciones como
 * entradas del menú.
 *
 * @author josue
 */
public class SistemaMenu implements Serializable {

    private static final long serialVersionUID = 1L;

    private String codSistema;
    private String nombreSistema;
    private List<OpcionMenu> opciones = new ArrayList<>();

    public SistemaMenu() {
    }

    public SistemaMenu(String codSistema, String nombreSistema) {
        this.codSistema = codSistema;
        this.nombreSistema = nombreSistema;
    }

    public String getCodSistema() {
        return codSistema;
    }

    public void setCodSistema(String codSistema) {
        this.codSistema = codSistema;
    }

    public String getNombreSistema() {
        return nombreSistema;
    }

    public void setNombreSistema(String nombreSistema) {
        this.nombreSistema = nombreSistema;
    }

    public List<OpcionMenu> getOpciones() {
        return opciones;
    }

    public void setOpciones(List<OpcionMenu> opciones) {
        this.opciones = opciones != null ? opciones : new ArrayList<>();
    }

    public void agregarOpcion(OpcionMenu opcion) {
        if (opciones == null) {
            opciones = new ArrayList<>();
        }
        opciones.add(opcion);
    }

    /**
     * Indica si el sistema tiene al menos una opción visible para el usuario.
     *
     * @return true si hay opciones asignadas en la lista.
     */
    public boolean tieneOpciones() {
        return opciones != null && !opciones.isEmpty();
    }
}
