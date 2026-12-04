package mx.ellimoncito.servicio;

import java.time.LocalDateTime;
import java.util.List;
import mx.ellimoncito.modelo.Comprobante;
import mx.ellimoncito.modelo.DetalleVenta;
import mx.ellimoncito.modelo.Venta;
import mx.ellimoncito.repositorio.ComprobanteRepositorio;
import mx.ellimoncito.repositorio.DetalleVentaRepositorio;
import mx.ellimoncito.repositorio.VentaRepositorio;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ComprobanteServicio {

    private static final String PREFIJO = "LIM-";

    public record Negocio(String nombre, String giro, String direccion, String telefono, String rfc) {
    }

    public record ComprobanteVista(Comprobante comprobante, Venta venta, List<DetalleVenta> detalles,
                                   int articulos, String totalEnLetra, Negocio negocio) {
    }

    private final ComprobanteRepositorio comprobanteRepositorio;
    private final DetalleVentaRepositorio detalleVentaRepositorio;
    private final VentaRepositorio ventaRepositorio;
    private final Negocio negocio;

    public ComprobanteServicio(ComprobanteRepositorio comprobanteRepositorio,
                               DetalleVentaRepositorio detalleVentaRepositorio,
                               VentaRepositorio ventaRepositorio,
                               @Value("${limoncito.negocio.nombre:El Limoncito}") String nombre,
                               @Value("${limoncito.negocio.giro:}") String giro,
                               @Value("${limoncito.negocio.direccion:}") String direccion,
                               @Value("${limoncito.negocio.telefono:}") String telefono,
                               @Value("${limoncito.negocio.rfc:}") String rfc) {
        this.comprobanteRepositorio = comprobanteRepositorio;
        this.detalleVentaRepositorio = detalleVentaRepositorio;
        this.ventaRepositorio = ventaRepositorio;
        this.negocio = new Negocio(nombre, giro, direccion, telefono, rfc);
    }

    @EventListener
    @Transactional
    public void alRegistrarseVenta(VentaRegistrada evento) {
        emitir(evento.venta());
    }

    @Transactional
    public Comprobante emitir(Venta venta) {
        Comprobante comprobante = new Comprobante();
        comprobante.setVenta(venta);
        comprobante.setFolio(siguienteFolio());
        comprobante.setFechaEmision(LocalDateTime.now());
        return comprobanteRepositorio.save(comprobante);
    }

    @Transactional
    public ComprobanteVista consultar(Integer idVenta) {
        Comprobante comprobante = comprobanteRepositorio.findByVentaId(idVenta)
                .orElseGet(() -> emitir(ventaRepositorio.findById(idVenta)
                        .orElseThrow(() -> new ReglaNegocioException("La venta no existe."))));
        Venta venta = comprobante.getVenta();
        List<DetalleVenta> detalles = detalleVentaRepositorio.findByVentaIdOrderByIdAsc(idVenta);
        int articulos = detalles.stream().mapToInt(DetalleVenta::getCantidad).sum();
        return new ComprobanteVista(comprobante, venta, detalles, articulos,
                ImporteEnLetra.convertir(venta.getTotal()), negocio);
    }

    private String siguienteFolio() {
        int ultimo = comprobanteRepositorio.findTopByOrderByIdDesc()
                .map(c -> Integer.parseInt(c.getFolio().substring(PREFIJO.length())))
                .orElse(0);
        return PREFIJO + String.format("%06d", ultimo + 1);
    }
}
