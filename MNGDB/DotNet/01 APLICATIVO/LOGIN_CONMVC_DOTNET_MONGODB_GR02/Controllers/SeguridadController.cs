using System;
using System.Diagnostics;
using System.Web;
using System.Web.Mvc;
using LOGIN_CONMVC_DOTNET_MONGODB_GR02.Models;

namespace LOGIN_CONMVC_DOTNET_MONGODB_GR02.Controllers
{
    public class SesionRequeridaAttribute : ActionFilterAttribute
    {
        public override void OnActionExecuting(ActionExecutingContext context)
        {
            context.HttpContext.Response.Cache.SetCacheability(HttpCacheability.NoCache);
            context.HttpContext.Response.Cache.SetNoStore();
            if (!(context.HttpContext.Session["usuario"] is Usuario))
                context.Result = new RedirectResult(new UrlHelper(context.RequestContext).Action("Index", "Login"));
        }
    }
    public class LoginController : Controller
    {
        [HttpGet]
        public ActionResult Index()
        {
            if (Session["usuario"] is Usuario) return RedirectToAction("Index", "Bienvenida");
            return View(new LoginFormulario());
        }
        [HttpPost, ValidateAntiForgeryToken]
        public ActionResult Index(LoginFormulario formulario)
        {
            if (ModelState.IsValid)
            {
                try
                {
                    var usuario = new UsuarioDAO().Autenticar(formulario.Identificacion, formulario.Password);
                    if (usuario == null) ModelState.AddModelError("", "La identificación o la contraseña no son correctas.");
                    else if (!usuario.Activo) ModelState.AddModelError("", "El usuario se encuentra inactivo o bloqueado. Contacte al administrador.");
                    else
                    {
                        // Regenerar la sesión antes de almacenar el usuario, sin conservar la contraseña.
                        Session.Clear();
                        Session.Abandon();
                        var manager = new System.Web.SessionState.SessionIDManager();
                        bool redirected, added;
                        manager.SaveSessionID(System.Web.HttpContext.Current, manager.CreateSessionID(System.Web.HttpContext.Current), out redirected, out added);
                        var token = Guid.NewGuid().ToString("N");
                        HttpRuntime.Cache.Insert("login:" + token, usuario, null, DateTime.UtcNow.AddMinutes(1), System.Web.Caching.Cache.NoSlidingExpiration);
                        Response.Cookies.Add(new HttpCookie("SighLogin", token) { HttpOnly = true, Secure = Request.IsSecureConnection, SameSite = SameSiteMode.Strict, Path = Url.Content("~/") });
                        return RedirectToAction("Completar");
                    }
                }
                catch (MongoDB.Driver.MongoAuthenticationException)
                {
                    ModelState.AddModelError("", "Credenciales de la base de datos incorrectas (usuario o contraseña de Atlas inválidos). Contacte al administrador.");
                }
                catch (Exception ex) when (ex is MongoDB.Driver.MongoException || ex is TimeoutException || ex is ArgumentException || ex is System.Configuration.ConfigurationErrorsException)
                {
                    Trace.TraceError("Error de autenticación: {0}", ex.GetType().Name);
                    ModelState.AddModelError("", "No se pudo conectar con MongoDB. Revise la configuración y la disponibilidad de la base.");
                }
            }
            formulario.Password = null;
            ModelState.Remove("Password");
            return View(formulario);
        }
        [HttpGet]
        public ActionResult Completar()
        {
            var token = Request.Cookies["SighLogin"]?.Value;
            var usuario = token == null ? null : HttpRuntime.Cache.Remove("login:" + token) as Usuario;
            Response.Cookies.Add(new HttpCookie("SighLogin", "") { Expires = DateTime.UtcNow.AddDays(-1), Path = Url.Content("~/"), HttpOnly = true });
            if (usuario == null) return RedirectToAction("Index");
            Session["usuario"] = usuario;
            Session.Timeout = 30;
            return RedirectToAction("Index", "Bienvenida");
        }
    }
    [SesionRequerida]
    public class BienvenidaController : Controller
    {
        public ActionResult Index() { return View((Usuario)Session["usuario"]); }
    }
    public class LogoutController : Controller
    {
        [HttpPost, ValidateAntiForgeryToken]
        public ActionResult Index() { Session.Clear(); Session.Abandon(); return RedirectToAction("Index", "Login"); }
    }
}
