package ec.edu.chango.util;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Administra la conexión hacia MongoDB Atlas.
 *
 * Migración: antes entregaba una Connection JDBC contra MySQL; ahora entrega un
 * MongoDatabase del cluster configurado en /db.properties. El MongoClient se
 * crea una sola vez (patrón singleton perezoso) y se reutiliza en cada
 * petición, que es la práctica recomendada por el driver de MongoDB.
 *
 * La configuración se lee de /db.properties. También se puede sobrescribir con
 * las variables de entorno DB_URL, DB_NAME, DB_USER y DB_PASSWORD, o con las
 * propiedades de sistema db.url, db.name, db.user y db.password.
 *
 * @author josue
 */
public final class ConexionBD {

    private static final Logger LOG = Logger.getLogger(ConexionBD.class.getName());
    private static final String ARCHIVO_CONFIG = "/db.properties";
    private static final Properties CONFIG = new Properties();

    /** Cliente único compartido por toda la aplicación. */
    private static volatile MongoClient cliente;

    static {
        try (InputStream entrada = ConexionBD.class.getResourceAsStream(ARCHIVO_CONFIG)) {
            if (entrada == null) {
                throw new IllegalStateException("No se encontró el archivo " + ARCHIVO_CONFIG);
            }
            try (Reader lector = new InputStreamReader(entrada, StandardCharsets.UTF_8)) {
                CONFIG.load(lector);
            }
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    private ConexionBD() {
    }

    /**
     * Entrega la base de datos de la aplicación.
     *
     * @return MongoDatabase lista para ejecutar consultas y comandos.
     * @throws IllegalStateException si no se puede crear el cliente o la URI no
     *         está configurada.
     */
    public static MongoDatabase obtener() {
        if (cliente == null) {
            synchronized (ConexionBD.class) {
                if (cliente == null) {
                    String url = obtenerValor("db.url", null);
                    String nombreBase = obtenerValor("db.name", "sigh_gr02");

                    if (url == null || url.trim().isEmpty()) {
                        throw new IllegalStateException(
                                "Configure db.url en src/main/resources/db.properties");
                    }

                    LOG.log(Level.FINE, "Conectando a MongoDB: {0}", url);
                    cliente = MongoClients.create(url);
                }
            }
        }
        return cliente.getDatabase(obtenerValor("db.name", "sigh_gr02"));
    }

    /**
     * Cierra el cliente de MongoDB (útil al detener la aplicación).
     */
    public static void cerrar() {
        if (cliente != null) {
            cliente.close();
            cliente = null;
        }
    }

    private static String obtenerValor(String clave, String valorPorDefecto) {
        String variableEntorno = clave.toUpperCase().replace('.', '_');
        String valor = System.getenv(variableEntorno);
        if (valor != null && !valor.trim().isEmpty()) {
            return valor;
        }

        valor = System.getProperty(clave);
        if (valor != null && !valor.trim().isEmpty()) {
            return valor;
        }

        valor = CONFIG.getProperty(clave);
        return valor != null ? valor : valorPorDefecto;
    }
}
