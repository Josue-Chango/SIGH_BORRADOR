using System.IO;
using System.Web.Mvc;
using LOGIN_CONMVC_DOTNET_MONGODB_GR02.Models;
namespace LOGIN_CONMVC_DOTNET_MONGODB_GR02.Controllers
{
    [SesionRequerida]
    public class EncuestaController : Controller
    {
        [HttpGet] public ActionResult Index() { return View(new DatosEncuesta()); }
        [HttpPost, ValidateAntiForgeryToken]
        public ActionResult Resultado(DatosEncuesta datos)
        {
            if (!ModelState.IsValid) return View("Index", datos);
            datos.Foto = Path.GetFileName((datos.Foto ?? "").Replace('\\', '/'));
            return View(datos);
        }
    }
}
