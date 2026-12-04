# LEEME — Cuentas de Usuario desde el Tab Page de Empleados
Nueva pestaña **«Cuenta de Usuario»** en el mantenimiento de Empleados
(`empleado.jsp`, Tab Page): el administrador crea ahí el acceso de cada
empleado al sistema, reutilizando los datos ya registrados de la persona.

## Archivos

```
src/main/java/ec/edu/chango/modelo/CuentaUsuario.java          Estado de la cuenta
src/main/java/ec/edu/chango/modelo/CuentaDAO.java              Crear cuenta / cambiar clave
src/main/java/ec/edu/chango/controlador/CuentaEmpleadoController.java  Endpoint de la pestaña
```
Modificados (mínimo): `empleado.jsp` (pestaña + panel + validación JS) y
`EmpleadoController` (lee el flash de error `empleadoError`).

## Reglas

- **Usuario de acceso:** se genera automáticamente al crear la cuenta con
  las **iniciales de los nombres + el primer apellido** completo, en
  minúsculas y sin tildes (Ej.: «Adonny Mateo» / «Calero Arguello» →
  `amcalero`); si ya existe se agrega contador (`amcalero2`, `amcalero3`).
  Se guarda en `XEUSU_LOGIN` (crear con `database/11_login_usuarios.sql`,
  que también genera el usuario de las cuentas anteriores). El login
  acepta ese usuario o el código de persona clásico (`PEPER_CODIGO`).
- **Contraseña:** 6 a 16 caracteres, letras y números; **no puede repetirse
  entre cuentas** (XEUSU_PASWD es PK de XEUSU_USUAR; el servidor lo valida y
  lo avisa).
- **Perfil:** por defecto es **USUARIO** (acceso básico), preseleccionado en
  el combo; el admin puede crear la cuenta con otro rol o cambiarlo después
  en **Asignación de Perfiles**. Se valida que el perfil exista
  (XEPER_PERFI).
- **Cambiar contraseña:** como la clave es PK, `CuentaDAO.cambiarClave` hace
  una transacción que re-crea la fila del usuario conservando estado, fecha
  de creación y firma, y traslada sus perfiles con sus fechas.
- **Permisos:** la pestaña solo aparece si el usuario en sesión tiene la
  opción **002 «Usuarios (Asignar a Perfil)»** del Menú Dinámico; el
  endpoint `/CuentaEmpleadoController` también la exige (PermisosMenu).
- **Empleado nuevo:** la pestaña avisa «Guarde primero la ficha» (la persona
  debe existir en PEPER_PERSO antes de crear su cuenta).

## Flujo de uso

1. Seguridad ▸ Usuarios (Asignar a Perfil) con ADMIN → Mantenimiento de Empleados.
2. Editar (o crear) un empleado → pestaña **Cuenta de Usuario**.
3. Elegir perfil + contraseña (6-16, letras y números) → **Crear cuenta**.
4. Mensaje de confirmación; el empleado ya puede iniciar sesión con
   su código de ficha + esa contraseña.
5. Si más adelante hay que cambiar la clave: misma pestaña,
   **Cambiar contraseña**.
