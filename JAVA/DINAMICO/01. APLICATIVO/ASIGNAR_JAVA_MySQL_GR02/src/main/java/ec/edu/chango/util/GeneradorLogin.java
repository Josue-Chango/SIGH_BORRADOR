package ec.edu.chango.util;

/**
 * Generación del USUARIO de acceso por defecto de una cuenta.
 *
 * Regla: la primera letra de cada una de las primeras dos palabras de los
 * nombres + el primer apellido completo, en minúsculas y sin tildes
 * (Ñ → N). Ejemplos:
 *
 *   «Adonny Mateo» / «Calero Arguello»  -> amcalero
 *   «Josue» / «Chango»                  -> jchango
 *   «Maria Jose» / «Chango»             -> mjchango
 *
 * Si el usuario ya existe se agrega un contador: amcalero2, amcalero3...
 * (el contador lo aplica CuentaDAO al buscar el primer usuario libre).
 *
 * @author josue
 */
public final class GeneradorLogin {

    private GeneradorLogin() {
    }

    /**
     * Arma la base del usuario de acceso.
     *
     * @param nombres   nombres de la persona (PEPER_NOMBRE).
     * @param apellidos apellidos de la persona (PEPER_APELLI).
     * @return la base en minúsculas; cadena vacía si no se puede generar.
     */
    public static String base(String nombres, String apellidos) {
        StringBuilder base = new StringBuilder();

        // Primera letra de las primeras dos palabras de los nombres.
        String[] palabrasNombre = palabras(nombres);
        for (int i = 0; i < palabrasNombre.length && i < 2; i++) {
            String letras = GeneradorCodigos.soloLetras(palabrasNombre[i]).toLowerCase();
            if (!letras.isEmpty()) {
                base.append(letras.charAt(0));
            }
        }

        // Primer apellido completo.
        String[] palabrasApellido = palabras(apellidos);
        if (palabrasApellido.length > 0) {
            String letras = GeneradorCodigos.soloLetras(palabrasApellido[0]).toLowerCase();
            base.append(letras);
        }

        // Si por nombres solos no hay letras, se rellena con 'x'.
        while (base.length() < 2) {
            base.append('x');
        }
        return base.toString();
    }

    /** Separa un texto en palabras (por espacios). */
    private static String[] palabras(String texto) {
        return texto == null || texto.isBlank()
                ? new String[0]
                : texto.trim().split("\\s+");
    }
}
