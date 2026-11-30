package mx.ellimoncito.repositorio;

import java.time.LocalDateTime;
import java.util.List;
import mx.ellimoncito.modelo.Bitacora;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BitacoraRepositorio extends JpaRepository<Bitacora, Integer> {

    @Query("""
            SELECT b FROM Bitacora b
            WHERE (:idUsuario = 0 OR b.usuario.id = :idUsuario)
              AND (:modulo = '' OR b.modulo = :modulo)
              AND b.fechaHora >= :desde AND b.fechaHora < :hasta
            ORDER BY b.fechaHora DESC, b.id DESC
            """)
    List<Bitacora> buscar(@Param("idUsuario") Integer idUsuario, @Param("modulo") String modulo,
                          @Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta,
                          Pageable pagina);

    @Query("""
            SELECT COUNT(b) FROM Bitacora b
            WHERE (:idUsuario = 0 OR b.usuario.id = :idUsuario)
              AND (:modulo = '' OR b.modulo = :modulo)
              AND b.fechaHora >= :desde AND b.fechaHora < :hasta
            """)
    long contar(@Param("idUsuario") Integer idUsuario, @Param("modulo") String modulo,
                @Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
