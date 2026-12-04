package ec.edu.chango.modelo;

import ec.edu.chango.util.ConexionBD;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Integración SQL con H2 en modo MySQL; nunca usa la base del usuario. */
class UsuarioPerfilDAOTest {

    private final UsuarioPerfilDAO dao = new UsuarioPerfilDAO();
    private static final String ADMIN = "ADMIN";
    private static final String USUARIO = "USUARIO";

    @BeforeEach void preparar() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeTrue(
            System.getenv("DB_URL") == null && System.getenv("DB_DRIVER") == null
            && System.getenv("DB_USER") == null && System.getenv("DB_PASSWORD") == null,
            "Quite las variables DB_* para ejecutar las pruebas aisladas con H2.");
        System.setProperty("db.driver", "org.h2.Driver");
        System.setProperty("db.url", "jdbc:h2:mem:usupe;MODE=MySQL;DB_CLOSE_DELAY=-1");
        System.setProperty("db.user", "sa");
        System.setProperty("db.password", "");
        try (Connection con = ConexionBD.obtener(); Statement st = con.createStatement()) {
            st.execute("DROP ALL OBJECTS");
            st.execute("CREATE TABLE PEPER_PERSO (PEPER_CODIGO CHAR(10) PRIMARY KEY, PEPER_NOMBRE VARCHAR(50), PEPER_APELLI VARCHAR(50))");
            st.execute("CREATE TABLE XEEST_ESTAD (XEEST_CODIGO CHAR(1) PRIMARY KEY, XEEST_DESCRI VARCHAR(50))");
            st.execute("CREATE TABLE XEUSU_USUAR (XEUSU_PASWD VARCHAR(16) PRIMARY KEY, XEEST_CODIGO CHAR(1), PEPER_CODIGO CHAR(10), "
                    + "FOREIGN KEY(XEEST_CODIGO) REFERENCES XEEST_ESTAD(XEEST_CODIGO), "
                    + "FOREIGN KEY(PEPER_CODIGO) REFERENCES PEPER_PERSO(PEPER_CODIGO))");
            st.execute("CREATE TABLE XEPER_PERFI (XEPER_CODIGO CHAR(8) PRIMARY KEY, XEPER_DESCRI VARCHAR(100))");
            st.execute("CREATE TABLE XEUXP_USUPE (XEUSU_PASWD VARCHAR(16), XEPER_CODIGO CHAR(8), XEUXP_FECASI DATE NOT NULL, XEUXP_FECRET DATE, "
                    + "PRIMARY KEY(XEUSU_PASWD, XEPER_CODIGO, XEUXP_FECASI), "
                    + "FOREIGN KEY(XEUSU_PASWD) REFERENCES XEUSU_USUAR(XEUSU_PASWD), "
                    + "FOREIGN KEY(XEPER_CODIGO) REFERENCES XEPER_PERFI(XEPER_CODIGO))");
            st.execute("INSERT INTO PEPER_PERSO VALUES ('P000000001','JOSUE','CHANGO'), ('P000000002','MARIA','PEREZ'), ('P000000003','CARLOS','GOMEZ')");
            st.execute("INSERT INTO XEEST_ESTAD VALUES ('A','ACTIVO')");
            st.execute("INSERT INTO XEUSU_USUAR VALUES ('Admin123','A','P000000001'), ('User1234','A','P000000002'), ('Bloqueado1','A','P000000003')");
            st.execute("INSERT INTO XEPER_PERFI VALUES ('ADMIN','Administrador'), ('USUARIO','Usuario')");
        }
    }

    @Test void asignaYRetiraConservandoElHistorial() throws Exception {
        assertTrue(dao.guardarCambiosAsignacion(USUARIO, List.of("User1234"), List.of()));
        assertEquals(1, dao.contarUsuariosAsignados(USUARIO, ""));
        assertEquals(0, dao.contarUsuariosAsignados(ADMIN, ""));

        assertTrue(dao.guardarCambiosAsignacion(USUARIO, List.of(), List.of("User1234")));
        assertEquals(0, dao.contarUsuariosAsignados(USUARIO, ""));
    }

    @Test void respetaUnSoloPerfilActivoPorUsuario() throws Exception {
        assertTrue(dao.guardarCambiosAsignacion(ADMIN, List.of("User1234"), List.of()));
        // Asignar el segundo perfil debe retirar el activo anterior.
        assertTrue(dao.guardarCambiosAsignacion(USUARIO, List.of("User1234"), List.of()));
        assertEquals(0, dao.contarUsuariosAsignados(ADMIN, ""));
        assertEquals(1, dao.contarUsuariosAsignados(USUARIO, ""));

        List<UsuarioAsignable> asignados = dao.obtenerUsuariosAsignados(USUARIO, "", 0, 10);
        assertEquals(1, asignados.size());
        assertEquals("User1234", asignados.get(0).getClaveUsuario());
        assertEquals("Usuario", asignados.get(0).getPerfilActual());
    }

    @Test void listasConBusquedaYPaginacion() throws Exception {
        assertTrue(dao.guardarCambiosAsignacion(USUARIO, List.of("User1234"), List.of()));
        // No asignados: los otros dos usuarios.
        assertEquals(2, dao.contarUsuariosNoAsignados(USUARIO, ""));
        assertEquals(2, dao.obtenerUsuariosNoAsignados(USUARIO, "", 0, 10).size());
        // Búsqueda por nombre.
        assertEquals(1, dao.contarUsuariosNoAsignados(USUARIO, "carlos"));
        // Paginación de una fila.
        List<UsuarioAsignable> pagina = dao.obtenerUsuariosAsignados(USUARIO, "", 1, 10);
        assertEquals(0, pagina.size());
    }

    @Test void reasignarElMismoDiaNoDuplicaLaClave() throws Exception {
        // Asigna, retira y vuelve a asignar el mismo día: la clave primaria
        // incluye XEUXP_FECASI, así que la segunda asignación debe reactivar
        // la fila en lugar de insertar una igual.
        assertTrue(dao.guardarCambiosAsignacion(USUARIO, List.of("Admin123"), List.of()));
        assertTrue(dao.guardarCambiosAsignacion(USUARIO, List.of(), List.of("Admin123")));
        assertTrue(dao.guardarCambiosAsignacion(USUARIO, List.of("Admin123"), List.of()));
        assertEquals(1, dao.contarUsuariosAsignados(USUARIO, ""));
    }

    @Test void reportaLosDatosDePersonaYEstado() throws Exception {
        assertTrue(dao.guardarCambiosAsignacion(ADMIN, List.of("Admin123"), List.of()));
        UsuarioAsignable u = dao.obtenerUsuariosAsignados(ADMIN, "", 0, 10).get(0);
        assertEquals("P000000001", u.getCodigoPersona());
        assertEquals("JOSUE CHANGO", u.getNombreCompleto());
        assertEquals("ACTIVO", u.getEstado());
    }
}
