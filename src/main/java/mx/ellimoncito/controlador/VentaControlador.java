package mx.ellimoncito.controlador;

import java.math.BigDecimal;
import mx.ellimoncito.modelo.Venta;
import mx.ellimoncito.servicio.ReglaNegocioException;
import mx.ellimoncito.servicio.VentaServicio;
import jakarta.servlet.http.HttpSession;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Controller;
import org.springframework.web.util.WebUtils;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/ventas")
public class VentaControlador {

    private final VentaServicio ventaServicio;

    public VentaControlador(VentaServicio ventaServicio) {
        this.ventaServicio = ventaServicio;
    }

    @GetMapping
    public String lista(Model modelo) {
        modelo.addAttribute("ventas", ventaServicio.ultimasVentas());
        return "ventas/lista";
    }

    @PostMapping("/cobrar")
    public String cobrar(@RequestParam(required = false) BigDecimal efectivoRecibido, HttpSession sesion,
                         RedirectAttributes mensajes) {
        synchronized (WebUtils.getSessionMutex(sesion)) {
            UltimoCobro ultimo = (UltimoCobro) sesion.getAttribute(ULTIMO_COBRO);
            try {
                Venta venta = ventaServicio.cobrar(efectivoRecibido);
                sesion.setAttribute(ULTIMO_COBRO, new UltimoCobro(venta.getId(), Instant.now()));
                mensajes.addFlashAttribute("exito", "Venta registrada. Entrega el cambio al cliente.");
                return "redirect:/ventas/" + venta.getId();
            } catch (ReglaNegocioException e) {
                if (ultimo != null && ventaServicio.carritoVacio()
                        && Duration.between(ultimo.momento(), Instant.now()).getSeconds() < 15) {
                    mensajes.addFlashAttribute("exito", "La venta ya estaba registrada; no se cobró dos veces.");
                    return "redirect:/ventas/" + ultimo.idVenta();
                }
                mensajes.addFlashAttribute("error", e.getMessage());
                return "redirect:/ventas/nueva";
            }
        }
    }

    private static final String ULTIMO_COBRO = "ultimoCobro";

    private record UltimoCobro(Integer idVenta, Instant momento) implements java.io.Serializable {
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Integer id, Model modelo, RedirectAttributes mensajes) {
        try {
            modelo.addAttribute("venta", ventaServicio.buscar(id));
            modelo.addAttribute("detalles", ventaServicio.detalleDe(id));
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
            return "redirect:/ventas";
        }
        return "ventas/detalle";
    }
}
