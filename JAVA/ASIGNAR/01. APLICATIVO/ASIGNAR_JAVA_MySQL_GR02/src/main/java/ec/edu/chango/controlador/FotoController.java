package ec.edu.chango.controlador;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

/**
 * Sirve las fotos de perfil subidas en el mantenimiento de Empleados.
 * Los archivos viven en una carpeta externa al WAR (ver
 * EmpleadoController.carpetaFotosExternas), de modo que sobreviven a
 * los redeploys y no dependen de getRealPath, que Payara no resuelve
 * cuando la ruta de despliegue contiene espacios.
 *
 * La URL es la misma ruta relativa guardada en PEPER_FOTO:
 *   /fotos_empleados/{codigo}.jpg
 */
@WebServlet(name = "FotoController", urlPatterns = {"/fotos_empleados/*"})
public class FotoController extends HttpServlet {

    /** Nombres permitidos: evita recorrer carpetas con «..» o rutas raras. */
    private static final Pattern NOMBRE_PERMITIDO
            = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_.-]{0,99}");

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws IOException {
        HttpSession sesion = req.getSession(false);
        if (sesion == null || sesion.getAttribute("usuario") == null) {
            res.sendRedirect(req.getContextPath() + "/ec/edu/chango/vista/index.jsp");
            return;
        }
        String nombre = req.getPathInfo() == null ? "" : req.getPathInfo().substring(1);
        if (!NOMBRE_PERMITIDO.matcher(nombre).matches()) {
            res.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        Path archivo = EmpleadoController.carpetaFotosExternas().resolve(nombre).normalize();
        if (!archivo.getParent().equals(EmpleadoController.carpetaFotosExternas())
                || !Files.isRegularFile(archivo)) {
            res.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String nombreMinusculas = nombre.toLowerCase();
        if (nombreMinusculas.endsWith(".png")) {
            res.setContentType("image/png");
        } else {
            res.setContentType("image/jpeg");
        }
        res.setContentLengthLong(Files.size(archivo));
        // Revalida de vez en cuando: al reemplazar la foto cambia el archivo, no el nombre.
        res.setHeader("Cache-Control", "private, max-age=60");
        Files.copy(archivo, res.getOutputStream());
    }
}
