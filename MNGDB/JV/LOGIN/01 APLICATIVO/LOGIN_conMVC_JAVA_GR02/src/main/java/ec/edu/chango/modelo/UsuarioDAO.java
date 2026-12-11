package ec.edu.chango.modelo;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Sorts;
import ec.edu.chango.util.ConexionBD;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import org.bson.Document;
import org.bson.conversions.Bson;

/**
 * Acceso a datos del módulo de Seguridad (migrado a MongoDB).
 *
 * Implementa el inicio de sesión contra las colecciones del diagrama:
 * XEUSU_USUAR (USUARIO), PEPER_PERSO (PERSONA), XEEST_ESTAD (ESTADO),
 * XEUSU_LOGIN (LOGIN), XEUXP_USUPE (USUPER) y XEPER_PERFI (PERFIL).
 *
 * El JOIN del SQL se traduce en un pipeline de agregación con $lookup y
 * $unwind. Se puede ingresar con el usuario de acceso (Ej.: jchango,
 * generado con la inicial del nombre + el primer apellido) o con el código
 * de persona clásico (Ej.: P000000001), igual que en la versión MySQL.
 *
 * @author josue
 */
public class UsuarioDAO {

    private static final String COLECCION_USUARIOS = "XEUSU_USUAR";
    private static final String COLECCION_PERSONAS = "PEPER_PERSO";
    private static final String COLECCION_PERFILES = "XEPER_PERFI";
    private static final String COLECCION_USUPE = "XEUXP_USUPE";
    private static final String COLECCION_ESTADOS = "XEEST_ESTAD";
    private static final String COLECCION_LOGIN = "XEUSU_LOGIN";

    /**
     * Autentica un usuario por su usuario de acceso (Ej.: jchango) o por el
     * código de persona (Ej.: P000000001), con su contraseña.
     *
     * @param identificacion usuario de acceso o código de persona.
     * @param password       contraseña almacenada en XEUSU_USUAR.
     * @return el usuario autenticado con su persona y perfiles, o null si las
     *         credenciales no coinciden.
     */
    public Usuario autenticar(String identificacion, String password) {
        String identificacionLimpia = identificacion != null ? identificacion.trim() : "";
        if (identificacionLimpia.isEmpty() || password == null || password.isEmpty()) {
            return null;
        }

        MongoDatabase base = ConexionBD.obtener();
        Document registro = buscarUsuario(base, identificacionLimpia, password);
        if (registro == null) {
            return null;
        }

        Usuario usuario = mapearUsuario(registro);
        usuario.setPerfiles(listarPerfiles(base, password));
        return usuario;
    }

    /**
     * Pipeline de agregación equivalente a la consulta SQL:
     *
     * <pre>
     * SELECT u.*, p.*, l.XEUSU_LOGIN, e.XEEST_DESCRI
     * FROM XEUSU_USUAR u
     * INNER JOIN PEPER_PERSO p ON p.PEPER_CODIGO = u.PEPER_CODIGO
     * LEFT JOIN XEUSU_LOGIN l  ON l.XEUSU_PASWD  = u.XEUSU_PASWD
     * LEFT JOIN XEEST_ESTAD e  ON e.XEEST_CODIGO = u.XEEST_CODIGO
     * WHERE (l.XEUSU_LOGIN = ? OR u.PEPER_CODIGO = ?)
     *   AND u.XEUSU_PASWD = ?
     * </pre>
     */
    private Document buscarUsuario(MongoDatabase base, String identificacion, String password) {
        MongoCollection<Document> usuarios = base.getCollection(COLECCION_USUARIOS);

        Bson porIdentificacion = Filters.or(
                Filters.eq("login._id", identificacion),
                Filters.eq("persona._id", identificacion));

        List<Bson> pipeline = Arrays.asList(
                // 1) $match: filtra por la contraseña (u.XEUSU_PASWD = ?)
                Agregacion.$match(Filters.eq("_id", password)),
                // 2) $lookup: JOIN entre XEUSU_USUAR y PEPER_PERSO
                Agregacion.$lookup(COLECCION_PERSONAS, "PEPER_CODIGO", "_id", "persona"),
                // 3) $unwind: convierte la persona en un objeto único (INNER JOIN)
                Agregacion.$unwind("persona"),
                // 4) $lookup: LEFT JOIN con XEUSU_LOGIN (usuario de acceso, Ej.: jchango)
                Agregacion.$lookup(COLECCION_LOGIN, "_id", "XEUSU_PASWD", "login"),
                Agregacion.$unwindPreservandoVacios("login"),
                // 5) $match: (l.XEUSU_LOGIN = ? OR u.PEPER_CODIGO = ?)
                Agregacion.$match(porIdentificacion),
                // 6) $lookup: LEFT JOIN con XEEST_ESTAD (descripción del estado)
                Agregacion.$lookup(COLECCION_ESTADOS, "XEEST_CODIGO", "_id", "estado"),
                Agregacion.$unwindPreservandoVacios("estado"),
                // 7) LIMIT 1
                Agregacion.$limit(1));

        return usuarios.aggregate(pipeline).first();
    }

    /**
     * Pipeline equivalente a:
     *
     * <pre>
     * SELECT pf.* FROM XEUXP_USUPE up
     * INNER JOIN XEPER_PERFI pf ON pf.XEPER_CODIGO = up.XEPER_CODIGO
     * WHERE up.XEUSU_PASWD = ? AND (up.XEUXP_FECRET IS NULL OR up.XEUXP_FECRET >= CURDATE())
     * ORDER BY pf.XEPER_DESCRI
     * </pre>
     */
    private List<Perfil> listarPerfiles(MongoDatabase base, String password) {
        List<Perfil> perfiles = new ArrayList<>();
        MongoCollection<Document> usupe = base.getCollection(COLECCION_USUPE);

        Date hoy = hoySinHora();
        Bson vigentes = Filters.or(
                Filters.eq("XEUXP_FECRET", null),
                Filters.gte("XEUXP_FECRET", hoy));

        List<Bson> pipeline = Arrays.asList(
                Agregacion.$match(Filters.and(
                        Filters.eq("XEUSU_PASWD", password),
                        vigentes)),
                Agregacion.$lookup(COLECCION_PERFILES, "XEPER_CODIGO", "_id", "perfil"),
                Agregacion.$unwind("perfil"),
                Agregacion.$sort(Sorts.ascending("perfil.XEPER_DESCRI")));

        for (Document fila : usupe.aggregate(pipeline)) {
            Document perfilDoc = fila.get("perfil", Document.class);
            Perfil perfil = new Perfil();
            perfil.setCodPerfil(perfilDoc.getString("_id"));
            perfil.setDescPerfil(perfilDoc.getString("XEPER_DESCRI"));
            perfil.setObservacionesPerfil(perfilDoc.getString("XEPER_OBSER"));
            perfiles.add(perfil);
        }
        return perfiles;
    }

    private Usuario mapearUsuario(Document fila) {
        Document personaDoc = fila.get("persona", Document.class);
        Document estadoDoc = fila.get("estado", Document.class);

        Persona persona = new Persona();
        persona.setCodigoPersona(personaDoc.getString("_id"));
        persona.setApellidosPersona(personaDoc.getString("PEPER_APELLI"));
        persona.setNombresPersona(personaDoc.getString("PEPER_NOMBRE"));
        persona.setFecNacimiento(personaDoc.getDate("PEPER_FECNAC"));
        persona.setCedula(personaDoc.getString("PEPER_CEDULA"));
        persona.setPasaporte(personaDoc.getString("PEPER_PASAPO"));
        persona.setEmail(personaDoc.getString("PEPER_EMAIL"));
        persona.setCargasFam(personaDoc.getInteger("PEPER_CARFAM", 0));
        persona.setFoto(personaDoc.getString("PEPER_FOTO"));
        persona.setDiscapacidad(personaDoc.getString("PEPER_DISC"));

        Usuario usuario = new Usuario();
        usuario.setPassword(fila.getString("_id"));
        usuario.setCodEstado(fila.getString("XEEST_CODIGO"));
        usuario.setDescEstado(estadoDoc != null ? estadoDoc.getString("XEEST_DESCRI") : null);
        usuario.setFechaCrea(fila.getDate("XEUSU_FECCRE"));
        usuario.setFechaModi(fila.getDate("XEUSU_FECMOD"));
        usuario.setPiefirma(fila.getString("XEUSU_PIEFIR"));
        usuario.setPersona(persona);
        return usuario;
    }

    private Date hoySinHora() {
        Calendar calendario = Calendar.getInstance();
        calendario.set(Calendar.HOUR_OF_DAY, 0);
        calendario.set(Calendar.MINUTE, 0);
        calendario.set(Calendar.SECOND, 0);
        calendario.set(Calendar.MILLISECOND, 0);
        return calendario.getTime();
    }

    /** Utilidades mínimas para construir las etapas del pipeline. */
    private static final class Agregacion {

        private static Bson $match(Bson filtro) {
            return new Document("$match", filtro);
        }

        private static Bson $lookup(String coleccion, String localField, String foreignField, String as) {
            return new Document("$lookup", new Document("from", coleccion)
                    .append("localField", localField)
                    .append("foreignField", foreignField)
                    .append("as", as));
        }

        private static Bson $unwind(String campo) {
            return new Document("$unwind", "$" + campo);
        }

        private static Bson $unwindPreservandoVacios(String campo) {
            return new Document("$unwind", new Document("path", "$" + campo)
                    .append("preserveNullAndEmptyArrays", true));
        }

        private static Bson $limit(int cantidad) {
            return new Document("$limit", cantidad);
        }

        private static Bson $sort(Bson orden) {
            return new Document("$sort", orden);
        }

        private Agregacion() {
        }
    }
}
