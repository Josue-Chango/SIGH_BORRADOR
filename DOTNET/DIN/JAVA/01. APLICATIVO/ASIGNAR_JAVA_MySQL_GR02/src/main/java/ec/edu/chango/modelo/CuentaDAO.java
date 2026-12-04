package ec.edu.chango.modelo;

import ec.edu.chango.util.ConexionBD;
import ec.edu.chango.util.GeneradorLogin;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Acceso a datos de la CUENTA de usuario de un empleado, para la pestaña
 * «Cuenta de Usuario» del Tab Page de Empleados.
 *
 * La persona ya existe (el empleado se guarda en PEPER_PERSO); aquí solo se
 * crea su acceso en XEUSU_USUAR (estado ACTIVO) con el perfil elegido
 * (XEUXP_USUPE), o se cambia la contraseña.
 *
 * Esquema: XEUSU_PASWD es PK de XEUSU_USUAR y llave de XEUXP_USUPE, por eso
 * cambiar la clave es una transacción que re-crea la fila del usuario y
 * conserva sus perfiles y fechas.
 *
 * @author josue
 */
public class CuentaDAO {

    private static final Logger LOG = Logger.getLogger(CuentaDAO.class.getName());

    private static final String SQL_BUSCAR
            = "SELECT u.XEEST_CODIGO, e.XEEST_DESCRI, u.XEUSU_FECCRE, "
            + "       l.XEUSU_LOGIN, pf.XEPER_CODIGO, pf.XEPER_DESCRI "
            + "FROM XEUSU_USUAR u "
            + "INNER JOIN XEEST_ESTAD e ON e.XEEST_CODIGO = u.XEEST_CODIGO "
            + "LEFT JOIN XEUSU_LOGIN l ON l.XEUSU_PASWD = u.XEUSU_PASWD "
            + "LEFT JOIN XEUXP_USUPE up ON up.XEUSU_PASWD = u.XEUSU_PASWD "
            + "  AND (up.XEUXP_FECRET IS NULL OR up.XEUXP_FECRET >= CURDATE()) "
            + "LEFT JOIN XEPER_PERFI pf ON pf.XEPER_CODIGO = up.XEPER_CODIGO "
            + "WHERE u.PEPER_CODIGO = ? LIMIT 1";

    private static final String SQL_EXISTE_EMPLEADO
            = "SELECT 1 FROM PEPER_PERSO WHERE PEPER_CODIGO = ? LIMIT 1";

    private static final String SQL_EXISTE_CUENTA
            = "SELECT 1 FROM XEUSU_USUAR WHERE PEPER_CODIGO = ? LIMIT 1";

    private static final String SQL_EXISTE_CLAVE
            = "SELECT 1 FROM XEUSU_USUAR WHERE XEUSU_PASWD = ? LIMIT 1";

    private static final String SQL_EXISTE_PERFIL
            = "SELECT 1 FROM XEPER_PERFI WHERE XEPER_CODIGO = ? LIMIT 1";

    private static final String SQL_EXISTE_LOGIN
            = "SELECT 1 FROM XEUSU_LOGIN WHERE XEUSU_LOGIN = ? LIMIT 1";

    private static final String SQL_INSERTAR_LOGIN
            = "INSERT INTO XEUSU_LOGIN (XEUSU_PASWD, XEUSU_LOGIN) VALUES (?, ?)";

    private static final String SQL_LOGIN_VIEJO
            = "SELECT XEUSU_LOGIN FROM XEUSU_LOGIN WHERE XEUSU_PASWD = ? LIMIT 1";

    private static final String SQL_CREAR_USUARIO
            = "INSERT INTO XEUSU_USUAR (XEUSU_PASWD, XEEST_CODIGO, PEPER_CODIGO, "
            + "  XEUSU_FECCRE, XEUSU_FECMOD, XEUSU_PIEFIR) "
            + "VALUES (?, 'A', ?, NOW(), NOW(), ?)";

    private static final String SQL_DATOS_VIEJOS
            = "SELECT XEUSU_PASWD, XEEST_CODIGO, XEUSU_FECCRE, XEUSU_PIEFIR "
            + "FROM XEUSU_USUAR WHERE PEPER_CODIGO = ? LIMIT 1";

    private static final String SQL_USUPE_VIEJOS
            = "SELECT XEPER_CODIGO, XEUXP_FECASI, XEUXP_FECRET "
            + "FROM XEUXP_USUPE WHERE XEUSU_PASWD = ?";

    private static final String SQL_INSERTAR_USUPE_CON_FECHAS
            = "INSERT INTO XEUXP_USUPE (XEUSU_PASWD, XEPER_CODIGO, XEUXP_FECASI, XEUXP_FECRET) "
            + "VALUES (?, ?, ?, ?)";

    private static final String SQL_ELIMINAR_USUPE
            = "DELETE FROM XEUXP_USUPE WHERE XEUSU_PASWD = ?";

    private static final String SQL_ELIMINAR_USUARIO
            = "DELETE FROM XEUSU_USUAR WHERE XEUSU_PASWD = ?";

    /**
     * Busca la cuenta de un empleado; null si aún no tiene.
     */
    public CuentaUsuario buscar(String codigoPersona) throws SQLException {
        try (Connection conexion = ConexionBD.obtener();
             PreparedStatement sentencia = conexion.prepareStatement(SQL_BUSCAR)) {
            sentencia.setString(1, codigoPersona);
            try (ResultSet rs = sentencia.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                CuentaUsuario cuenta = new CuentaUsuario();
                cuenta.setCodEstado(rs.getString("XEEST_CODIGO"));
                cuenta.setDescEstado(rs.getString("XEEST_DESCRI"));
                cuenta.setFechaCrea(rs.getTimestamp("XEUSU_FECCRE"));
                cuenta.setLogin(rs.getString("XEUSU_LOGIN"));
                cuenta.setCodPerfil(rs.getString("XEPER_CODIGO"));
                cuenta.setDescPerfil(rs.getString("XEPER_DESCRI"));
                return cuenta;
            }
        }
    }

    public boolean existeClave(String password) throws SQLException {
        try (Connection conexion = ConexionBD.obtener();
             PreparedStatement sentencia = conexion.prepareStatement(SQL_EXISTE_CLAVE)) {
            sentencia.setString(1, password);
            try (ResultSet rs = sentencia.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Usuario de acceso (XEUSU_LOGIN) de un empleado; null si no tiene.
     */
    public String loginDe(String codigoPersona) throws SQLException {
        try (Connection conexion = ConexionBD.obtener();
             PreparedStatement sentencia = conexion.prepareStatement(
                     "SELECT l.XEUSU_LOGIN FROM XEUSU_LOGIN l "
                     + "INNER JOIN XEUSU_USUAR u ON u.XEUSU_PASWD = l.XEUSU_PASWD "
                     + "WHERE u.PEPER_CODIGO = ? LIMIT 1")) {
            sentencia.setString(1, codigoPersona);
            try (ResultSet rs = sentencia.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    /**
     * Vista previa del usuario de acceso que se le asignará a una persona con
     * esos nombres y apellidos: la base (iniciales + apellido) o, si ya está
     * en uso, la primera variante libre con contador (amcalero2...).
     */
    public String previsualizarLogin(String nombres, String apellidos) throws SQLException {
        String base = GeneradorLogin.base(nombres, apellidos);
        if (base.isEmpty()) {
            return "";
        }
        try (Connection conexion = ConexionBD.obtener();
             PreparedStatement sentencia = conexion.prepareStatement(SQL_EXISTE_LOGIN)) {
            if (!existe(conexion, SQL_EXISTE_LOGIN, base)) {
                return base;
            }
            for (int numero = 2; numero <= 99999; numero++) {
                String candidato = base + numero;
                if (!existe(conexion, SQL_EXISTE_LOGIN, candidato)) {
                    return candidato;
                }
            }
            return base;
        }
    }

    /**
     * Crea la cuenta del empleado en una transacción: XEUSU_USUAR (ACTIVO) +
     * XEUXP_USUPE con el perfil indicado, y su USUARIO de acceso por defecto
     * (XEUSU_LOGIN): iniciales de los nombres + primer apellido; si existe se
     * agrega contador (amcalero2, amcalero3...).
     *
     * @return null si se creó; un mensaje de error en caso contrario.
     */
    public String crear(String codigoPersona, String password, String clavePerfil)
            throws SQLException {
        try (Connection conexion = ConexionBD.obtener()) {
            boolean estadoAnterior = conexion.getAutoCommit();
            conexion.setAutoCommit(false);
            try {
                if (!existe(conexion, SQL_EXISTE_EMPLEADO, codigoPersona)) {
                    return "El empleado indicado no existe.";
                }
                if (existe(conexion, SQL_EXISTE_CUENTA, codigoPersona)) {
                    return "El empleado ya tiene cuenta de usuario.";
                }
                if (existe(conexion, SQL_EXISTE_CLAVE, password)) {
                    return "Esa contraseña ya está en uso por otra cuenta "
                            + "(es la clave de acceso, no puede repetirse).";
                }
                if (clavePerfil == null || clavePerfil.trim().isEmpty()
                        || !existe(conexion, SQL_EXISTE_PERFIL, clavePerfil.trim())) {
                    return "Seleccione un perfil válido para la cuenta.";
                }

                try (PreparedStatement usuario = conexion.prepareStatement(SQL_CREAR_USUARIO)) {
                    usuario.setString(1, password);
                    usuario.setString(2, codigoPersona);
                    usuario.setString(3, "firmas/" + codigoPersona + ".png");
                    usuario.executeUpdate();
                }
                try (PreparedStatement usupe = conexion.prepareStatement(
                        "INSERT INTO XEUXP_USUPE (XEUSU_PASWD, XEPER_CODIGO, XEUXP_FECASI, XEUXP_FECRET) "
                        + "VALUES (?, ?, CURDATE(), NULL)")) {
                    usupe.setString(1, password);
                    usupe.setString(2, clavePerfil.trim());
                    usupe.executeUpdate();
                }

                // Usuario de acceso por defecto (nombres + apellido).
                String login = generarLogin(conexion, codigoPersona, password);
                conexion.commit();
                return login;
            } catch (SQLException error) {
                conexion.rollback();
                if (error.getMessage() != null && error.getMessage().contains("XEUSU_LOGIN")) {
                    return "Falta la tabla XEUSU_LOGIN: ejecute database/11_login_usuarios.sql.";
                }
                LOG.log(Level.SEVERE, "No se pudo crear la cuenta", error);
                return "No se pudo crear la cuenta (la base rechazó el registro).";
            } finally {
                conexion.setAutoCommit(estadoAnterior);
            }
        }
    }

    /**
     * Genera el usuario de acceso del empleado y lo registra en XEUSU_LOGIN.
     *
     * @return el usuario generado (Ej.: amcalero o amcalero2).
     */
    private String generarLogin(Connection conexion, String codigoPersona, String password)
            throws SQLException {
        String nombres = "";
        String apellidos = "";
        try (PreparedStatement sentencia = conexion.prepareStatement(
                "SELECT PEPER_NOMBRE, PEPER_APELLI FROM PEPER_PERSO WHERE PEPER_CODIGO = ?")) {
            sentencia.setString(1, codigoPersona);
            try (ResultSet rs = sentencia.executeQuery()) {
                if (rs.next()) {
                    nombres = rs.getString("PEPER_NOMBRE");
                    apellidos = rs.getString("PEPER_APELLI");
                }
            }
        }
        String base = GeneradorLogin.base(nombres, apellidos);
        try (PreparedStatement sentencia = conexion.prepareStatement(SQL_EXISTE_LOGIN)) {
            if (!existe(conexion, SQL_EXISTE_LOGIN, base)) {
                registrarLogin(conexion, password, base);
                return base;
            }
            for (int numero = 2; numero <= 99999; numero++) {
                String candidato = base + numero;
                if (!existe(conexion, SQL_EXISTE_LOGIN, candidato)) {
                    registrarLogin(conexion, password, candidato);
                    return candidato;
                }
            }
            // Nunca debería llegar aquí; la base rechaza el registro y se hace rollback.
            throw new SQLException("Sin usuarios de acceso disponibles para " + base);
        }
    }

    private void registrarLogin(Connection conexion, String password, String login)
            throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(SQL_INSERTAR_LOGIN)) {
            sentencia.setString(1, password);
            sentencia.setString(2, login);
            sentencia.executeUpdate();
        }
    }

    /**
     * Cambia la contraseña del empleado: como XEUSU_PASWD es PK, se
     * re-crea la fila del usuario conservando estado, firma y fecha de
     * creación, y se trasladan sus perfiles con sus fechas.
     *
     * @return null si se cambió; un mensaje de error en caso contrario.
     */
    public String cambiarClave(String codigoPersona, String nueva) throws SQLException {
        try (Connection conexion = ConexionBD.obtener()) {
            boolean estadoAnterior = conexion.getAutoCommit();
            conexion.setAutoCommit(false);
            try {
                String claveVieja;
                String estado;
                Date fechaCrea;
                String piefirma;
                String login;
                try (PreparedStatement sentencia = conexion.prepareStatement(SQL_DATOS_VIEJOS)) {
                    sentencia.setString(1, codigoPersona);
                    try (ResultSet rs = sentencia.executeQuery()) {
                        if (!rs.next()) {
                            return "El empleado no tiene cuenta de usuario.";
                        }
                        claveVieja = rs.getString("XEUSU_PASWD");
                        estado = rs.getString("XEEST_CODIGO");
                        fechaCrea = rs.getTimestamp("XEUSU_FECCRE");
                        piefirma = rs.getString("XEUSU_PIEFIR");
                    }
                }
                // Usuario de acceso: se conserva (la FK con ON DELETE CASCADE
                // borra la fila vieja; se re-inserta con la clave nueva).
                try (PreparedStatement sentencia = conexion.prepareStatement(SQL_LOGIN_VIEJO)) {
                    sentencia.setString(1, claveVieja);
                    try (ResultSet rs = sentencia.executeQuery()) {
                        login = rs.next() ? rs.getString("XEUSU_LOGIN") : null;
                    }
                }
                if (existe(conexion, SQL_EXISTE_CLAVE, nueva)) {
                    return "Esa contraseña ya está en uso por otra cuenta "
                            + "(es la clave de acceso, no puede repetirse).";
                }

                // Perfiles vigentes (con sus fechas) para trasladarlos.
                List<Object[]> perfiles = new ArrayList<>();
                try (PreparedStatement sentencia = conexion.prepareStatement(SQL_USUPE_VIEJOS)) {
                    sentencia.setString(1, claveVieja);
                    try (ResultSet rs = sentencia.executeQuery()) {
                        while (rs.next()) {
                            perfiles.add(new Object[]{
                                rs.getString("XEPER_CODIGO"),
                                rs.getDate("XEUXP_FECASI"),
                                rs.getDate("XEUXP_FECRET")});
                        }
                    }
                }

                // 1. Perfiles -> 2. Usuario viejo -> 3. Usuario nuevo.
                try (PreparedStatement borrarUsupe = conexion.prepareStatement(SQL_ELIMINAR_USUPE);
                     PreparedStatement borrarUsuario = conexion.prepareStatement(SQL_ELIMINAR_USUARIO);
                     PreparedStatement nuevoUsuario = conexion.prepareStatement(
                             "INSERT INTO XEUSU_USUAR (XEUSU_PASWD, XEEST_CODIGO, PEPER_CODIGO, "
                             + "XEUSU_FECCRE, XEUSU_FECMOD, XEUSU_PIEFIR) VALUES (?, ?, ?, ?, NOW(), ?)");
                     PreparedStatement nuevoUsupe = conexion.prepareStatement(SQL_INSERTAR_USUPE_CON_FECHAS)) {

                    for (Object[] perfil : perfiles) {
                        String claveNueva = nueva;
                        String codPerfil = (String) perfil[0];
                        java.sql.Date fecasi = (java.sql.Date) perfil[1];
                        java.sql.Date fecret = (java.sql.Date) perfil[2];
                        // La fila retirada puede existir con la misma PK para la
                        // clave nueva; se limpia antes de reinsertar.
                        nuevoUsupe.setString(1, claveNueva);
                        nuevoUsupe.setString(2, codPerfil);
                        nuevoUsupe.setDate(3, fecasi);
                        if (fecret == null) {
                            nuevoUsupe.setNull(4, java.sql.Types.DATE);
                        } else {
                            nuevoUsupe.setDate(4, fecret);
                        }
                        nuevoUsupe.addBatch();
                    }
                    borrarUsupe.setString(1, claveVieja);
                    borrarUsupe.executeUpdate();
                    borrarUsuario.setString(1, claveVieja);
                    borrarUsuario.executeUpdate();

                    nuevoUsuario.setString(1, nueva);
                    nuevoUsuario.setString(2, estado);
                    nuevoUsuario.setString(3, codigoPersona);
                    nuevoUsuario.setDate(4, new java.sql.Date(fechaCrea.getTime()));
                    nuevoUsuario.setString(5, piefirma);
                    nuevoUsuario.executeUpdate();
                    nuevoUsupe.executeBatch();

                    // Se conserva el usuario de acceso con la clave nueva:
                    // se elimina la fila vieja (si la FK no fuera cascada) y
                    // se re-inserta apuntando a la clave nueva.
                    if (login != null && !login.isBlank()) {
                        try (PreparedStatement borrarLogin = conexion.prepareStatement(
                                "DELETE FROM XEUSU_LOGIN WHERE XEUSU_PASWD = ?")) {
                            borrarLogin.setString(1, claveVieja);
                            borrarLogin.executeUpdate();
                        }
                        registrarLogin(conexion, nueva, login);
                    }
                }

                conexion.commit();
                return null;
            } catch (SQLException error) {
                conexion.rollback();
                LOG.log(Level.SEVERE, "No se pudo cambiar la clave de " + codigoPersona, error);
                return "No se pudo cambiar la contraseña (la base rechazó el cambio).";
            } finally {
                conexion.setAutoCommit(estadoAnterior);
            }
        }
    }

    private boolean existe(Connection conexion, String sql, String valor) throws SQLException {
        try (PreparedStatement sentencia = conexion.prepareStatement(sql)) {
            sentencia.setString(1, valor);
            try (ResultSet rs = sentencia.executeQuery()) {
                return rs.next();
            }
        }
    }
}
