package mx.ellimoncito.servicio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import mx.ellimoncito.modelo.Bitacora;
import mx.ellimoncito.modelo.Usuario;
import mx.ellimoncito.repositorio.BitacoraRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BitacoraServicio {

    private final BitacoraRepositorio bitacoraRepositorio;
    private final UsuarioActualServicio usuarioActualServicio;

    public BitacoraServicio(BitacoraRepositorio bitacoraRepositorio, UsuarioActualServicio usuarioActualServicio) {
        this.bitacoraRepositorio = bitacoraRepositorio;
        this.usuarioActualServicio = usuarioActualServicio;
    }

    @Transactional
    public void registrar(Usuario usuario, String accion, String detalle) {
        Bitacora registro = new Bitacora();
        registro.setUsuario(usuario);
        registro.setAccion(accion);
        registro.setModulo(ModuloBitacora.de(accion));
        registro.setDetalle(detalle);
        registro.setFechaHora(LocalDateTime.now());
        bitacoraRepositorio.save(registro);
    }

    @Transactional(readOnly = true)
    public List<Bitacora> buscar(Integer idUsuario, String modulo, LocalDate desde, LocalDate hasta, int pagina, int tamano) {
        return bitacoraRepositorio.buscar(valor(idUsuario), texto(modulo), inicio(desde), fin(hasta),
                PageRequest.of(pagina, tamano));
    }

    @Transactional(readOnly = true)
    public Bitacora buscarPorId(Integer id) {
        return bitacoraRepositorio.findById(id).orElse(null);
    }

    public long contar(Integer idUsuario, String modulo, LocalDate desde, LocalDate hasta) {
        return bitacoraRepositorio.contar(valor(idUsuario), texto(modulo), inicio(desde), fin(hasta));
    }

    private Integer valor(Integer id) {
        return id == null ? 0 : id;
    }

    private String texto(String modulo) {
        return modulo == null ? "" : modulo;
    }

    private LocalDateTime inicio(LocalDate desde) {
        return (desde == null ? LocalDate.of(2000, 1, 1) : desde).atStartOfDay();
    }

    private LocalDateTime fin(LocalDate hasta) {
        return (hasta == null ? LocalDate.of(2100, 1, 1) : hasta).plusDays(1).atStartOfDay();
    }

    @Transactional
    public void registrar(String accion, String detalle) {
        registrar(usuarioActualServicio.obtener(), accion, detalle);
    }
}
