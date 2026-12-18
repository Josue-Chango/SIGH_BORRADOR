using System;
using System.Diagnostics;
using System.Globalization;
using System.Linq;
using System.Text;
using System.Web.Mvc;
using LOGIN_CONMVC_DOTNET_MONGODB_GR02.Models;
using MongoDB.Driver;

namespace LOGIN_CONMVC_DOTNET_MONGODB_GR02.Controllers
{
    [SesionRequerida]
    public class DepartamentoController : Controller
    {
        private readonly DepartamentoDAO dao = new DepartamentoDAO();
        // Genera el código: las 2 primeras letras de la descripción se mantienen
        // fijas y la tercera se toma de las letras siguientes de la propia
        // palabra; si el código ya existe, pasa a la letra siguiente de la
        // palabra hasta hallar uno libre (ej. "PECHOTES": PEC -> PEH -> PEO ->
        // PET -> ...). Devuelve null si no hay código disponible.
        private string CodigoDesde(string descripcion)
        {
            var letras = LetrasDe(descripcion);
            if (letras == null) return null;
            for (int i = 2; i < letras.Length; i++)
            {
                var codigo = letras.Substring(0, 2) + letras[i];
                if (!dao.Existe(codigo)) return codigo;
            }
            return null;
        }
        // Devuelve las letras de la descripción en mayúsculas y sin acentos,
        // o null si no tiene al menos 3.
        private string LetrasDe(string descripcion)
        {
            if (string.IsNullOrWhiteSpace(descripcion)) return null;
            var letras = new string(descripcion.Normalize(NormalizationForm.FormD)
                .Where(c => CharUnicodeInfo.GetUnicodeCategory(c) != UnicodeCategory.NonSpacingMark && char.IsLetter(c))
                .ToArray()).ToUpperInvariant();
            return letras.Length >= 3 ? letras : null;
        }
        private void Error(Exception ex)
        {
            Trace.TraceError("Error de departamentos: {0}", ex.GetType().Name);
            var escritura = ex as MongoWriteException;
            ModelState.AddModelError("", ex is InvalidOperationException ? ex.Message :
                escritura != null && escritura.WriteError.Category == ServerErrorCategory.DuplicateKey ? "Ya existe un departamento con ese código." :
                "No se pudo realizar la operación. Revise la conexión con MongoDB.");
        }
        private ActionResult Pagina(Departamento d, string original)
        {
            var pagina = new DepartamentoPagina { Formulario = d ?? new Departamento(), CodigoOriginal = original };
            try { pagina.Departamentos = dao.Listar(); }
            catch (Exception ex) when (ex is MongoException || ex is TimeoutException || ex is ArgumentException) { Error(ex); }
            return View("Index", pagina);
        }
        [HttpGet]
        public ActionResult Index(string codigo)
        {
            Departamento d = null;
            if (!string.IsNullOrWhiteSpace(codigo))
            {
                try { d = dao.Buscar(codigo.Trim()); if (d == null) ModelState.AddModelError("", "No se encontró el departamento solicitado."); }
                catch (Exception ex) when (ex is MongoException || ex is TimeoutException || ex is ArgumentException) { Error(ex); }
            }
            return Pagina(d, d?.CodigoDepart);
        }
        [HttpPost, ValidateAntiForgeryToken]
        public ActionResult Guardar([Bind(Prefix = "Formulario")] Departamento formulario, string codigoOriginal)
        {
            formulario.CodigoDepart = formulario.CodigoDepart?.Trim(); formulario.DescriDeparta = formulario.DescriDeparta?.Trim();
            var esNuevo = string.IsNullOrEmpty(codigoOriginal);
            if (esNuevo) formulario.CodigoDepart = CodigoDesde(formulario.DescriDeparta);
            ModelState.Clear(); TryValidateModel(formulario, "Formulario");
            if (esNuevo && string.IsNullOrEmpty(formulario.CodigoDepart))
            {
                ModelState["Formulario.CodigoDepart"]?.Errors.Clear();
                ModelState.AddModelError("Formulario.CodigoDepart", LetrasDe(formulario.DescriDeparta) == null
                    ? "La descripción debe tener al menos 3 letras para generar el código."
                    : "No hay código disponible: todos los códigos generados con las letras de esa descripción ya existen.");
            }
            codigoOriginal = codigoOriginal?.Trim();
            if (ModelState.IsValid)
            {
                try
                {
                    if ((string.IsNullOrEmpty(codigoOriginal) || codigoOriginal != formulario.CodigoDepart) && dao.Existe(formulario.CodigoDepart))
                        ModelState.AddModelError("", "Ya existe un departamento con ese código.");
                    else
                    {
                        if (string.IsNullOrEmpty(codigoOriginal)) dao.Insertar(formulario);
                        else if (!dao.Actualizar(codigoOriginal, formulario)) { ModelState.AddModelError("", "No se encontró el departamento solicitado."); return Pagina(formulario, codigoOriginal); }
                        TempData["Exito"] = "Departamento guardado correctamente.";
                        return RedirectToAction("Index");
                    }
                }
                catch (Exception ex) when (ex is MongoException || ex is TimeoutException || ex is InvalidOperationException || ex is ArgumentException) { Error(ex); }
            }
            return Pagina(formulario, codigoOriginal);
        }
        [HttpPost, ValidateAntiForgeryToken]
        public ActionResult Eliminar(string codigo)
        {
            if (string.IsNullOrWhiteSpace(codigo)) ModelState.AddModelError("", "Indique el código del departamento.");
            else try
            {
                if (dao.Eliminar(codigo.Trim())) { TempData["Exito"] = "Departamento eliminado correctamente."; return RedirectToAction("Index"); }
                ModelState.AddModelError("", "No se encontró el departamento solicitado.");
            }
            catch (Exception ex) when (ex is MongoException || ex is TimeoutException || ex is InvalidOperationException || ex is ArgumentException) { Error(ex); }
            return Pagina(null, null);
        }
    }
}
