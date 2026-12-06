package mx.ellimoncito.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class CambioContrasenaInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute(CambioObligatorio.ATRIBUTO) == null) {
            return true;
        }
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        if (ruta.startsWith("/cuenta/") || ruta.startsWith("/notificaciones/nuevas")) {
            return true;
        }
        response.sendRedirect(request.getContextPath() + "/cuenta/contrasena");
        return false;
    }
}
