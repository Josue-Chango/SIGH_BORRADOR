using System.Web;
using System.Web.Mvc;

namespace LOGIN_CONMVC_DOTNET_MONGODB_GR02
{
    public class FilterConfig
    {
        public static void RegisterGlobalFilters(GlobalFilterCollection filters)
        {
            filters.Add(new HandleErrorAttribute());
            filters.Add(new AntifalsificacionErrorAttribute());
        }
    }

    public class AntifalsificacionErrorAttribute : FilterAttribute, IExceptionFilter
    {
        public void OnException(ExceptionContext context)
        {
            if (context.Exception is HttpAntiForgeryException)
            {
                context.ExceptionHandled = true;
                context.Result = new HttpStatusCodeResult(400, "Formulario no válido. Recargue la página.");
            }
        }
    }
}
