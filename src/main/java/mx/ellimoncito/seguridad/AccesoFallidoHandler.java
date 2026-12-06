package mx.ellimoncito.seguridad;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mx.ellimoncito.servicio.AutenticacionServicio;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

@Component
public class AccesoFallidoHandler implements AuthenticationFailureHandler {

    private final AutenticacionServicio autenticacionServicio;

    public AccesoFallidoHandler(AutenticacionServicio autenticacionServicio) {
        this.autenticacionServicio = autenticacionServicio;
    }

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                        AuthenticationException excepcion) throws IOException {
        String destino = "/login?error";
        if (excepcion instanceof LockedException) {
            destino = "/login?bloqueado";
        } else if (excepcion instanceof DisabledException) {
            destino = "/login?inactivo";
        } else if (excepcion instanceof BadCredentialsException) {
            String nombreUsuario = request.getParameter("username") == null ? "" : request.getParameter("username").trim();
            Integer restantes = nombreUsuario.isEmpty() ? null : autenticacionServicio.intentosRestantesTrasFallo(nombreUsuario);
            if (restantes == null) {
                restantes = intentosSimulados(request, nombreUsuario);
            }
            destino = restantes == 0 ? "/login?bloqueado" : "/login?error&restantes=" + restantes;
        }
        response.sendRedirect(request.getContextPath() + destino);
    }

    @SuppressWarnings("unchecked")
    private int intentosSimulados(HttpServletRequest request, String nombreUsuario) {
        java.util.Map<String, Integer> fallos = (java.util.Map<String, Integer>) request.getSession().getAttribute("fallosSimulados");
        if (fallos == null) {
            fallos = new java.util.HashMap<>();
            request.getSession().setAttribute("fallosSimulados", fallos);
        }
        int usados = fallos.merge(nombreUsuario.toLowerCase(), 1, Integer::sum);
        return Math.max(1, AutenticacionServicio.MAXIMO_INTENTOS - usados);
    }
}
