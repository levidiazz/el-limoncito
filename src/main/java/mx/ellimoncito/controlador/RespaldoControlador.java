package mx.ellimoncito.controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.file.Files;
import java.nio.file.Path;
import mx.ellimoncito.servicio.ReglaNegocioException;
import mx.ellimoncito.servicio.RespaldoServicio;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/respaldos")
public class RespaldoControlador {

    private final RespaldoServicio respaldoServicio;

    public RespaldoControlador(RespaldoServicio respaldoServicio) {
        this.respaldoServicio = respaldoServicio;
    }

    @GetMapping
    public String lista(Model modelo) {
        modelo.addAttribute("respaldos", respaldoServicio.listar());
        modelo.addAttribute("programacion", respaldoServicio.programacion());
        modelo.addAttribute("carpeta", respaldoServicio.carpeta().toString());
        return "respaldos/lista";
    }

    @PostMapping("/crear")
    public String crear(RedirectAttributes mensajes) {
        try {
            RespaldoServicio.Respaldo respaldo = respaldoServicio.crear();
            mensajes.addFlashAttribute("exito", "Respaldo creado: " + respaldo.nombre() + " (" + respaldo.tamano() + ").");
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/respaldos";
    }

    @PostMapping("/programacion")
    public String programar(@RequestParam(defaultValue = "false") boolean activo, @RequestParam String hora,
                            RedirectAttributes mensajes) {
        try {
            respaldoServicio.guardarProgramacion(activo, hora);
            mensajes.addFlashAttribute("exito", "Programación guardada.");
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/respaldos";
    }

    @PostMapping("/restaurar")
    public String restaurar(@RequestParam String nombre, @RequestParam(required = false) String contrasena,
                            HttpServletRequest peticion, RedirectAttributes mensajes) {
        try {
            respaldoServicio.restaurar(nombre, contrasena);
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage());
            return "redirect:/respaldos";
        }
        try {
            peticion.logout();
        } catch (ServletException e) {
            peticion.getSession().invalidate();
        }
        return "redirect:/login?restaurado";
    }

    @GetMapping("/descargar/{nombre}")
    public Object descargar(@PathVariable String nombre, RedirectAttributes mensajes) {
        Path archivo;
        try {
            archivo = respaldoServicio.archivo(nombre);
        } catch (ReglaNegocioException e) {
            mensajes.addFlashAttribute("error", e.getMessage() + " Actualiza la lista y elige otro respaldo.");
            return "redirect:/respaldos";
        }
        if (!Files.isReadable(archivo)) {
            mensajes.addFlashAttribute("error", "No se pudo leer el respaldo " + nombre + ".");
            return "redirect:/respaldos";
        }
        return ResponseEntity.<Resource>ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new FileSystemResource(archivo));
    }
}
