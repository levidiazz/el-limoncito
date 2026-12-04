package mx.ellimoncito.repositorio;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ReporteRepositorio {

    public record VentaPeriodo(LocalDate periodo, long ventas, BigDecimal subtotal, BigDecimal iva,
                               BigDecimal depositos, BigDecimal total) {
    }

    public record ExistenciaFila(String codigo, String producto, String categoria, long existencia, int stockMinimo,
                                 BigDecimal valorCosto) {

        public boolean bajoMinimo() {
            return existencia < stockMinimo;
        }
    }

    public record MermaFila(String producto, String motivo, long unidades, BigDecimal costo) {
    }

    public record MasVendido(String producto, long unidades, BigDecimal importe) {
    }

    public record EnvaseFila(String tipo, int vaciosEnBodega, long pendientesConClientes) {
    }

    public record PuntoPrediccion(LocalDate fecha, BigDecimal unidades) {
    }

    public record ResumenDia(long ventas, BigDecimal total) {
    }

    private static final List<String> UNIDADES = List.of("day", "week", "month");

    private final JdbcTemplate jdbc;

    public ReporteRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<VentaPeriodo> ventasPorPeriodo(String unidad, LocalDate desde, LocalDate hasta) {
        String corte = UNIDADES.contains(unidad) ? unidad : "day";
        return jdbc.query("""
                SELECT date_trunc('%s', fecha_hora)::date AS periodo, COUNT(*) AS ventas, SUM(subtotal) AS subtotal,
                       SUM(iva) AS iva, SUM(deposito_envases) AS depositos, SUM(total) AS total
                FROM venta
                WHERE fecha_hora >= ? AND fecha_hora < ?
                GROUP BY 1 ORDER BY 1
                """.formatted(corte),
                (rs, n) -> new VentaPeriodo(rs.getDate("periodo").toLocalDate(), rs.getLong("ventas"),
                        rs.getBigDecimal("subtotal"), rs.getBigDecimal("iva"), rs.getBigDecimal("depositos"),
                        rs.getBigDecimal("total")),
                inicio(desde), fin(hasta));
    }

    public List<ExistenciaFila> existencias() {
        return jdbc.query("""
                SELECT p.codigo_barras, p.nombre || ' ' || p.presentacion AS producto, c.nombre AS categoria,
                       COALESCE(SUM(l.cantidad_disponible), 0) AS existencia, p.stock_minimo,
                       COALESCE(SUM(l.cantidad_disponible * l.costo_unitario), 0) AS valor
                FROM producto p
                JOIN categoria c ON c.id_categoria = p.id_categoria
                LEFT JOIN lote l ON l.id_producto = p.id_producto
                WHERE p.activo = TRUE
                GROUP BY p.id_producto, p.codigo_barras, p.nombre, p.presentacion, c.nombre, p.stock_minimo
                ORDER BY p.nombre
                """,
                (rs, n) -> new ExistenciaFila(rs.getString("codigo_barras"), rs.getString("producto"),
                        rs.getString("categoria"), rs.getLong("existencia"), rs.getInt("stock_minimo"),
                        rs.getBigDecimal("valor")));
    }

    public List<MermaFila> mermas(LocalDate desde, LocalDate hasta) {
        return jdbc.query("""
                SELECT p.nombre || ' ' || p.presentacion AS producto, COALESCE(m.motivo, 'Sin motivo') AS motivo,
                       SUM(m.cantidad) AS unidades, SUM(m.cantidad * l.costo_unitario) AS costo
                FROM movimiento_inventario m
                JOIN lote l ON l.id_lote = m.id_lote
                JOIN producto p ON p.id_producto = l.id_producto
                WHERE m.tipo = 'MERMA' AND m.fecha_hora >= ? AND m.fecha_hora < ?
                GROUP BY p.nombre, p.presentacion, m.motivo
                ORDER BY costo DESC
                """,
                (rs, n) -> new MermaFila(rs.getString("producto"), rs.getString("motivo"), rs.getLong("unidades"),
                        rs.getBigDecimal("costo")),
                inicio(desde), fin(hasta));
    }

    public List<MasVendido> masVendidos(LocalDate desde, LocalDate hasta, int limite) {
        return jdbc.query("""
                SELECT p.nombre || ' ' || p.presentacion AS producto, SUM(d.cantidad) AS unidades, SUM(d.importe) AS importe
                FROM detalle_venta d
                JOIN venta v ON v.id_venta = d.id_venta
                JOIN producto p ON p.id_producto = d.id_producto
                WHERE v.fecha_hora >= ? AND v.fecha_hora < ?
                GROUP BY p.id_producto, p.nombre, p.presentacion
                ORDER BY unidades DESC, importe DESC
                LIMIT ?
                """,
                (rs, n) -> new MasVendido(rs.getString("producto"), rs.getLong("unidades"), rs.getBigDecimal("importe")),
                inicio(desde), fin(hasta), limite);
    }

    public List<EnvaseFila> envases() {
        return jdbc.query("""
                SELECT t.nombre, t.vacios_en_bodega,
                       COALESCE(SUM(CASE WHEN m.tipo = 'COBRO_DEPOSITO' THEN m.cantidad
                                         WHEN m.tipo = 'DEVOLUCION_CLIENTE' THEN -m.cantidad ELSE 0 END), 0) AS pendientes
                FROM tipo_envase t
                LEFT JOIN movimiento_envase m ON m.id_tipo_envase = t.id_tipo_envase AND m.id_cliente IS NOT NULL
                GROUP BY t.id_tipo_envase, t.nombre, t.vacios_en_bodega
                ORDER BY t.nombre
                """,
                (rs, n) -> new EnvaseFila(rs.getString("nombre"), rs.getInt("vacios_en_bodega"), rs.getLong("pendientes")));
    }

    public ResumenDia resumenDelDia(LocalDate dia) {
        return jdbc.queryForObject("""
                SELECT COUNT(*) AS ventas, COALESCE(SUM(total), 0) AS total FROM venta
                WHERE fecha_hora >= ? AND fecha_hora < ?
                """,
                (rs, n) -> new ResumenDia(rs.getLong("ventas"), rs.getBigDecimal("total")),
                inicio(dia), fin(dia));
    }

    public List<PuntoPrediccion> prediccionProximosDias(LocalDate desde) {
        return jdbc.query("""
                SELECT pr.fecha_objetivo, SUM(pr.cantidad_estimada) AS unidades
                FROM prediccion pr
                WHERE pr.fecha_generacion = (SELECT MAX(x.fecha_generacion) FROM prediccion x WHERE x.id_producto = pr.id_producto)
                GROUP BY pr.fecha_objetivo
                ORDER BY pr.fecha_objetivo
                LIMIT 7
                """,
                (rs, n) -> new PuntoPrediccion(rs.getDate("fecha_objetivo").toLocalDate(), rs.getBigDecimal("unidades")));
    }

    public long unidadesMerma(LocalDate desde, LocalDate hasta) {
        Long total = jdbc.queryForObject("""
                SELECT COALESCE(SUM(cantidad), 0) FROM movimiento_inventario
                WHERE tipo = 'MERMA' AND fecha_hora >= ? AND fecha_hora < ?
                """, Long.class, inicio(desde), fin(hasta));
        return total == null ? 0 : total;
    }

    private LocalDateTime inicio(LocalDate fecha) {
        return fecha.atStartOfDay();
    }

    private LocalDateTime fin(LocalDate fecha) {
        return fecha.plusDays(1).atStartOfDay();
    }
}
