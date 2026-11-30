package mx.ellimoncito.servicio;

import mx.ellimoncito.modelo.Producto;
import mx.ellimoncito.repositorio.LotePepsRepositorio;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlertaInventarioServicio {

    private final LotePepsRepositorio lotePepsRepositorio;
    private final NotificacionServicio notificacionServicio;

    public AlertaInventarioServicio(LotePepsRepositorio lotePepsRepositorio, NotificacionServicio notificacionServicio) {
        this.lotePepsRepositorio = lotePepsRepositorio;
        this.notificacionServicio = notificacionServicio;
    }

    @EventListener
    @Transactional
    public void alRegistrarseVenta(VentaRegistrada evento) {
        evento.carrito().lineas().forEach(linea -> revisar(linea.producto()));
    }

    @Transactional
    public void revisar(Producto producto) {
        if (producto.getStockMinimo() == null || producto.getStockMinimo() <= 0) {
            return;
        }
        long existencia = lotePepsRepositorio.existenciaDe(producto.getId());
        if (existencia < producto.getStockMinimo()) {
            String titulo = "Stock bajo: " + producto.getNombre();
            String mensaje = producto.getNombre() + " tiene " + existencia + " unidades y su mínimo es "
                    + producto.getStockMinimo() + ".";
            notificacionServicio.enviarSinRepetir(NotificacionServicio.GERENTE, "STOCK_BAJO", titulo, mensaje, "/existencias");
            notificacionServicio.enviarSinRepetir(NotificacionServicio.ALMACEN, "STOCK_BAJO", titulo, mensaje, "/existencias");
        }
    }
}
