# Login SIGH - Módulo de Seguridad (MongoDB Atlas)

Aplicativo web Jakarta EE (NetBeans + MVC) con inicio de sesión contra la
colección **USUARIO (`XEUSU_USUAR`)** del diagrama de Seguridad de PowerDesigner
(`SIGH_GR02_clases.oom`), migrado de MySQL a **MongoDB Atlas**.

El login usa la persona asociada (`PEPER_PERSO`) y el usuario de acceso de la
colección **LOGIN (`XEUSU_LOGIN`)**, generado con la inicial del nombre + el
primer apellido (Ej.: JOSUE CHANGO → `jchango`). También acepta el código de
persona `PEPER_CODIGO`. Valida la contraseña almacenada en `XEUSU_USUAR` y
carga los perfiles activos desde `XEUXP_USUPE` y `XEPER_PERFI`.

## Conexión a MongoDB Atlas

```properties
db.url=mongodb+srv://GR02:admin123@cluster0.v2radl0.mongodb.net/
db.name=sigh_gr02
```

La configuración está en `src/main/resources/db.properties` y también puede
sobrescribirse con las variables de entorno `DB_URL` y `DB_NAME`. El driver es
`mongodb-driver-sync` (agregado al `pom.xml`); ya no se usa JDBC ni MySQL.

## Estructura MVC

| Capa | Archivos |
|------|----------|
| Modelo | `modelo/Usuario.java`, `modelo/Persona.java`, `modelo/Perfil.java`, `modelo/UsuarioDAO.java` |
| Vista | `index.jsp` (login), `bienvenida.jsp` (página privada), `css/style_JCH.css`, `js/login.js` |
| Controlador | `controlador/LoginController.java`, `controlador/LogoutController.java`, `controlador/FiltroAutenticacion.java` |
| Utilidades | `util/ConexionBD.java`, `util/Html.java`, `util/RestriccionIntegridadException.java` |
| Base de datos | `database/01_seguridad_personal_mongo.js` (colecciones, validadores, índices y datos de prueba) |
| Modelo Personal | `modelo/Departamento.java`, `modelo/DepartamentoDAO.java` (CRUD DEPARTAMENTO) |
| Vista Personal | `departamento.jsp` (CRUD DEPARTAMENTO) |
| Controlador Personal | `controlador/DepartamentoController.java` (CRUD DEPARTAMENTO) |

## 1. Preparar la base de datos (MongoDB Atlas)

La aplicación usa la base **`sigh_gr02`** del cluster
`mongodb+srv://GR02:admin123@cluster0.v2radl0.mongodb.net/`.

Para (re)crear la base con sus colecciones e índices, ejecute con mongosh:

```
mongosh "mongodb+srv://GR02:admin123@cluster0.v2radl0.mongodb.net/" --file database/01_seguridad_personal_mongo.js
```

El script crea las colecciones equivalentes a las tablas del diagrama, con
validadores `$jsonSchema` (NOT NULL y longitudes) e índices únicos
(PRIMARY KEY / UNIQUE):

| Colección | Contenido |
|-----------|-----------|
| `PEESC_ESTCIV` | Catálogo de estado civil |
| `PEGEN_GENERO` | Catálogo de género |
| `XEEST_ESTAD`  | Catálogo de estados (ACTIVO, INACTIVO, BLOQUEADO) |
| `XESIS_SISTE`  | Catálogo de sistemas (SIGH) |
| `XEPER_PERFI`  | Perfiles (ADMIN, MEDICO, USUARIO) |
| `XEOPC_OPCIO`  | Opciones de menú por sistema |
| `PEPER_PERSO`  | Personas (jchango, mperez, cgomez) |
| `XEUSU_USUAR`  | Usuarios (la clave primaria es la contraseña, igual que en el DDL) |
| `XEUSU_LOGIN`  | Usuario de acceso de cada cuenta (jchango, mperez, cgomez) |
| `XEUXP_USUPE`  | Usuario – Perfil |
| `XEOXP_OPCPE`  | Opción – Perfil |
| `PEDEP_DEPAR`  | Departamentos (CRUD de Personal) |
| `PECAR_CARGO`  | Cargos (demuestran la integridad referencial del CRUD) |

## 2. Configurar la conexión

Edite `src/main/resources/db.properties`:

```properties
db.url=mongodb+srv://GR02:admin123@cluster0.v2radl0.mongodb.net/
db.name=sigh_gr02
db.user=GR02
db.password=admin123
```

## 3. Ejecutar en NetBeans

1. Abra el proyecto `LOGIN_conMVC_JAVA_GR02`.
2. Verifique que Payara Server esté configurado (el proyecto ya apunta a Payara).
3. Ejecute **Run Project**.
4. Se abrirá `index.jsp` con el formulario de inicio de sesión.

El driver de MongoDB ya está agregado al `pom.xml` y se empaqueta en el WAR,
por lo que no hace falta copiarlo manualmente al servidor.

## 4. Usuarios de prueba

| Usuario | Código persona | Contraseña | Perfil | Resultado |
|---------|----------------|------------|--------|-----------|
| `jchango` | `P000000001` | `Admin123` | ADMIN | Ingresa |
| `mperez` | `P000000002` | `User1234` | USUARIO | Ingresa |
| `cgomez` | `P000000003` | `Bloqueado1` | USUARIO | Rechazado por estado BLOQUEADO |

## 5. Flujo implementado

1. `index.jsp` envía el formulario a `LoginController`.
2. `LoginController` llama a `UsuarioDAO.autenticar(...)`.
3. `UsuarioDAO` ejecuta un **pipeline de agregación** con `$lookup` y `$unwind`
   entre `XEUSU_USUAR`, `PEPER_PERSO`, `XEUSU_LOGIN` y `XEEST_ESTAD`
   (equivalente a los JOIN del SQL), y busca por usuario de acceso
   (`XEUSU_LOGIN`, Ej.: `jchango`) o código de persona + contraseña.
4. Si las credenciales son correctas y el estado no es inactivo/bloqueado, se
   crea una sesión nueva con el atributo `usuario`.
5. `bienvenida.jsp` muestra los datos de la persona, el estado y los perfiles.
6. `LogoutController` invalida la sesión.
7. `FiltroAutenticacion` impide abrir `bienvenida.jsp` sin sesión.

## 6. CRUD de DEPARTAMENTO (módulo de Personal)

La aplicación incluye un CRUD de la colección **DEPARTAMENTO
(`PEDEP_DEPAR`)** del diagrama de Personal (`SIGH_GR02_clases.oom`): código
`PEDEP_CODIGO` (CHAR(3), índice único) y descripción `PEDEP_DESCRI`
(VARCHAR(50)).

### Uso

1. Inicie sesión (por ejemplo con `jchango` / `Admin123`).
2. En `bienvenida.jsp` entre a **Gestión de Departamentos (Personal)** o abra
   `/departamento.jsp` (la página está protegida por `FiltroAutenticacion`).
3. Desde ahí puede crear, editar y eliminar departamentos. El código debe
   tener exactamente 3 caracteres y la descripción máximo 50.
4. No se puede eliminar un departamento (ni cambiar su código) cuando tiene
   cargos asociados en `PECAR_CARGO`: MongoDB no impone llaves foráneas, así
   que el DAO verifica la colección `PECAR_CARGO` y muestra el mensaje
   correspondiente (`RestriccionIntegridadException`).

## Notas

- Las contraseñas se comparan en texto plano porque el DDL del diagrama define
  `XEUSU_PASWD VARCHAR(16)` sin mecanismo de hash. Para un sistema real se
  recomienda almacenar un hash (BCrypt/Argon2) y ampliar el campo.
- El identificador principal de `XEUSU_USUAR` en el diagrama es la contraseña;
  en MongoDB se usa como `_id` del documento, respetando ese diseño.
- Los archivos del formulario de encuesta anterior (`ServletController.java`,
  `DatosEncuesta.java`, `salida.jsp`, `validaciones.js`) se conservan como
  referencia, pero ya no se enlazan desde la página de inicio.
- Los scripts MySQL originales (`database/*.sql`) se conservan como referencia
  de la migración; el aplicativo solo usa MongoDB.
