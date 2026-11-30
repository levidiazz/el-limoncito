package mx.ellimoncito.controlador;

import mx.ellimoncito.servicio.DevolucionServicio;
import mx.ellimoncito.servicio.ReglaNegocioException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/autorizaciones")
public class AutorizacionControlador {

    private final DevolucionServicio devolucionServicio;

    public AutorizacionControlador(DevolucionServicio devolucionServicio) {
        this.devolucionServicio = devolucionServicio;
    }

    @GetMapping
    public String lista(Model modelo) {
        modelo.addAttribute("pendientes", devolucionServicio.solicitudesPendientes());
        modelo.addAttribute("resueltas", devolucionServicio.solicitudesResueltas());
        return "autorizaciones/lista";
    }

    @PostMapping("/{id}/autorizar")
    public String autorizar(@PathVariable Integer id, RedirectAttributes mensajes) {
        try {
            devolucionServicio.autorizar(id);
            mensajes.addFlashAttribute("exito", "Devolución autorizada. Se avisó al cajero para que reintegre el depósito.");
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/autorizaciones";
    }

    @PostMapping("/{id}/rechazar")
    public String rechazar(@PathVariable Integer id, @RequestParam(required = false) String motivo,
                           RedirectAttributes mensajes) {
        try {
            devolucionServicio.rechazar(id, motivo);
            mensajes.addFlashAttribute("exito", "Solicitud rechazada. Se avisó al cajero.");
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/autorizaciones";
    }

    @PostMapping("/{id}/revertir")
    public String revertir(@PathVariable Integer id, RedirectAttributes mensajes) {
        try {
            devolucionServicio.revertir(id);
            mensajes.addFlashAttribute("exito", "Devolución revertida. El depósito y los envases se revirtieron.");
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/autorizaciones";
    }
}
