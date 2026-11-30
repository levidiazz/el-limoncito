package mx.ellimoncito.repositorio;

import java.time.LocalDateTime;
import java.util.List;
import mx.ellimoncito.modelo.Notificacion;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificacionRepositorio extends JpaRepository<Notificacion, Integer> {

    long countByDestinoAndLeidaFalse(String destino);

    List<Notificacion> findByDestinoAndLeidaFalseOrderByFechaHoraDesc(String destino);

    List<Notificacion> findByDestinoAndIdGreaterThanAndLeidaFalseOrderByIdAsc(String destino, Integer id);

    List<Notificacion> findByDestinoOrderByFechaHoraDesc(String destino, Pageable pagina);

    boolean existsByDestinoAndTipoAndTituloAndLeidaFalse(String destino, String tipo, String titulo);

    @Modifying
    @Query("UPDATE Notificacion n SET n.leida = TRUE, n.fechaLectura = :ahora WHERE n.destino = :destino AND n.leida = FALSE")
    int marcarTodasLeidas(@Param("destino") String destino, @Param("ahora") LocalDateTime ahora);
}
