package ec.edu.chango.modelo;

import ec.edu.chango.util.ConexionBD;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a datos de la relación USUARIO - PERFIL (XEUXP_USUPE) para la
 * pantalla de Asignación de Perfiles.
 *
 * Adaptación JDBC del UsuarioPerfilDAO (Hibernate) del módulo recibido.
 * Un usuario se identifica aquí por su clave XEUSU_PASWD, que es la llave
 * de XEUXP_USUPE. La asignación activa es la que no tiene fecha de retiro
 * (XEUXP_FECRET IS NULL), igual que en el módulo recibido: al retirar, el
 * cambio se refleja de inmediato en las listas.
 *
 * Reglas del módulo:
 *  - Cada usuario tiene un único perfil activo: al asignar un perfil nuevo
 *    se retira cualquier otro perfil activo del usuario (XEUXP_FECRET).
 *  - Retirar un perfil no borra el registro: se marca la fecha de retiro,
 *    igual que el módulo recibido.
 *
 * @author josue
 */
public class UsuarioPerfilDAO {

    private static final String ACTIVA = "up.XEUXP_FECRET IS NULL";

    /** SELECT base de usuarios con su persona, estado y perfil activo actual. */
    private static final String SQL_BASE
            = "SELECT u.XEUSU_PASWD, u.PEPER_CODIGO, "
            + "CONCAT(p.PEPER_NOMBRE, ' ', p.PEPER_APELLI) AS NOMBRE, "
            + "e.XEEST_DESCRI, "
            + "(SELECT pf.XEPER_DESCRI "
            + "  FROM XEUXP_USUPE up2 "
            + "  INNER JOIN XEPER_PERFI pf ON pf.XEPER_CODIGO = up2.XEPER_CODIGO "
            + "  WHERE up2.XEUSU_PASWD = u.XEUSU_PASWD AND " + ACTIVA.replace("up.", "up2.") + " "
            + "  ORDER BY up2.XEUXP_FECASI DESC LIMIT 1) AS PERFIL_ACTUAL "
            + "FROM XEUSU_USUAR u "
            + "INNER JOIN PEPER_PERSO p ON p.PEPER_CODIGO = u.PEPER_CODIGO "
            + "LEFT JOIN XEEST_ESTAD e ON e.XEEST_CODIGO = u.XEEST_CODIGO";

    private static final String SQL_ASIGNADOS
            = SQL_BASE + " WHERE EXISTS (SELECT 1 FROM XEUXP_USUPE up "
            + "WHERE up.XEUSU_PASWD = u.XEUSU_PASWD AND up.XEPER_CODIGO = ? AND " + ACTIVA + ")";

    private static final String SQL_NO_ASIGNADOS
            = SQL_BASE + " WHERE NOT EXISTS (SELECT 1 FROM XEUXP_USUPE up "
            + "WHERE up.XEUSU_PASWD = u.XEUSU_PASWD AND up.XEPER_CODIGO = ? AND " + ACTIVA + ")";

    private static final String SQL_BUSCAR
            = " AND (LCASE(CONCAT(p.PEPER_NOMBRE, ' ', p.PEPER_APELLI)) LIKE ? "
            + "OR LCASE(u.XEUSU_PASWD) LIKE ? OR LCASE(u.PEPER_CODIGO) LIKE ?) "
            + "ORDER BY NOMBRE, u.XEUSU_PASWD LIMIT ? OFFSET ?";

    /** ¿Tiene el usuario una asignación activa de ese perfil? */
    private static final String SQL_EXISTE_ACTIVA
            = "SELECT COUNT(*) FROM XEUXP_USUPE "
            + "WHERE XEUSU_PASWD = ? AND XEPER_CODIGO = ? AND XEUXP_FECRET IS NULL";

    /** Reactiva una asignación creada y retirada el mismo día. */
    private static final String SQL_REACTIVAR_HOY
            = "UPDATE XEUXP_USUPE SET XEUXP_FECRET = NULL "
            + "WHERE XEUSU_PASWD = ? AND XEPER_CODIGO = ? "
            + "AND XEUXP_FECASI = CURDATE() AND XEUXP_FECRET = CURDATE()";

    /** Retira (marca fecha de retiro) una asignación activa. */
    private static final String SQL_RETIRAR
            = "UPDATE XEUXP_USUPE SET XEUXP_FECRET = CURDATE() "
            + "WHERE XEUSU_PASWD = ? AND XEPER_CODIGO = ? AND XEUXP_FECRET IS NULL";

    /** Retira los demás perfiles activos del usuario (regla: un solo perfil). */
    private static final String SQL_RETIRAR_OTROS
            = "UPDATE XEUXP_USUPE SET XEUXP_FECRET = CURDATE() "
            + "WHERE XEUSU_PASWD = ? AND XEPER_CODIGO <> ? AND XEUXP_FECRET IS NULL";

    /** Código de persona (PEPER_CODIGO) al que pertenece una clave de usuario. */
    private static final String SQL_PERSONA_DE_CLAVE
            = "SELECT PEPER_CODIGO FROM XEUSU_USUAR WHERE XEUSU_PASWD = ?";

    private static final String SQL_INSERTAR
            = "INSERT INTO XEUXP_USUPE (XEUSU_PASWD, XEPER_CODIGO, XEUXP_FECASI, XEUXP_FECRET) "
            + "VALUES (?, ?, CURDATE(), NULL)";

    /**
     * Lista los usuarios con una asignación activa al perfil indicado,
     * con búsqueda y paginación.
     *
     * @param clavePerfil código del perfil (XEPER_CODIGO).
     * @param busqueda    texto a buscar en nombre, clave o código de persona.
     * @param offset      desplazamiento de la página.
     * @param limite      tamaño de página.
     */
    public List<UsuarioAsignable> obtenerUsuariosAsignados(String clavePerfil,
            String busqueda, int offset, int limite) throws SQLException {
        return listar(SQL_ASIGNADOS, clavePerfil, busqueda, offset, limite);
    }

    /**
     * Cuenta los usuarios con una asignación activa al perfil indicado.
     */
    public int contarUsuariosAsignados(String clavePerfil, String busqueda) throws SQLException {
        return contar(SQL_ASIGNADOS, clavePerfil, busqueda);
    }

    /**
     * Lista los usuarios sin asignación activa al perfil indicado,
     * con búsqueda y paginación.
     */
    public List<UsuarioAsignable> obtenerUsuariosNoAsignados(String clavePerfil,
            String busqueda, int offset, int limite) throws SQLException {
        return listar(SQL_NO_ASIGNADOS, clavePerfil, busqueda, offset, limite);
    }

    /**
     * Cuenta los usuarios sin asignación activa al perfil indicado.
     */
    public int contarUsuariosNoAsignados(String clavePerfil, String busqueda) throws SQLException {
        return contar(SQL_NO_ASIGNADOS, clavePerfil, busqueda);
    }

    /**
     * Guarda los cambios de asignación del perfil en una transacción:
     * retira las asignaciones marcadas y asigna las nuevas, cerrando el
     * perfil activo anterior de cada usuario reasignado.
     *
     * @param clavePerfil código del perfil (XEPER_CODIGO).
     * @param agregar     claves de usuario (XEUSU_PASWD) a asignar.
     * @param retirar     claves de usuario (XEUSU_PASWD) a retirar.
     * @return true si la transacción se confirmó.
     * @throws SQLException si ocurre un error de base de datos (deshace todo).
     */
    public boolean guardarCambiosAsignacion(String clavePerfil,
            List<String> agregar, List<String> retirar) throws SQLException {
        try (Connection conexion = ConexionBD.obtener()) {
            conexion.setAutoCommit(false);
            try {
                if (retirar != null) {
                    for (String clave : retirar) {
                        try (PreparedStatement ps = conexion.prepareStatement(SQL_RETIRAR)) {
                            ps.setString(1, clave);
                            ps.setString(2, clavePerfil);
                            ps.executeUpdate();
                        }
                    }
                }
                if (agregar != null) {
                    for (String clave : agregar) {
                        asignar(conexion, clave, clavePerfil);
                    }
                }
                conexion.commit();
                return true;
            } catch (SQLException ex) {
                conexion.rollback();
                throw ex;
            }
        }
    }

    /**
     * Asigna un perfil a un usuario dentro de la transacción abierta.
     * Si ya está activo no hace nada; si su asignación se creó y retiró
     * el mismo día la reactiva; en caso contrario cierra cualquier otro
     * perfil activo y crea la asignación nueva.
     */
    private void asignar(Connection conexion, String clave, String clavePerfil)
            throws SQLException {
        if (existeActiva(conexion, clave, clavePerfil)) {
            return;
        }
        // Reutiliza la fila de hoy si se creó y retiró el mismo día.
        try (PreparedStatement ps = conexion.prepareStatement(SQL_REACTIVAR_HOY)) {
            ps.setString(1, clave);
            ps.setString(2, clavePerfil);
            if (ps.executeUpdate() > 0) {
                return;
            }
        }
        // Regla del módulo: un solo perfil activo por usuario.
        try (PreparedStatement ps = conexion.prepareStatement(SQL_RETIRAR_OTROS)) {
            ps.setString(1, clave);
            ps.setString(2, clavePerfil);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = conexion.prepareStatement(SQL_INSERTAR)) {
            ps.setString(1, clave);
            ps.setString(2, clavePerfil);
            ps.executeUpdate();
        }
    }

    private boolean existeActiva(Connection conexion, String clave, String clavePerfil)
            throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(SQL_EXISTE_ACTIVA)) {
            ps.setString(1, clave);
            ps.setString(2, clavePerfil);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /**
     * Código de persona al que pertenece una clave de usuario (XEUSU_PASWD),
     * o null si la clave no existe. Se usa para reconocer al usuario con
     * sesión activa, cuya contraseña no se guarda en la sesión.
     *
     * @return el PEPER_CODIGO asociado, o null si no existe la clave.
     */
    public String personaDeClave(String clave) throws SQLException {
        try (Connection conexion = ConexionBD.obtener();
             PreparedStatement ps = conexion.prepareStatement(SQL_PERSONA_DE_CLAVE)) {
            ps.setString(1, clave);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private List<UsuarioAsignable> listar(String sqlBase, String clavePerfil,
            String busqueda, int offset, int limite) throws SQLException {
        List<UsuarioAsignable> usuarios = new ArrayList<>();
        String patron = "%" + (busqueda == null ? "" : busqueda.trim().toLowerCase()) + "%";
        String sql = sqlBase + SQL_BUSCAR;
        try (Connection conexion = ConexionBD.obtener();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, clavePerfil);
            sentencia.setString(2, patron);
            sentencia.setString(3, patron);
            sentencia.setString(4, patron);
            sentencia.setInt(5, limite);
            sentencia.setInt(6, offset);
            try (ResultSet rs = sentencia.executeQuery()) {
                while (rs.next()) {
                    usuarios.add(mapear(rs));
                }
            }
        }
        return usuarios;
    }

    private int contar(String sqlBase, String clavePerfil, String busqueda) throws SQLException {
        String patron = "%" + (busqueda == null ? "" : busqueda.trim().toLowerCase()) + "%";
        String sql = "SELECT COUNT(*) FROM (" + sqlBase + SQL_BUSCAR.replace(" LIMIT ? OFFSET ?", "") + ") total";
        try (Connection conexion = ConexionBD.obtener();
             PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, clavePerfil);
            sentencia.setString(2, patron);
            sentencia.setString(3, patron);
            sentencia.setString(4, patron);
            try (ResultSet rs = sentencia.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private UsuarioAsignable mapear(ResultSet rs) throws SQLException {
        String perfilActual = rs.getString("PERFIL_ACTUAL");
        return new UsuarioAsignable(
                rs.getString("XEUSU_PASWD"),
                rs.getString("PEPER_CODIGO"),
                rs.getString("NOMBRE"),
                rs.getString("XEEST_DESCRI"),
                perfilActual != null ? perfilActual : "Sin perfil");
    }
}
