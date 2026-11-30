package mx.ellimoncito.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "solicitud_devolucion")
public class SolicitudDevolucion {

    public static final String PENDIENTE = "PENDIENTE";
    public static final String AUTORIZADA = "AUTORIZADA";
    public static final String RECHAZADA = "RECHAZADA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_solicitud")
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_cliente")
    private Cliente cliente;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_tipo_envase")
    private TipoEnvase tipoEnvase;

    @Column(nullable = false)
    private Integer cantidad;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_usuario_solicita")
    private Usuario solicita;

    @Column(name = "fecha_solicitud", nullable = false)
    private LocalDateTime fechaSolicitud = LocalDateTime.now();

    @Column(nullable = false, length = 12)
    private String estado = PENDIENTE;

    @ManyToOne
    @JoinColumn(name = "id_usuario_resuelve")
    private Usuario resuelve;

    @Column(name = "fecha_resolucion")
    private LocalDateTime fechaResolucion;

    @Column(name = "motivo_rechazo", length = 150)
    private String motivoRechazo;

    @Column(name = "id_mov_envase")
    private Integer idMovimientoEnvase;

    public Integer getId() {
        return id;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public TipoEnvase getTipoEnvase() {
        return tipoEnvase;
    }

    public void setTipoEnvase(TipoEnvase tipoEnvase) {
        this.tipoEnvase = tipoEnvase;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public Usuario getSolicita() {
        return solicita;
    }

    public void setSolicita(Usuario solicita) {
        this.solicita = solicita;
    }

    public LocalDateTime getFechaSolicitud() {
        return fechaSolicitud;
    }

    public void setFechaSolicitud(LocalDateTime fechaSolicitud) {
        this.fechaSolicitud = fechaSolicitud;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public Usuario getResuelve() {
        return resuelve;
    }

    public void setResuelve(Usuario resuelve) {
        this.resuelve = resuelve;
    }

    public LocalDateTime getFechaResolucion() {
        return fechaResolucion;
    }

    public void setFechaResolucion(LocalDateTime fechaResolucion) {
        this.fechaResolucion = fechaResolucion;
    }

    public String getMotivoRechazo() {
        return motivoRechazo;
    }

    public void setMotivoRechazo(String motivoRechazo) {
        this.motivoRechazo = motivoRechazo;
    }

    public Integer getIdMovimientoEnvase() {
        return idMovimientoEnvase;
    }

    public void setIdMovimientoEnvase(Integer idMovimientoEnvase) {
        this.idMovimientoEnvase = idMovimientoEnvase;
    }

    public boolean isPendiente() {
        return PENDIENTE.equals(estado);
    }

    public boolean isAutorizada() {
        return AUTORIZADA.equals(estado);
    }
}
