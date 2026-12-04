package mx.ellimoncito.servicio;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import mx.ellimoncito.modelo.Usuario;
import mx.ellimoncito.repositorio.UsuarioRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Service;

@Service
public class RespaldoServicio {

    public record Respaldo(String nombre, long bytes, LocalDateTime fecha) {

        public String tipo() {
            return nombre.contains(SUFIJO_AUTOMATICO) ? "Automático" : "Manual";
        }

        public String tamano() {
            if (bytes >= 1024 * 1024) {
                return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
            }
            return Math.max(1, bytes / 1024) + " KB";
        }
    }

    public record Programacion(boolean activo, String hora) {
    }

    private static final Logger REGISTRO = LoggerFactory.getLogger(RespaldoServicio.class);
    private static final DateTimeFormatter SELLO = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final String PREFIJO = "respaldo_";
    private static final String EXTENSION = ".dump";
    private static final String SUFIJO_MANUAL = "_manual";
    private static final String SUFIJO_AUTOMATICO = "_automatico";

    private final JdbcTemplate jdbc;
    private final UsuarioRepositorio usuarioRepositorio;
    private final BitacoraServicio bitacoraServicio;
    private final UsuarioActualServicio usuarioActualServicio;
    private final NotificacionServicio notificacionServicio;
    private final PasswordEncoder cifrado;
    private final Path directorio;
    private final String pgDump;
    private final String pgRestore;
    private final String host;
    private final String puerto;
    private final String base;
    private final String usuarioBase;
    private final String contrasenaBase;
    private final ThreadPoolTaskScheduler planificador = new ThreadPoolTaskScheduler();
    private ScheduledFuture<?> tarea;

    public RespaldoServicio(JdbcTemplate jdbc, UsuarioRepositorio usuarioRepositorio, BitacoraServicio bitacoraServicio,
                            UsuarioActualServicio usuarioActualServicio, NotificacionServicio notificacionServicio,
                            PasswordEncoder cifrado,
                            @Value("${limoncito.respaldo.directorio:respaldos}") String directorio,
                            @Value("${limoncito.respaldo.pg-dump:pg_dump}") String pgDump,
                            @Value("${limoncito.respaldo.pg-restore:pg_restore}") String pgRestore,
                            @Value("${spring.datasource.url}") String url,
                            @Value("${spring.datasource.username}") String usuarioBase,
                            @Value("${spring.datasource.password}") String contrasenaBase) {
        this.jdbc = jdbc;
        this.cifrado = cifrado;
        this.usuarioRepositorio = usuarioRepositorio;
        this.bitacoraServicio = bitacoraServicio;
        this.usuarioActualServicio = usuarioActualServicio;
        this.notificacionServicio = notificacionServicio;
        this.directorio = Path.of(directorio).toAbsolutePath();
        this.pgDump = pgDump;
        this.pgRestore = pgRestore;
        URI uri = URI.create(url.substring("jdbc:".length()));
        this.host = uri.getHost();
        this.puerto = String.valueOf(uri.getPort() > 0 ? uri.getPort() : 5432);
        this.base = uri.getPath().substring(1);
        this.usuarioBase = usuarioBase;
        this.contrasenaBase = contrasenaBase;
        planificador.setPoolSize(1);
        planificador.setThreadNamePrefix("respaldo-");
        planificador.initialize();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void alIniciar() {
        try {
            reprogramar();
        } catch (RuntimeException e) {
            REGISTRO.warn("No se pudo programar el respaldo automático: {}", e.getMessage());
        }
    }

    public Programacion programacion() {
        Map<String, String> valores = new java.util.HashMap<>();
        jdbc.query("SELECT clave, valor FROM configuracion WHERE clave IN ('respaldo_activo', 'respaldo_hora')",
                rs -> {
                    valores.put(rs.getString("clave"), rs.getString("valor"));
                });
        return new Programacion(Boolean.parseBoolean(valores.getOrDefault("respaldo_activo", "false")),
                valores.getOrDefault("respaldo_hora", "02:00"));
    }

    public void guardarProgramacion(boolean activo, String hora) {
        LocalTime tiempo;
        try {
            tiempo = LocalTime.parse(hora);
        } catch (RuntimeException e) {
            throw new ReglaNegocioException("La hora del respaldo no es válida.");
        }
        guardarClave("respaldo_activo", String.valueOf(activo));
        guardarClave("respaldo_hora", tiempo.format(DateTimeFormatter.ofPattern("HH:mm")));
        reprogramar();
        bitacoraServicio.registrar("RESPALDO_PROGRAMADO", activo
                ? "Respaldo automático diario a las " + tiempo.format(DateTimeFormatter.ofPattern("HH:mm")) + "."
                : "Se desactivó el respaldo automático.");
    }

    public synchronized void reprogramar() {
        if (tarea != null) {
            tarea.cancel(false);
            tarea = null;
        }
        Programacion programacion = programacion();
        if (!programacion.activo()) {
            return;
        }
        LocalTime hora = LocalTime.parse(programacion.hora());
        String cron = "0 " + hora.getMinute() + " " + hora.getHour() + " * * *";
        tarea = planificador.schedule(this::respaldoAutomatico,
                new CronTrigger(cron, ZoneId.of("America/Mexico_City")));
    }

    public List<Respaldo> listar() {
        if (!Files.isDirectory(directorio)) {
            return List.of();
        }
        try (Stream<Path> archivos = Files.list(directorio)) {
            return archivos.filter(a -> a.getFileName().toString().startsWith(PREFIJO)
                            && a.getFileName().toString().endsWith(EXTENSION))
                    .map(this::aRespaldo)
                    .sorted(Comparator.comparing(Respaldo::fecha).reversed())
                    .toList();
        } catch (IOException e) {
            throw new ReglaNegocioException("No se pudo leer la carpeta de respaldos.");
        }
    }

    public Path carpeta() {
        return directorio;
    }

    public Respaldo crear() {
        Respaldo respaldo = ejecutarRespaldo(SUFIJO_MANUAL);
        bitacoraServicio.registrar("RESPALDO_CREADO", "Respaldo " + respaldo.nombre() + " (" + respaldo.tamano() + ").");
        return respaldo;
    }

    public void restaurar(String nombre, String contrasena) {
        Usuario administrador = usuarioActualServicio.obtener();
        if (contrasena == null || contrasena.isBlank() || !cifrado.matches(contrasena, administrador.getContrasenaHash())) {
            throw new ReglaNegocioException("La contraseña del Administrador no es correcta. No se restauró nada.");
        }
        Path archivo = resolver(nombre);
        if (!Files.exists(archivo)) {
            throw new ReglaNegocioException("El respaldo ya no existe.");
        }
        try {
            ejecutar(List.of(pgRestore, "--list", archivo.toString()), false);
        } catch (ReglaNegocioException e) {
            throw new ReglaNegocioException("El archivo " + nombre + " no es un respaldo válido. No se restauró nada.");
        }
        ejecutar(List.of(pgRestore, "--clean", "--if-exists", "--no-owner", "--single-transaction", "-h", host, "-p", puerto,
                "-U", usuarioBase, "-d", base, archivo.toString()), false);
        try {
            bitacoraServicio.registrar(administrador, "RESPALDO_RESTAURADO", "Se restauró la base de datos desde " + nombre + ".");
        } catch (RuntimeException e) {
            REGISTRO.warn("La restauración terminó, pero no se pudo registrar en la bitácora: {}", e.getMessage());
        }
    }

    public Path archivo(String nombre) {
        Path archivo = resolver(nombre);
        if (!Files.exists(archivo)) {
            throw new ReglaNegocioException("El respaldo ya no existe.");
        }
        return archivo;
    }

    private void respaldoAutomatico() {
        try {
            Respaldo respaldo = ejecutarRespaldo(SUFIJO_AUTOMATICO);
            Usuario administrador = usuarioRepositorio.findFirstByRolNombreOrderByIdAsc(NotificacionServicio.ADMINISTRADOR).orElse(null);
            if (administrador != null) {
                bitacoraServicio.registrar(administrador, "RESPALDO_CREADO",
                        "Respaldo automático " + respaldo.nombre() + " (" + respaldo.tamano() + ").");
            }
            notificacionServicio.enviar(NotificacionServicio.ADMINISTRADOR, "RESPALDO", "Respaldo automático listo",
                    "Se generó " + respaldo.nombre() + " (" + respaldo.tamano() + ").", "/respaldos");
        } catch (RuntimeException e) {
            REGISTRO.error("Falló el respaldo automático", e);
            notificacionServicio.enviar(NotificacionServicio.ADMINISTRADOR, "RESPALDO", "Falló el respaldo automático",
                    e.getMessage(), "/respaldos");
            notificacionServicio.enviar(NotificacionServicio.GERENTE, "RESPALDO", "Falló el respaldo automático",
                    "El respaldo programado no se pudo generar. Avisa al administrador.", null);
        }
    }

    private Respaldo ejecutarRespaldo(String sufijo) {
        try {
            Files.createDirectories(directorio);
        } catch (IOException e) {
            throw new ReglaNegocioException("No se pudo crear la carpeta de respaldos.");
        }
        Path destino = directorio.resolve(PREFIJO + LocalDateTime.now(ZoneId.of("America/Mexico_City")).format(SELLO) + sufijo + EXTENSION);
        try {
            ejecutar(List.of(pgDump, "-Fc", "-h", host, "-p", puerto, "-U", usuarioBase, "-f", destino.toString(), base), false);
        } catch (ReglaNegocioException e) {
            try {
                Files.deleteIfExists(destino);
            } catch (IOException ignorada) {
                REGISTRO.warn("No se pudo borrar el respaldo incompleto {}", destino);
            }
            throw e;
        }
        return aRespaldo(destino);
    }

    private void ejecutar(List<String> comando, boolean toleraAdvertencias) {
        ProcessBuilder proceso = new ProcessBuilder(comando);
        proceso.environment().put("PGPASSWORD", contrasenaBase);
        proceso.redirectErrorStream(true);
        try {
            Process ejecucion = proceso.start();
            String salida = new String(ejecucion.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            if (!ejecucion.waitFor(10, TimeUnit.MINUTES)) {
                ejecucion.destroyForcibly();
                throw new ReglaNegocioException("La operación tardó demasiado y se canceló.");
            }
            if (ejecucion.exitValue() != 0 && !(toleraAdvertencias && ejecucion.exitValue() == 1 && !salida.contains("fatal"))) {
                REGISTRO.error("Falló {}: {}", comando.get(0), salida);
                throw new ReglaNegocioException("No se pudo completar la operación con " + Path.of(comando.get(0)).getFileName()
                        + ". Revisa que PostgreSQL esté instalado y que limoncito.respaldo.pg-dump apunte a su ruta.");
            }
        } catch (IOException e) {
            throw new ReglaNegocioException("No se encontró " + comando.get(0)
                    + ". Configura limoncito.respaldo.pg-dump y limoncito.respaldo.pg-restore en application.properties.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ReglaNegocioException("La operación se interrumpió.");
        }
    }

    private Path resolver(String nombre) {
        if (nombre == null || !nombre.startsWith(PREFIJO) || !nombre.endsWith(EXTENSION)
                || nombre.contains("/") || nombre.contains("\\") || nombre.contains("..")) {
            throw new ReglaNegocioException("El nombre del respaldo no es válido.");
        }
        return directorio.resolve(nombre);
    }

    private Respaldo aRespaldo(Path archivo) {
        try {
            return new Respaldo(archivo.getFileName().toString(), Files.size(archivo),
                    LocalDateTime.ofInstant(Instant.ofEpochMilli(Files.getLastModifiedTime(archivo).toMillis()),
                            ZoneId.of("America/Mexico_City")));
        } catch (IOException e) {
            throw new ReglaNegocioException("No se pudo leer el respaldo " + archivo.getFileName() + ".");
        }
    }

    private void guardarClave(String clave, String valor) {
        jdbc.update("""
                INSERT INTO configuracion (clave, valor) VALUES (?, ?)
                ON CONFLICT (clave) DO UPDATE SET valor = EXCLUDED.valor
                """, clave, valor);
    }
}
