package mx.ellimoncito.controlador;

import jakarta.servlet.http.HttpSession;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.ellimoncito.modelo.Notificacion;
import mx.ellimoncito.seguridad.RolActual;
import mx.ellimoncito.servicio.NotificacionServicio;
import mx.ellimoncito.web.LecturaObligatoria;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/notificaciones")
public class NotificacionControlador {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private final NotificacionServicio notificacionServicio;

    public NotificacionControlador(NotificacionServicio notificacionServicio) {
        this.notificacionServicio = notificacionServicio;
    }

    @GetMapping
    public String bandeja(Model modelo, HttpSession sesion) {
        String rol = RolActual.actual();
        List<Notificacion> noLeidas = notificacionServicio.noLeidas(rol);
        modelo.addAttribute("noLeidas", noLeidas);
        modelo.addAttribute("historial", notificacionServicio.historial(rol, 30).stream().filter(Notificacion::getLeida).toList());
        modelo.addAttribute("obligatoria", sesion.getAttribute(LecturaObligatoria.ATRIBUTO) != null && !noLeidas.isEmpty());
        return "notificaciones/bandeja";
    }

    @GetMapping("/nuevas")
    @ResponseBody
    public Map<String, Object> nuevas(@RequestParam(defaultValue = "0") Integer despuesDe) {
        String rol = RolActual.actual();
        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("pendientes", notificacionServicio.pendientes(rol));
        respuesta.put("nuevas", notificacionServicio.nuevasDespuesDe(rol, despuesDe).stream().map(n -> {
            Map<String, Object> dato = new LinkedHashMap<>();
            dato.put("id", n.getId());
            dato.put("titulo", n.getTitulo());
            dato.put("mensaje", n.getMensaje());
            dato.put("enlace", n.getEnlace());
            dato.put("icono", n.getIcono());
            dato.put("hora", n.getFechaHora().format(HORA));
            return dato;
        }).toList());
        return respuesta;
    }

    @PostMapping("/{id}/leer")
    public String leer(@PathVariable Integer id, HttpSession sesion, RedirectAttributes mensajes) {
        notificacionServicio.marcarLeida(id, RolActual.actual());
        if (notificacionServicio.pendientes(RolActual.actual()) == 0) {
            sesion.removeAttribute(LecturaObligatoria.ATRIBUTO);
        }
        return "redirect:/notificaciones";
    }

    @PostMapping("/leer-todas")
    public String leerTodas(HttpSession sesion, RedirectAttributes mensajes) {
        notificacionServicio.marcarTodasLeidas(RolActual.actual());
        sesion.removeAttribute(LecturaObligatoria.ATRIBUTO);
        mensajes.addFlashAttribute("exito", "Notificaciones leídas.");
        return "redirect:/";
    }
}
