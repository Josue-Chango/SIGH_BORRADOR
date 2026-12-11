package ec.edu.chango.util;

/**
 * Excepción de integridad referencial de la migración a MongoDB.
 *
 * En MySQL la llave foránea PECAR_CARGO.PEDEP_CODIGO impedía eliminar un
 * departamento (o cambiar su código) cuando tenía cargos asociados. MongoDB no
 * impone llaves foráneas, así que el DAO verifica la colección PECAR_CARGO y
 * lanza esta excepción con el mismo mensaje que antes mostraba la aplicación.
 *
 * @author josue
 */
public class RestriccionIntegridadException extends RuntimeException {

    public RestriccionIntegridadException(String mensaje) {
        super(mensaje);
    }
}
