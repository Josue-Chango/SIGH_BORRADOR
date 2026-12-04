-- ============================================================================
--  MIGRACIÓN DE CÓDIGOS: numéricos (001, 002...) → letras (3 primeras letras)
--  Base de datos : sigh_gr02 (MySQL)
--  Módulo        : Personal — PEDEP_DEPAR (Departamentos) y PECAR_CARGO (Cargos)
--  Fecha         : 27/11/2026
-- ============================================================================
--
--  Regla aplicada (misma del aplicativo, ver GeneradorCodigos.java):
--    - El código nuevo son las 3 PRIMERAS LETRAS del nombre/descripción.
--    - Si el código ya existe (duplicado), se toma la SIGUIENTE LETRA que
--      le sigue en el nombre hasta que quede único.
--    - En los CARGOS la unicidad se verifica DENTRO de cada departamento
--      (clave compuesta PEDEP_CODIGO + PECAR_CODIGO).
--
--  Códigos calculados sobre los datos actuales de sigh_gr02 en MySQL:
--
--    DEPARTAMENTOS                          viejo → nuevo
--      Medicina                             001 → MED
--      Departamento de Enfermeria           002 → DEP   (3 primeras letras)
--      Departamento de Farmacia             003 → DEA   (DEP ocupado → siguiente letra)
--      Departamento de Laboratorio          004 → DER   (DEP, DEA ocupados)
--      Departamento de Administracion       005 → DET
--      Departamento de Admision             006 → DEM
--      Departamento de Facturacion          007 → DEE
--
--    CARGOS (departamento-viejo/cargo-viejo → departamento-nuevo/cargo-nuevo)
--      001-001 Medico Jefe del Departamento   → MED-MED
--      001-002 Medico Especialista            → MED-MEI  (MED ocupado)
--      001-003 Medico General                 → MED-MEC
--      001-004 Medico Residente               → MED-MEO
--      002-001 Enfermera Jefe                 → DEP-ENF
--      002-002 Enfermera Asistencial          → DEP-ENE  (ENF ocupado)
--      002-003 Tecnico en Enfermeria          → DEP-TEC
--      003-001 Quimico Farmaceutico           → DEA-QUI
--      003-002 Tecnico en Farmacia            → DEA-TEC
--      004-001 Bioquimico                     → DER-BIO
--      004-002 Tecnico de Laboratorio         → DER-TEC
--      005-001 Jefe de Administracion         → DET-JEF
--      005-002 Analista Administrativo        → DET-ANA
--      005-003 Asistente Administrativo       → DET-ASI
--      006-001 Jefe de Admision               → DEM-JEF
--      006-002 Admisor                        → DEM-ADM
--      007-001 Jefe de Facturacion            → DEE-JEF
--      007-002 Facturador                     → DEE-FAC
--      007-003 Cajero                         → DEE-CAJ
--
--  El script es TRANSACCIONAL: si algo falla, se revierte todo
--  (procedimiento temporal con EXIT HANDLER + ROLLBACK + RESIGNAL).
--  Ejecutar UNA sola vez (los códigos viejos dejan de existir al terminar).
-- ============================================================================

USE sigh_gr02;

DELIMITER $$

DROP PROCEDURE IF EXISTS migrar_codigos_letras $$
CREATE PROCEDURE migrar_codigos_letras()
BEGIN
    -- Si algo falla: revertir TODO y propagar el error original.
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        SET FOREIGN_KEY_CHECKS = 1;
        RESIGNAL;
    END;

    START TRANSACTION;
    SET FOREIGN_KEY_CHECKS = 0;   -- equivalente a NOCHECK CONSTRAINT en SQL Server

    -- ------------------------------------------------------------------
    -- 1. Mapas de conversión (viejo → nuevo), temporales por sesión
    --    (se limpian primero por si una ejecución anterior falló a medias)
    -- ------------------------------------------------------------------
    DROP TEMPORARY TABLE IF EXISTS tmp_mapa_dep;
    DROP TEMPORARY TABLE IF EXISTS tmp_mapa_car;
    CREATE TEMPORARY TABLE tmp_mapa_dep (
        viejo CHAR(3) PRIMARY KEY,
        nuevo CHAR(3) NOT NULL UNIQUE);
    INSERT INTO tmp_mapa_dep (viejo, nuevo) VALUES
        ('001', 'MED'),   -- Medicina
        ('002', 'DEP'),   -- Departamento de Enfermeria
        ('003', 'DEA'),   -- Departamento de Farmacia
        ('004', 'DER'),   -- Departamento de Laboratorio
        ('005', 'DET'),   -- Departamento de Administracion
        ('006', 'DEM'),   -- Departamento de Admision
        ('007', 'DEE');   -- Departamento de Facturacion

    CREATE TEMPORARY TABLE tmp_mapa_car (
        dep_viejo CHAR(3) NOT NULL,
        car_viejo CHAR(3) NOT NULL,
        dep_nuevo CHAR(3) NOT NULL,
        car_nuevo CHAR(3) NOT NULL,
        PRIMARY KEY (dep_viejo, car_viejo));
    INSERT INTO tmp_mapa_car (dep_viejo, car_viejo, dep_nuevo, car_nuevo) VALUES
        ('001','001','MED','MED'),   -- Medico Jefe del Departamento
        ('001','002','MED','MEI'),   -- Medico Especialista
        ('001','003','MED','MEC'),   -- Medico General
        ('001','004','MED','MEO'),   -- Medico Residente
        ('002','001','DEP','ENF'),   -- Enfermera Jefe
        ('002','002','DEP','ENE'),   -- Enfermera Asistencial
        ('002','003','DEP','TEC'),   -- Tecnico en Enfermeria
        ('003','001','DEA','QUI'),   -- Quimico Farmaceutico
        ('003','002','DEA','TEC'),   -- Tecnico en Farmacia
        ('004','001','DER','BIO'),   -- Bioquimico
        ('004','002','DER','TEC'),   -- Tecnico de Laboratorio
        ('005','001','DET','JEF'),   -- Jefe de Administracion
        ('005','002','DET','ANA'),   -- Analista Administrativo
        ('005','003','DET','ASI'),   -- Asistente Administrativo
        ('006','001','DEM','JEF'),   -- Jefe de Admision
        ('006','002','DEM','ADM'),   -- Admisor
        ('007','001','DEE','JEF'),   -- Jefe de Facturacion
        ('007','002','DEE','FAC'),   -- Facturador
        ('007','003','DEE','CAJ');   -- Cajero

    -- ------------------------------------------------------------------
    -- 2. Actualizar DEPARTAMENTOS (clave primaria PEDEP_CODIGO)
    -- ------------------------------------------------------------------
    UPDATE PEDEP_DEPAR d
      JOIN tmp_mapa_dep m ON m.viejo = d.PEDEP_CODIGO
       SET d.PEDEP_CODIGO = m.nuevo;

    -- ------------------------------------------------------------------
    -- 3. Actualizar CARGOS: primero la referencia al departamento,
    --    luego el propio código del cargo (clave compuesta)
    -- ------------------------------------------------------------------
    UPDATE PECAR_CARGO c
      JOIN tmp_mapa_dep md ON md.viejo = c.PEDEP_CODIGO
       SET c.PEDEP_CODIGO = md.nuevo;

    UPDATE PECAR_CARGO c
      JOIN tmp_mapa_car mc
             ON mc.dep_nuevo = c.PEDEP_CODIGO          -- departamento ya migrado
            AND mc.car_viejo = c.PECAR_CODIGO
       SET c.PECAR_CODIGO = mc.car_nuevo;

    -- ------------------------------------------------------------------
    -- 4. Limpieza y verificación de integridad referencial
    -- ------------------------------------------------------------------
    DROP TEMPORARY TABLE IF EXISTS tmp_mapa_car;
    DROP TEMPORARY TABLE IF EXISTS tmp_mapa_dep;

    SET FOREIGN_KEY_CHECKS = 1;   -- al volver a activarla se comprueban los nuevos datos

    COMMIT;
END $$

DELIMITER ;

-- ============================================================================
--  Ejecución y verificación (resultados que deben imprimirse)
-- ============================================================================
CALL migrar_codigos_letras();
DROP PROCEDURE IF EXISTS migrar_codigos_letras;

SELECT '=== DEPARTAMENTOS MIGRADOS ===' AS info;
SELECT PEDEP_CODIGO AS codigo, PEDEP_DESCRI AS descripcion
  FROM PEDEP_DEPAR ORDER BY PEDEP_CODIGO;

SELECT '=== CARGOS MIGRADOS ===' AS info;
SELECT c.PEDEP_CODIGO AS depto, d.PEDEP_DESCRI AS departamento,
       c.PECAR_CODIGO AS codigo, c.PECAR_DESCRI AS descripcion
  FROM PECAR_CARGO c
  JOIN PEDEP_DEPAR d ON d.PEDEP_CODIGO = c.PEDEP_CODIGO
 ORDER BY c.PEDEP_CODIGO, c.PECAR_CODIGO;

-- Control de duplicados: DEBE devolver 0 filas
SELECT '=== CONTROL DE DUPLICADOS (debe devolver 0 filas) ===' AS info;
SELECT PEDEP_CODIGO, PECAR_CODIGO, COUNT(*) AS duplicados
  FROM PECAR_CARGO
 GROUP BY PEDEP_CODIGO, PECAR_CODIGO
HAVING COUNT(*) > 1;

-- Integridad referencial: DEBE devolver 0 filas (cargos sin departamento)
SELECT '=== CONTROL DE INTEGRIDAD (debe devolver 0 filas) ===' AS info;
SELECT c.PEDEP_CODIGO, c.PECAR_CODIGO
  FROM PECAR_CARGO c
  LEFT JOIN PEDEP_DEPAR d ON d.PEDEP_CODIGO = c.PEDEP_CODIGO
 WHERE d.PEDEP_CODIGO IS NULL;
