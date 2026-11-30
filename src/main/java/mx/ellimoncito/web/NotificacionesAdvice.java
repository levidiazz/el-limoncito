package mx.ellimoncito.web;

import java.util.List;
import mx.ellimoncito.modelo.Notificacion;
import mx.ellimoncito.seguridad.RolActual;
import mx.ellimoncito.servicio.NotificacionServicio;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class NotificacionesAdvice {

    private final NotificacionServicio notificacionServicio;

    public NotificacionesAdvice(NotificacionServicio notificacionServicio) {
        this.notificacionServicio = notificacionServicio;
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
