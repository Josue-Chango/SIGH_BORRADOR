package ec.edu.chango.util;

/**
 * Generación automática de códigos cortos a partir del nombre.
 *
 * Regla del módulo: el código son las primeras letras del nombre
 * (por ejemplo, "VENTAS" → VEN). Si el código ya existe, se avanza
 * a la siguiente letra que le sigue en el nombre ("SISTEMAS" → SIS,
 * si existe → SIT, si existe → SIE...) hasta encontrar uno libre.
 * Así nunca hay duplicados y el código siempre «se parece» al nombre.
 *
 * El código definitivo lo calcula el SERVIDOR al guardar; en el
 * formulario el campo se muestra de solo lectura (se puede ver, no
 * se puede digitar).
 *
 * Especificación completa (independiente del lenguaje) en
 * CAMBIOS_CODIGOS_AUTOMATICOS.md del proyecto .NET GR02.
 *
 * @author josue
 */
public final class GeneradorCodigos {

    private GeneradorCodigos() {
    }

    /**
     * Devuelve el primer código libre de la longitud indicada formado
     * con letras del nombre. El orden de prueba es:
     * <pre>
     *   (0,1,2) → las primeras letras del nombre,
     *   (0,1,3), (0,1,4) ... → primera y segunda letra + la siguiente
     *   letra que le sigue, luego (0,2,3)... y así sucesivamente.
     * </pre>
     * Devuelve cadena vacía si el nombre no tiene letras o si ya
     * existen todas las combinaciones posibles.
     *
     * @param nombre  nombre o descripción de la entidad.
     * @param longitud tamaño del código (3 en Departamentos y Cargos).
     * @param existe  consulta que indica si un código ya está en uso.
     * @return el primer código libre, o cadena vacía si no se puede generar.
     * @throws SQLException si la consulta de unicidad falla.
     */
    public static String desdeNombre(String nombre, int longitud, Comprobador existe) {
        if (longitud < 1) {
            throw new IllegalArgumentException("longitud");
        }
        if (existe == null) {
            throw new IllegalArgumentException("existe");
        }

        String letras = soloLetras(nombre);
        if (letras.isEmpty()) {
            return "";
        }
        // Nombres más cortos que el código se rellenan con X (ej.: "TI" → TIX).
        StringBuilder ajustado = new StringBuilder(letras);
        while (ajustado.length() < longitud) {
            ajustado.append('X');
        }
        letras = ajustado.toString();

        return primeraCombinacionLibre(letras, longitud, existe);
    }

    /** Interfaz funcional para la consulta de unicidad (existe el código). */
    @FunctionalInterface
    public interface Comprobador {
        boolean existe(String codigo);
    }

    /**
     * Recorre las combinaciones de letras en orden lexicográfico de
     * índices crecientes: la primera combinación son las primeras
     * letras del nombre y las siguientes van «corriendo» la última
     * letra hacia adelante (la siguiente letra que le sigue).
     */
    private static String primeraCombinacionLibre(String letras, int longitud, Comprobador existe) {
        if (letras.length() < longitud) {
            return "";
        }

        int[] indices = new int[longitud];
        for (int i = 0; i < longitud; i++) {
            indices[i] = i;
        }

        while (true) {
            StringBuilder candidato = new StringBuilder(longitud);
            for (int i = 0; i < longitud; i++) {
                candidato.append(letras.charAt(indices[i]));
            }
            String codigo = candidato.toString();
            if (!existe.existe(codigo)) {
                return codigo;
            }

            // Siguiente combinación de índices crecientes: (0,1,2) →
            // (0,1,3) → ... → (0,2,3) → ... hasta agotar.
            int posicion = longitud - 1;
            while (posicion >= 0
                    && indices[posicion] == letras.length() - longitud + posicion) {
                posicion--;
            }
            if (posicion < 0) {
                return ""; // Ya no quedan combinaciones por probar.
            }
            indices[posicion]++;
            for (int i = posicion + 1; i < longitud; i++) {
                indices[i] = indices[i - 1] + 1;
            }
        }
    }

    /**
     * Deja solo letras A-Z en mayúsculas: quita acentos y eñes
     * (Á→A, Ñ→N, Ü→U...) y descarta números, espacios y símbolos.
     */
    public static String soloLetras(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return "";
        }
        String formaDescompuesta = java.text.Normalizer.normalize(
                nombre.trim().toUpperCase(java.util.Locale.ROOT), java.text.Normalizer.Form.NFD);
        StringBuilder letras = new StringBuilder(formaDescompuesta.length());
        for (int i = 0; i < formaDescompuesta.length(); i++) {
            char caracter = formaDescompuesta.charAt(i);
            if (caracter >= 'A' && caracter <= 'Z') {
                letras.append(caracter);
            }
            // Las letras con tilde se descomponen en «letra base + marca»;
            // la letra base ya es A-Z y la marca se descarta. La Ñ llega
            // como N + marca en la descomposición NFD, así que también
            // queda convertida en N.
        }
        return letras.toString();
    }
}
