using System;
using System.Diagnostics;
using System.Web.Mvc;
using LOGIN_CONMVC_DOTNET_MONGODB_GR02.Models;
using MongoDB.Driver;

namespace LOGIN_CONMVC_DOTNET_MONGODB_GR02.Controllers
{
    [SesionRequerida]
    public class DepartamentoController : Controller
    {
        private readonly DepartamentoDAO dao = new DepartamentoDAO();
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
            ModelState.Clear(); TryValidateModel(formulario, "Formulario");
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
