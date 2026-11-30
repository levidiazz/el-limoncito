package mx.ellimoncito.controlador;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import mx.ellimoncito.repositorio.PrediccionRepositorio.PuntoEstimado;
import mx.ellimoncito.repositorio.PrediccionRepositorio.PuntoReal;
import mx.ellimoncito.servicio.PrediccionServicio;
import mx.ellimoncito.servicio.PrediccionServicio.Serie;
import mx.ellimoncito.servicio.ReglaNegocioException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/prediccion")
public class PrediccionControlador {

    private final PrediccionServicio prediccionServicio;

    public PrediccionControlador(PrediccionServicio prediccionServicio) {
        this.prediccionServicio = prediccionServicio;
    }

    @GetMapping
    public String ver(@RequestParam(required = false) Integer idProducto, Model modelo) {
        PrediccionServicio.Vista vista = prediccionServicio.vista();
        modelo.addAttribute("vista", vista);
        Integer elegido = idProducto;
        if (elegido == null && !vista.productos().isEmpty()) {
            elegido = vista.productos().get(0).id();
        }
        modelo.addAttribute("idProducto", elegido);
        if (elegido != null) {
            Serie serie = prediccionServicio.serie(elegido);
            modelo.addAttribute("reales", serie.reales());
            modelo.addAttribute("estimados", serie.estimados());
            modelo.addAttribute("etiquetas", etiquetas(serie));
            modelo.addAttribute("valoresReales", valoresReales(serie));
            modelo.addAttribute("valoresEstimados", valoresEstimados(serie));
        }
        return "prediccion/prediccion";
    }

    @PostMapping("/generar")
    public String generar(RedirectAttributes mensajes) {
        try {
            mensajes.addFlashAttribute("exito", prediccionServicio.generar());
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/prediccion";
    }

    @PostMapping("/reentrenar")
    public String reentrenar(RedirectAttributes mensajes) {
        try {
            mensajes.addFlashAttribute("exito", prediccionServicio.reentrenar());
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/prediccion";
    }

    private List<String> etiquetas(Serie serie) {
        return java.util.stream.Stream.concat(
                serie.reales().stream().map(p -> p.fecha().toString()),
                serie.estimados().stream().map(p -> p.fecha().toString())).distinct().sorted().toList();
    }

    private List<Long> valoresReales(Serie serie) {
        Map<String, Long> mapa = new java.util.HashMap<>();
        for (PuntoReal p : serie.reales()) {
            mapa.put(p.fecha().toString(), p.cantidad());
        }
        return etiquetas(serie).stream().map(e -> mapa.get(e)).toList();
    }

    private List<BigDecimal> valoresEstimados(Serie serie) {
        Map<String, BigDecimal> mapa = new java.util.HashMap<>();
        for (PuntoEstimado p : serie.estimados()) {
            mapa.put(p.fecha().toString(), p.estimado());
        }
        return etiquetas(serie).stream().map(e -> mapa.get(e)).toList();
    }
}
