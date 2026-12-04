package ec.edu.chango.modelo;

import ec.edu.chango.util.ConexionBD;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas de integración del CuentaDAO (flujo completo de la pestaña
 * «Cuenta de Usuario») contra H2 en modo MySQL.
 *
 * @author josue
 */
class CuentaDAOTest {

    private final CuentaDAO dao = new CuentaDAO();

    @BeforeEach
    void preparar() throws SQLException {
        System.setProperty("db.url", "jdbc:h2:mem:cuentas;MODE=MySQL;DB_CLOSE_DELAY=-1");
        System.setProperty("db.user", "sa");
        System.setProperty("db.password", "cuentas-test");
        System.setProperty("db.driver", "org.h2.Driver");
        try (Connection c = ConexionBD.obtener(); Statement s = c.createStatement()) {
            s.execute("DROP ALL OBJECTS");
            s.execute("CREATE TABLE PEGEN_GENERO (PEGEN_CODIGO CHAR(1) PRIMARY KEY, PEGEN_DESCRI VARCHAR(50))");
            s.execute("CREATE TABLE PEESC_ESTCIV (PEESC_CODIGO CHAR(1) PRIMARY KEY, PEESC_DESCRI VARCHAR(50))");
            s.execute("INSERT INTO PEGEN_GENERO VALUES ('M', 'MASCULINO'), ('F', 'FEMENINO')");
            s.execute("INSERT INTO PEESC_ESTCIV VALUES ('S', 'SOLTERO')");
            s.execute("CREATE TABLE peper_perso (PEPER_CODIGO CHAR(10) PRIMARY KEY, PEGEN_CODIGO CHAR(1) NOT NULL REFERENCES PEGEN_GENERO(PEGEN_CODIGO), PEESC_CODIGO CHAR(1) REFERENCES PEESC_ESTCIV(PEESC_CODIGO), PEPER_APELLI VARCHAR(50) NOT NULL, PEPER_NOMBRE VARCHAR(50) NOT NULL, PEPER_FECNAC DATE NOT NULL, PEPER_CEDULA VARCHAR(10), PEPER_PASAPO VARCHAR(15), PEPER_EMAIL VARCHAR(50), PEPER_CARFAM DECIMAL(2,0) NOT NULL, PEPER_FOTO VARCHAR(100) NOT NULL, PEPER_DISC CHAR(1) NOT NULL)");
            s.execute("CREATE TABLE XEEST_ESTAD (XEEST_CODIGO CHAR(1) PRIMARY KEY, XEEST_DESCRI VARCHAR(50))");
            s.execute("CREATE TABLE XEPER_PERFI (XEPER_CODIGO CHAR(8) PRIMARY KEY, XEPER_DESCRI VARCHAR(100) NOT NULL)");
            s.execute("CREATE TABLE XEUSU_USUAR (XEUSU_PASWD VARCHAR(16) PRIMARY KEY, XEEST_CODIGO CHAR(1) NOT NULL REFERENCES XEEST_ESTAD(XEEST_CODIGO), PEPER_CODIGO CHAR(10) NOT NULL REFERENCES peper_perso(PEPER_CODIGO) ON DELETE RESTRICT, XEUSU_FECCRE TIMESTAMP NOT NULL, XEUSU_FECMOD TIMESTAMP NOT NULL, XEUSU_PIEFIR VARCHAR(100) NOT NULL)");
            s.execute("CREATE TABLE XEUXP_USUPE (XEUSU_PASWD VARCHAR(16) NOT NULL REFERENCES XEUSU_USUAR(XEUSU_PASWD) ON DELETE RESTRICT, XEPER_CODIGO CHAR(8) NOT NULL REFERENCES XEPER_PERFI(XEPER_CODIGO), XEUXP_FECASI DATE NOT NULL, XEUXP_FECRET DATE)");
            s.execute("CREATE TABLE XEUSU_LOGIN (XEUSU_PASWD VARCHAR(16) PRIMARY KEY REFERENCES XEUSU_USUAR(XEUSU_PASWD) ON DELETE CASCADE, XEUSU_LOGIN VARCHAR(20) NOT NULL UNIQUE)");
            s.execute("INSERT INTO XEEST_ESTAD VALUES ('A', 'ACTIVO')");
            s.execute("INSERT INTO XEPER_PERFI VALUES ('USUARIO', 'Usuario')");
            s.execute("INSERT INTO peper_perso VALUES ('1712345678', 'M', NULL, 'PÉREZ', 'JOSÉ', '2000-03-14', '1712345678', NULL, 'a@b.com', 0, '', 'N')");
        }
    }

    private void insertarPersona(String codigo, String nombres, String apellidos) throws SQLException {
        try (Connection c = ConexionBD.obtener(); Statement s = c.createStatement()) {
            s.execute("INSERT INTO peper_perso VALUES ('" + codigo + "', 'M', NULL, '"
                    + apellidos + "', '" + nombres + "', '2000-01-01', NULL, NULL, 'x@y.com', 0, '', 'N')");
        }
    }

    private int contar(String tabla) throws SQLException {
        try (Connection c = ConexionBD.obtener();
             ResultSet r = c.createStatement().executeQuery("SELECT COUNT(*) FROM " + tabla)) {
            r.next();
            return r.getInt(1);
        }
    }

    @Test
    void crearGeneraUsuarioInicialesMasApellido() throws SQLException {
        // JOSÉ PÉREZ -> j + perez = jperez
        String login = dao.crear("1712345678", "Clave2024", "USUARIO");
        assertEquals("jperez", login);
        assertEquals("jperez", dao.loginDe("1712345678"));
        CuentaUsuario cuenta = dao.buscar("1712345678");
        assertNotNull(cuenta);
        assertEquals("USUARIO", cuenta.getCodPerfil());
        assertTrue(cuenta.isActiva());
    }

    @Test
    void baseDuplicadaAgregaContador() throws SQLException {
        insertarPersona("2712345678", "JOSÉ", "PÉREZ");
        assertEquals("jperez", dao.crear("1712345678", "Clave2024", "USUARIO"));
        // El siguiente JOSÉ PÉREZ recibe jperez2
        assertEquals("jperez2", dao.crear("2712345678", "OtraClave1", "USUARIO"));
    }

    @Test
    void previsualizarCoincideConElGenerado() throws SQLException {
        assertEquals("jperez", dao.previsualizarLogin("JOSÉ", "PÉREZ"));
        String login = dao.crear("1712345678", "Clave2024", "USUARIO");
        assertEquals("jperez", login);
        // Ya tomado: la vista previa sugiere el contador
        assertEquals("jperez2", dao.previsualizarLogin("JOSÉ", "PÉREZ"));
    }

    @Test
    void claveRepetidaSeRechaza() throws SQLException {
        assertEquals("jperez", dao.crear("1712345678", "Clave2024", "USUARIO"));
        insertarPersona("2712345678", "ANA", "PÉREZ");
        String error = dao.crear("2712345678", "Clave2024", "USUARIO");
        assertNotNull(error);
        assertTrue(error.contains("ya está en uso"));
        assertEquals(1, contar("XEUSU_USUAR"));
    }

    @Test
    void cambiarClaveConservaUsuarioYPerfil() throws SQLException {
        assertEquals("jperez", dao.crear("1712345678", "Clave2024", "USUARIO"));
        assertNull(dao.cambiarClave("1712345678", "Nueva2024"));
        assertTrue(dao.existeClave("Nueva2024"));
        assertFalse(dao.existeClave("Clave2024"));
        // El usuario de acceso se conserva con la clave nueva
        assertEquals("jperez", dao.loginDe("1712345678"));
        assertEquals("USUARIO", dao.buscar("1712345678").getCodPerfil());
    }
}
