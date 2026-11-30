package mx.ellimoncito.repositorio;

import java.util.List;
import mx.ellimoncito.modelo.SolicitudDevolucion;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SolicitudDevolucionRepositorio extends JpaRepository<SolicitudDevolucion, Integer> {

    List<SolicitudDevolucion> findByEstadoOrderByFechaSolicitudAsc(String estado);

    List<SolicitudDevolucion> findBySolicitaIdOrderByFechaSolicitudDesc(Integer idUsuario, Pageable pagina);

    List<SolicitudDevolucion> findByEstadoNotOrderByFechaResolucionDesc(String estado, Pageable pagina);

    long countByEstado(String estado);

    boolean existsByClienteIdAndTipoEnvaseIdAndEstado(Integer idCliente, Integer idTipoEnvase, String estado);
}
