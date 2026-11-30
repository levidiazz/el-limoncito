package mx.ellimoncito.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import mx.ellimoncito.seguridad.RolActual;
import mx.ellimoncito.servicio.NotificacionServicio;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class LecturaNotificacionesInterceptor implements HandlerInterceptor {

    private final NotificacionServicio notificacionServicio;

    public LecturaNotificacionesInterceptor(NotificacionServicio notificacionServicio) {
        this.notificacionServicio = notificacionServicio;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        HttpSession sesion = request.getSession(false);
        if (sesion == null || sesion.getAttribute(LecturaObligatoria.ATRIBUTO) == null) {
            return true;
        }
        String rol = RolActual.actual();
        if (rol == null) {
            return true;
        }
        if (notificacionServicio.pendientes(rol) == 0) {
            sesion.removeAttribute(LecturaObligatoria.ATRIBUTO);
            return true;
        }
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        if (ruta.startsWith("/notificaciones") || !"GET".equals(request.getMethod())) {
            return true;
        }
        response.sendRedirect(request.getContextPath() + "/notificaciones");
        return false;
    }
}
