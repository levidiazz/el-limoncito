package mx.ellimoncito.seguridad;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.ellimoncito.servicio.AutenticacionServicio;
import mx.ellimoncito.servicio.NotificacionServicio;
import mx.ellimoncito.web.CambioObligatorio;
import mx.ellimoncito.web.LecturaObligatoria;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@Component
public class AccesoCorrectoHandler extends SimpleUrlAuthenticationSuccessHandler {

    private final AutenticacionServicio autenticacionServicio;
    private final NotificacionServicio notificacionServicio;

    public AccesoCorrectoHandler(AutenticacionServicio autenticacionServicio, NotificacionServicio notificacionServicio) {
        this.autenticacionServicio = autenticacionServicio;
        this.notificacionServicio = notificacionServicio;
        setDefaultTargetUrl("/");
        setAlwaysUseDefaultTargetUrl(true);
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication autenticacion) throws IOException, ServletException {
        autenticacionServicio.registrarAccesoCorrecto(autenticacion.getName());
        if (autenticacionServicio.debeCambiarContrasena(autenticacion.getName())) {
            request.getSession().setAttribute(CambioObligatorio.ATRIBUTO, Boolean.TRUE);
            getRedirectStrategy().sendRedirect(request, response, "/cuenta/contrasena");
            return;
        }
        String rol = RolActual.de(autenticacion);
        if (NotificacionServicio.GERENTE.equals(rol) && notificacionServicio.pendientes(rol) > 0) {
            request.getSession().setAttribute(LecturaObligatoria.ATRIBUTO, Boolean.TRUE);
            getRedirectStrategy().sendRedirect(request, response, "/notificaciones");
            return;
        }
        super.onAuthenticationSuccess(request, response, autenticacion);
    }
}
