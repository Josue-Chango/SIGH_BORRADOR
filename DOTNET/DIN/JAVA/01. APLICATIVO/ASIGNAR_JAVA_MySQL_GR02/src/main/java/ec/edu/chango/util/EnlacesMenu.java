package ec.edu.chango.util;

import java.util.HashMap;
import java.util.Map;

/**
 * Catálogo de enlaces y secciones del menú dinámico.
 *
 * El diagrama de Seguridad guarda las opciones (XEOPC_OPCIO) con código,
 * sistema y descripción, pero sin URL; igual que en el proyecto .NET, donde
 * la vista _Layout asocia cada código de opción con la acción del
 * controlador correspondiente. Aquí cada código de opción se mapea a la ruta
 * del servlet o JSP de este aplicativo. Una opción sin entrada en el mapa se
 * dibuja deshabilitada (href="#").
 *
 * Además asocia cada opción a la SECCIÓN dentro de la pestaña de su sistema
 * (Administración de tablas básicas, Procesos, Reportes...), con el orden en
 * que deben aparecer, para dibujar la barra como la maqueta del Menú
 * Dinámico: pestañas ARCHIVO / PERSONAL / FINANZAS / SEGURIDAD / GESTIÓN
 * HOSPITALARIA / AYUDA con sus secciones desplegadas.
 *
 * Estructura de pestañas (XESIS_SISTE):
 *   A = Archivo   P = Personal   F = Finanzas
 *   S = Seguridad G = Gestión Hospitalaria   Y = Ayuda
 *
 * @author josue
 */
public final class EnlacesMenu {

    /** Mapa no modificable código de opción (XEOPC_CODIGO) -> ruta interna. */
    private static final Map<String, String> ENLACES = crearEnlaces();

    /** Mapa no modificable código de opción -> sección dentro de la pestaña. */
    private static final Map<String, String> SECCIONES = crearSecciones();

    private EnlacesMenu() {
    }

    private static Map<String, String> crearEnlaces() {
        Map<String, String> mapa = new HashMap<>();
        // Archivo
        mapa.put("001", "/ec/edu/chango/vista/index.jsp"); // Conectar
        mapa.put("010", null);                             // Importar datos
        mapa.put("011", null);                             // Exportar datos
        // El cierre de sesión está en el menú del nombre del usuario.
        // Personal
        mapa.put("005", "/CargoController");
        mapa.put("006", "/DepartamentoController");
        mapa.put("007", "/EmpleadoController");
        mapa.put("013", null);                             // Rol de pagos
        mapa.put("008", "/ReporteController");
        // Seguridad
        mapa.put("002", "/AsignarPerfilController");
        mapa.put("003", "/MenuDinamicoController");
        mapa.put("014", null);                             // Cambiar contraseña
        // Gestión Hospitalaria
        mapa.put("015", null);                             // Hospital
        mapa.put("016", null);                             // Especialidades
        mapa.put("017", null);                             // Médicos
        mapa.put("018", null);                             // Asignar citas
        mapa.put("004", null);                             // Historia clínica
        // Finanzas
        mapa.put("019", null);                             // Bancos
        mapa.put("020", null);                             // Plan de cuentas
        mapa.put("021", null);                             // Pacientes
        mapa.put("022", null);                             // Emitir factura
        // Ayuda
        mapa.put("023", null);                             // Ayuda en línea
        return mapa;
    }

    private static Map<String, String> crearSecciones() {
        Map<String, String> mapa = new HashMap<>();
        mapa.put("005", "Administración de tablas básicas");
        mapa.put("006", "Administración de tablas básicas");
        mapa.put("007", "Administración de tablas básicas");
        mapa.put("013", "Procesos");
        mapa.put("008", "Reportes");
        mapa.put("002", "Administración de tablas básicas");
        mapa.put("003", "Administración de tablas básicas");
        mapa.put("014", "Procesos");
        mapa.put("015", "Administración de tablas básicas");
        mapa.put("016", "Administración de tablas básicas");
        mapa.put("017", "Administración de tablas básicas");
        mapa.put("018", "Procesos");
        mapa.put("004", "Procesos");
        mapa.put("019", "Administración de tablas básicas");
        mapa.put("020", "Administración de tablas básicas");
        mapa.put("021", "Administración de tablas básicas");
        mapa.put("022", "Procesos");
        mapa.put("023", "Ayuda en línea");
        // Archivo: opciones sueltas sin sección (Conectar, Desconectar...).
        return mapa;
    }

    /**
     * Devuelve la ruta del aplicativo asociada a una opción de menú.
     *
     * @param codOpcion código XEOPC_CODIGO de la opción.
     * @return la ruta interna, o null si la opción no tiene módulo asociado.
     */
    public static String enlaceDe(String codOpcion) {
        return codOpcion == null ? null : ENLACES.get(codOpcion.trim());
    }

    /**
     * Devuelve la sección de la pestaña a la que pertenece la opción.
     *
     * @param codOpcion código XEOPC_CODIGO de la opción.
     * @return el nombre de la sección, o cadena vacía si va suelta.
     */
    public static String seccionDe(String codOpcion) {
        if (codOpcion == null) {
            return "";
        }
        String seccion = SECCIONES.get(codOpcion.trim());
        return seccion != null ? seccion : "";
    }

    /**
     * Orden de la sección dentro de la pestaña (menor aparece primero):
     * tablas básicas, procesos, reportes; las sueltas van primero.
     */
    public static int ordenSeccion(String seccion) {
        if (seccion == null || seccion.isEmpty()) {
            return 0;
        }
        switch (seccion) {
            case "Administración de tablas básicas": return 1;
            case "Procesos": return 2;
            case "Reportes": return 3;
            default: return 4;
        }
    }
}
