package mx.ellimoncito.repositorio;

import java.util.List;
import mx.ellimoncito.modelo.MovimientoEnvase;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoEnvaseRepositorio extends JpaRepository<MovimientoEnvase, Integer> {

    List<MovimientoEnvase> findTop500ByOrderByFechaHoraDesc();

    List<MovimientoEnvase> findTop500ByTipoEnvaseIdOrderByFechaHoraDesc(Integer idTipo);

    boolean existsByTipoEnvaseId(Integer idTipoEnvase);
}
