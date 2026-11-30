package mx.ellimoncito.servicio;

import java.time.LocalDateTime;
import java.util.List;
import mx.ellimoncito.modelo.Notificacion;
import mx.ellimoncito.repositorio.NotificacionRepositorio;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificacionServicio {

    public static final String GERENTE = "GERENTE_GENERAL";
    public static final String ADMINISTRADOR = "ADMINISTRADOR";
    public static final String VENTAS = "VENTAS";
    public static final String ALMACEN = "ALMACEN";

    private final NotificacionRepositorio notificacionRepositorio;

    public NotificacionServicio(NotificacionRepositorio notificacionRepositorio) {
        this.notificacionRepositorio = notificacionRepositorio;
    }

    @Transactional
    public Notificacion enviar(String destino, String tipo, String titulo, String mensaje, String enlace) {
        Notificacion notificacion = new Notificacion();
        notificacion.setDestino(destino);
        notificacion.setTipo(tipo);
        notificacion.setTitulo(titulo);
        notificacion.setMensaje(mensaje);
        notificacion.setEnlace(enlace);
        notificacion.setFechaHora(LocalDateTime.now());
        return notificacionRepositorio.save(notificacion);
    }

    @Transactional
    public void enviarSinRepetir(String destino, String tipo, String titulo, String mensaje, String enlace) {
        if (!notificacionRepositorio.existsByDestinoAndTipoAndTituloAndLeidaFalse(destino, tipo, titulo)) {
            enviar(destino, tipo, titulo, mensaje, enlace);
        }
    }

    @Transactional(readOnly = true)
    public long pendientes(String destino) {
        return notificacionRepositorio.countByDestinoAndLeidaFalse(destino);
    }

    @Transactional(readOnly = true)
    public List<Notificacion> noLeidas(String destino) {
        return notificacionRepositorio.findByDestinoAndLeidaFalseOrderByFechaHoraDesc(destino);
    }

    @Transactional(readOnly = true)
    public List<Notificacion> nuevasDespuesDe(String destino, Integer ultimoId) {
        return notificacionRepositorio.findByDestinoAndIdGreaterThanAndLeidaFalseOrderByIdAsc(destino, ultimoId);
    }

    @Transactional(readOnly = true)
    public List<Notificacion> historial(String destino, int limite) {
        return notificacionRepositorio.findByDestinoOrderByFechaHoraDesc(destino, PageRequest.of(0, limite));
    }

    @Transactional
    public void marcarLeida(Integer id, String destino) {
        notificacionRepositorio.findById(id)
                .filter(n -> n.getDestino().equals(destino) && !n.getLeida())
                .ifPresent(n -> {
                    n.setLeida(true);
                    n.setFechaLectura(LocalDateTime.now());
                    notificacionRepositorio.save(n);
                });
    }

    @Transactional
    public int marcarTodasLeidas(String destino) {
        return notificacionRepositorio.marcarTodasLeidas(destino, LocalDateTime.now());
    }
}
