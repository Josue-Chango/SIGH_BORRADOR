package ec.edu.chango.modelo;

import ec.edu.chango.util.ConexionBD;
import ec.edu.chango.util.EnlacesMenu;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Acceso a datos del módulo de Menú Dinámico.
 *
 * Port del CD_Permisos.cs del aplicativo .NET: lee el árbol
 * Sistema -> Opción (XESIS_SISTE / XEOPC_OPCIO), marca las opciones
 * asignadas al perfil según XEOXP_OPCPE (con fecha de retiro nula) y guarda
 * los permisos retirando (UPDATE XEOXP_FECRET) o agregando (INSERT) en una
 * transacción.
 *
 * También resuelve el menú del usuario en sesión: la unión de las opciones
 * vigentes de todos los perfiles activos del usuario (XEUXP_USUPE).
 *
 * @author josue
 */
public class MenuDAO {

    private static final String SQL_SISTEMAS
            = "SELECT XESIS_CODIGO, XESIS_DESCRI "
            + "FROM XESIS_SISTE "
            + "ORDER BY CASE XESIS_CODIGO "
            + "  WHEN 'A' THEN 1 WHEN 'P' THEN 2 WHEN 'F' THEN 3 "
            + "  WHEN 'S' THEN 4 WHEN 'G' THEN 5 WHEN 'Y' THEN 6 "
            + "  ELSE 7 END, XESIS_CODIGO";

    private static final String SQL_OPCIONES
            = "SELECT XEOPC_CODIGO, XESIS_CODIGO, XEOPC_DESCRI "
            + "FROM XEOPC_OPCIO ORDER BY XESIS_CODIGO, XEOPC_CODIGO";

    private static final String SQL_ASIGNADAS_PERFIL
            = "SELECT XEOPC_CODIGO FROM XEOXP_OPCPE "
            + "WHERE XEPER_CODIGO = ? AND XEOXP_FECRET IS NULL";

    private static final String SQL_ASIGNADAS_USUARIO
            = "SELECT DISTINCT op.XEOPC_CODIGO "
            + "FROM XEOXP_OPCPE op "
            + "INNER JOIN XEUXP_USUPE up ON up.XEPER_CODIGO = op.XEPER_CODIGO "
            + "WHERE op.XEOXP_FECRET IS NULL "
            + "  AND (up.XEUXP_FECRET IS NULL OR up.XEUXP_FECRET >= CURDATE()) "
            + "  AND up.XEUSU_PASWD = ?";

    private static final String SQL_RETIRAR
            = "UPDATE XEOXP_OPCPE SET XEOXP_FECRET = CURDATE() "
            + "WHERE XEPER_CODIGO = ? AND XEOPC_CODIGO = ? AND XEOXP_FECRET IS NULL";

    private static final String SQL_AGREGAR
            = "INSERT INTO XEOXP_OPCPE (XEOPC_CODIGO, XEPER_CODIGO, XEOXP_FECASI, XEOXP_FECRET) "
            + "VALUES (?, ?, CURDATE(), NULL)";

    private static final String SQL_REACTIVAR
            = "UPDATE XEOXP_OPCPE SET XEOXP_FECRET = NULL "
            + "WHERE XEPER_CODIGO = ? AND XEOPC_CODIGO = ? AND XEOXP_FECASI = CURDATE()";

    /**
     * Lee el árbol completo Sistema -> Opción y marca qué opciones están
     * asignadas al perfil indicado (equivalente a ObtenerArbol del CD_Permisos).
     *
     * @param clavePerfil código XEPER_CODIGO del perfil a configurar.
     * @return lista de sistemas con sus opciones y la bandera de asignación.
     * @throws SQLException si ocurre un error de base de datos.
     */
    public List<SistemaMenu> obtenerArbol(String clavePerfil) throws SQLException {
        Set<String> asignadas = new HashSet<>();
        try (Connection conexion = ConexionBD.obtener();
             PreparedStatement sentencia = conexion.prepareStatement(SQL_ASIGNADAS_PERFIL)) {
            sentencia.setString(1, clavePerfil);
            try (ResultSet rs = sentencia.executeQuery()) {
                while (rs.next()) {
                    asignadas.add(rs.getString("XEOPC_CODIGO"));
                }
            }
        }
        return arbol(asignadas);
    }

    /**
     * Lee el árbol completo marcando las opciones que corresponden a la unión
     * de permisos recibida (menú del usuario en sesión).
     *
     * @param codigosAsignados códigos de opción vigentes del usuario.
     * @return lista de sistemas con sus opciones marcadas.
     * @throws SQLException si ocurre un error de base de datos.
     */
    public List<SistemaMenu> arbolDePermisos(Set<String> codigosAsignados) throws SQLException {
        return arbol(codigosAsignados == null
                ? new HashSet<String>() : new HashSet<>(codigosAsignados));
    }

    /**
     * Devuelve SOLO los sistemas y opciones permitidos, para dibujar la barra
     * de menú del usuario: los sistemas sin opciones permitidas se descartan.
     *
     * @param codigosAsignados códigos de opción vigentes del usuario.
     * @return sistemas con únicamente sus opciones permitidas.
     * @throws SQLException si ocurre un error de base de datos.
     */
    public List<SistemaMenu> menuDeUsuario(Set<String> codigosAsignados) throws SQLException {
        List<SistemaMenu> arbol = arbolDePermisos(codigosAsignados);
        List<SistemaMenu> visibles = new ArrayList<>();
        for (SistemaMenu sistema : arbol) {
            List<OpcionMenu> permitidas = new ArrayList<>();
            for (OpcionMenu opcion : sistema.getOpciones()) {
                if (opcion.isAsignado()) {
                    permitidas.add(opcion);
                }
            }
            if (!permitidas.isEmpty()) {
                SistemaMenu visible = new SistemaMenu(
                        sistema.getCodSistema(), sistema.getNombreSistema());
                visible.setOpciones(permitidas);
                visibles.add(visible);
            }
        }
        return visibles;
    }

    /**
     * Códigos de opción vigentes de un perfil (XEOXP_FECRET nula).
     *
     * @param clavePerfil código XEPER_CODIGO del perfil.
     * @return conjunto de códigos XEOPC_CODIGO asignados; vacío si no tiene.
     * @throws SQLException si ocurre un error de base de datos.
     */
    public Set<String> codigosDePerfil(String clavePerfil) throws SQLException {
        Set<String> codigos = new HashSet<>();
        if (clavePerfil == null || clavePerfil.trim().isEmpty()) {
            return codigos;
        }
        try (Connection conexion = ConexionBD.obtener();
             PreparedStatement sentencia = conexion.prepareStatement(SQL_ASIGNADAS_PERFIL)) {
            sentencia.setString(1, clavePerfil.trim());
            try (ResultSet rs = sentencia.executeQuery()) {
                while (rs.next()) {
                    codigos.add(rs.getString("XEOPC_CODIGO"));
                }
            }
        }
        return codigos;
    }

    /**
     * Códigos de opción vigentes del usuario en sesión: unión de los permisos
     * de todos sus perfiles activos (XEUXP_USUPE sin retiro o vigente).
     *
     * @param claveUsuario clave del usuario (XEUSU_PASWD).
     * @return conjunto de códigos XEOPC_CODIGO permitidos; vacío si no tiene.
     * @throws SQLException si ocurre un error de base de datos.
     */
    public Set<String> codigosDeUsuario(String claveUsuario) throws SQLException {
        Set<String> codigos = new HashSet<>();
        if (claveUsuario == null || claveUsuario.isEmpty()) {
            return codigos;
        }
        try (Connection conexion = ConexionBD.obtener();
             PreparedStatement sentencia = conexion.prepareStatement(SQL_ASIGNADAS_USUARIO)) {
            sentencia.setString(1, claveUsuario);
            try (ResultSet rs = sentencia.executeQuery()) {
                while (rs.next()) {
                    codigos.add(rs.getString("XEOPC_CODIGO"));
                }
            }
        }
        return codigos;
    }

    /**
     * Guarda los permisos de un perfil en una transacción (equivalente a
     * GuardarPermisos del CD_Permisos): retira con fecha (soft delete) las
     * opciones desmarcadas y agrega las nuevas selecciones.
     *
     * @param clavePerfil código XEPER_CODIGO del perfil.
     * @param seleccionados códigos de opción que deben quedar activos.
     * @return true si la transacción se confirmó; false si se deshizo.
     * @throws SQLException si no se pudo conectar con la base de datos.
     */
    public boolean guardarPermisos(String clavePerfil, List<String> seleccionados) throws SQLException {
        if (clavePerfil == null || clavePerfil.trim().isEmpty()) {
            return false;
        }
        Set<String> objetivo = new HashSet<>();
        if (seleccionados != null) {
            for (String codigo : seleccionados) {
                if (codigo != null && !codigo.trim().isEmpty()) {
                    objetivo.add(codigo.trim());
                }
            }
        }

        try (Connection conexion = ConexionBD.obtener()) {
            boolean estadoAnterior = conexion.getAutoCommit();
            conexion.setAutoCommit(false);
            try {
                Set<String> actuales = new HashSet<>();
                try (PreparedStatement sentencia = conexion.prepareStatement(SQL_ASIGNADAS_PERFIL)) {
                    sentencia.setString(1, clavePerfil.trim());
                    try (ResultSet rs = sentencia.executeQuery()) {
                        while (rs.next()) {
                            actuales.add(rs.getString("XEOPC_CODIGO"));
                        }
                    }
                }

                // A. RETIRAR (UPDATE XEOXP_FECRET = hoy)
                Set<String> aRetirar = new HashSet<>(actuales);
                aRetirar.removeAll(objetivo);
                try (PreparedStatement sentencia = conexion.prepareStatement(SQL_RETIRAR)) {
                    for (String codigo : aRetirar) {
                        sentencia.setString(1, clavePerfil.trim());
                        sentencia.setString(2, codigo);
                        sentencia.addBatch();
                    }
                    sentencia.executeBatch();
                }

                // B. AGREGAR (INSERT de las opciones nuevas)
                Set<String> nuevos = new HashSet<>(objetivo);
                nuevos.removeAll(actuales);
                try (PreparedStatement agregar = conexion.prepareStatement(SQL_AGREGAR);
                     PreparedStatement reactivar = conexion.prepareStatement(SQL_REACTIVAR)) {
                    for (String codigo : nuevos) {
                        try {
                            agregar.setString(1, codigo);
                            agregar.setString(2, clavePerfil.trim());
                            agregar.executeUpdate();
                        } catch (SQLException duplicado) {
                            // Ya existía una fila retirada con la misma fecha de
                            // asignación: se reactiva poniendo XEOXP_FECRET en nulo.
                            reactivar.setString(1, clavePerfil.trim());
                            reactivar.setString(2, codigo);
                            reactivar.executeUpdate();
                        }
                    }
                }

                conexion.commit();
                return true;
            } catch (SQLException error) {
                conexion.rollback();
                return false;
            } finally {
                conexion.setAutoCommit(estadoAnterior);
            }
        }
    }

    /**
     * Construye el árbol Sistema -> Opción a partir de las tablas de catálogo,
     * marcando cada opción con la bandera de asignación y su enlace del
     * aplicativo.
     */
    private List<SistemaMenu> arbol(Set<String> asignadas) throws SQLException {
        List<SistemaMenu> sistemas = new ArrayList<>();
        try (Connection conexion = ConexionBD.obtener();
             Statement sentencia = conexion.createStatement()) {

            try (ResultSet rs = sentencia.executeQuery(SQL_SISTEMAS)) {
                while (rs.next()) {
                    sistemas.add(new SistemaMenu(
                            rs.getString("XESIS_CODIGO"),
                            rs.getString("XESIS_DESCRI")));
                }
            }

            try (ResultSet rs = sentencia.executeQuery(SQL_OPCIONES)) {
                while (rs.next()) {
                    String codigo = rs.getString("XEOPC_CODIGO");
                    String sistema = rs.getString("XESIS_CODIGO");
                    OpcionMenu opcion = new OpcionMenu(
                            codigo, sistema, rs.getString("XEOPC_DESCRI"));
                    opcion.setAsignado(asignadas.contains(codigo));
                    opcion.setEnlace(EnlacesMenu.enlaceDe(codigo));
                    opcion.setSeccion(EnlacesMenu.seccionDe(codigo));
                    for (SistemaMenu candidato : sistemas) {
                        if (candidato.getCodSistema() != null
                                && candidato.getCodSistema().equals(sistema)) {
                            candidato.agregarOpcion(opcion);
                            break;
                        }
                    }
                }
            }
        }
        // Dentro de cada pestaña: sección (tablas básicas, procesos,
        // reportes) y luego el código de la opción.
        for (SistemaMenu sistema : sistemas) {
            sistema.getOpciones().sort((a, b) -> {
                int porSeccion = Integer.compare(
                        EnlacesMenu.ordenSeccion(a.getSeccion()),
                        EnlacesMenu.ordenSeccion(b.getSeccion()));
                return porSeccion != 0
                        ? porSeccion
                        : a.getCodOpcion().compareTo(b.getCodOpcion());
            });
        }
        return sistemas;
    }
}
