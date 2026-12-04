package ec.edu.chango.modelo;

import ec.edu.chango.util.ConexionBD;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a datos de la tabla PERFIL (XEPER_PERFI del diagrama de Seguridad)
 * para la pantalla de Asignación de Perfiles.
 *
 * @author josue
 */
public class PerfilDAO {

    private static final String SQL_LISTAR
            = "SELECT XEPER_CODIGO, XEPER_DESCRI, XEPER_OBSER "
            + "FROM XEPER_PERFI ORDER BY XEPER_DESCRI";

    /**
     * Lista todos los perfiles registrados, ordenados por descripción.
     *
     * @return lista de perfiles; vacía si no hay registros.
     * @throws SQLException si ocurre un error de base de datos.
     */
    public List<Perfil> listar() throws SQLException {
        List<Perfil> perfiles = new ArrayList<>();
        try (Connection conexion = ConexionBD.obtener();
             PreparedStatement sentencia = conexion.prepareStatement(SQL_LISTAR);
             ResultSet resultado = sentencia.executeQuery()) {
            while (resultado.next()) {
                Perfil perfil = new Perfil();
                perfil.setCodPerfil(resultado.getString("XEPER_CODIGO"));
                perfil.setDescPerfil(resultado.getString("XEPER_DESCRI"));
                perfil.setObservacionesPerfil(resultado.getString("XEPER_OBSER"));
                perfiles.add(perfil);
            }
        }
        return perfiles;
    }
}
