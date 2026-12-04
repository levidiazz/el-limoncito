package mx.ellimoncito.controlador;

import mx.ellimoncito.servicio.ReglaNegocioException;
import mx.ellimoncito.servicio.SugerenciaServicio;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/sugerencias")
public class SugerenciaControlador {

    private final SugerenciaServicio sugerenciaServicio;

    public SugerenciaControlador(SugerenciaServicio sugerenciaServicio) {
        this.sugerenciaServicio = sugerenciaServicio;
    }

    @GetMapping
    public String lista(@RequestParam(required = false) String aviso, Model modelo) {
        if (aviso != null) {
            modelo.addAttribute("error", aviso);
        }
        modelo.addAttribute("pendientes", sugerenciaServicio.pendientesPorProveedor());
        modelo.addAttribute("aceptadas", sugerenciaServicio.aceptadasPorProveedor());
        modelo.addAttribute("descartadas", sugerenciaServicio.descartadasPorProveedor());
        return "sugerencias/lista";
    }

    @PostMapping("/generar")
    public String generar(RedirectAttributes mensajes) {
        try {
            int creadas = sugerenciaServicio.generar();
            mensajes.addFlashAttribute("exito", creadas == 0
                    ? "El stock actual cubre la demanda estimada: no hace falta pedir."
                    : "Se generaron " + creadas + " sugerencias de pedido.");
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/sugerencias";
    }

    @PostMapping("/{id}/aceptar")
    public String aceptar(@PathVariable Integer id, @RequestParam(required = false) Integer cantidad, RedirectAttributes mensajes) {
        try {
            sugerenciaServicio.aceptar(id, cantidad);
            mensajes.addFlashAttribute("exito", "Sugerencia aceptada.");
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/sugerencias";
    }

    @PostMapping("/{id}/descartar")
    public String descartar(@PathVariable Integer id, RedirectAttributes mensajes) {
        try {
            sugerenciaServicio.descartar(id);
            mensajes.addFlashAttribute("exito", "Sugerencia descartada.");
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/sugerencias";
    }

    @GetMapping("/pedido/{idProveedor}")
    public ResponseEntity<byte[]> pedido(@PathVariable Integer idProveedor) {
        try {
            byte[] pdf = sugerenciaServicio.pedidoEnPdf(idProveedor);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"pedido_proveedor_" + idProveedor + ".pdf\"")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdf);
        } catch (ReglaNegocioException e) {
            return ResponseEntity.status(303)
                    .header(HttpHeaders.LOCATION, "/sugerencias?aviso=" + java.net.URLEncoder.encode(e.getMessage(), java.nio.charset.StandardCharsets.UTF_8))
                    .build();
        }
    }
}
