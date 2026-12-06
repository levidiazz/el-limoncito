package mx.ellimoncito.servicio;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import mx.ellimoncito.modelo.MovimientoEnvase;
import mx.ellimoncito.modelo.TipoEnvase;
import mx.ellimoncito.modelo.Proveedor;
import mx.ellimoncito.repositorio.MovimientoEnvaseRepositorio;
import mx.ellimoncito.repositorio.ProveedorRepositorio;
import mx.ellimoncito.repositorio.TipoEnvaseRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnvaseServicio {

    private final TipoEnvaseRepositorio tipoEnvaseRepositorio;
    private final MovimientoEnvaseRepositorio movimientoEnvaseRepositorio;
    private final UsuarioActualServicio usuarioActualServicio;
    private final BitacoraServicio bitacoraServicio;
    private final ProveedorRepositorio proveedorRepositorio;

    public EnvaseServicio(TipoEnvaseRepositorio tipoEnvaseRepositorio,
                          MovimientoEnvaseRepositorio movimientoEnvaseRepositorio,
                          UsuarioActualServicio usuarioActualServicio, BitacoraServicio bitacoraServicio,
                          ProveedorRepositorio proveedorRepositorio) {
        this.tipoEnvaseRepositorio = tipoEnvaseRepositorio;
        this.movimientoEnvaseRepositorio = movimientoEnvaseRepositorio;
        this.usuarioActualServicio = usuarioActualServicio;
        this.bitacoraServicio = bitacoraServicio;
        this.proveedorRepositorio = proveedorRepositorio;
    }

    public List<TipoEnvase> listar() {
        return tipoEnvaseRepositorio.findAllByOrderByNombreAsc();
    }

    public List<Proveedor> proveedoresActivos() {
        return proveedorRepositorio.findByActivoTrueOrderByNombreAsc();
    }

    public String nombreProveedor(Integer idProveedor) {
        return idProveedor == null ? "" : proveedorRepositorio.findById(idProveedor).map(Proveedor::getNombre).orElse("");
    }

    public List<TipoEnvase> listarActivos() {
        return tipoEnvaseRepositorio.findByActivoTrueOrderByNombreAsc();
    }

    public List<MovimientoEnvase> ultimosMovimientos() {
        return movimientoEnvaseRepositorio.findTop500ByOrderByFechaHoraDesc();
    }

    public List<MovimientoEnvase> movimientosDe(Integer idTipo) {
        return idTipo == null ? ultimosMovimientos() : movimientoEnvaseRepositorio.findTop500ByTipoEnvaseIdOrderByFechaHoraDesc(idTipo);
    }

    public TipoEnvase buscar(Integer id) {
        return tipoEnvaseRepositorio.findById(id)
                .orElseThrow(() -> new ReglaNegocioException("El tipo de envase no existe."));
    }

    @Transactional
    public TipoEnvase registrar(TipoEnvase tipo) {
        String nombre = tipo.getNombre().trim();
        if (tipoEnvaseRepositorio.existsByNombreIgnoreCase(nombre)) {
            throw new ReglaNegocioException("Ya existe un tipo de envase con ese nombre.");
        }
        TipoEnvase nuevo = new TipoEnvase();
        nuevo.setNombre(nombre);
        nuevo.setValorDeposito(tipo.getValorDeposito());
        nuevo.setVaciosEnBodega(0);
        nuevo.setActivo(true);
        TipoEnvase guardado = tipoEnvaseRepositorio.save(nuevo);
        bitacoraServicio.registrar("ENVASE_ALTA", "Se registró el tipo de envase " + guardado.getNombre()
                + " con depósito de $" + guardado.getValorDeposito() + ".");
        return guardado;
    }

    @Transactional
    public TipoEnvase modificar(Integer id, TipoEnvase datos) {
        TipoEnvase tipo = buscar(id);
        String nombre = datos.getNombre().trim();
        if (tipoEnvaseRepositorio.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new ReglaNegocioException("Ya existe un tipo de envase con ese nombre.");
        }
        String anterior = tipo.getNombre() + " ($" + tipo.getValorDeposito() + ")";
        tipo.setNombre(nombre);
        tipo.setValorDeposito(datos.getValorDeposito());
        TipoEnvase guardado = tipoEnvaseRepositorio.save(tipo);
        bitacoraServicio.registrar("ENVASE_MODIFICACION", "Tipo de envase: " + anterior + " a "
                + guardado.getNombre() + " ($" + guardado.getValorDeposito() + ").");
        return guardado;
    }

    @Transactional
    public String darDeBajaOEliminar(Integer id) {
        TipoEnvase tipo = buscar(id);
        if (movimientoEnvaseRepositorio.existsByTipoEnvaseId(id) || tipo.getVaciosEnBodega() > 0) {
            tipo.setActivo(false);
            tipoEnvaseRepositorio.save(tipo);
            bitacoraServicio.registrar("ENVASE_BAJA", "Se desactivó el tipo de envase " + tipo.getNombre() + ".");
            return "El tipo de envase tiene movimientos y se desactivó.";
        }
        tipoEnvaseRepositorio.delete(tipo);
        bitacoraServicio.registrar("ENVASE_BAJA", "Se eliminó el tipo de envase " + tipo.getNombre() + ", que no tenía movimientos.");
        return "El tipo de envase se eliminó.";
    }

    @Transactional
    public void reactivar(Integer id) {
        TipoEnvase tipo = buscar(id);
        tipo.setActivo(true);
        tipoEnvaseRepositorio.save(tipo);
        bitacoraServicio.registrar("ENVASE_REACTIVACION", "Se reactivó el tipo de envase " + tipo.getNombre() + ".");
    }

    @Transactional
    public void registrarEntregaAProveedor(Integer idTipo, Integer idProveedor, Integer cantidad) {
        if (cantidad == null || cantidad <= 0) {
            throw new ReglaNegocioException("La cantidad debe ser mayor que cero.");
        }
        Proveedor proveedor = idProveedor == null ? null : proveedorRepositorio.findById(idProveedor)
                .filter(Proveedor::getActivo).orElse(null);
        if (proveedor == null) {
            throw new ReglaNegocioException("Selecciona el proveedor que recibe los envases.");
        }
        TipoEnvase tipo = buscar(idTipo);
        if (!tipo.getActivo()) {
            throw new ReglaNegocioException("El tipo de envase está desactivado.");
        }
        if (cantidad > tipo.getVaciosEnBodega()) {
            throw new ReglaNegocioException("Solo hay " + tipo.getVaciosEnBodega() + " envases vacíos de ese tipo en bodega.");
        }
        tipo.setVaciosEnBodega(tipo.getVaciosEnBodega() - cantidad);
        tipoEnvaseRepositorio.save(tipo);

        MovimientoEnvase movimiento = new MovimientoEnvase();
        movimiento.setTipoEnvase(tipo);
        movimiento.setUsuario(usuarioActualServicio.obtener());
        movimiento.setTipo(MovimientoEnvase.ENTREGA_PROVEEDOR);
        movimiento.setIdProveedor(proveedor.getId());
        movimiento.setCantidad(cantidad);
        movimiento.setMonto(BigDecimal.ZERO);
        movimiento.setFechaHora(LocalDateTime.now());
        movimientoEnvaseRepositorio.save(movimiento);
        bitacoraServicio.registrar("ENVASE_ENTREGA", "Se entregaron " + cantidad + " envases vacíos de " + tipo.getNombre()
                + " al proveedor " + proveedor.getNombre() + ".");
    }

    @Transactional
    public void registrarVaciosRecibidos(Integer idTipo, Integer cantidad) {
        if (cantidad == null || cantidad <= 0) {
            throw new ReglaNegocioException("La cantidad debe ser mayor que cero.");
        }
        TipoEnvase tipo = buscar(idTipo);
        if (!tipo.getActivo()) {
            throw new ReglaNegocioException("El tipo de envase está desactivado.");
        }
        tipo.setVaciosEnBodega(tipo.getVaciosEnBodega() + cantidad);
        tipoEnvaseRepositorio.save(tipo);

        MovimientoEnvase movimiento = new MovimientoEnvase();
        movimiento.setTipoEnvase(tipo);
        movimiento.setUsuario(usuarioActualServicio.obtener());
        movimiento.setTipo(MovimientoEnvase.DEVOLUCION_CLIENTE);
        movimiento.setCantidad(cantidad);
        movimiento.setMonto(tipo.getValorDeposito().multiply(BigDecimal.valueOf(cantidad)));
        movimiento.setFechaHora(LocalDateTime.now());
        movimientoEnvaseRepositorio.save(movimiento);
        bitacoraServicio.registrar("ENVASE_RECEPCION", "Se recibieron " + cantidad + " envases vacíos de " + tipo.getNombre() + ".");
    }
}
