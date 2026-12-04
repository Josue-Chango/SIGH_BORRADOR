# Cambios de la sesión — Códigos automáticos y Reportes (JAVA)

**Proyecto:** `LOGIN_conMVC_JAVA_GR02` (Jakarta EE 10 / Payara 6, Maven WAR) — SIGH GR02
**Base de datos:** `sigh_gr02` (MySQL)
**Fecha:** 27/11/2026
**Nota:** port del documento .NET `CAMBIOS_SESION_CODIGOS_Y_REPORTES.md` a este
aplicativo Java; los cambios de fotos de perfil están descritos en el historial
de sesión anterior (carpeta externa `SIGH_GR02\fotos_empleados` + `FotoController`).

---

## 1. Código de persona automático (Mantenimiento de Empleados)

**Objetivo:** que el usuario nunca digite el código de persona. Para una ficha
nueva, el sistema consulta la base y muestra el siguiente código libre; el
campo se ve pero es de solo lectura.

### Archivos modificados

| Archivo | Cambio |
|---|---|
| `modelo/EmpleadoDAO.java` | Nuevo método `siguienteCodigo()`: lee los códigos `P%` de `peper_perso` y devuelve el primer código `P` + 9 dígitos libre (rellena huecos; ej. si se eliminó `P000000003`, lo reutiliza). |
| `controlador/EmpleadoController.java` | `doGet`: en modo ficha nueva calcula `siguienteCodigo()` y lo pasa a la vista como `codigoSugerido`. `doPost`: en modo nuevo **recalcula el código en el servidor** e ignora el valor que llegue del formulario (anti-manipulación). En edición el código se conserva. `validar()` reporta si la tabla ya no tiene códigos libres. |
| `vista/empleado.jsp` | El campo "Código de persona" quedó `readonly` siempre, con el valor asignado y el texto de ayuda: *"Código asignado automáticamente: es el siguiente código libre en la base de datos"* (o *"El código no se puede modificar"* en edición). |

---

## 2. Módulo Reportes (PDF) con ficha individual por combobox

**Objetivo:** los accesos a los reportes ya no viven sueltos en la página de
bienvenida: son un **módulo propio** «Reportes (PDF)» del menú, con página
propia al estilo de los demás módulos.

### Archivos creados / modificados

| Archivo | Cambio |
|---|---|
| `vista/reportes.jsp` **(nuevo)** | Página del módulo: encabezado «SUBSISTEMA DE PERSONAL / Reportes / Salidas PDF de los módulos · SIGH», botones «Reporte de departamentos / cargos / empleados» y apartado **«Fichas individuales»** con un `<select>` de empleados (`Apellidos, Nombres (Código)`) que envía `codigo` a `/ReporteController?r=ficha` y abre el PDF en otra pestaña. Si la base no responde muestra el aviso y enlaza al Mantenimiento de Empleados (donde cada fila conserva su botón «Ficha PDF»). Incluye «← Volver al inicio». |
| `controlador/FiltroAutenticacion.java` | Se añadió `/ec/edu/chango/vista/reportes.jsp` a las páginas protegidas. |
| `vista/bienvenida.jsp` | Se retiraron los apartados inline «Reportes PDF» y «Ficha individual del empleado»; el menú de módulos ahora muestra el enlace **«Reportes (PDF)»**. |

---

## 3. Ficha: datos generales

En este aplicativo la ficha individual **es un PDF generado con JasperReports**
(`empleado_ficha.jrxml`), no una página HTML. El problema del proyecto .NET
(la fila de datos generales que se salía del marco con `.rp-ficha { display:flex }`)
no aplica aquí: el PDF ya muestra una pareja campo-valor por línea y las filas
se adaptan a los textos largos (ver `LEEME_REPORTES.txt`, «DISEÑO INSTITUCIONAL»).
No se requieron cambios.

---

## 4. Códigos automáticos de Departamentos y Cargos (3 letras)

**Objetivo:** los códigos de `PEDEP_DEPAR` y `PECAR_CARGO` se generan a partir
del nombre: las **3 primeras letras**; si el código ya existe, se toma la
**siguiente letra que le sigue** en el nombre hasta que quede único
(`SISTEMAS` → `SIS` → `SIT` → `SIE`...). En los cargos la unicidad es
**dentro del departamento** (clave compuesta). El usuario ve el código que se
asignará, pero no puede digitarlo.

### Archivos creados / modificados

| Archivo | Cambio |
|---|---|
| `util/GeneradorCodigos.java` **(nuevo)** | Port de `GeneradorCodigos.cs`: `soloLetras()` (mayúsculas, sin acentos, `Ñ→N`, relleno con `X` si el nombre es corto) y `desdeNombre()` (recorre combinaciones de posiciones en orden lexicográfico: primero las 3 primeras letras, luego corre la última letra). |
| `modelo/DepartamentoDAO.java` | Nuevo `generarCodigo(descripcion)`: aplica el algoritmo verificando existencia en toda la tabla. |
| `modelo/CargoDAO.java` | Nuevo `generarCodigo(departamento, descripcion)`: igual, pero la unicidad se verifica dentro del departamento seleccionado. |
| `controlador/DepartamentoController.java` | `guardar` reescrito: en creación genera el código en el servidor (ignora el POST), valida descripción y reporta el código asignado en el mensaje de éxito; en edición conserva el código original. Nueva acción GET `?accion=codigoSugerido` (JSON) para la vista previa en vivo; si la base no responde devuelve las primeras letras sin verificar. |
| `controlador/CargoController.java` | Igual que Departamento, con el ámbito por departamento; también `?accion=codigoSugerido&departamento=X&descripcion=Y`. |
| `vista/departamento.jsp` | Campo Código `readonly` siempre; en nueva ficha muestra la vista previa con script JS (consulta `codigoSugerido` con debounce de 250 ms y respaldo local si no hay conexión). Texto de ayuda actualizado. |
| `vista/cargo.jsp` | Igual, y la vista previa se recalcula también al cambiar el departamento seleccionado. |
| `test/.../GeneradorCodigosTest.java` **(nuevo)** | 10 pruebas con los casos de la especificación (MED/VEN/SIT/SIE/DIR/NIN/TIX, nombre sin letras, combinaciones agotadas, `ADM`→`ADI`, ámbito del llamador). |
| `test/.../CargoControllerTest.java` | Adaptadas a la nueva política: el código del formulario se ignora y, si un código está ocupado, el servidor genera el siguiente libre (casos 10 y 11 de la especificación). `FakeCargos` incluye un generador simulado determinista. |

### Resultados verificados (pruebas de unidad y en la base real)

| Entrada | Estado inicial | Código |
|---|---|---|
| Medicina / Ventas / Sistemas | sin duplicados | MED / VEN / SIS |
| Sistemas Operativos | `SIS` ocupado | SIT |
| Sistemas de Salud | `SIS`, `SIT` ocupados | SIE |
| ADMINISTRACIÓN | `ADM` ocupado | ADI |
| DIRECCIÓN GENERAL / Niños / TI | sin duplicados | DIR / NIN / TIX |

La especificación general (independiente del lenguaje, con pseudocódigo y
casos de prueba) está en
`DOTNET\REPORTES\01. APLICATIVO\REPORTES_DOTNET_SQL_GR02\CAMBIOS_CODIGOS_AUTOMATICOS.md`.

---

## 5. Migración de los datos en MySQL (scripts)

Los registros existentes tienen códigos numéricos (`001`, `002`...) y, tras
renombrar las descripciones de los departamentos, los códigos se recalcularán
en **dos fases**. Los scripts están en `CRUD_conMVC_JAVA_GR02/database/`
(copias en la carpeta `01. APLICATIVO`):

| Script | Fase | Contenido |
|---|---|---|
| `database/06_migrar_codigos_letras_mysql.sql` | Fase 1 | `001 Medicina` → `MED`, `002 Departamento de Enfermeria` → `DEP`, `003` → `DEA`, `004` → `DER`, `005` → `DET`, `006` → `DEM`, `007` → `DEE`, más los códigos de referencia de los cargos (en MySQL también los de Facturacion: `DEE-JEF/FAC/CAJ`; no existe `Secretaria`). |
| `database/07_migrar_codigos_nombres_mysql.sql` | Fase 2 | Renombra las descripciones a los nombres definitivos ("Farmacia", "Enfermeria"...) y recalcula: `DEA→FAR`, `DEE→FAC`, `DEM→ADM`, `DEP→ENF`, `DER→LAB`, `DET→ADI`, `MED→MED`; y los cargos pasan a letras por departamento (`FAR-QUI`, `ADM-JEF`, `ENF-ENE`, `MED-MEI`, `FAC-CAJ`, ...). |

**Características de ambos scripts (adaptación de XACT_ABORT/TRY-CATCH a MySQL):**
transaccionales vía procedimiento temporal con `DECLARE EXIT HANDLER FOR
SQLEXCEPTION → ROLLBACK + RESIGNAL` (rollback total), mapa de conversión en
tablas temporales, `SET FOREIGN_KEY_CHECKS = 0/1` alrededor del movimiento de
claves (equivalente a `NOCHECK/WITH CHECK`), verificación de integridad
(cargos sin departamento = 0 filas), control de duplicados (0 filas) e
impresión de los resultados. Son de **ejecución única**: si los códigos viejos
(`001`...) ya no existen, los UPDATE no afectan filas.

**Estado de ejecución:** la fase 1 se ejecutó desde el aplicativo y la fase 2
(`07_migrar_codigos_nombres_mysql.sql`) se ejecutó el 27/11/2026. La base
`sigu_gr02`/`sigh_gr02` de MySQL quedó en el estado final de la tabla
siguiente (verificado: duplicados 0, integridad 0).

**Estado final esperado de departamentos tras la fase 2:**

| Código | Departamento |
|---|---|
| ADM | Admision |
| ADI | Administracion |
| ENF | Enfermeria |
| FAC | Facturacion |
| FAR | Farmacia |
| LAB | Laboratorio |
| MED | Medicina |

---

## 6. Lista completa de archivos tocados en la sesión (Java)

| # | Archivo | Tipo |
|---|---|---|
| 1 | `src/main/java/ec/edu/chango/util/GeneradorCodigos.java` | creado |
| 2 | `src/main/java/ec/edu/chango/modelo/EmpleadoDAO.java` | modificado (`siguienteCodigo`) |
| 3 | `src/main/java/ec/edu/chango/modelo/DepartamentoDAO.java` | modificado (`generarCodigo`) |
| 4 | `src/main/java/ec/edu/chango/modelo/CargoDAO.java` | modificado (`generarCodigo`) |
| 5 | `src/main/java/ec/edu/chango/controlador/EmpleadoController.java` | modificado |
| 6 | `src/main/java/ec/edu/chango/controlador/DepartamentoController.java` | modificado |
| 7 | `src/main/java/ec/edu/chango/controlador/CargoController.java` | modificado |
| 8 | `src/main/java/ec/edu/chango/vista/empleado.jsp` | modificado |
| 9 | `src/main/java/ec/edu/chango/vista/departamento.jsp` | modificado |
| 10 | `src/main/java/ec/edu/chango/vista/cargo.jsp` | modificado |
| 11 | `src/main/java/ec/edu/chango/vista/reportes.jsp` | creado (módulo Reportes) |
| 12 | `src/main/java/ec/edu/chango/vista/bienvenida.jsp` | modificado (enlace al módulo) |
| 13 | `src/main/java/ec/edu/chango/controlador/FiltroAutenticacion.java` | modificado (protege reportes.jsp) |
| 14 | `src/test/java/ec/edu/chango/util/GeneradorCodigosTest.java` | creado (10 pruebas) |
| 15 | `src/test/java/ec/edu/chango/controlador/CargoControllerTest.java` | modificado (nueva política) |
| 16 | `database/06_migrar_codigos_letras_mysql.sql` | creado |
| 17 | `database/07_migrar_codigos_nombres_mysql.sql` | creado y ejecutado |
| 18 | `CAMBIOS_SESION_CODIGOS_Y_REPORTES_JAVA.md` | creado (este documento) |

*Verificación: `mvn package` — 57 pruebas sin fallos (47 anteriores + 10 nuevas),
con la aplicación desplegada en Payara y las funciones probadas en vivo:
vista previa JSON (`Medicina→MED`, `DIRECCIÓN GENERAL→DIR`), código sugerido
`P000000004` readonly en la ficha nueva, creación de departamento y cargo
ignorando códigos manipulados del formulario (`TEC`, `TEC-ANA`) y combobox de
ficha individual en la bienvenida.*
