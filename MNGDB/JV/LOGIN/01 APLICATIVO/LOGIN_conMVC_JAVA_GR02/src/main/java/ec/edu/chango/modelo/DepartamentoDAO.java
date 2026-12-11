package ec.edu.chango.modelo;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;
import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Sorts.ascending;
import ec.edu.chango.util.ConexionBD;
import ec.edu.chango.util.RestriccionIntegridadException;
import java.util.ArrayList;
import java.util.List;
import org.bson.Document;

/**
 * Acceso a datos del CRUD de DEPARTAMENTO (migrado a MongoDB).
 *
 * Implementa las operaciones Create, Read, Update y Delete sobre la colección
 * PEDEP_DEPAR del diagrama de Personal:
 * listar (Read), buscarPorCodigo (Read), insertar (Create),
 * actualizar (Update) y eliminar (Delete).
 *
 * La integridad referencial que en MySQL imponía la llave foránea de
 * PECAR_CARGO se verifica aquí: MongoDB no impone llaves foráneas, así que el
 * DAO consulta la colección PECAR_CARGO antes de eliminar o cambiar el código
 * de un departamento con cargos asociados.
 *
 * @author josue
 */
public class DepartamentoDAO {

    private static final String COLECCION_DEPARTAMENTOS = "PEDEP_DEPAR";
    private static final String COLECCION_CARGOS = "PECAR_CARGO";

    /**
     * Lista todos los departamentos ordenados por código.
     *
     * @return lista de departamentos; vacía si no hay documentos.
     */
    public List<Departamento> listar() {
        List<Departamento> departamentos = new ArrayList<>();
        MongoDatabase base = ConexionBD.obtener();
        try (MongoCursor<Document> cursor = base.getCollection(COLECCION_DEPARTAMENTOS)
                .find()
                .sort(ascending("PEDEP_CODIGO"))
                .iterator()) {
            while (cursor.hasNext()) {
                departamentos.add(mapear(cursor.next()));
            }
        }
        return departamentos;
    }

    /**
     * Busca un departamento por su código (clave primaria en el índice único
     * PK_PEDEP_CODIGO).
     *
     * @param codigo código del departamento (PEDEP_CODIGO).
     * @return el departamento encontrado, o null si no existe.
     */
    public Departamento buscarPorCodigo(String codigo) {
        Document documento = ConexionBD.obtener()
                .getCollection(COLECCION_DEPARTAMENTOS)
                .find(eq("PEDEP_CODIGO", codigo))
                .first();
        return documento != null ? mapear(documento) : null;
    }

    /**
     * Indica si ya existe un departamento con el código indicado.
     *
     * @param codigo código del departamento (PEDEP_CODIGO).
     * @return true si el código ya está registrado.
     */
    public boolean existe(String codigo) {
        return ConexionBD.obtener()
                .getCollection(COLECCION_DEPARTAMENTOS)
                .countDocuments(eq("PEDEP_CODIGO", codigo)) > 0;
    }

    /**
     * Inserta un departamento nuevo.
     *
     * @param departamento departamento con código y descripción.
     * @return true si se insertó el documento.
     */
    public boolean insertar(Departamento departamento) {
        MongoCollection<Document> coleccion = ConexionBD.obtener()
                .getCollection(COLECCION_DEPARTAMENTOS);
        return coleccion.insertOne(aDocumento(departamento))
                .getInsertedId() != null;
    }

    /**
     * Actualiza un departamento identificado por su código original.
     *
     * Permite cambiar el código (clave primaria) siempre que no tenga cargos
     * asociados: MongoDB no impone la referencia, así que el DAO la verifica
     * contra PECAR_CARGO y lanza RestriccionIntegridadException.
     *
     * @param codigoOriginal código actual del departamento a modificar.
     * @param departamento   datos nuevos (código y descripción).
     * @return true si se actualizó el documento.
     */
    public boolean actualizar(String codigoOriginal, Departamento departamento) {
        MongoDatabase base = ConexionBD.obtener();

        if (!codigoOriginal.equals(departamento.getCodigoDepart())
                && tieneCargos(base, codigoOriginal)) {
            throw new RestriccionIntegridadException(
                    "No se puede cambiar el código del departamento, porque tiene "
                    + "cargos asociados (colección PECAR_CARGO).");
        }

        return base.getCollection(COLECCION_DEPARTAMENTOS)
                .updateOne(eq("PEDEP_CODIGO", codigoOriginal),
                        new Document("$set", aDocumento(departamento)))
                .getModifiedCount() > 0;
    }

    /**
     * Elimina un departamento por su código.
     *
     * @param codigo código del departamento (PEDEP_CODIGO).
     * @return true si se eliminó el documento.
     * @throws RestriccionIntegridadException si el departamento tiene cargos
     *         asociados (colección PECAR_CARGO), equivalente a la llave foránea
     *         de MySQL.
     */
    public boolean eliminar(String codigo) {
        MongoDatabase base = ConexionBD.obtener();

        if (tieneCargos(base, codigo)) {
            throw new RestriccionIntegridadException(
                    "No se puede eliminar el departamento, porque tiene cargos "
                    + "asociados (colección PECAR_CARGO).");
        }

        return base.getCollection(COLECCION_DEPARTAMENTOS)
                .deleteOne(eq("PEDEP_CODIGO", codigo))
                .getDeletedCount() > 0;
    }

    private boolean tieneCargos(MongoDatabase base, String codigoDepartamento) {
        return base.getCollection(COLECCION_CARGOS)
                .countDocuments(eq("PEDEP_CODIGO", codigoDepartamento)) > 0;
    }

    private Document aDocumento(Departamento departamento) {
        Document documento = new Document();
        documento.append("PEDEP_CODIGO", departamento.getCodigoDepart());
        documento.append("PEDEP_DESCRI", departamento.getDescriDeparta());
        return documento;
    }

    private Departamento mapear(Document documento) {
        Departamento departamento = new Departamento();
        departamento.setCodigoDepart(documento.getString("PEDEP_CODIGO"));
        departamento.setDescriDeparta(documento.getString("PEDEP_DESCRI"));
        return departamento;
    }
}
