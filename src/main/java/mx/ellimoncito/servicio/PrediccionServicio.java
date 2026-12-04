package mx.ellimoncito.servicio;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import mx.ellimoncito.repositorio.PrediccionRepositorio;
import mx.ellimoncito.repositorio.PrediccionRepositorio.Modelo;
import mx.ellimoncito.repositorio.PrediccionRepositorio.ProductoPrediccion;
import mx.ellimoncito.repositorio.PrediccionRepositorio.PuntoEstimado;
import mx.ellimoncito.repositorio.PrediccionRepositorio.PuntoReal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class PrediccionServicio {

    public record Vista(Optional<Modelo> modelo, List<Modelo> historial, Optional<LocalDateTime> ultimaGeneracion,
                        List<ProductoPrediccion> productos) {
    }

    public record Serie(List<PuntoReal> reales, List<PuntoEstimado> estimados) {
    }

    private static final int DIAS_HISTORIA = 28;
    private static final int TIEMPO_MAXIMO_SEGUNDOS = 240;

    private final PrediccionRepositorio prediccionRepositorio;
    private final BitacoraServicio bitacoraServicio;
    private final ObjectMapper mapper = new ObjectMapper();
    private final String python;
    private final String directorioIa;
    private final String urlBase;
    private final String usuarioBase;
    private final String contrasenaBase;

    public PrediccionServicio(PrediccionRepositorio prediccionRepositorio, BitacoraServicio bitacoraServicio,
                              @Value("${limoncito.ia.python:python3}") String python,
                              @Value("${limoncito.ia.directorio:ia}") String directorioIa,
                              @Value("${spring.datasource.url}") String urlBase,
                              @Value("${spring.datasource.username}") String usuarioBase,
                              @Value("${spring.datasource.password}") String contrasenaBase) {
        this.prediccionRepositorio = prediccionRepositorio;
        this.bitacoraServicio = bitacoraServicio;
        this.python = python;
        this.directorioIa = directorioIa;
        this.urlBase = urlBase;
        this.usuarioBase = usuarioBase;
        this.contrasenaBase = contrasenaBase;
    }

    public Vista vista() {
        return new Vista(prediccionRepositorio.modeloActivo(), prediccionRepositorio.modelos(8, false),
                prediccionRepositorio.ultimaGeneracion(), prediccionRepositorio.productosConPrediccion());
    }

    public Serie serie(int idProducto) {
        return new Serie(prediccionRepositorio.ventasReales(idProducto, DIAS_HISTORIA),
                prediccionRepositorio.ultimaPrediccion(idProducto));
    }

    public String generar() {
        JsonNode resultado = ejecutar("--generar");
        String detalle = "Predicción generada con " + resultado.path("modelo").asText() + ": "
                + resultado.path("predicciones").asInt() + " estimaciones para " + resultado.path("productos").asInt() + " productos.";
        bitacoraServicio.registrar("PREDICCION_GENERADA", detalle);
        return detalle;
    }

    public String reentrenar() {
        String anterior = vista().modelo().filter(m -> m.mae() != null)
                .map(m -> m.mae().setScale(3, java.math.RoundingMode.HALF_UP).toPlainString() + " con " + m.algoritmo())
                .orElse("sin versión anterior");
        JsonNode resultado = ejecutar("--reentrenar");
        String detalle = "Modelo reentrenado. Ganador: " + resultado.path("modelo").asText() + ". MAE nuevo: "
                + resultado.path("mae").asText() + " (anterior: " + anterior + ").";
        bitacoraServicio.registrar("PREDICCION_REENTRENADA", detalle);
        return detalle;
    }

    private JsonNode ejecutar(String modo) {
        Path guion = Path.of(directorioIa, "predecir.py").toAbsolutePath();
        if (!Files.exists(guion)) {
            throw new ReglaNegocioException("No se encontró el script de predicción en " + guion.getParent() + ".");
        }
        ProcessBuilder proceso = new ProcessBuilder(python, guion.toString(), modo);
        proceso.directory(guion.getParent().toFile());
        proceso.redirectErrorStream(true);
        Map<String, String> entorno = proceso.environment();
        URI uri = URI.create(urlBase.substring("jdbc:".length()));
        entorno.put("DB_HOST", uri.getHost());
        entorno.put("DB_PUERTO", String.valueOf(uri.getPort() > 0 ? uri.getPort() : 5432));
        entorno.put("DB_NOMBRE", uri.getPath().substring(1));
        entorno.put("DB_USUARIO", usuarioBase);
        entorno.put("DB_CONTRASENA", contrasenaBase);
        entorno.put("PYTHONIOENCODING", "utf-8");
        try {
            Process ejecucion = proceso.start();
            String salida;
            try (BufferedReader lector = new BufferedReader(new InputStreamReader(ejecucion.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String linea;
                while ((linea = lector.readLine()) != null) {
                    sb.append(linea).append('\n');
                }
                salida = sb.toString();
            }
            if (!ejecucion.waitFor(TIEMPO_MAXIMO_SEGUNDOS, TimeUnit.SECONDS)) {
                ejecucion.destroyForcibly();
                throw new ReglaNegocioException("El modelo tardó demasiado y se detuvo.");
            }
            String[] lineas = salida.strip().split("\n");
            String ultima = lineas.length == 0 ? "" : lineas[lineas.length - 1];
            JsonNode json;
            try {
                json = mapper.readTree(ultima);
            } catch (IOException e) {
                throw new ReglaNegocioException("El modelo no respondió como se esperaba. Revisa que Python y sus librerías estén instalados (ia/LEEME.md).");
            }
            if (ejecucion.exitValue() != 0 || json.has("error")) {
                throw new ReglaNegocioException(json.path("error").asText("El modelo terminó con error."));
            }
            return json;
        } catch (IOException e) {
            throw new ReglaNegocioException("No se pudo ejecutar Python (" + python + "). Revisa limoncito.ia.python en application.properties.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ReglaNegocioException("La ejecución del modelo se interrumpió.");
        }
    }
}
