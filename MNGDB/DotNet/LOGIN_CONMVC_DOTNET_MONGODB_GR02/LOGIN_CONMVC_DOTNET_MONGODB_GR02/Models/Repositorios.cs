using System;
using System.Collections.Generic;
using System.Configuration;
using System.Linq;
using MongoDB.Bson;
using MongoDB.Driver;

namespace LOGIN_CONMVC_DOTNET_MONGODB_GR02.Models
{
    public static class ConexionBD
    {
        private static readonly Lazy<IMongoDatabase> Base = new Lazy<IMongoDatabase>(() =>
        {
            var uri = Environment.GetEnvironmentVariable("DB_URL") ?? ConfigurationManager.AppSettings["MongoDB.Uri"];
            var nombre = Environment.GetEnvironmentVariable("DB_NAME") ?? ConfigurationManager.AppSettings["MongoDB.Database"];
            var settings = MongoClientSettings.FromConnectionString(uri);
            settings.ServerSelectionTimeout = TimeSpan.FromSeconds(10);
            settings.ConnectTimeout = TimeSpan.FromSeconds(10);
            return new MongoClient(settings).GetDatabase(nombre);
        });
        public static IMongoDatabase Obtener() { return Base.Value; }
    }
    public class UsuarioDAO
    {
        private static string Texto(BsonDocument d, string campo) { return d.GetValue(campo, BsonNull.Value).IsBsonNull ? null : d[campo].AsString; }
        private static DateTime? Fecha(BsonDocument d, string campo) { var v = d.GetValue(campo, BsonNull.Value); return v.IsBsonDateTime ? (DateTime?)v.ToUniversalTime() : null; }
        public Usuario Autenticar(string identificacion, string password)
        {
            if (string.IsNullOrWhiteSpace(identificacion) || string.IsNullOrEmpty(password)) return null;
            var db = ConexionBD.Obtener();
            var u = db.GetCollection<BsonDocument>("XEUSU_USUAR").Find(new BsonDocument("_id", password)).FirstOrDefault();
            if (u == null) return null;
            var codigo = Texto(u, "PEPER_CODIGO");
            var login = db.GetCollection<BsonDocument>("XEUSU_LOGIN").Find(new BsonDocument { { "_id", identificacion.Trim() }, { "XEUSU_PASWD", password } }).FirstOrDefault();
            if (login == null && codigo != identificacion.Trim()) return null;
            var p = db.GetCollection<BsonDocument>("PEPER_PERSO").Find(new BsonDocument("_id", codigo)).FirstOrDefault();
            if (p == null) return null;
            var estado = db.GetCollection<BsonDocument>("XEEST_ESTAD").Find(new BsonDocument("_id", u.GetValue("XEEST_CODIGO", BsonNull.Value))).FirstOrDefault();
            var usuario = new Usuario {
                CodEstado = Texto(u, "XEEST_CODIGO"), DescEstado = estado == null ? null : Texto(estado, "XEEST_DESCRI"),
                FechaCrea = Fecha(u, "XEUSU_FECCRE"), FechaModi = Fecha(u, "XEUSU_FECMOD"), Piefirma = Texto(u, "XEUSU_PIEFIR"),
                Persona = new Persona { CodigoPersona = codigo, NombresPersona = Texto(p, "PEPER_NOMBRE"), ApellidosPersona = Texto(p, "PEPER_APELLI"),
                    Cedula = Texto(p, "PEPER_CEDULA"), Pasaporte = Texto(p, "PEPER_PASAPO"), Email = Texto(p, "PEPER_EMAIL"), Foto = Texto(p, "PEPER_FOTO"),
                    FecNacimiento = Fecha(p, "PEPER_FECNAC"), CargasFam = p.GetValue("PEPER_CARFAM", 0).ToInt32(), Discapacidad = Texto(p, "PEPER_DISC") }
            };
            var hoy = TimeZoneInfo.ConvertTimeBySystemTimeZoneId(DateTime.UtcNow, "SA Pacific Standard Time").Date;
            var inicioDia = TimeZoneInfo.ConvertTimeToUtc(hoy, TimeZoneInfo.FindSystemTimeZoneById("SA Pacific Standard Time"));
            var filtro = new BsonDocument { { "XEUSU_PASWD", password }, { "$or", new BsonArray {
                new BsonDocument("XEUXP_FECRET", BsonNull.Value), new BsonDocument("XEUXP_FECRET", new BsonDocument("$gte", new BsonDateTime(inicioDia))) } } };
            foreach (var relacion in db.GetCollection<BsonDocument>("XEUXP_USUPE").Find(filtro).ToList())
            {
                var perfil = db.GetCollection<BsonDocument>("XEPER_PERFI").Find(new BsonDocument("_id", relacion["XEPER_CODIGO"])).FirstOrDefault();
                if (perfil != null) usuario.Perfiles.Add(new Perfil { CodPerfil = Texto(perfil, "_id"), DescPerfil = Texto(perfil, "XEPER_DESCRI"), ObservacionesPerfil = Texto(perfil, "XEPER_OBSER") });
            }
            usuario.Perfiles = usuario.Perfiles.OrderBy(pf => pf.DescPerfil).ToList();
            return usuario;
        }
    }
    public class DepartamentoDAO
    {
        private IMongoCollection<BsonDocument> Coleccion { get { return ConexionBD.Obtener().GetCollection<BsonDocument>("PEDEP_DEPAR"); } }
        private static BsonDocument Filtro(string codigo) { return new BsonDocument("PEDEP_CODIGO", codigo); }
        private static Departamento Mapear(BsonDocument d) { return new Departamento { CodigoDepart = d["PEDEP_CODIGO"].AsString, DescriDeparta = d["PEDEP_DESCRI"].AsString }; }
        public List<Departamento> Listar() { return Coleccion.Find(new BsonDocument()).Sort(new BsonDocument("PEDEP_CODIGO", 1)).ToList().Select(Mapear).ToList(); }
        public Departamento Buscar(string codigo) { var d = Coleccion.Find(Filtro(codigo)).FirstOrDefault(); return d == null ? null : Mapear(d); }
        public bool Existe(string codigo) { return Coleccion.Find(Filtro(codigo)).Limit(1).FirstOrDefault() != null; }
        private void ComprobarCargos(string codigo)
        {
            if (ConexionBD.Obtener().GetCollection<BsonDocument>("PECAR_CARGO").Find(Filtro(codigo)).Limit(1).FirstOrDefault() != null)
                throw new InvalidOperationException("No se puede eliminar ni cambiar el código del departamento porque tiene cargos asociados.");
        }
        public void Insertar(Departamento d) { Coleccion.InsertOne(new BsonDocument { { "PEDEP_CODIGO", d.CodigoDepart }, { "PEDEP_DESCRI", d.DescriDeparta } }); }
        public bool Actualizar(string original, Departamento d)
        {
            if (original != d.CodigoDepart) ComprobarCargos(original);
            return Coleccion.UpdateOne(Filtro(original), new BsonDocument("$set", new BsonDocument { { "PEDEP_CODIGO", d.CodigoDepart }, { "PEDEP_DESCRI", d.DescriDeparta } })).MatchedCount > 0;
        }
        public bool Eliminar(string codigo) { ComprobarCargos(codigo); return Coleccion.DeleteOne(Filtro(codigo)).DeletedCount > 0; }
    }
}
