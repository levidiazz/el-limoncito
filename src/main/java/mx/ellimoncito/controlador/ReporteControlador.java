package mx.ellimoncito.controlador;

import java.time.LocalDate;
import mx.ellimoncito.servicio.ReglaNegocioException;
import mx.ellimoncito.servicio.ReporteServicio;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;

@Controller
@RequestMapping("/reportes")
public class ReporteControlador {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ReporteServicio reporteServicio;

    public ReporteControlador(ReporteServicio reporteServicio) {
        this.reporteServicio = reporteServicio;
    }

    @GetMapping
    public String reportes(@RequestParam(defaultValue = "ventas") String tipo,
                           @RequestParam(defaultValue = "day") String unidad,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                           @RequestParam(required = false) String aviso,
                           Model modelo, RedirectAttributes mensajes) {
        if (aviso != null) {
            modelo.addAttribute("error", aviso);
        }
        LocalDate fin = hasta == null ? LocalDate.now() : hasta;
        LocalDate inicio = desde == null ? fin.minusDays(29) : desde;
        modelo.addAttribute("tipo", tipo);
        modelo.addAttribute("unidad", unidad);
        modelo.addAttribute("desde", inicio);
        modelo.addAttribute("hasta", fin);
        try {
            if ("inventario".equals(tipo)) {
                modelo.addAttribute("inventario", reporteServicio.inventario(inicio, fin));
            } else {
                modelo.addAttribute("ventas", reporteServicio.ventas(unidad, inicio, fin));
            }
        } catch (ReglaNegocioException e) {
            modelo.addAttribute("error", e.getMessage());
        }
        return "reportes/reportes";
    }

    @GetMapping("/exportar")
    public ResponseEntity<byte[]> exportar(@RequestParam String tipo, @RequestParam String formato,
                                           @RequestParam(defaultValue = "day") String unidad,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        boolean excel = "xlsx".equals(formato);
        boolean inventario = "inventario".equals(tipo);
        try {
            boolean vacio = inventario
                    ? sinDatos(reporteServicio.inventario(desde, hasta))
                    : reporteServicio.ventas(unidad, desde, hasta).filas().isEmpty();
            if (vacio) {
                return aviso("No hay datos en ese periodo: no se generó ningún archivo.", tipo, unidad, desde, hasta);
            }
        } catch (ReglaNegocioException e) {
            return aviso(e.getMessage(), tipo, unidad, null, null);
        }
        byte[] contenido = "inventario".equals(tipo)
                ? reporteServicio.exportarInventario(desde, hasta, excel ? "xlsx" : "pdf")
                : reporteServicio.exportarVentas(unidad, desde, hasta, excel ? "xlsx" : "pdf");
        String nombre = "reporte_" + ("inventario".equals(tipo) ? "inventario" : "ventas") + (excel ? ".xlsx" : ".pdf");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
                .contentType(excel ? XLSX : MediaType.APPLICATION_PDF)
                .body(contenido);
    }

    private boolean sinDatos(ReporteServicio.ReporteInventario r) {
        return r.existencias().isEmpty() && r.mermas().isEmpty() && r.masVendidos().isEmpty();
    }

    private ResponseEntity<byte[]> aviso(String mensaje, String tipo, String unidad, LocalDate desde, LocalDate hasta) {
        String destino = UriComponentsBuilder.fromPath("/reportes")
                .queryParam("tipo", tipo)
                .queryParam("unidad", unidad)
                .queryParamIfPresent("desde", java.util.Optional.ofNullable(desde))
                .queryParamIfPresent("hasta", java.util.Optional.ofNullable(hasta))
                .queryParam("aviso", mensaje)
                .encode().build().toUriString();
        return ResponseEntity.status(303).header(HttpHeaders.LOCATION, destino).build();
    }
}
