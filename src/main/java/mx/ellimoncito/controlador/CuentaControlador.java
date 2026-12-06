package mx.ellimoncito.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import mx.ellimoncito.servicio.CuentaServicio;
import mx.ellimoncito.web.CambioObligatorio;
import org.springframework.ui.Model;
import mx.ellimoncito.servicio.ReglaNegocioException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cuenta")
public class CuentaControlador {

    private final CuentaServicio cuentaServicio;

    public CuentaControlador(CuentaServicio cuentaServicio) {
        this.cuentaServicio = cuentaServicio;
    }

    @GetMapping("/contrasena")
    public String formulario(HttpSession sesion, Model modelo) {
        modelo.addAttribute("cambioObligatorio", sesion.getAttribute(CambioObligatorio.ATRIBUTO) != null);
        return "cuenta/contrasena";
    }

    @PostMapping("/contrasena")
    public String cambiar(@RequestParam String actual, @RequestParam String nueva,
                          @RequestParam String confirmacion, HttpServletRequest peticion, RedirectAttributes mensajes) {
        try {
            cuentaServicio.cambiarContrasena(actual, nueva, confirmacion);
            try {
                peticion.logout();
            } catch (ServletException e) {
                peticion.getSession().invalidate();
            }
            if (peticion.getSession(false) != null) {
                peticion.getSession(false).invalidate();
            }
            return "redirect:/login?contrasena";
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
            return "redirect:/cuenta/contrasena";
        }
    }
}
