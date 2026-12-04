# Cambios de la sesión — Códigos automáticos y Reportes

**Proyecto:** `WebConMVCDotnet` (ASP.NET MVC 5 / .NET Framework 4.7.2) — SIGH GR02
**Base de datos:** `sigh_gr02` (SQL Server)
**Fecha:** 27/11/2026
**Nota:** los cambios de fotos de perfil están documentados aparte en
`CAMBIOS_FOTOS_PERFIL.md`; los de la regla general de códigos automáticos en
`CAMBIOS_CODIGOS_AUTOMATICOS.md`.

---

## 1. Código de persona automático (Mantenimiento de Empleados)

**Objetivo:** que el usuario nunca digite el código de persona. Para una ficha
nueva, el sistema consulta la base y muestra el siguiente código libre; el
campo se ve pero es de solo lectura.

### Archivos modificados

| Archivo | Cambio |
|---|---|
| `Models/EmpleadoRepository.cs` | Nuevo método `SiguienteCodigo()`: lee los códigos `P%` de `PEPER_PERSO` y devuelve el primer código `P` + 9 dígitos libre (rellena huecos; ej. si se eliminó `P000000003`, lo reutiliza). |
| `Controllers/EmpleadoController.cs` | `Index` (GET): en modo nueva ficha llama a `SugerirCodigoNuevo()`, que precarga el formulario con el código calculado. `Guardar` (POST): en modo nuevo **recalcula el código en el servidor** e ignora el valor que llegue del formulario (anti-manipulación). En edición el código se conserva. |
| `Views/Empleado/Index.cshtml` | El campo "Código de persona" quedó `readonly` siempre, con el valor asignado y el texto de ayuda: *"Código asignado automáticamente: es el siguiente código libre en la base de datos"* (o *"El código no se puede modificar"* en edición). |

---

## 2. Fichas individuales por combobox (página de Reportes)

**Objetivo:** en `/Reporte` ya no se escribe el código del empleado; se
selecciona de una lista desplegable cargada desde la base.

### Archivos modificados

| Archivo | Cambio |
|---|---|
| `Controllers/ReporteController.cs` | `Index` carga la lista de empleados (`EmpleadoRepository.Listar()`) en `ViewBag.Empleados`; si la base no responde muestra el aviso de conexión con lista vacía. Se inyectó también `EmpleadoRepository` y `using System.Collections.Generic`. |
| `Views/Reporte/Index.cshtml` | Se eliminó el párrafo *"Se abren en una pestaña nueva con el mismo diseño de los PDF del proyecto Java..."*. El campo de texto "Código del empleado" se reemplazó por un `<select>` con los empleados (`Apellidos, Nombres (Código)`), que envía `codigo` a `/Reporte/Ficha`. |

---

## 3. Reporte "Ficha del empleado": datos fuera del marco

**Problema:** en `/Reporte/Ficha` los datos generales (código, fecha, sexo,
estado civil, peso, tipo de sangre) se pintaban en una sola fila horizontal que
se salía del marco de la página.

**Causa:** el `<dl>` de los datos usaba la misma clase `rp-ficha` que el
contenedor flex de la foto, y `.rp-ficha { display: flex; }` convertía los
`dt`/`dd` en una fila.

### Archivos modificados

| Archivo | Cambio |
|---|---|
| `Views/Reporte/Ficha.cshtml` | El `<dl>` usa su propia clase `rp-ficha-datos`. |
| `Content/reportes.css` | Nuevos estilos: `.rp-ficha > div { flex: 1; min-width: 0; }` y `.rp-ficha-datos` (una pareja campo-valor por línea, como el PDF del proyecto Java). |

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
| `Models/GeneradorCodigos.cs` **(nuevo)** | Clase estática con el algoritmo: `SoloLetras()` (mayúsculas, sin acentos, `Ñ→N`, relleno con `X` si el nombre es corto) y `DesdeNombre()` (recorre combinaciones de posiciones en orden lexicográfico: primero las 3 primeras letras, luego corre la última letra). Incluido en `WebConMVCDotnet.csproj`. |
| `Models/DepartamentoRepository.cs` | Nuevo `GenerarCodigo(descripcion)`: aplica el algoritmo verificando existencia en toda la tabla. |
| `Models/CargoRepository.cs` | Nuevo `GenerarCodigo(departamento, descripcion)`: igual, pero la unicidad se verifica dentro del departamento seleccionado. |
| `Controllers/DepartamentoController.cs` | `Guardar` reescrito: en creación genera el código en el servidor (ignora el POST), valida descripción y reporta el código asignado en el mensaje de éxito; en edición conserva el código original. Nuevo `CodigoSugerido(descripcion)` (GET JSON) para la vista previa en vivo. |
| `Controllers/CargoController.cs` | Igual que Departamento, con el ámbito por departamento; también `CodigoSugerido(departamento, descripcion)`. |
| `Views/Departamento/Index.cshtml` | Campo Código `readonly` siempre; en nueva ficha muestra la vista previa con script JS (consulta `CodigoSugerido` con debounce de 250 ms y respaldo local si no hay conexión). Texto de ayuda actualizado. |
| `Views/Cargo/Index.cshtml` | Igual, y la vista previa se recalcula también al cambiar el departamento seleccionado. |

### Resultados verificados del algoritmo

| Entrada | Estado inicial | Código |
|---|---|---|
| Medicina / Ventas / Sistemas | sin duplicados | MED / VEN / SIS |
| Sistemas Operativos | `SIS` ocupado | SIT |
| Sistemas de Salud | `SIS`, `SIT` ocupados | SIE |
| ADMINISTRACIÓN | `ADM` ocupado | ADI |
| DIRECCIÓN GENERAL / Niños / TI | sin duplicados | DIR / NIN / TIX |

La especificación general (independiente del lenguaje, con pseudocódigo y
casos de prueba) está en `CAMBIOS_CODIGOS_AUTOMATICOS.md`.

---

## 5. Migración de los datos en SQL Server (scripts)

Los registros existentes tenían códigos numéricos (`001`, `002`...) y, tras
renombrar las descripciones de los departamentos, los códigos se recalcularon
en **dos fases**:

| Script | Fase | Contenido |
|---|---|---|
| `database/06_migrar_codigos_letras_sqlserver.sql` | Fase 1 (ejecutada) | `001 Medicina` → `MED`, `002 Departamento de Enfermeria` → `DEP`, `003` → `DEA`, `004` → `DER`, `005` → `DET`, `006` → `DEM`, `007` → `DEE`, más los códigos de referencia de los cargos. |
| `database/07_migrar_codigos_nombres_sqlserver.sql` | Fase 2 (listo para ejecutar) | Con los nombres definitivos ("Farmacia", "Enfermeria"...): `DEA→FAR`, `DEE→FAC`, `DEM→ADM`, `DEP→ENF`, `DER→LAB`, `DET→ADI`, `MED→MED`; y los cargos pasan de numéricos a letras por departamento (`FAR-QUI`, `ADM-JEF`, `ENF-ENE`, `MED-MEI`, ...). |

**Características de ambos scripts:** transaccionales (`XACT_ABORT` +
`TRY/CATCH` con rollback total), desactivan y reactivan la FK
`FK_PR_PEDEP_PECAR` con verificación de integridad, imprimen los resultados y
un control de duplicados (debe devolver 0 filas), y son de ejecución única.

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

## 6. Lista completa de archivos tocados en la sesión

| # | Archivo | Tipo |
|---|---|---|
| 1 | `Models/GeneradorCodigos.cs` | creado |
| 2 | `Models/EmpleadoRepository.cs` | modificado |
| 3 | `Models/DepartamentoRepository.cs` | modificado |
| 4 | `Models/CargoRepository.cs` | modificado |
| 5 | `Controllers/EmpleadoController.cs` | modificado |
| 6 | `Controllers/DepartamentoController.cs` | modificado |
| 7 | `Controllers/CargoController.cs` | modificado |
| 8 | `Controllers/ReporteController.cs` | modificado |
| 9 | `Views/Empleado/Index.cshtml` | modificado |
| 10 | `Views/Departamento/Index.cshtml` | modificado |
| 11 | `Views/Cargo/Index.cshtml` | modificado |
| 12 | `Views/Reporte/Index.cshtml` | modificado |
| 13 | `Views/Reporte/Ficha.cshtml` | modificado |
| 14 | `Content/reportes.css` | modificado |
| 15 | `WebConMVCDotnet.csproj` | modificado (incluye `GeneradorCodigos.cs`) |
| 16 | `database/06_migrar_codigos_letras_sqlserver.sql` | creado (ejecutado) |
| 17 | `database/07_migrar_codigos_nombres_sqlserver.sql` | creado |
| 18 | `CAMBIOS_CODIGOS_AUTOMATICOS.md` | creado (especificación general) |
| 19 | `CAMBIOS_SESION_CODIGOS_Y_REPORTES.md` | creado (este documento) |

*Excluido de este documento: los cambios de fotos de perfil (`EmpleadoController`:
firma binaria de imágenes, `DescribirFormato`, stream 0 bytes) — ver
`CAMBIOS_FOTOS_PERFIL.md`.*
