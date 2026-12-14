using System;
using System.Collections.Generic;
using System.ComponentModel.DataAnnotations;
using System.Globalization;
using System.Linq;
using System.Text;

namespace LOGIN_CONMVC_DOTNET_MONGODB_GR02.Models
{
    [Serializable]
    public class Persona
    {
        public string CodigoPersona { get; set; }
        public string NombresPersona { get; set; }
        public string ApellidosPersona { get; set; }
        public string Cedula { get; set; }
        public string Pasaporte { get; set; }
        public string Email { get; set; }
        public string Foto { get; set; }
        public DateTime? FecNacimiento { get; set; }
        public int CargasFam { get; set; }
        public string Discapacidad { get; set; }
    }
    [Serializable]
    public class Perfil
    {
        public string CodPerfil { get; set; }
        public string DescPerfil { get; set; }
        public string ObservacionesPerfil { get; set; }
    }
    [Serializable]
    public class Usuario
    {
        public Persona Persona { get; set; }
        public List<Perfil> Perfiles { get; set; } = new List<Perfil>();
        public string CodEstado { get; set; }
        public string DescEstado { get; set; }
        public DateTime? FechaCrea { get; set; }
        public DateTime? FechaModi { get; set; }
        public string Piefirma { get; set; }
        public string NombreCompleto { get { return ((Persona?.NombresPersona ?? "") + " " + (Persona?.ApellidosPersona ?? "")).Trim(); } }
        public bool Activo
        {
            get
            {
                var estado = new string((DescEstado ?? "").Normalize(NormalizationForm.FormD)
                    .Where(c => CharUnicodeInfo.GetUnicodeCategory(c) != UnicodeCategory.NonSpacingMark).ToArray()).ToUpperInvariant();
                return !new[] { "INACTIV", "BLOQUE", "SUSPEND", "RETIRAD" }.Any(estado.Contains);
            }
        }
    }
    public class LoginFormulario
    {
        [Required(ErrorMessage = "Ingrese el usuario."), StringLength(50)]
        public string Identificacion { get; set; }
        [Required(ErrorMessage = "Ingrese la contraseña."), StringLength(16), DataType(DataType.Password)]
        public string Password { get; set; }
    }
    public class Departamento
    {
        [Required(ErrorMessage = "Ingrese el código."), StringLength(3, MinimumLength = 3, ErrorMessage = "El código debe tener exactamente 3 caracteres.")]
        public string CodigoDepart { get; set; }
        [Required(ErrorMessage = "Ingrese la descripción."), StringLength(50, ErrorMessage = "La descripción no puede superar los 50 caracteres.")]
        public string DescriDeparta { get; set; }
    }
    public class DepartamentoPagina
    {
        public Departamento Formulario { get; set; } = new Departamento();
        public string CodigoOriginal { get; set; }
        public List<Departamento> Departamentos { get; set; } = new List<Departamento>();
    }
    public class DatosEncuesta
    {
        [Required, StringLength(100)] public string Nombre { get; set; }
        [Required, StringLength(100)] public string Apellido { get; set; }
        public string[] ProgLeng { get; set; }
        public string Foto { get; set; }
    }
}
