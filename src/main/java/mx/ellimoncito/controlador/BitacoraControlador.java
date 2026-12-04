package mx.ellimoncito.controlador;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import mx.ellimoncito.exportacion.PdfTabla;
import mx.ellimoncito.exportacion.XlsxEscritor;
import mx.ellimoncito.modelo.Bitacora;
import mx.ellimoncito.servicio.BitacoraServicio;
import mx.ellimoncito.servicio.ModuloBitacora;
import mx.ellimoncito.servicio.UsuarioServicio;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

@Controller
@RequestMapping("/bitacora")
public class BitacoraControlador {

    private static final List<Integer> TAMANOS = List.of(10, 25, 50, 100);
    private static final int LIMITE_EXPORTACION = 5000;
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final BitacoraServicio bitacoraServicio;
    private final UsuarioServicio usuarioServicio;

    public BitacoraControlador(BitacoraServicio bitacoraServicio, UsuarioServicio usuarioServicio) {
        this.bitacoraServicio = bitacoraServicio;
        this.usuarioServicio = usuarioServicio;
    }

    @GetMapping
    public String lista(@RequestParam(required = false) Integer idUsuario,
                        @RequestParam(required = false) String modulo,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                        @RequestParam(defaultValue = "0") int pagina,
                        @RequestParam(defaultValue = "10") int tamano,
                        @RequestParam(required = false) String aviso, Model modelo) {
        int filas = TAMANOS.contains(tamano) ? tamano : 10;
        if (aviso != null) {
            modelo.addAttribute("error", aviso);
        }
        if (fechasInvertidas(desde, hasta)) {
            modelo.addAttribute("error", "La fecha inicial no puede ser posterior a la final.");
            desde = null;
            hasta = null;
        }
        boolean filtrado = idUsuario != null || (modulo != null && !modulo.isBlank()) || desde != null || hasta != null;
        modelo.addAttribute("filtrado", filtrado);
        long total = bitacoraServicio.contar(idUsuario, modulo, desde, hasta);
        int paginas = Math.max(1, (int) Math.ceil(total / (double) filas));
        int actual = Math.min(Math.max(pagina, 0), paginas - 1);
        modelo.addAttribute("registros", bitacoraServicio.buscar(idUsuario, modulo, desde, hasta, actual, filas));
        modelo.addAttribute("total", total);
        modelo.addAttribute("pagina", actual);
        modelo.addAttribute("paginas", paginas);
        modelo.addAttribute("tamano", filas);
        modelo.addAttribute("tamanos", TAMANOS);
        modelo.addAttribute("desdeFila", total == 0 ? 0 : (long) actual * filas + 1);
        modelo.addAttribute("hastaFila", Math.min((long) (actual + 1) * filas, total));
        modelo.addAttribute("usuarios", usuarioServicio.listar(""));
        modelo.addAttribute("modulos", ModuloBitacora.MODULOS);
        modelo.addAttribute("idUsuario", idUsuario);
        modelo.addAttribute("modulo", modulo == null ? "" : modulo);
        modelo.addAttribute("desde", desde);
        modelo.addAttribute("hasta", hasta);
        return "bitacora/lista";
    }

    @GetMapping("/{id}")
    public String detalle(@PathVariable Integer id,
                          @RequestParam(required = false) Integer idUsuario,
                          @RequestParam(required = false) String modulo,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                          @RequestParam(defaultValue = "0") int pagina,
                          @RequestParam(defaultValue = "10") int tamano, Model modelo) {
        Bitacora registro = bitacoraServicio.buscarPorId(id);
        if (registro == null) {
            return "redirect:/bitacora";
        }
        modelo.addAttribute("registro", registro);
        modelo.addAttribute("idUsuario", idUsuario);
        modelo.addAttribute("modulo", modulo == null ? "" : modulo);
        modelo.addAttribute("desde", desde);
        modelo.addAttribute("hasta", hasta);
        modelo.addAttribute("pagina", pagina);
        modelo.addAttribute("tamano", tamano);
        return "bitacora/detalle";
    }

    @GetMapping("/exportar")
    public ResponseEntity<byte[]> exportar(@RequestParam String formato,
                                           @RequestParam(required = false) Integer idUsuario,
                                           @RequestParam(required = false) String modulo,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        if (fechasInvertidas(desde, hasta)) {
            return aviso("La fecha inicial no puede ser posterior a la final.", idUsuario, modulo, null, null);
        }
        List<Bitacora> registros = bitacoraServicio.buscar(idUsuario, modulo, desde, hasta, 0, LIMITE_EXPORTACION);
        if (registros.isEmpty()) {
            return aviso("No hay registros con esos filtros: no se generó ningún archivo.", idUsuario, modulo, desde, hasta);
        }
        String filtros = "Usuario: " + (idUsuario == null ? "todos" : registros.get(0).getUsuario().getUsuario())
                + " · Módulo: " + (modulo == null || modulo.isBlank() ? "todos" : ModuloBitacora.MODULOS.getOrDefault(modulo, modulo));
        bitacoraServicio.registrar("BITACORA_EXPORTADA", "Se exportó la bitácora en " + ("xlsx".equals(formato) ? "Excel" : "PDF")
                + " con " + registros.size() + " registros. " + filtros + ".");
        List<String> columnas = List.of("Fecha y hora", "Usuario", "Módulo", "Acción", "Detalle");
        if ("xlsx".equals(formato)) {
            List<List<Object>> filas = registros.stream()
                    .map(b -> List.<Object>of(b.getFechaHora().format(FECHA_HORA), b.getUsuario().getUsuario(),
                            b.getModuloLegible(), b.getAccion(), b.getDetalle() == null ? "" : b.getDetalle()))
                    .toList();
            byte[] contenido = new XlsxEscritor().hoja("Bitácora", columnas, filas).generar();
            return descarga(contenido, "bitacora.xlsx",
                    MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        }
        List<List<String>> filas = registros.stream()
                .map(b -> PdfTabla.fila(b.getFechaHora().format(FECHA_HORA), b.getUsuario().getUsuario(),
                        b.getModuloLegible(), b.getAccion(), b.getDetalle() == null ? "" : b.getDetalle()))
                .toList();
        String periodo = "Periodo: " + (desde == null ? "inicio" : desde.format(FECHA)) + " a "
                + (hasta == null ? "hoy" : hasta.format(FECHA)) + " · " + registros.size() + " registros";
        byte[] contenido = new PdfTabla("Bitácora del sistema", List.of(filtros, periodo), true)
                .tabla(columnas, filas, new float[]{2.2f, 1.4f, 1.6f, 2.2f, 6f}, null).generar();
        return descarga(contenido, "bitacora.pdf", MediaType.APPLICATION_PDF);
    }

    private boolean fechasInvertidas(LocalDate desde, LocalDate hasta) {
        return desde != null && hasta != null && desde.isAfter(hasta);
    }

    private ResponseEntity<byte[]> aviso(String mensaje, Integer idUsuario, String modulo, LocalDate desde, LocalDate hasta) {
        String destino = UriComponentsBuilder.fromPath("/bitacora")
                .queryParamIfPresent("idUsuario", java.util.Optional.ofNullable(idUsuario))
                .queryParamIfPresent("modulo", java.util.Optional.ofNullable(modulo).filter(m -> !m.isBlank()))
                .queryParamIfPresent("desde", java.util.Optional.ofNullable(desde))
                .queryParamIfPresent("hasta", java.util.Optional.ofNullable(hasta))
                .queryParam("aviso", mensaje)
                .encode().build().toUriString();
        return ResponseEntity.status(303).header(HttpHeaders.LOCATION, destino).build();
    }

    private ResponseEntity<byte[]> descarga(byte[] contenido, String nombre, MediaType tipo) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
                .contentType(tipo)
                .body(contenido);
    }
}
