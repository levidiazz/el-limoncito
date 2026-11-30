package mx.ellimoncito.repositorio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PrediccionRepositorio {

    public record Modelo(int id, String algoritmo, String version, LocalDateTime fechaEntrenamiento, LocalDate datosDesde,
                         LocalDate datosHasta, BigDecimal mae, boolean activo) {
    }

    public record PuntoReal(LocalDate fecha, long cantidad) {
    }

    public record PuntoEstimado(LocalDate fecha, BigDecimal estimado, BigDecimal inferior, BigDecimal superior) {
    }

    public record ProductoPrediccion(int id, String nombre) {
    }

    public record ResumenProducto(int idProducto, String producto, BigDecimal demandaSemana) {
    }

    private final JdbcTemplate jdbc;

    public PrediccionRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Modelo> modeloActivo() {
        return modelos(1, true).stream().findFirst();
    }

    public List<Modelo> modelos(int limite, boolean soloActivo) {
        return jdbc.query("""
                SELECT id_modelo, algoritmo, version, fecha_entrenamiento, datos_desde, datos_hasta, error_mae, activo
                FROM modelo_prediccion
                WHERE (? = FALSE OR activo = TRUE)
                ORDER BY id_modelo DESC LIMIT ?
                """,
                (rs, n) -> new Modelo(rs.getInt("id_modelo"), rs.getString("algoritmo"), rs.getString("version"),
                        rs.getTimestamp("fecha_entrenamiento").toLocalDateTime(), rs.getDate("datos_desde").toLocalDate(),
                        rs.getDate("datos_hasta").toLocalDate(), rs.getBigDecimal("error_mae"), rs.getBoolean("activo")),
                soloActivo, limite);
    }

    public Optional<LocalDateTime> ultimaGeneracion() {
        return jdbc.query("SELECT MAX(fecha_generacion) AS f FROM prediccion",
                (rs, n) -> rs.getTimestamp("f") == null ? null : rs.getTimestamp("f").toLocalDateTime())
                .stream().filter(f -> f != null).findFirst();
    }

    public List<ProductoPrediccion> productosConPrediccion() {
        return jdbc.query("""
                SELECT DISTINCT p.id_producto, p.nombre || ' ' || p.presentacion AS nombre
                FROM prediccion pr JOIN producto p ON p.id_producto = pr.id_producto
                WHERE p.activo = TRUE
                ORDER BY nombre
                """, (rs, n) -> new ProductoPrediccion(rs.getInt("id_producto"), rs.getString("nombre")));
    }

    public List<PuntoReal> ventasReales(int idProducto, int dias) {
        return jdbc.query("""
                SELECT v.fecha_hora::date AS fecha, SUM(d.cantidad) AS cantidad
                FROM detalle_venta d JOIN venta v ON v.id_venta = d.id_venta
                WHERE d.id_producto = ? AND v.fecha_hora >= CURRENT_DATE - ?::int
                GROUP BY v.fecha_hora::date ORDER BY fecha
                """, (rs, n) -> new PuntoReal(rs.getDate("fecha").toLocalDate(), rs.getLong("cantidad")), idProducto, dias);
    }

    public List<PuntoEstimado> ultimaPrediccion(int idProducto) {
        return jdbc.query("""
                SELECT fecha_objetivo, cantidad_estimada, limite_inferior, limite_superior
                FROM prediccion
                WHERE id_producto = ?
                  AND fecha_generacion = (SELECT MAX(fecha_generacion) FROM prediccion WHERE id_producto = ?)
                ORDER BY fecha_objetivo
                """, (rs, n) -> new PuntoEstimado(rs.getDate("fecha_objetivo").toLocalDate(),
                rs.getBigDecimal("cantidad_estimada"), rs.getBigDecimal("limite_inferior"), rs.getBigDecimal("limite_superior")),
                idProducto, idProducto);
    }

    public List<ResumenProducto> demandaSemanal() {
        return jdbc.query("""
                SELECT p.id_producto, p.nombre || ' ' || p.presentacion AS nombre, SUM(pr.cantidad_estimada) AS demanda
                FROM prediccion pr
                JOIN producto p ON p.id_producto = pr.id_producto
                WHERE p.activo = TRUE
                  AND pr.fecha_generacion = (SELECT MAX(x.fecha_generacion) FROM prediccion x WHERE x.id_producto = pr.id_producto)
                GROUP BY p.id_producto, p.nombre, p.presentacion
                ORDER BY demanda DESC
                """, (rs, n) -> new ResumenProducto(rs.getInt("id_producto"), rs.getString("nombre"), rs.getBigDecimal("demanda")));
    }
}
