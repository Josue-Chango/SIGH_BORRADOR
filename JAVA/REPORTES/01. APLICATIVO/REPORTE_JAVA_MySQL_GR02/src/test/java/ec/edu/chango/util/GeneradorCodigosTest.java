package ec.edu.chango.util;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Casos de prueba del algoritmo de códigos automáticos, según la tabla de
 * CAMBIOS_CODIGOS_AUTOMATICOS.md (sección 5).
 *
 * @author josue
 */
public class GeneradorCodigosTest {

    private static GeneradorCodigos.Comprobador enUso(String... codigos) {
        Set<String> usados = new HashSet<>();
        for (String codigo : codigos) {
            usados.add(codigo);
        }
        return usados::contains;
    }

    @Test void primerosTresCaracteres() {
        assertEquals("MED", GeneradorCodigos.desdeNombre("Medicina", 3, enUso()));
        assertEquals("VEN", GeneradorCodigos.desdeNombre("Ventas", 3, enUso()));
    }

    @Test void siguienteLetraDelNombre() {
        assertEquals("SIT", GeneradorCodigos.desdeNombre("Sistemas Operativos", 3, enUso("SIS")));
        assertEquals("SIE", GeneradorCodigos.desdeNombre("Sistemas de Salud", 3, enUso("SIS", "SIT")));
    }

    @Test void sinTildesNiEnes() {
        assertEquals("DIR", GeneradorCodigos.desdeNombre("DIRECCIÓN GENERAL", 3, enUso()));
        assertEquals("NIN", GeneradorCodigos.desdeNombre("Niños", 3, enUso()));
    }

    @Test void rellenoConX() {
        assertEquals("TIX", GeneradorCodigos.desdeNombre("TI", 3, enUso()));
    }

    @Test void nombreSinLetrasNoGeneraCodigo() {
        assertEquals("", GeneradorCodigos.desdeNombre("1234", 3, enUso()));
        assertEquals("", GeneradorCodigos.desdeNombre("", 3, enUso()));
        assertEquals("", GeneradorCodigos.desdeNombre(null, 3, enUso()));
    }

    @Test void todasLasCombinacionesOcupadas() {
        assertEquals("", GeneradorCodigos.desdeNombre("ABC", 3, enUso("ABC")));
    }

    @Test void ejemploAdministracionConAdmOcupado() {
        assertEquals("ADI", GeneradorCodigos.desdeNombre("ADMINISTRACIÓN", 3, enUso("ADM")));
    }

    @Test void unicidadEsResponsabilidadDelLlamador() {
        // El DAO decide el ámbito: aquí ANA está en uso y se avanza al
        // siguiente código del nombre (Analista → ANA ocupado → ANL).
        assertEquals("ANL", GeneradorCodigos.desdeNombre("Analista", 3, enUso("ANA")));
    }

    @Test void soloLetrasNormaliza() {
        assertEquals("NANDU", GeneradorCodigos.soloLetras("Ñandú 123"));
        assertEquals("DIRECCIONGENERAL", GeneradorCodigos.soloLetras("DIRECCIÓN GENERAL"));
        assertEquals("", GeneradorCodigos.soloLetras("---"));
    }

    @Test void argumentosInvalidos() {
        assertThrows(IllegalArgumentException.class,
                () -> GeneradorCodigos.desdeNombre("ABC", 0, enUso()));
        assertThrows(IllegalArgumentException.class,
                () -> GeneradorCodigos.desdeNombre("ABC", 3, null));
    }
}
