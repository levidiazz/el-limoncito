package mx.ellimoncito.servicio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import mx.ellimoncito.exportacion.PdfTabla;
import mx.ellimoncito.exportacion.XlsxEscritor;
import mx.ellimoncito.repositorio.ReporteRepositorio;
import mx.ellimoncito.repositorio.ReporteRepositorio.EnvaseFila;
import mx.ellimoncito.repositorio.ReporteRepositorio.ExistenciaFila;
import mx.ellimoncito.repositorio.ReporteRepositorio.MasVendido;
import mx.ellimoncito.repositorio.ReporteRepositorio.MermaFila;
import mx.ellimoncito.repositorio.ReporteRepositorio.PuntoPrediccion;
import mx.ellimoncito.repositorio.ReporteRepositorio.ResumenDia;
import mx.ellimoncito.repositorio.ReporteRepositorio.VentaPeriodo;
import org.springframework.stereotype.Service;

@Service
public class ReporteServicio {

    public record Panel(ResumenDia hoy, ResumenDia ayer, long unidadesMermaMes, List<ExistenciaFila> bajoMinimo,
                        List<VentaPeriodo> ultimosDias, List<MasVendido> masVendidosSemana, List<EnvaseFila> envases,
                        List<PuntoPrediccion> prediccion) {

        public int totalVacios() {
            return envases.stream().mapToInt(EnvaseFila::vaciosEnBodega).sum();
        }

        public long totalPendientesClientes() {
            return envases.stream().mapToLong(EnvaseFila::pendientesConClientes).sum();
        }
    }

    public record ReporteVentas(String unidad, LocalDate desde, LocalDate hasta, List<VentaPeriodo> filas,
                                BigDecimal subtotal, BigDecimal iva, BigDecimal total, long ventas, BigDecimal depositos) {
    }

    public record ReporteInventario(LocalDate desde, LocalDate hasta, List<ExistenciaFila> existencias,
                                    List<MermaFila> mermas, List<MasVendido> masVendidos, BigDecimal valorInventario,
                                    BigDecimal costoMermas) {
    }

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Locale MEXICO = Locale.forLanguageTag("es-MX");

    private final ReporteRepositorio reporteRepositorio;
    private final BitacoraServicio bitacoraServicio;

    public ReporteServicio(ReporteRepositorio reporteRepositorio, BitacoraServicio bitacoraServicio) {
        this.reporteRepositorio = reporteRepositorio;
        this.bitacoraServicio = bitacoraServicio;
    }

    public Panel panel() {
        LocalDate hoy = LocalDate.now();
        List<ExistenciaFila> bajo = reporteRepositorio.existencias().stream().filter(ExistenciaFila::bajoMinimo).toList();
        return new Panel(reporteRepositorio.resumenDelDia(hoy), reporteRepositorio.resumenDelDia(hoy.minusDays(1)),
                reporteRepositorio.unidadesMerma(hoy.withDayOfMonth(1), hoy), bajo,
                reporteRepositorio.ventasPorPeriodo("day", hoy.minusDays(6), hoy),
                reporteRepositorio.masVendidos(hoy.minusDays(6), hoy, 5), reporteRepositorio.envases(),
                reporteRepositorio.prediccionProximosDias(hoy));
    }

    public ReporteVentas ventas(String unidad, LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        String corte = normalizarUnidad(unidad);
        List<VentaPeriodo> filas = reporteRepositorio.ventasPorPeriodo(corte, desde, hasta);
        BigDecimal subtotal = filas.stream().map(VentaPeriodo::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal iva = filas.stream().map(VentaPeriodo::iva).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal total = filas.stream().map(VentaPeriodo::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        long ventas = filas.stream().mapToLong(VentaPeriodo::ventas).sum();
        BigDecimal depositos = filas.stream().map(VentaPeriodo::depositos).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ReporteVentas(corte, desde, hasta, filas, subtotal, iva, total, ventas, depositos);
    }

    public ReporteInventario inventario(LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        List<ExistenciaFila> existencias = reporteRepositorio.existencias();
        List<MermaFila> mermas = reporteRepositorio.mermas(desde, hasta);
        BigDecimal valor = existencias.stream().map(ExistenciaFila::valorCosto).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal costoMermas = mermas.stream().map(MermaFila::costo).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ReporteInventario(desde, hasta, existencias, mermas, reporteRepositorio.masVendidos(desde, hasta, 10),
                valor, costoMermas);
    }

    public byte[] exportarVentas(String unidad, LocalDate desde, LocalDate hasta, String formato) {
        ReporteVentas r = ventas(unidad, desde, hasta);
        bitacoraServicio.registrar("REPORTE_EXPORTADO", "Reporte de ventas por " + etiqueta(r.unidad()) + " en " + formato.toUpperCase() + ".");
        List<String> columnas = List.of("Periodo", "Ventas", "Subtotal", "IVA", "Depósitos de envase", "Total");
        if ("xlsx".equals(formato)) {
            List<List<Object>> filas = new ArrayList<>();
            for (VentaPeriodo f : r.filas()) {
                filas.add(List.of(f.periodo().format(FECHA), f.ventas(), f.subtotal(), f.iva(), f.depositos(), f.total()));
            }
            filas.add(List.of("Total", r.ventas(), r.subtotal(), r.iva(), r.depositos(), r.total()));
            return new XlsxEscritor().hoja("Ventas", columnas, filas).generar();
        }
        List<List<String>> filas = new ArrayList<>();
        for (VentaPeriodo f : r.filas()) {
            filas.add(PdfTabla.fila(f.periodo().format(FECHA), String.valueOf(f.ventas()), dinero(f.subtotal()),
                    dinero(f.iva()), dinero(f.depositos()), dinero(f.total())));
        }
        filas.add(PdfTabla.fila("Total", String.valueOf(r.ventas()), dinero(r.subtotal()), dinero(r.iva()), dinero(r.depositos()), dinero(r.total())));
        return new PdfTabla("Reporte de ventas por " + etiqueta(r.unidad()), encabezado(r.desde(), r.hasta()), false)
                .tabla(columnas, filas, new float[]{2, 1, 1.5f, 1.3f, 1.8f, 1.5f},
                        new boolean[]{false, true, true, true, true, true})
                .generar();
    }

    public byte[] exportarInventario(LocalDate desde, LocalDate hasta, String formato) {
        ReporteInventario r = inventario(desde, hasta);
        bitacoraServicio.registrar("REPORTE_EXPORTADO", "Reporte de inventario y mermas en " + formato.toUpperCase() + ".");
        List<String> colExistencia = List.of("Código", "Producto", "Categoría", "Existencia", "Stock mínimo", "Valor al costo");
        List<String> colMerma = List.of("Producto", "Motivo", "Unidades", "Costo");
        List<String> colVendidos = List.of("Producto", "Unidades vendidas", "Importe");
        if ("xlsx".equals(formato)) {
            List<List<Object>> existencias = new ArrayList<>();
            r.existencias().forEach(e -> existencias.add(List.of(e.codigo(), e.producto(), e.categoria(), e.existencia(),
                    e.stockMinimo(), e.valorCosto())));
            List<List<Object>> mermas = new ArrayList<>();
            r.mermas().forEach(m -> mermas.add(List.of(m.producto(), m.motivo(), m.unidades(), m.costo())));
            List<List<Object>> vendidos = new ArrayList<>();
            r.masVendidos().forEach(v -> vendidos.add(List.of(v.producto(), v.unidades(), v.importe())));
            return new XlsxEscritor().hoja("Existencias", colExistencia, existencias).hoja("Mermas", colMerma, mermas)
                    .hoja("Más vendidos", colVendidos, vendidos).generar();
        }
        List<List<String>> existencias = new ArrayList<>();
        r.existencias().forEach(e -> existencias.add(PdfTabla.fila(e.codigo(), e.producto(), e.categoria(),
                String.valueOf(e.existencia()), String.valueOf(e.stockMinimo()), dinero(e.valorCosto()))));
        List<List<String>> mermas = new ArrayList<>();
        r.mermas().forEach(m -> mermas.add(PdfTabla.fila(m.producto(), m.motivo(), String.valueOf(m.unidades()), dinero(m.costo()))));
        List<List<String>> vendidos = new ArrayList<>();
        r.masVendidos().forEach(v -> vendidos.add(PdfTabla.fila(v.producto(), String.valueOf(v.unidades()), dinero(v.importe()))));
        return new PdfTabla("Reporte de inventario y mermas", encabezado(desde, hasta), false)
                .seccion("Existencias (valor total " + dinero(r.valorInventario()) + ")")
                .tabla(colExistencia, existencias, new float[]{1.6f, 3.2f, 1.8f, 1.2f, 1.2f, 1.6f},
                        new boolean[]{false, false, false, true, true, true})
                .seccion("Mermas del periodo (costo " + dinero(r.costoMermas()) + ")")
                .tabla(colMerma, mermas, new float[]{3.2f, 2, 1.2f, 1.6f}, new boolean[]{false, false, true, true})
                .seccion("Los 10 productos más vendidos del periodo")
                .tabla(colVendidos, vendidos, new float[]{4, 1.6f, 1.8f}, new boolean[]{false, true, true})
                .generar();
    }

    private List<String> encabezado(LocalDate desde, LocalDate hasta) {
        return List.of("Periodo: del " + desde.format(FECHA) + " al " + hasta.format(FECHA));
    }

    private String dinero(BigDecimal valor) {
        return String.format(MEXICO, "$%,.2f", valor == null ? BigDecimal.ZERO : valor);
    }

    private String etiqueta(String unidad) {
        return switch (unidad) {
            case "week" -> "semana";
            case "month" -> "mes";
            default -> "día";
        };
    }

    private String normalizarUnidad(String unidad) {
        return "week".equals(unidad) || "month".equals(unidad) ? unidad : "day";
    }

    private void validarRango(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null) {
            throw new ReglaNegocioException("Indica el periodo del reporte.");
        }
        if (hasta.isBefore(desde)) {
            throw new ReglaNegocioException("La fecha final no puede ser anterior a la inicial.");
        }
    }
}
