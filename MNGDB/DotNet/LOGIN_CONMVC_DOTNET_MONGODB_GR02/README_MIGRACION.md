# SIGH: Java a ASP.NET MVC

Migración del proyecto `LOGIN_conMVC_JAVA_GR02` a C#, ASP.NET MVC 5 y .NET Framework 4.8, sobre la solución existente. Conserva los nombres de las colecciones y campos de MongoDB, los estilos y las imágenes del proyecto Java.

## Ejecutar

1. Abrir `LOGIN_CONMVC_DOTNET_MONGODB_GR02.slnx` en Visual Studio con la carga de trabajo Desarrollo de ASP.NET y web y el paquete de destino .NET Framework 4.8.
2. Restaurar los paquetes NuGet y compilar. Se necesita acceso a NuGet para descargar `MongoDB.Driver` y sus dependencias.
3. Configurar `MongoDB.Uri` y `MongoDB.Database` en `LOGIN_CONMVC_DOTNET_MONGODB_GR02/Web.config`, o las variables de entorno `DB_URL` y `DB_NAME`, que tienen prioridad. Reiniciar IIS Express después de cambiar las variables. Por defecto usa `mongodb://localhost:27017` y `sigh_gr02`. Para Atlas usar la URI de tu clúster y habilitar el acceso de red correspondiente.
4. Ejecutar con IIS Express (F5). La raíz muestra el inicio de sesión.

No se copian credenciales de conexión del proyecto Java. Si la base original ya está cargada, basta con configurar su conexión: no es necesario importar datos otra vez.

## Datos de prueba opcionales

El archivo `database/01_seguridad_personal_mongo.js` adapta el script original. Solo admite una base sin colecciones y se detiene si encuentra datos existentes. No se ejecuta automáticamente y no borra la base. Se puede seleccionar otra base con `DB_NAME`.

```powershell
$env:DB_URL = 'mongodb://localhost:27017'
$env:DB_NAME = 'sigh_gr02'
mongosh $env:DB_URL --file database/01_seguridad_personal_mongo.js
```

Usuarios de demostración del script:

| Usuario | Código de persona | Contraseña | Estado |
| --- | --- | --- | --- |
| jchango | P000000001 | Admin123 | Activo |
| mperez | P000000002 | User1234 | Activo |
| cgomez | P000000003 | Bloqueado1 | Bloqueado |

## Funciones migradas

- Inicio de sesión por usuario o código de persona; consulta de persona, estado y perfiles vigentes. Rechaza estados inactivos, bloqueados, suspendidos y retirados, igual que Java.
- Sesión de 30 minutos sin guardar la contraseña, páginas privadas con control de sesión y sin caché, y cierre de sesión mediante POST.
- Bienvenida con información de persona, cuenta, fotografía y perfiles.
- Crear, listar, editar y eliminar departamentos. Código de exactamente 3 caracteres y descripción obligatoria de hasta 50. Control de duplicados e integridad con `PECAR_CARGO`. Una edición sin cambios se considera válida.
- Formulario MVC y reporte de encuesta. La imagen se elige entre los recursos existentes; no se suben archivos.
- Vistas Razor con escape de HTML y formularios POST con protección antifalsificación.

Rutas: `/Login`, `/Bienvenida`, `/Departamento`, `/Encuesta` y POST `/Logout`. Los JSP y servlets se sustituyen por estas rutas MVC.

La autenticación mantiene el esquema heredado, que usa la contraseña como `_id` en `XEUSU_USUAR` y referencia en otras colecciones. Esto garantiza compatibilidad con los datos Java; cambiar a contraseñas con hash exige una migración del esquema y los datos. Las restricciones por cargos se comprueban en la aplicación, como en Java; otros escritores deben respetar las mismas reglas.

## Verificación funcional

Verificado durante la migración: compilación de C# y de todas las vistas Razor, inicio de sesión HTTP 200 con UTF-8, redirección de las tres páginas privadas al login, rechazo de credenciales vacías y HTTP 400 para formularios sin token antifalsificación. No había un servicio MongoDB local disponible para verificar acceso y operaciones con datos reales.

Con la base configurada: probar acceso válido e inválido, usuario bloqueado, perfiles, cierre de sesión y acceso directo a páginas privadas. En departamentos, crear un código nuevo, rechazar un duplicado, editar sin cambios, cambiar la descripción, y verificar que un departamento con cargos no pueda eliminarse ni cambiar de código. Eliminar el departamento de prueba y revisar el reporte de encuesta.

Compatibilidad del controlador: [documentación oficial de MongoDB](https://www.mongodb.com/docs/drivers/compatibility/).
