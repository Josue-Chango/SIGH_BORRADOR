# LEEME — Módulo Menú Dinámico (Java + MySQL)

Port del proyecto **P2.3. Menú Dinámico (.NET / Monster University)** al
aplicativo **ASIGNAR_JAVA_MySQL_GR02** (Java EE + MySQL), implementado como un
**módulo nuevo**: no se modificó ninguna clase, vista, script o archivo ya
existente.

## 1. Equivalencia .NET → Java

| .NET (Monster_University_GR2)          | Java (este módulo)                                   |
| -------------------------------------- | ---------------------------------------------------- |
| `CD_Permisos.ObtenerArbol(rol)`        | `MenuDAO.obtenerArbol(clavePerfil)`                  |
| `CD_Permisos.GuardarPermisos(...)`     | `MenuDAO.guardarPermisos(clavePerfil, seleccionados)` |
| `SistemaMenuDTO` / `OpcionMenuDTO`     | `SistemaMenu` / `OpcionMenu` (paquete `modelo`)       |
| `SeguridadController.ObtenerArbolPermisos` | `MenuDinamicoController` (`accion=obtenerArbol`)  |
| `SeguridadController.GuardarPermisos`  | `MenuDinamicoController` (`POST accion=guardarPermisos`) |
| Vista `Gestionar.cshtml` (tab Permisos)| Vista `menu_dinamico.jsp` + `js/menu_dinamico.js`    |
| Layout `_Layout.cshtml` (navbar)       | Fragmento `menu_barra.jspf` + `js/menu_barra.js`     |
| `Home/Index.cshtml`                    | Vista `menu_principal.jsp` (`?accion=menu`)          |

Las **tablas son las mismas del diagrama de Seguridad** que ya usaba el
proyecto Java: `XESIS_SISTE`, `XEOPC_OPCIO`, `XEOXP_OPCPE`, `XEPER_PERFI` y
`XEUXP_USUPE`. No se creó ninguna tabla nueva.

## 2. Archivos agregados

```
src/main/java/ec/edu/chango/modelo/SistemaMenu.java   DTO sistema del menú
src/main/java/ec/edu/chango/modelo/OpcionMenu.java    DTO opción del menú
src/main/java/ec/edu/chango/modelo/MenuDAO.java       Árbol, permisos y menú del usuario
src/main/java/ec/edu/chango/util/EnlacesMenu.java     Código de opción -> módulo del aplicativo
src/main/java/ec/edu/chango/controlador/MenuDinamicoController.java  Servlet del módulo
src/main/java/ec/edu/chango/vista/menu_dinamico.jsp   Pantalla de permisos por perfil
src/main/java/ec/edu/chango/vista/menu_principal.jsp  Menú generado según el usuario
src/main/java/ec/edu/chango/vista/menu_barra.jspf     Fragmento de la barra de menú (navbar)
src/main/webapp/css/menu_dinamico.css                 Estilos del módulo
src/main/webapp/js/menu_dinamico.js                   AJAX de la pantalla de permisos
src/main/webapp/js/menu_barra.js                      Desplegables de la barra
database/08_menu_dinamico_datos.sql                   Datos del menú (idempotente)
```

## 3. Instalación

1. (Ya aplicado si usó los scripts 01-08) Asegurar las tablas de Seguridad.
2. Ejecutar en MySQL: `database/10_menu_pestannas.sql`.
   - Reorganiza el menú en **pestañas** como la maqueta: **Archivo /
     Personal / Finanzas / Seguridad / Gestión Hospitalaria / Ayuda**, cada
     una con secciones (Administración de tablas básicas, Procesos,
     Reportes) y sus opciones.
   - Renombra el apartado de permisos a **Agregar Opciones a Perfil**
     (Seguridad ▸ Procesos).
   - Asigna las opciones nuevas al ADMIN. Es idempotente; se puede volver
     a ejecutar.
3. Compilar y desplegar el WAR (NetBeans/Maven, igual que siempre).

## 4. Uso

- **Agregar opciones a perfil:** iniciar sesión como ADMIN y abrir
  `http://localhost:8080/LOGIN_conMVC_JAVA_GR02/MenuDinamicoController`
  (también en Seguridad ▸ Procesos ▸ Opciones (Asignar a Perfil)).
  - Seleccionar un perfil → se cargan por AJAX los acordeones por sistema con
    un interruptor por opción (marcadas = ya asignadas).
  - «Guardar permisos» envía `POST /MenuDinamicoController` con `csrf`,
    `idPerfil` y `codigos` (coma separada):
    - lo desmarcado se retira con fecha (`UPDATE XEOXP_FECRET`, borrado lógico),
    - lo nuevo se inserta con `XEOXP_FECASI = hoy`,
    - todo dentro de una transacción (rollback si algo falla).
- **Menú del usuario:** abrir `.../MenuDinamicoController?accion=menu`
  (o el enlace «Ver menú del usuario»). La barra superior y las tarjetas de
  accesos se generan con la **unión de los permisos vigentes de todos los
  perfiles activos** del usuario (`XEUXP_USUPE` ↔ `XEOXP_OPCPE`).
- **Reutilizar la barra en otras páginas:** incluir en el HTML

```jsp
<%@include file="/ec/edu/chango/vista/menu_barra.jsp"%>
```

  más `css/menu_dinamico.css` y `js/menu_barra.js`. La página debe validar la
  sesión antes del include. **Integrado ya en todas las vistas** del aplicativo
  (bienvenida, asignar_perfiles, cargo, departamento, empleado y reportes),
  así se navega entre módulos con la misma barra.

## 5. Detalles técnicos

- Las opciones sin módulo asociado (p. ej. 004 Historia clínica) se muestran
  deshabilitadas; el mapeo código → ruta vive en `util/EnlacesMenu.java`
  (mismo enfoque del `_Layout.cshtml` de .NET, porque `XEOPC_OPCIO` no guarda
  URLs). Para agregar un módulo nuevo: registrar su opción en la base, mapear
  su código en `EnlacesMenu` y asignarlo al perfil desde la pantalla.
- El token anti-CSRF (`menuDinamicoCsrf`) y la política de sesión son los
  mismos del resto del aplicativo (patrón de `AsignarPerfilController`).
- Si MySQL no responde, la barra de menú se dibuja vacía en lugar de romper
  la página, y las pantallas del módulo muestran el mensaje de error
  con opción de reintentar.

## 6. Usuarios de prueba (scripts 02 + 08)

| Perfil  | Usuario (PEPER_CODIGO) | Contraseña | Menú esperado                                  |
| ------- | ---------------------- | ---------- | ---------------------------------------------- |
| ADMIN   | 0102030405 (JOSUE)     | Admin123   | Inicio, Asignación de Perfiles, Menú Dinámico, Historia clínica, Cargos, Departamentos, Empleados, Reportes |
| USUARIO | 0987654321 (MARIA)     | User1234   | Inicio, Departamentos                          |

El perfil MEDICO no tiene usuario de prueba; asígnelo desde
«Asignación de Perfiles» para ver el menú Inicio + Historia clínica.
