/*==============================================================*/
/* SIGH - Subsistema de Seguridad + Personal (MongoDB Atlas)     */
/*                                                               */
/* Equivalente NoSQL de los scripts MySQL:                       */
/*   01_seguridad_tablas.sql  -> colecciones + validadores       */
/*   02_seguridad_datos_prueba.sql -> catalogos, personas,       */
/*                                    usuarios, perfiles         */
/*   03_personal_departamento_datos_prueba.sql -> PEDEP_DEPAR    */
/*                                                               */
/* Ejecutar con mongosh:                                         */
/*   mongosh "mongodb+srv://GR02:admin123@cluster0.v2radl0.mongodb.net/" \  */
/*     --file 01_seguridad_personal_mongo.js                     */
/*                                                               */
/* La base de datos queda: sigh_gr02                             */
/*==============================================================*/

const BASE = 'sigh_gr02';
const db = db.getSiblingDB(BASE);

/* Borrar la base si existe para poder re-ejecutar */
db.dropDatabase();

/*==============================================================*/
/* Colecciones con validador $jsonSchema (equivale a NOT NULL   */
/* y a la longitud maxima de cada columna del DDL)              */
/*==============================================================*/

function crear(nombre, esquema) {
  db.createCollection(nombre, { validator: { $jsonSchema: esquema } });
}

/*==================== Catalogos ====================*/
crear('PEESC_ESTCIV', {
  bsonType: 'object', required: ['_id', 'PEESC_DESCRI'],
  properties: {
    _id: { bsonType: 'string', maxLength: 1 },
    PEESC_DESCRI: { bsonType: 'string', maxLength: 50 }
  }
});

crear('PEGEN_GENERO', {
  bsonType: 'object', required: ['_id', 'PEGEN_DESCRI'],
  properties: {
    _id: { bsonType: 'string', maxLength: 1 },
    PEGEN_DESCRI: { bsonType: 'string', maxLength: 50 }
  }
});

crear('XEEST_ESTAD', {
  bsonType: 'object', required: ['_id', 'XEEST_DESCRI'],
  properties: {
    _id: { bsonType: 'string', maxLength: 1 },
    XEEST_DESCRI: { bsonType: 'string', maxLength: 50 }
  }
});

crear('XESIS_SISTE', {
  bsonType: 'object', required: ['_id', 'XESIS_DESCRI'],
  properties: {
    _id: { bsonType: 'string', maxLength: 1 },
    XESIS_DESCRI: { bsonType: 'string', maxLength: 50 }
  }
});

/*==================== Seguridad ====================*/
crear('XEPER_PERFI', {
  bsonType: 'object', required: ['_id', 'XEPER_DESCRI'],
  properties: {
    _id: { bsonType: 'string', maxLength: 8 },
    XEPER_DESCRI: { bsonType: 'string', maxLength: 100 },
    XEPER_OBSER: { bsonType: 'string' }
  }
});

crear('XEOPC_OPCIO', {
  bsonType: 'object', required: ['_id', 'XESIS_CODIGO', 'XEOPC_DESCRI'],
  properties: {
    _id: { bsonType: 'string', maxLength: 3 },
    XESIS_CODIGO: { bsonType: 'string', maxLength: 1 },
    XEOPC_DESCRI: { bsonType: 'string', maxLength: 100 }
  }
});

crear('PEPER_PERSO', {
  bsonType: 'object',
  required: ['_id', 'PEGEN_CODIGO', 'PEPER_APELLI', 'PEPER_NOMBRE',
             'PEPER_FECNAC', 'PEPER_CARFAM', 'PEPER_FOTO', 'PEPER_DISC'],
  properties: {
    _id: { bsonType: 'string', maxLength: 10 },
    PEGEN_CODIGO: { bsonType: 'string', maxLength: 1 },
    PEESC_CODIGO: { bsonType: 'string', maxLength: 1 },
    PEPER_APELLI: { bsonType: 'string', maxLength: 50 },
    PEPER_NOMBRE: { bsonType: 'string', maxLength: 50 },
    PEPER_FECNAC: { bsonType: 'date' },
    PEPER_CEDULA: { bsonType: ['string', 'null'], maxLength: 10 },
    PEPER_PASAPO: { bsonType: ['string', 'null'], maxLength: 15 },
    PEPER_EMAIL: { bsonType: ['string', 'null'], maxLength: 50 },
    PEPER_CARFAM: { bsonType: ['int', 'double'] },
    PEPER_FOTO: { bsonType: 'string', maxLength: 100 },
    PEPER_DISC: { bsonType: 'string', maxLength: 1 }
  }
});

crear('XEUSU_LOGIN', {
  bsonType: 'object', required: ['_id', 'XEUSU_PASWD'],
  properties: {
    _id: { bsonType: 'string', maxLength: 20 },   // XEUSU_LOGIN (Ej.: jchango)
    XEUSU_PASWD: { bsonType: 'string', maxLength: 16 }
  }
});

/* La clave primaria del USUARIO en el diagrama es la contrasena   */
/* (XEUSU_PASWD), por eso se usa como _id, igual que en el DDL.    */
crear('XEUSU_USUAR', {
  bsonType: 'object',
  required: ['_id', 'XEEST_CODIGO', 'PEPER_CODIGO',
             'XEUSU_FECCRE', 'XEUSU_FECMOD', 'XEUSU_PIEFIR'],
  properties: {
    _id: { bsonType: 'string', maxLength: 16 },
    XEEST_CODIGO: { bsonType: 'string', maxLength: 1 },
    PEPER_CODIGO: { bsonType: 'string', maxLength: 10 },
    XEUSU_FECCRE: { bsonType: 'date' },
    XEUSU_FECMOD: { bsonType: 'date' },
    XEUSU_PIEFIR: { bsonType: 'string', maxLength: 100 }
  }
});

crear('XEUXP_USUPE', {
  bsonType: 'object', required: ['XEUSU_PASWD', 'XEPER_CODIGO', 'XEUXP_FECASI'],
  properties: {
    XEUSU_PASWD: { bsonType: 'string', maxLength: 16 },
    XEPER_CODIGO: { bsonType: 'string', maxLength: 8 },
    XEUXP_FECASI: { bsonType: 'date' },
    XEUXP_FECRET: { bsonType: ['date', 'null'] }
  }
});

crear('XEOXP_OPCPE', {
  bsonType: 'object', required: ['XEOPC_CODIGO', 'XEPER_CODIGO', 'XEOXP_FECASI'],
  properties: {
    XEOPC_CODIGO: { bsonType: 'string', maxLength: 3 },
    XEPER_CODIGO: { bsonType: 'string', maxLength: 8 },
    XEOXP_FECASI: { bsonType: 'date' },
    XEOXP_FECRET: { bsonType: ['date', 'null'] }
  }
});

/*==================== Personal ====================*/
crear('PEDEP_DEPAR', {
  bsonType: 'object', required: ['PEDEP_CODIGO', 'PEDEP_DESCRI'],
  properties: {
    PEDEP_CODIGO: { bsonType: 'string', maxLength: 3 },
    PEDEP_DESCRI: { bsonType: 'string', maxLength: 50 }
  }
});

crear('PECAR_CARGO', {
  bsonType: 'object', required: ['PECAR_CODIGO', 'PECAR_DESCRI', 'PEDEP_CODIGO'],
  properties: {
    PECAR_CODIGO: { bsonType: 'string', maxLength: 3 },
    PECAR_DESCRI: { bsonType: 'string', maxLength: 50 },
    PEDEP_CODIGO: { bsonType: 'string', maxLength: 3 }
  }
});

/*==============================================================*/
/* Indices unicos (equivale a PRIMARY KEY / UNIQUE)             */
/*==============================================================*/
function unicoParcial(coleccion, campo, nombre) {
  db.getCollection(coleccion).createIndex(
    { [campo]: 1 },
    { name: nombre, unique: true,
      partialFilterExpression: { [campo]: { $type: 'string' } } });
}

unicoParcial('PEPER_PERSO', 'PEPER_CEDULA', 'AK_PEPER_CEDULA');
unicoParcial('PEPER_PERSO', 'PEPER_PASAPO', 'AK_PEPER_PASAPO');
unicoParcial('PEPER_PERSO', 'PEPER_EMAIL', 'AK_PEPER_EMAIL');
db.getCollection('XEUSU_LOGIN').createIndex(
  { XEUSU_PASWD: 1 }, { name: 'PK_XEUSU_PASWD', unique: true });

db.getCollection('PEDEP_DEPAR').createIndex(
  { PEDEP_CODIGO: 1 }, { name: 'PK_PEDEP_CODIGO', unique: true });
db.getCollection('XEUXP_USUPE').createIndex(
  { XEUSU_PASWD: 1, XEPER_CODIGO: 1, XEUXP_FECASI: 1 },
  { name: 'PK_XEUXP', unique: true });
db.getCollection('XEOXP_OPCPE').createIndex(
  { XEOPC_CODIGO: 1, XEPER_CODIGO: 1, XEOXP_FECASI: 1 },
  { name: 'PK_XEOXP', unique: true });
db.getCollection('PECAR_CARGO').createIndex(
  { PECAR_CODIGO: 1 }, { name: 'PK_PECAR_CODIGO', unique: true });

/*==============================================================*/
/* Datos de prueba                                              */
/*==============================================================*/
const hoy = new Date();
hoy.setHours(0, 0, 0, 0);

db.getCollection('PEESC_ESTCIV').insertMany([
  { _id: 'S', PEESC_DESCRI: 'SOLTERO' },
  { _id: 'C', PEESC_DESCRI: 'CASADO' },
  { _id: 'V', PEESC_DESCRI: 'VIUDO' }
]);

db.getCollection('PEGEN_GENERO').insertMany([
  { _id: 'M', PEGEN_DESCRI: 'MASCULINO' },
  { _id: 'F', PEGEN_DESCRI: 'FEMENINO' }
]);

db.getCollection('XEEST_ESTAD').insertMany([
  { _id: 'A', XEEST_DESCRI: 'ACTIVO' },
  { _id: 'I', XEEST_DESCRI: 'INACTIVO' },
  { _id: 'B', XEEST_DESCRI: 'BLOQUEADO' }
]);

db.getCollection('XESIS_SISTE').insertMany([
  { _id: 'S', XESIS_DESCRI: 'SIGH' }
]);

db.getCollection('XEPER_PERFI').insertMany([
  { _id: 'ADMIN', XEPER_DESCRI: 'Administrador', XEPER_OBSER: 'Acceso total al sistema' },
  { _id: 'MEDICO', XEPER_DESCRI: 'Médico', XEPER_OBSER: 'Acceso al módulo clínico' },
  { _id: 'USUARIO', XEPER_DESCRI: 'Usuario', XEPER_OBSER: 'Acceso básico al sistema' }
]);

db.getCollection('XEOPC_OPCIO').insertMany([
  { _id: '001', XESIS_CODIGO: 'S', XEOPC_DESCRI: 'Inicio' },
  { _id: '002', XESIS_CODIGO: 'S', XEOPC_DESCRI: 'Gestión de usuarios' },
  { _id: '003', XESIS_CODIGO: 'S', XEOPC_DESCRI: 'Gestión de perfiles' },
  { _id: '004', XESIS_CODIGO: 'S', XEOPC_DESCRI: 'Historia clínica' }
]);

db.getCollection('PEPER_PERSO').insertMany([
  { _id: 'P000000001', PEGEN_CODIGO: 'M', PEESC_CODIGO: 'S',
    PEPER_APELLI: 'CHANGO', PEPER_NOMBRE: 'JOSUE',
    PEPER_FECNAC: ISODate('2000-05-10T00:00:00Z'),
    PEPER_CEDULA: '0102030405', PEPER_PASAPO: null,
    PEPER_EMAIL: 'josue.chango@example.com',
    PEPER_CARFAM: 0, PEPER_FOTO: 'josue1.jpeg', PEPER_DISC: 'N' },
  { _id: 'P000000002', PEGEN_CODIGO: 'F', PEESC_CODIGO: 'C',
    PEPER_APELLI: 'PEREZ', PEPER_NOMBRE: 'MARIA',
    PEPER_FECNAC: ISODate('1995-08-20T00:00:00Z'),
    PEPER_CEDULA: '0987654321', PEPER_PASAPO: null,
    PEPER_EMAIL: 'maria.perez@example.com',
    PEPER_CARFAM: 2, PEPER_FOTO: 'monster1.jpeg', PEPER_DISC: 'N' },
  { _id: 'P000000003', PEGEN_CODIGO: 'M', PEESC_CODIGO: 'S',
    PEPER_APELLI: 'GOMEZ', PEPER_NOMBRE: 'CARLOS',
    PEPER_FECNAC: ISODate('1988-01-15T00:00:00Z'),
    PEPER_CEDULA: null, PEPER_PASAPO: 'AB1234567',
    PEPER_EMAIL: 'carlos.gomez@example.com',
    PEPER_CARFAM: 1, PEPER_FOTO: 'monster2.jpeg', PEPER_DISC: 'N' }
]);

db.getCollection('XEUSU_USUAR').insertMany([
  { _id: 'Admin123', XEEST_CODIGO: 'A', PEPER_CODIGO: 'P000000001',
    XEUSU_FECCRE: hoy, XEUSU_FECMOD: hoy, XEUSU_PIEFIR: 'firmas/josue.png' },
  { _id: 'User1234', XEEST_CODIGO: 'A', PEPER_CODIGO: 'P000000002',
    XEUSU_FECCRE: hoy, XEUSU_FECMOD: hoy, XEUSU_PIEFIR: 'firmas/maria.png' },
  { _id: 'Bloqueado1', XEEST_CODIGO: 'B', PEPER_CODIGO: 'P000000003',
    XEUSU_FECCRE: hoy, XEUSU_FECMOD: hoy, XEUSU_PIEFIR: 'firmas/carlos.png' }
]);

db.getCollection('XEUXP_USUPE').insertMany([
  { XEUSU_PASWD: 'Admin123', XEPER_CODIGO: 'ADMIN', XEUXP_FECASI: hoy, XEUXP_FECRET: null },
  { XEUSU_PASWD: 'User1234', XEPER_CODIGO: 'USUARIO', XEUXP_FECASI: hoy, XEUXP_FECRET: null },
  { XEUSU_PASWD: 'Bloqueado1', XEPER_CODIGO: 'USUARIO', XEUXP_FECASI: hoy, XEUXP_FECRET: null }
]);

db.getCollection('XEOXP_OPCPE').insertMany([
  { XEOPC_CODIGO: '001', XEPER_CODIGO: 'ADMIN', XEOXP_FECASI: hoy, XEOXP_FECRET: null },
  { XEOPC_CODIGO: '002', XEPER_CODIGO: 'ADMIN', XEOXP_FECASI: hoy, XEOXP_FECRET: null },
  { XEOPC_CODIGO: '003', XEPER_CODIGO: 'ADMIN', XEOXP_FECASI: hoy, XEOXP_FECRET: null },
  { XEOPC_CODIGO: '004', XEPER_CODIGO: 'ADMIN', XEOXP_FECASI: hoy, XEOXP_FECRET: null },
  { XEOPC_CODIGO: '001', XEPER_CODIGO: 'USUARIO', XEOXP_FECASI: hoy, XEOXP_FECRET: null },
  { XEOPC_CODIGO: '001', XEPER_CODIGO: 'MEDICO', XEOXP_FECASI: hoy, XEOXP_FECRET: null },
  { XEOPC_CODIGO: '004', XEPER_CODIGO: 'MEDICO', XEOXP_FECASI: hoy, XEOXP_FECRET: null }
]);

/* Usuario de acceso de cada cuenta (equivale a 11_login_usuarios.sql):
   regla: inicial(es) del nombre + primer apellido, en minusculas.     */
db.getCollection('XEUSU_LOGIN').insertMany([
  { _id: 'jchango', XEUSU_PASWD: 'Admin123' },
  { _id: 'mperez', XEUSU_PASWD: 'User1234' },
  { _id: 'cgomez', XEUSU_PASWD: 'Bloqueado1' }
]);

db.getCollection('PEDEP_DEPAR').insertMany([
  { PEDEP_CODIGO: 'VEN', PEDEP_DESCRI: 'VENTAS' },
  { PEDEP_CODIGO: 'TAL', PEDEP_DESCRI: 'TALENTO HUMANO' },
  { PEDEP_CODIGO: 'CON', PEDEP_DESCRI: 'CONTABILIDAD' },
  { PEDEP_CODIGO: 'SIS', PEDEP_DESCRI: 'SISTEMAS' },
  { PEDEP_CODIGO: 'MAR', PEDEP_DESCRI: 'MARKETING' }
]);

/* Cargos con departamento asociado: demuestran la integridad     */
/* referencial que en MySQL hacia la FK de PECAR_CARGO.           */
db.getCollection('PECAR_CARGO').insertMany([
  { PECAR_CODIGO: '001', PECAR_DESCRI: 'JEFE DE VENTAS', PEDEP_CODIGO: 'VEN' },
  { PECAR_CODIGO: '002', PECAR_DESCRI: 'ASISTENTE CONTABLE', PEDEP_CODIGO: 'CON' }
]);

/*==============================================================*/
/* Usuarios de prueba                                           */
/*--------------------------------------------------------------*/
/* ADMIN     -> usuario jchango / P000000001  / Admin123           */
/* USUARIO   -> usuario mperez  / P000000002  / User1234           */
/* BLOQUEADO -> usuario cgomez  / P000000003  / Bloqueado1         */
/*==============================================================*/
print('Base ' + BASE + ' creada en MongoDB Atlas.');
db.getCollectionNames().forEach(function (c) {
  print('  ' + c + ': ' + db.getCollection(c).countDocuments() + ' documentos');
});
