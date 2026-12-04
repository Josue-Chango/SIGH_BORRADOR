# Asignación de Perfiles — SIGH GR02

## Qué se adaptó

Se tomó el apartado «Asignación de Perfiles» del proyecto recibido
(`Gestion_Proyectos_Monster_GR02`, con Hibernate/JPA) y se adaptó al
aplicativo `CRUD_conMVC_JAVA_GR02` (Servlets + JSP con JDBC a MySQL).
No se modificó nada de lo ya existente salvo dos líneas necesarias:
el enlace en `bienvenida.jsp` y la lista de páginas protegidas de
`FiltroAutenticacion`.

La pantalla funciona igual que en el módulo recibido: se elige un perfil y
aparecen dos listas —«USUARIOS NO ASIGNADOS» a la izquierda y «USUARIOS
ASIGNADOS» a la derecha— que se mueven entre sí (clic, Ctrl+clic para
varios, doble clic o los botones centrales) y se guardan con
«Guardar cambios». Cada lista tiene buscador y paginación del lado del
servidor (10 por página), igual que el original.

## Diferencias por el esquema de la base

En este aplicativo el módulo de Seguridad trabaja con el DDL de
PowerDesigner: la clave del usuario es **XEUSU_PASWD** (clave primaria de
`XEUSU_USUAR` y llave de `XEUXP_USUPE`), no el código de empleado como en
el proyecto recibido. Por eso:

| Concepto | Módulo recibido (Hibernate) | Adaptación (JDBC) |
| --- | --- | --- |
| Clave del usuario | `PEEMP_CODIGO\|XEUSU_USUARI` | `XEUSU_PASWD` |
| Nombre completo | JOIN con `PEEMP_EMPLE` | JOIN con `PEPER_PERSO` |
| Estado | `XEEST_ESTAD` | `XEEST_ESTAD` (ACTIVO/INACTIVO/BLOQUEADO) |
| Asignación | `XEUXP_USUPE` (fechaRetiro nula) | `XEUXP_USUPE` (`XEUXP_FECRET` nula) |

La regla de negocio se conserva: **cada usuario tiene un único perfil
activo**. Al asignar un perfil se retira automáticamente el anterior
(se marca `XEUXP_FECRET`); retirar no borra el registro, deja el historial.

## Archivos

| Archivo | Papel |
| --- | --- |
| `modelo/UsuarioAsignable.java` | Datos de la fila (clave, persona, nombre, estado, perfil actual). |
| `modelo/PerfilDAO.java` | Lista los perfiles de `XEPER_PERFI`. |
| `modelo/UsuarioPerfilDAO.java` | Listas asignados/no asignados (con búsqueda y paginación) y guardado transaccional de los cambios. |
| `controlador/AsignarPerfilController.java` | Página, endpoint JSON `accion=obtenerListas` y guardado `accion=guardar`, con token anti-CSRF y validación de sesión. |
| `vista/asignar_perfiles.jsp` | Pantalla de listas de transferencia con la hoja de estilos del aplicativo. |
| `css/asignar_perfiles.css` | Estilos propios de las listas; no altera `style_JCH.css`. |
| `src/test/java/.../UsuarioPerfilDAOTest.java` | Pruebas SQL aisladas con H2 en modo MySQL. |

## Ruta

Dentro del aplicativo desplegado: `/AsignarPerfilController`. El acceso
está protegido por `FiltroAutenticacion` y el controlador valida la sesión.

## Protección contra el auto-bloqueo

Igual que en el módulo recibido, el usuario con sesión activa no puede
quitarse a sí mismo el perfil que está usando: al guardar se muestra el
error «No está permitido quitarse a sí mismo el perfil activo para evitar
el auto-bloqueo» y no se modifica nada.

## Cómo probarlo

1. Despliegue el proyecto y entre con un usuario con perfil (por ejemplo
   `0102030405` / `Admin123`).
2. En **Módulos**, abra **Asignación de Perfiles (Seguridad)**.
3. Seleccione un perfil (ADMIN, MÉDICO o USUARIO del script de datos).
4. Mueva usuarios entre las listas y pulse **Guardar cambios**.
5. Verifique en «Consulta de Cargos» o volviendo a iniciar sesión que los
   perfiles mostrados en `bienvenida.jsp` coinciden.

## Pruebas automatizadas

```bash
mvn clean package
```

Las pruebas del DAO usan una base H2 temporal (nunca la base del usuario).
Si tiene variables de entorno `DB_*`, quítelas en la terminal de pruebas.

## Nota sobre la vigencia del retiro

El inicio de sesión existente (`UsuarioDAO`) considera vigente un perfil
cuya `XEUXP_FECRET` sea hoy o posterior. Este módulo marca la fecha de
retiro con la fecha del día, de modo que el cambio se refleja de inmediato
en las listas del módulo; el perfil retirado hoy puede seguir considerándose
vigente hoy en el login hasta el día siguiente, porque ese criterio
corresponde al código que ya existía y no se modificó.
