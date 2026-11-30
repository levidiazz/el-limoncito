package mx.ellimoncito.controlador;

import mx.ellimoncito.servicio.ReporteServicio;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PanelControlador {

    private final ReporteServicio reporteServicio;

    public PanelControlador(ReporteServicio reporteServicio) {
        this.reporteServicio = reporteServicio;
    }

    @GetMapping("/panel")
    public String panel(Model modelo) {
        modelo.addAttribute("panel", reporteServicio.panel());
        return "panel/panel";
    }
}
