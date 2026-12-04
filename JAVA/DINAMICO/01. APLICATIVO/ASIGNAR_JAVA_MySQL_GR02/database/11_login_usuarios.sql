/* ============================================================
   11_login_usuarios.sql
   Login por USUARIO generado por defecto para cada cuenta
   ------------------------------------------------------------
   - Crea XEUSU_LOGIN: el «usuario» de acceso de cada cuenta.
   - Regla: primera letra de las primeras dos palabras de los
     nombres + primer apellido completo, en minúsculas y sin
     tildes. Si ya existe se agrega contador: amcalero2, amcalero3...
     Ejemplos:
       JOSUE CHANGO        -> jchango
       MARIA PEREZ         -> mperez
       CARLOS GOMEZ        -> cgomez
       MARIA JOSE CHANGO   -> mjchango
   - Genera el usuario de las cuentas que ya existen.

   Idempotente; no modifica ninguna tabla existente. La aplicación
   acepta el login con este usuario o con el PEPER_CODIGO clásico.
   ============================================================ */

USE sigh_gr02;

CREATE TABLE IF NOT EXISTS XEUSU_LOGIN
(
    XEUSU_PASWD VARCHAR(16) NOT NULL,
    XEUSU_LOGIN VARCHAR(20) NOT NULL,
    PRIMARY KEY (XEUSU_PASWD),
    UNIQUE KEY UQ_XEUSU_LOGIN (XEUSU_LOGIN),
    CONSTRAINT FK_XR_XEUSU_LOGIN FOREIGN KEY (XEUSU_PASWD)
        REFERENCES XEUSU_USUAR (XEUSU_PASWD)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;
/* Charset/collation heredados de la base (compatibles con la FK). */

/*==============================================================*/
/* Usuario de las cuentas existentes                            */
/*==============================================================*/
INSERT INTO XEUSU_LOGIN (XEUSU_PASWD, XEUSU_LOGIN)
SELECT 'Admin123', 'jchango' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEUSU_LOGIN WHERE XEUSU_LOGIN = 'jchango');

INSERT INTO XEUSU_LOGIN (XEUSU_PASWD, XEUSU_LOGIN)
SELECT 'User1234', 'mperez' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEUSU_LOGIN WHERE XEUSU_LOGIN = 'mperez');

INSERT INTO XEUSU_LOGIN (XEUSU_PASWD, XEUSU_LOGIN)
SELECT 'Bloqueado1', 'cgomez' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEUSU_LOGIN WHERE XEUSU_LOGIN = 'cgomez');

INSERT INTO XEUSU_LOGIN (XEUSU_PASWD, XEUSU_LOGIN)
SELECT 'Prueba123', 'mjchango' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM XEUSU_LOGIN WHERE XEUSU_LOGIN = 'mjchango');

COMMIT;

/*==============================================================*/
/* VERIFICACIÓN (opcional)                                      */
/*==============================================================*/
SELECT l.XEUSU_LOGIN AS USUARIO_DE_ACCESO, p.PEPER_CODIGO AS CODIGO,
       p.PEPER_NOMBRE, p.PEPER_APELLI
FROM XEUSU_LOGIN l
INNER JOIN XEUSU_USUAR u ON u.XEUSU_PASWD = l.XEUSU_PASWD
INNER JOIN PEPER_PERSO p ON p.PEPER_CODIGO = u.PEPER_CODIGO
ORDER BY l.XEUSU_LOGIN;
