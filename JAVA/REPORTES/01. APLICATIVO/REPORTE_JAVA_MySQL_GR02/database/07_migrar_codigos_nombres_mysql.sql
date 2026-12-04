-- ============================================================================
--  MIGRACIÓN DE CÓDIGOS — SEGUNDA FASE
--  Renombra las descripciones a los nombres definitivos ("Farmacia",
--  "Enfermeria", ...) y recalcula los códigos sobre esos NOMBRES NUEVOS;
--  además confirma los códigos de los CARGOS en letras (3 primeras letras
--  del nombre del cargo).
--
--  Base de datos : sigh_gr02 (MySQL)
--  Tablas        : PEDEP_DEPAR (Departamentos) y PECAR_CARGO (Cargos)
--  Fecha         : 27/11/2026
--  Requiere      : haber ejecutado 06_migrar_codigos_letras_mysql.sql
-- ============================================================================
--
--  Regla aplicada (misma del aplicativo, ver GeneradorCodigos.java):
--    - Código nuevo = 3 primeras letras del nombre.
--    - Si ya existe, se toma la SIGUIENTE LETRA que le sigue en el nombre
--      hasta que quede único (ej.: Administracion → ADM ocupado → ADI).
--    - En los CARGOS la unicidad es DENTRO de cada departamento.
--    - Orden de asignación: Admision primero toma ADM (por eso
--      Administracion pasa a ADI, como quedó en el aplicativo .NET).
--
--  DEPARTAMENTOS (viejo → nuevo nombre y código)
--    DEA  "Departamento de Farmacia"       → "Farmacia"        → FAR
--    DEE  "Departamento de Facturacion"    → "Facturacion"     → FAC
--    DEM  "Departamento de Admision"       → "Admision"        → ADM
--    DEP  "Departamento de Enfermeria"     → "Enfermeria"      → ENF
--    DER  "Departamento de Laboratorio"    → "Laboratorio"     → LAB
--    DET  "Departamento de Administracion" → "Administracion"  → ADI (ADM ocupado)
--    MED  "Medicina"                       → (sin cambio)      → MED
--
--  CARGOS (depto-viejo/cargo-viejo → depto-nuevo/cargo-nuevo)
--    DEA-QUI Quimico Farmaceutico      → FAR-QUI
--    DEA-TEC Tecnico en Farmacia       → FAR-TEC
--    DEM-JEF Jefe de Admision          → ADM-JEF
--    DEM-ADM Admisor                   → ADM-ADM
--    DEP-ENF Enfermera Jefe            → ENF-ENF
--    DEP-ENE Enfermera Asistencial     → ENF-ENE
--    DEP-TEC Tecnico en Enfermeria     → ENF-TEC
--    DER-BIO Bioquimico                → LAB-BIO
--    DER-TEC Tecnico de Laboratorio    → LAB-TEC
--    DET-JEF Jefe de Administracion    → ADI-JEF
--    DET-ANA Analista Administrativo   → ADI-ANA
--    DET-ASI Asistente Administrativo  → ADI-ASI
--    DEE-JEF Jefe de Facturacion       → FAC-JEF
--    DEE-FAC Facturador                → FAC-FAC
--    DEE-CAJ Cajero                    → FAC-CAJ
--    MED-MED Medico Jefe del Departamento → MED-MED (sin cambio)
--    MED-MEI Medico Especialista          → MED-MEI (sin cambio)
--    MED-MEC Medico General               → MED-MEC (sin cambio)
--    MED-MEO Medico Residente             → MED-MEO (sin cambio)
--
--  TRANSACCIONAL: si algo falla, se revierte todo. Ejecutar UNA sola vez.
-- ============================================================================

USE sigh_gr02;

DELIMITER $$

DROP PROCEDURE IF EXISTS migrar_codigos_nombres $$
CREATE PROCEDURE migrar_codigos_nombres()
BEGIN
    -- Si algo falla: revertir TODO y propagar el error original.
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        SET FOREIGN_KEY_CHECKS = 1;
        RESIGNAL;
    END;

    START TRANSACTION;
    SET FOREIGN_KEY_CHECKS = 0;

    -- ------------------------------------------------------------------
    -- 1. Nombres definitivos de los departamentos
    -- ------------------------------------------------------------------
    UPDATE PEDEP_DEPAR SET PEDEP_DESCRI = 'Farmacia'        WHERE PEDEP_CODIGO = 'DEA';
    UPDATE PEDEP_DEPAR SET PEDEP_DESCRI = 'Facturacion'     WHERE PEDEP_CODIGO = 'DEE';
    UPDATE PEDEP_DEPAR SET PEDEP_DESCRI = 'Admision'        WHERE PEDEP_CODIGO = 'DEM';
    UPDATE PEDEP_DEPAR SET PEDEP_DESCRI = 'Enfermeria'      WHERE PEDEP_CODIGO = 'DEP';
    UPDATE PEDEP_DEPAR SET PEDEP_DESCRI = 'Laboratorio'     WHERE PEDEP_CODIGO = 'DER';
    UPDATE PEDEP_DEPAR SET PEDEP_DESCRI = 'Administracion'  WHERE PEDEP_CODIGO = 'DET';

    -- ------------------------------------------------------------------
    -- 2. Mapas de conversión (código actual → código nuevo)
    --    (se limpian primero por si una ejecución anterior falló a medias)
    -- ------------------------------------------------------------------
    DROP TEMPORARY TABLE IF EXISTS tmp_mapa_dep;
    DROP TEMPORARY TABLE IF EXISTS tmp_mapa_car;
    CREATE TEMPORARY TABLE tmp_mapa_dep (
        viejo CHAR(3) PRIMARY KEY,
        nuevo CHAR(3) NOT NULL UNIQUE);
    INSERT INTO tmp_mapa_dep (viejo, nuevo) VALUES
        ('DEA', 'FAR'),   -- Farmacia
        ('DEE', 'FAC'),   -- Facturacion
        ('DEM', 'ADM'),   -- Admision
        ('DEP', 'ENF'),   -- Enfermeria
        ('DER', 'LAB'),   -- Laboratorio
        ('DET', 'ADI'),   -- Administracion (ADM ocupado por Admision)
        ('MED', 'MED');   -- Medicina (sin cambio)

    CREATE TEMPORARY TABLE tmp_mapa_car (
        dep_viejo CHAR(3) NOT NULL,
        car_viejo CHAR(3) NOT NULL,
        dep_nuevo CHAR(3) NOT NULL,
        car_nuevo CHAR(3) NOT NULL,
        PRIMARY KEY (dep_viejo, car_viejo));
    INSERT INTO tmp_mapa_car (dep_viejo, car_viejo, dep_nuevo, car_nuevo) VALUES
        ('DEA','QUI','FAR','QUI'),   -- Quimico Farmaceutico
        ('DEA','TEC','FAR','TEC'),   -- Tecnico en Farmacia
        ('DEM','JEF','ADM','JEF'),   -- Jefe de Admision
        ('DEM','ADM','ADM','ADM'),   -- Admisor
        ('DEP','ENF','ENF','ENF'),   -- Enfermera Jefe
        ('DEP','ENE','ENF','ENE'),   -- Enfermera Asistencial
        ('DEP','TEC','ENF','TEC'),   -- Tecnico en Enfermeria
        ('DER','BIO','LAB','BIO'),   -- Bioquimico
        ('DER','TEC','LAB','TEC'),   -- Tecnico de Laboratorio
        ('DET','JEF','ADI','JEF'),   -- Jefe de Administracion
        ('DET','ANA','ADI','ANA'),   -- Analista Administrativo
        ('DET','ASI','ADI','ASI'),   -- Asistente Administrativo
        ('DEE','JEF','FAC','JEF'),   -- Jefe de Facturacion
        ('DEE','FAC','FAC','FAC'),   -- Facturador
        ('DEE','CAJ','FAC','CAJ');   -- Cajero
        -- MED-MED, MED-MEI, MED-MEC y MED-MEO no cambian.

    -- ------------------------------------------------------------------
    -- 3. Actualizar DEPARTAMENTOS
    -- ------------------------------------------------------------------
    UPDATE PEDEP_DEPAR d
      JOIN tmp_mapa_dep m ON m.viejo = d.PEDEP_CODIGO
       SET d.PEDEP_CODIGO = m.nuevo;

    -- ------------------------------------------------------------------
    -- 4. Actualizar CARGOS: referencia al departamento y código propio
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
    -- 5. Limpieza y verificación de integridad referencial
    -- ------------------------------------------------------------------
    DROP TEMPORARY TABLE IF EXISTS tmp_mapa_car;
    DROP TEMPORARY TABLE IF EXISTS tmp_mapa_dep;

    SET FOREIGN_KEY_CHECKS = 1;

    COMMIT;
END $$

DELIMITER ;

-- ============================================================================
--  Ejecución y verificación (resultados que deben imprimirse)
-- ============================================================================
CALL migrar_codigos_nombres();
DROP PROCEDURE IF EXISTS migrar_codigos_nombres;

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
