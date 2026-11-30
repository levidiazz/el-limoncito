package mx.ellimoncito.repositorio;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class SugerenciaRepositorio {

    public record Sugerencia(int id, int idProveedor, String proveedor, int idProducto, String producto,
                             BigDecimal demandaSemana, int existenciaActual, int stockMinimo, int cantidadSugerida,
                             Integer cantidadFinal, String estado, LocalDateTime fechaGeneracion) {
    }

    public record Candidato(int idProducto, int idProveedor, BigDecimal demandaSemana, int existencia, int stockMinimo,
                            int idModelo) {
    }

    private final JdbcTemplate jdbc;

    public SugerenciaRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Candidato> candidatos() {
        return jdbc.query("""
                SELECT p.id_producto,
                       COALESCE((SELECT e.id_proveedor FROM lote l JOIN entrada_mercancia e ON e.id_entrada = l.id_entrada
                                 WHERE l.id_producto = p.id_producto ORDER BY e.fecha_entrada DESC, e.id_entrada DESC LIMIT 1),
                                (SELECT MIN(id_proveedor) FROM proveedor)) AS id_proveedor,
                       d.demanda, d.id_modelo,
                       COALESCE((SELECT SUM(l.cantidad_disponible) FROM lote l WHERE l.id_producto = p.id_producto), 0) AS existencia,
                       p.stock_minimo
                FROM producto p
                JOIN (SELECT pr.id_producto, SUM(pr.cantidad_estimada) AS demanda, MAX(pr.id_modelo) AS id_modelo
                      FROM prediccion pr
                      WHERE pr.fecha_generacion = (SELECT MAX(x.fecha_generacion) FROM prediccion x WHERE x.id_producto = pr.id_producto)
                      GROUP BY pr.id_producto) d ON d.id_producto = p.id_producto
                WHERE p.activo = TRUE
                """,
                (rs, n) -> new Candidato(rs.getInt("id_producto"), rs.getInt("id_proveedor"), rs.getBigDecimal("demanda"),
                        rs.getInt("existencia"), rs.getInt("stock_minimo"), rs.getInt("id_modelo")));
    }

    public int eliminarPendientes() {
        return jdbc.update("DELETE FROM sugerencia_pedido WHERE estado = 'PENDIENTE'");
    }

    public void insertar(Candidato c, int cantidad) {
        jdbc.update("""
                INSERT INTO sugerencia_pedido (id_proveedor, id_producto, id_modelo, demanda_semana, existencia_actual,
                                               stock_minimo, cantidad_sugerida, estado, fecha_generacion)
                VALUES (?, ?, ?, ?, ?, ?, ?, 'PENDIENTE', CURRENT_TIMESTAMP)
                """, c.idProveedor(), c.idProducto(), c.idModelo(), c.demandaSemana(), c.existencia(), c.stockMinimo(), cantidad);
    }

    public List<Sugerencia> listar(String estado) {
        return jdbc.query(BASE + " WHERE s.estado = ? ORDER BY pv.nombre, p.nombre", MAPEO, estado);
    }

    public List<Sugerencia> aceptadasDeProveedor(int idProveedor) {
        return jdbc.query(BASE + " WHERE s.estado = 'ACEPTADA' AND s.id_proveedor = ? ORDER BY p.nombre", MAPEO, idProveedor);
    }

    public Optional<Sugerencia> buscar(int id) {
        return jdbc.query(BASE + " WHERE s.id_sugerencia = ?", MAPEO, id).stream().findFirst();
    }

    public int decidir(int id, String estado, Integer cantidadFinal, int idUsuario) {
        return jdbc.update("""
                UPDATE sugerencia_pedido SET estado = ?, cantidad_final = ?, id_usuario_decision = ?, fecha_decision = CURRENT_TIMESTAMP
                WHERE id_sugerencia = ? AND estado = 'PENDIENTE'
                """, estado, cantidadFinal, idUsuario, id);
    }

    public String nombreProveedor(int idProveedor) {
        List<String> nombres = jdbc.queryForList("SELECT nombre FROM proveedor WHERE id_proveedor = ?", String.class, idProveedor);
        return nombres.isEmpty() ? "Proveedor" : nombres.get(0);
    }

    private static final String BASE = """
            SELECT s.id_sugerencia, s.id_proveedor, pv.nombre AS proveedor, s.id_producto,
                   p.nombre || ' ' || p.presentacion AS producto, s.demanda_semana, s.existencia_actual, s.stock_minimo,
                   s.cantidad_sugerida, s.cantidad_final, s.estado, s.fecha_generacion
            FROM sugerencia_pedido s
            JOIN proveedor pv ON pv.id_proveedor = s.id_proveedor
            JOIN producto p ON p.id_producto = s.id_producto
            """;

    private static final org.springframework.jdbc.core.RowMapper<Sugerencia> MAPEO = (rs, n) -> new Sugerencia(
            rs.getInt("id_sugerencia"), rs.getInt("id_proveedor"), rs.getString("proveedor"), rs.getInt("id_producto"),
            rs.getString("producto"), rs.getBigDecimal("demanda_semana"), rs.getInt("existencia_actual"),
            rs.getInt("stock_minimo"), rs.getInt("cantidad_sugerida"),
            rs.getObject("cantidad_final") == null ? null : rs.getInt("cantidad_final"), rs.getString("estado"),
            rs.getTimestamp("fecha_generacion").toLocalDateTime());
}
