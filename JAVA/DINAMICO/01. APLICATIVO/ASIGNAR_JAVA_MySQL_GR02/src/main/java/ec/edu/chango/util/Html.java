package ec.edu.chango.util;

/**
 * Utilidades para mostrar texto de forma segura en las páginas JSP.
 *
 * @author josue
 */
public final class Html {

    private Html() {
    }

    /**
     * Escapa los caracteres especiales de HTML.
     *
     * @param valor texto a escapar.
     * @return texto seguro para insertar en el HTML.
     */
    public static String escape(Object valor) {
        if (valor == null) {
            return "";
        }
        return String.valueOf(valor)
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    /**
     * URL pública de la foto de una persona. Las fotos subidas por el
     * mantenimiento de Empleados viven fuera del aplicativo y las sirve
     * FotoController (la ruta guardada en la base ya es la URL relativa);
     * las demás imágenes de catálogo siguen en /resource.
     *
     * @param contexto contexto del aplicativo (request.getContextPath()).
     * @param foto valor de PEPER_FOTO.
     * @return URL lista para el atributo src, o cadena vacía.
     */
    public static String urlFoto(String contexto, String foto) {
        if (foto == null || foto.trim().isEmpty()) {
            return "";
        }
        String ruta = foto.trim();
        return ruta.startsWith("fotos_empleados/")
                ? contexto + "/" + ruta
                : contexto + "/resource/" + ruta;
    }
}
