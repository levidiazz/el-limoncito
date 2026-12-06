package mx.ellimoncito.web;

import java.util.List;
import mx.ellimoncito.modelo.Notificacion;
import mx.ellimoncito.seguridad.RolActual;
import mx.ellimoncito.servicio.CarritoServicio;
import mx.ellimoncito.servicio.NotificacionServicio;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class NotificacionesAdvice {

    private final NotificacionServicio notificacionServicio;
    private final CarritoServicio carritoServicio;

    public NotificacionesAdvice(NotificacionServicio notificacionServicio, CarritoServicio carritoServicio) {
        this.notificacionServicio = notificacionServicio;
        this.carritoServicio = carritoServicio;
    }

    @ModelAttribute("carritoUnidades")
    public Integer carritoUnidades() {
        return NotificacionServicio.VENTAS.equals(RolActual.actual()) ? carritoServicio.unidadesEnCarrito() : 0;
    }

    @ModelAttribute("notifPendientes")
    public Long pendientes() {
        String rol = RolActual.actual();
        return rol == null ? 0L : notificacionServicio.pendientes(rol);
    }

    @ModelAttribute("notifUltimoId")
    public Integer ultimoId() {
        String rol = RolActual.actual();
        if (rol == null) {
            return 0;
        }
        List<Notificacion> noLeidas = notificacionServicio.noLeidas(rol);
        return noLeidas.stream().map(Notificacion::getId).max(Integer::compare).orElse(0);
    }
}
