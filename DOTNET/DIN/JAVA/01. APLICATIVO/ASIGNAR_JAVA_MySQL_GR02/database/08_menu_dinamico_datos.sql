/* ============================================================
   08_menu_dinamico_datos.sql
   Menú Dinámico (port del módulo .NET al aplicativo Java GR02)
   ------------------------------------------------------------
   - Registra los SISTEMAS del menú (XESIS_SISTE).
   - Registra las OPCIONES del menú (XEOPC_OPCIO) alineadas a los
     módulos reales del aplicativo Java (Seguridad, Personal y
     Reportes) y las asocia a su sistema.
   - Asigna opciones a los perfiles de prueba (XEOXP_OPCPE) con
     la política del módulo: fecha de asignación y retiro lógico.

   Es idempotente: se puede ejecutar varias veces sin duplicar
   datos (INSERT ... WHERE NOT EXISTS). No modifica la estructura
   de ninguna tabla; solo datos.

   Para ver el efecto, cierre sesión y vuelva a entrar (el menú
   se calcula al cargar la página), o recargue las páginas.
   ============================================================ */

USE sigh_gr02;

/*==============================================================*/
/* 1. SISTEMAS del menú                                          */
/*    S = SIGH (ya existía)  |  P = Personal  |  R = Reportes    */
/*==============================================================*/
INSERT INTO XESIS_SISTE (XESIS_CODIGO, XESIS_DESCRI)
SELECT 'S', 'SIGH' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XESIS_SISTE WHERE XESIS_CODIGO = 'S');

INSERT INTO XESIS_SISTE (XESIS_CODIGO, XESIS_DESCRI)
SELECT 'P', 'Personal' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XESIS_SISTE WHERE XESIS_CODIGO = 'P');

INSERT INTO XESIS_SISTE (XESIS_CODIGO, XESIS_DESCRI)
SELECT 'R', 'Reportes' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XESIS_SISTE WHERE XESIS_CODIGO = 'R');

/*==============================================================*/
/* 2. OPCIONES del menú                                          */
/*    001-004 ya existían; se renombran a los módulos reales     */
/*    del aplicativo Java. 005-008 son nuevas.                   */
/*==============================================================*/

/* Opciones existentes: renombradas a los módulos del aplicativo */
UPDATE XEOPC_OPCIO SET XEOPC_DESCRI = 'Inicio'
WHERE XEOPC_CODIGO = '001' AND XESIS_CODIGO = 'S';

UPDATE XEOPC_OPCIO SET XEOPC_DESCRI = 'Asignación de Perfiles'
WHERE XEOPC_CODIGO = '002' AND XESIS_CODIGO = 'S';

UPDATE XEOPC_OPCIO SET XEOPC_DESCRI = 'Menú Dinámico (Permisos)'
WHERE XEOPC_CODIGO = '003' AND XESIS_CODIGO = 'S';

UPDATE XEOPC_OPCIO SET XEOPC_DESCRI = 'Historia clínica (futuro)'
WHERE XEOPC_CODIGO = '004' AND XESIS_CODIGO = 'S';

/* Opciones nuevas */
INSERT INTO XEOPC_OPCIO (XEOPC_CODIGO, XESIS_CODIGO, XEOPC_DESCRI)
SELECT '005', 'P', 'Gestión de Cargos' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO WHERE XEOPC_CODIGO = '005');

INSERT INTO XEOPC_OPCIO (XEOPC_CODIGO, XESIS_CODIGO, XEOPC_DESCRI)
SELECT '006', 'P', 'Gestión de Departamentos' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO WHERE XEOPC_CODIGO = '006');

INSERT INTO XEOPC_OPCIO (XESIS_CODIGO, XEOPC_CODIGO, XEOPC_DESCRI)
SELECT 'P', '007', 'Mantenimiento de Empleados' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO WHERE XEOPC_CODIGO = '007');

INSERT INTO XEOPC_OPCIO (XESIS_CODIGO, XEOPC_CODIGO, XEOPC_DESCRI)
SELECT 'R', '008', 'Reportes (PDF)' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEOPC_OPCIO WHERE XEOPC_CODIGO = '008');

/*==============================================================*/
/* 3. ASIGNACIÓN de opciones a perfiles (XEOXP_OPCPE)             */
/*    ADMIN   -> todas las opciones                              */
/*    MEDICO  -> Inicio + Historia clínica (demo módulo clínico) */
/*    USUARIO -> Inicio + Departamentos (demo acceso parcial)    */
/*    Las filas ya asignadas por 02_seguridad_datos_prueba.sql  */
/*    se conservan; solo se agregan las que falten.              */
/*==============================================================*/
INSERT INTO XEOXP_OPCPE (XEOPC_CODIGO, XEPER_CODIGO, XEOXP_FECASI, XEOXP_FECRET)
SELECT '005', 'ADMIN', CURDATE(), NULL FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM XEOXP_OPCPE
    WHERE XEOPC_CODIGO = '005' AND XEPER_CODIGO = 'ADMIN' AND XEOXP_FECRET IS NULL);

INSERT INTO XEOXP_OPCPE (XEOPC_CODIGO, XEPER_CODIGO, XEOXP_FECASI, XEOXP_FECRET)
SELECT '006', 'ADMIN', CURDATE(), NULL FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM XEOXP_OPCPE
    WHERE XEOPC_CODIGO = '006' AND XEPER_CODIGO = 'ADMIN' AND XEOXP_FECRET IS NULL);

INSERT INTO XEOXP_OPCPE (XEOPC_CODIGO, XEPER_CODIGO, XEOXP_FECASI, XEOXP_FECRET)
SELECT '007', 'ADMIN', CURDATE(), NULL FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM XEOXP_OPCPE
    WHERE XEOPC_CODIGO = '007' AND XEPER_CODIGO = 'ADMIN' AND XEOXP_FECRET IS NULL);

INSERT INTO XEOXP_OPCPE (XEOPC_CODIGO, XEPER_CODIGO, XEOXP_FECASI, XEOXP_FECRET)
SELECT '008', 'ADMIN', CURDATE(), NULL FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM XEOXP_OPCPE
    WHERE XEOPC_CODIGO = '008' AND XEPER_CODIGO = 'ADMIN' AND XEOXP_FECRET IS NULL);

INSERT INTO XEOXP_OPCPE (XEOPC_CODIGO, XEPER_CODIGO, XEOXP_FECASI, XEOXP_FECRET)
SELECT '006', 'USUARIO', CURDATE(), NULL FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM XEOXP_OPCPE
    WHERE XEOPC_CODIGO = '006' AND XEPER_CODIGO = 'USUARIO' AND XEOXP_FECRET IS NULL);

COMMIT;

/*==============================================================*/
/* 4. VERIFICACIÓN (opcional)                                    */
/*==============================================================*/
-- Sistemas y opciones del árbol
SELECT s.XESIS_CODIGO AS SISTEMA, s.XESIS_DESCRI AS NOMBRE_SISTEMA,
       o.XEOPC_CODIGO AS OPCION, o.XEOPC_DESCRI AS NOMBRE_OPCION
FROM XESIS_SISTE s
LEFT JOIN XEOPC_OPCIO o ON o.XESIS_CODIGO = s.XESIS_CODIGO
ORDER BY s.XESIS_CODIGO, o.XEOPC_CODIGO;

-- Permisos vigentes por perfil
SELECT p.XEPER_CODIGO AS PERFIL, o.XEOPC_CODIGO AS OPCION, o.XEOPC_DESCRI AS NOMBRE_OPCION
FROM XEPER_PERFI p
LEFT JOIN XEOXP_OPCPE x ON x.XEPER_CODIGO = p.XEPER_CODIGO AND x.XEOXP_FECRET IS NULL
LEFT JOIN XEOPC_OPCIO o ON o.XEOPC_CODIGO = x.XEOPC_CODIGO
ORDER BY p.XEPER_CODIGO, o.XEOPC_CODIGO;
