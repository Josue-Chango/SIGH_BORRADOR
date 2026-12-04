/* ============================================================
   10_menu_pestannas.sql
   Menú Dinámico: estructura de pestañas del aplicativo
   ------------------------------------------------------------
   Reorganiza SISTEMAS y OPCIONES para que la barra se dibuje
   como la maqueta: pestañas ARCHIVO / PERSONAL / FINANZAS /
   SEGURIDAD / GESTIÓN HOSPITALARIA / AYUDA, cada una con sus
   secciones (Administración de tablas básicas, Procesos,
   Reportes) y sus opciones.

   - A = Archivo  (Conectar, Importar, Exportar)
   - P = Personal (Departamento, Cargo, Personas, Rol de pagos, Reportes)
   - F = Finanzas (Bancos, Plan de cuentas, Pacientes, Emitir factura)
   - S = Seguridad (Usuarios, Opciones, Cambiar contraseña)
   - G = Gestión Hospitalaria (Hospital, Especialidades, Médicos,
         Asignar citas, Historia clínica)
   - Y = Ayuda (Ayuda en línea)

   Es idempotente: se puede ejecutar varias veces. Solo modifica
   datos de las tablas del Menú Dinámico ya existentes.
   ============================================================ */

USE sigh_gr02;

/*==============================================================*/
/* 1. SISTEMAS (pestañas)                                       */
/*==============================================================*/
INSERT INTO XESIS_SISTE (XESIS_CODIGO, XESIS_DESCRI)
SELECT 'A', 'Archivo' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XESIS_SISTE WHERE XESIS_CODIGO = 'A');

INSERT INTO XESIS_SISTE (XESIS_CODIGO, XESIS_DESCRI)
SELECT 'F', 'Finanzas' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XESIS_SISTE WHERE XESIS_CODIGO = 'F');

INSERT INTO XESIS_SISTE (XESIS_CODIGO, XESIS_DESCRI)
SELECT 'G', 'Gestión Hospitalaria' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XESIS_SISTE WHERE XESIS_CODIGO = 'G');

INSERT INTO XESIS_SISTE (XESIS_CODIGO, XESIS_DESCRI)
SELECT 'Y', 'Ayuda' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XESIS_SISTE WHERE XESIS_CODIGO = 'Y');

/* La pestaña S pasa a ser SEGURIDAD (antes «SIGH» con opciones
   001-004, que se reubican en su pestaña correspondiente). */
UPDATE XESIS_SISTE SET XESIS_DESCRI = 'Seguridad' WHERE XESIS_CODIGO = 'S';

/* La pestaña R (Reportes) queda sin opciones tras mover la 008
   a PERSONAL: se elimina. */
DELETE FROM XESIS_SISTE
WHERE XESIS_CODIGO = 'R'
  AND NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO o WHERE o.XESIS_CODIGO = 'R'
                   AND EXISTS (SELECT 1 FROM XEOXP_OPCPE x
                               WHERE x.XEOPC_CODIGO = o.XEOPC_CODIGO
                                 AND x.XEOXP_FECRET IS NULL));

/*==============================================================*/
/* 2. OPCIONES existentes: renombradas y reubicadas             */
/*==============================================================*/
UPDATE XEOPC_OPCIO SET XESIS_CODIGO = 'A', XEOPC_DESCRI = 'Conectar'
WHERE XEOPC_CODIGO = '001';

UPDATE XEOPC_OPCIO SET XEOPC_DESCRI = 'Usuarios (Asignar a Perfil)'
WHERE XEOPC_CODIGO = '002' AND XESIS_CODIGO = 'S';

UPDATE XEOPC_OPCIO SET XEOPC_DESCRI = 'Opciones (Asignar a Perfil)'
WHERE XEOPC_CODIGO = '003' AND XESIS_CODIGO = 'S';

UPDATE XEOPC_OPCIO SET XESIS_CODIGO = 'G', XEOPC_DESCRI = 'Historia Clínica'
WHERE XEOPC_CODIGO = '004';

UPDATE XEOPC_OPCIO SET XEOPC_DESCRI = 'Cargo' WHERE XEOPC_CODIGO = '005';
UPDATE XEOPC_OPCIO SET XEOPC_DESCRI = 'Departamento' WHERE XEOPC_CODIGO = '006';
UPDATE XEOPC_OPCIO SET XESIS_CODIGO = 'P' WHERE XEOPC_CODIGO = '007';
UPDATE XEOPC_OPCIO SET XEOPC_DESCRI = 'Personas (Mantenimiento de Personal)'
WHERE XEOPC_CODIGO = '007';

UPDATE XEOPC_OPCIO SET XESIS_CODIGO = 'P', XEOPC_DESCRI = 'Reportes (PDF)'
WHERE XEOPC_CODIGO = '008';

/*==============================================================*/
/* 3. OPCIONES nuevas (sin módulo todavía se dibujan gris)      */
/*    «Desconectar» (009) y «Salir» (012) se eliminaron: el      */
/*    cierre de sesión está en el menú del nombre del usuario.  */
/*==============================================================*/
DELETE FROM XEOXP_OPCPE WHERE XEOPC_CODIGO IN ('009', '012');
DELETE FROM XEOPC_OPCIO WHERE XEOPC_CODIGO IN ('009', '012');

INSERT INTO XEOPC_OPCIO (XEOPC_CODIGO, XESIS_CODIGO, XEOPC_DESCRI)
SELECT '010', 'A', 'Importar Datos' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO WHERE XEOPC_CODIGO = '010');

INSERT INTO XEOPC_OPCIO (XEOPC_CODIGO, XESIS_CODIGO, XEOPC_DESCRI)
SELECT '011', 'A', 'Exportar Datos' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO WHERE XEOPC_CODIGO = '011');

INSERT INTO XEOPC_OPCIO (XEOPC_CODIGO, XESIS_CODIGO, XEOPC_DESCRI)
SELECT '013', 'P', 'Rol de Pagos' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO WHERE XEOPC_CODIGO = '013');

INSERT INTO XEOPC_OPCIO (XEOPC_CODIGO, XESIS_CODIGO, XEOPC_DESCRI)
SELECT '014', 'S', 'Cambiar Contraseña' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO WHERE XEOPC_CODIGO = '014');

INSERT INTO XEOPC_OPCIO (XEOPC_CODIGO, XESIS_CODIGO, XEOPC_DESCRI)
SELECT '015', 'G', 'Hospital' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO WHERE XEOPC_CODIGO = '015');

INSERT INTO XEOPC_OPCIO (XEOPC_CODIGO, XESIS_CODIGO, XEOPC_DESCRI)
SELECT '016', 'G', 'Especialidades' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO WHERE XEOPC_CODIGO = '016');

INSERT INTO XEOPC_OPCIO (XEOPC_CODIGO, XESIS_CODIGO, XEOPC_DESCRI)
SELECT '017', 'G', 'Médicos' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO WHERE XEOPC_CODIGO = '017');

INSERT INTO XEOPC_OPCIO (XEOPC_CODIGO, XESIS_CODIGO, XEOPC_DESCRI)
SELECT '018', 'G', 'Asignar Citas' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO WHERE XEOPC_CODIGO = '018');

INSERT INTO XEOPC_OPCIO (XEOPC_CODIGO, XESIS_CODIGO, XEOPC_DESCRI)
SELECT '019', 'F', 'Bancos' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO WHERE XEOPC_CODIGO = '019');

INSERT INTO XEOPC_OPCIO (XEOPC_CODIGO, XESIS_CODIGO, XEOPC_DESCRI)
SELECT '020', 'F', 'Plan de Cuentas' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO WHERE XEOPC_CODIGO = '020');

INSERT INTO XEOPC_OPCIO (XEOPC_CODIGO, XESIS_CODIGO, XEOPC_DESCRI)
SELECT '021', 'F', 'Pacientes' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO WHERE XEOPC_CODIGO = '021');

INSERT INTO XEOPC_OPCIO (XEOPC_CODIGO, XESIS_CODIGO, XEOPC_DESCRI)
SELECT '022', 'F', 'Emitir Factura' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO WHERE XEOPC_CODIGO = '022');

INSERT INTO XEOPC_OPCIO (XEOPC_CODIGO, XESIS_CODIGO, XEOPC_DESCRI)
SELECT '023', 'Y', 'Ayuda en Línea' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO WHERE XEOPC_CODIGO = '023');

/*==============================================================*/
/* 4. ASIGNAR opciones nuevas al perfil ADMIN                   */
/*    (las asignaciones previas de 08 se conservan)             */
/*==============================================================*/
INSERT INTO XEOXP_OPCPE (XEOPC_CODIGO, XEPER_CODIGO, XEOXP_FECASI, XEOXP_FECRET)
SELECT o.XEOPC_CODIGO, 'ADMIN', CURDATE(), NULL
FROM XEOPC_OPCIO o
WHERE o.XEOPC_CODIGO BETWEEN '009' AND '023'
  AND NOT EXISTS (
    SELECT 1 FROM XEOXP_OPCPE x
    WHERE x.XEOPC_CODIGO = o.XEOPC_CODIGO AND x.XEPER_CODIGO = 'ADMIN'
      AND x.XEOXP_FECRET IS NULL);

COMMIT;

/*==============================================================*/
/* 5. VERIFICACIÓN (opcional)                                   */
/*==============================================================*/
-- Árbol por pestaña
SELECT s.XESIS_CODIGO AS PESTANNA, s.XESIS_DESCRI AS NOMBRE,
       o.XEOPC_CODIGO AS OPCION, o.XEOPC_DESCRI AS OPCION_DESCRI
FROM XESIS_SISTE s
LEFT JOIN XEOPC_OPCIO o ON o.XESIS_CODIGO = s.XESIS_CODIGO
ORDER BY CASE s.XESIS_CODIGO
           WHEN 'A' THEN 1 WHEN 'P' THEN 2 WHEN 'F' THEN 3
           WHEN 'S' THEN 4 WHEN 'G' THEN 5 WHEN 'Y' THEN 6 ELSE 7 END,
         o.XEOPC_CODIGO;

-- Permisos vigentes por perfil
SELECT p.XEPER_CODIGO AS PERFIL, COUNT(x.XEOPC_CODIGO) AS OPCIONES_VIGENTES
FROM XEPER_PERFI p
LEFT JOIN XEOXP_OPCPE x ON x.XEPER_CODIGO = p.XEPER_CODIGO AND x.XEOXP_FECRET IS NULL
GROUP BY p.XEPER_CODIGO
ORDER BY p.XEPER_CODIGO;
