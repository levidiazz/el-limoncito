package mx.ellimoncito.servicio;

import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mx.ellimoncito.exportacion.PdfTabla;
import mx.ellimoncito.repositorio.SugerenciaRepositorio;
import mx.ellimoncito.repositorio.SugerenciaRepositorio.Candidato;
import mx.ellimoncito.repositorio.SugerenciaRepositorio.Sugerencia;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SugerenciaServicio {

    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final SugerenciaRepositorio sugerenciaRepositorio;
    private final UsuarioActualServicio usuarioActualServicio;
    private final BitacoraServicio bitacoraServicio;
    private final NotificacionServicio notificacionServicio;

    public SugerenciaServicio(SugerenciaRepositorio sugerenciaRepositorio, UsuarioActualServicio usuarioActualServicio,
                              BitacoraServicio bitacoraServicio, NotificacionServicio notificacionServicio) {
        this.sugerenciaRepositorio = sugerenciaRepositorio;
        this.usuarioActualServicio = usuarioActualServicio;
        this.bitacoraServicio = bitacoraServicio;
        this.notificacionServicio = notificacionServicio;
    }

    @Transactional
    public int generar() {
        List<Candidato> candidatos = sugerenciaRepositorio.candidatos();
        if (candidatos.isEmpty()) {
            throw new ReglaNegocioException("Aún no hay una predicción. Genera primero la predicción de ventas.");
        }
        sugerenciaRepositorio.eliminarPendientes();
        int creadas = 0;
        for (Candidato c : candidatos) {
            int necesaria = c.demandaSemana().setScale(0, RoundingMode.CEILING).intValue() + c.stockMinimo() - c.existencia();
            if (necesaria > 0) {
                sugerenciaRepositorio.insertar(c, necesaria);
                creadas++;
            }
        }
        String detalle = "Se generaron " + creadas + " sugerencias de pedido a partir de la predicción.";
        bitacoraServicio.registrar("SUGERENCIA_GENERADA", detalle);
        if (creadas > 0) {
            notificacionServicio.enviarSinRepetir(NotificacionServicio.GERENTE, "SUGERENCIA", "Sugerencias de pedido",
                    detalle + " Revísalas para decidir qué pedir.", "/sugerencias");
        }
        return creadas;
    }

    public Map<String, List<Sugerencia>> pendientesPorProveedor() {
        return agrupar(sugerenciaRepositorio.listar("PENDIENTE"));
    }

    public Map<String, List<Sugerencia>> aceptadasPorProveedor() {
        return agrupar(sugerenciaRepositorio.listar("ACEPTADA"));
    }

    @Transactional
    public void aceptar(Integer id, Integer cantidadFinal) {
        Sugerencia s = sugerenciaRepositorio.buscar(id).orElseThrow(() -> new ReglaNegocioException("La sugerencia no existe."));
        int cantidad = cantidadFinal == null ? s.cantidadSugerida() : cantidadFinal;
        if (cantidad < 0) {
            throw new ReglaNegocioException("La cantidad no puede ser negativa.");
        }
        if (cantidad == 0) {
            throw new ReglaNegocioException("Con cantidad cero usa «Descartar».");
        }
        if (sugerenciaRepositorio.decidir(id, "ACEPTADA", cantidad, usuarioActualServicio.obtener().getId()) == 0) {
            throw new ReglaNegocioException("La sugerencia ya fue resuelta.");
        }
        bitacoraServicio.registrar("SUGERENCIA_ACEPTADA", "Se aceptó pedir " + cantidad + " de " + s.producto()
                + " a " + s.proveedor() + " (sugerido: " + s.cantidadSugerida() + ").");
    }

    @Transactional
    public void descartar(Integer id) {
        Sugerencia s = sugerenciaRepositorio.buscar(id).orElseThrow(() -> new ReglaNegocioException("La sugerencia no existe."));
        if (sugerenciaRepositorio.decidir(id, "DESCARTADA", null, usuarioActualServicio.obtener().getId()) == 0) {
            throw new ReglaNegocioException("La sugerencia ya fue resuelta.");
        }
        bitacoraServicio.registrar("SUGERENCIA_DESCARTADA", "Se descartó la sugerencia de " + s.producto() + " para " + s.proveedor() + ".");
    }

    public byte[] pedidoEnPdf(Integer idProveedor) {
        List<Sugerencia> aceptadas = sugerenciaRepositorio.aceptadasDeProveedor(idProveedor);
        if (aceptadas.isEmpty()) {
            throw new ReglaNegocioException("Ese proveedor no tiene productos aceptados para pedir.");
        }
        String proveedor = sugerenciaRepositorio.nombreProveedor(idProveedor);
        List<List<String>> filas = aceptadas.stream()
                .map(s -> PdfTabla.fila(s.producto(), String.valueOf(s.cantidadFinal())))
                .toList();
        long total = aceptadas.stream().mapToLong(Sugerencia::cantidadFinal).sum();
        bitacoraServicio.registrar("PEDIDO_EXPORTADO", "Se exportó el pedido para " + proveedor + " con " + aceptadas.size() + " productos.");
        return new PdfTabla("Pedido a " + proveedor,
                List.of("Fecha: " + LocalDateTime.now().format(FECHA_HORA), "Total de unidades: " + total), false)
                .tabla(List.of("Producto", "Cantidad a pedir"), filas, new float[]{5, 1.6f}, new boolean[]{false, true})
                .generar();
    }

    public String nombreProveedor(Integer idProveedor) {
        return sugerenciaRepositorio.nombreProveedor(idProveedor);
    }

    private Map<String, List<Sugerencia>> agrupar(List<Sugerencia> lista) {
        Map<String, List<Sugerencia>> grupos = new LinkedHashMap<>();
        for (Sugerencia s : lista) {
            grupos.computeIfAbsent(s.proveedor() + "|" + s.idProveedor(), k -> new java.util.ArrayList<>()).add(s);
        }
        return grupos;
    }
}
