package mx.ellimoncito.servicio;

import mx.ellimoncito.modelo.Usuario;
import mx.ellimoncito.repositorio.UsuarioRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AutenticacionServicio {

    public static final int MAXIMO_INTENTOS = 3;

    private final UsuarioRepositorio usuarioRepositorio;
    private final BitacoraServicio bitacoraServicio;
    private final NotificacionServicio notificacionServicio;

    public AutenticacionServicio(UsuarioRepositorio usuarioRepositorio, BitacoraServicio bitacoraServicio,
                                 NotificacionServicio notificacionServicio) {
        this.usuarioRepositorio = usuarioRepositorio;
        this.bitacoraServicio = bitacoraServicio;
        this.notificacionServicio = notificacionServicio;
    }

    @Transactional
    public void registrarAccesoCorrecto(String nombreUsuario) {
        usuarioRepositorio.findByUsuario(nombreUsuario).ifPresent(usuario -> {
            usuario.setIntentosFallidos(0);
            usuarioRepositorio.save(usuario);
            bitacoraServicio.registrar(usuario, "INICIO_SESION", "Inicio de sesión correcto.");
        });
    }

    public boolean debeCambiarContrasena(String nombreUsuario) {
        return usuarioRepositorio.findByUsuario(nombreUsuario).map(Usuario::getCambiarContrasena).orElse(false);
    }

    @Transactional
    public Integer intentosRestantesTrasFallo(String nombreUsuario) {
        if (registrarIntentoFallido(nombreUsuario)) {
            return 0;
        }
        return usuarioRepositorio.findByUsuario(nombreUsuario)
                .map(usuario -> Math.max(0, MAXIMO_INTENTOS - usuario.getIntentosFallidos()))
                .orElse(null);
    }

    @Transactional
    public void registrarCierre(String nombreUsuario, boolean porInactividad) {
        usuarioRepositorio.findByUsuario(nombreUsuario).ifPresent(usuario -> bitacoraServicio.registrar(usuario, "CIERRE_SESION",
                porInactividad ? "La sesión se cerró por 15 minutos de inactividad." : "Cierre de sesión."));
    }

    @Transactional
    public boolean registrarIntentoFallido(String nombreUsuario) {
        return usuarioRepositorio.findByUsuario(nombreUsuario).map(usuario -> {
            if (!usuario.getActivo() || usuario.getBloqueado()) {
                return usuario.getBloqueado();
            }
            int intentos = usuario.getIntentosFallidos() + 1;
            usuario.setIntentosFallidos(intentos);
            boolean bloquear = intentos >= MAXIMO_INTENTOS;
            if (bloquear) {
                usuario.setBloqueado(true);
            }
            usuarioRepositorio.save(usuario);
            if (bloquear) {
                bitacoraServicio.registrar(usuario, "CUENTA_BLOQUEADA",
                        "La cuenta se bloqueó por " + MAXIMO_INTENTOS + " intentos fallidos seguidos.");
                String aviso = "La cuenta " + usuario.getUsuario() + " se bloqueó por " + MAXIMO_INTENTOS + " intentos fallidos seguidos.";
                notificacionServicio.enviar(NotificacionServicio.ADMINISTRADOR, "SEGURIDAD", "Cuenta bloqueada", aviso, "/usuarios");
                notificacionServicio.enviar(NotificacionServicio.GERENTE, "SEGURIDAD", "Cuenta bloqueada", aviso, null);
            } else {
                bitacoraServicio.registrar(usuario, "INTENTO_FALLIDO", "Intento fallido número " + intentos + ".");
            }
            return bloquear;
        }).orElse(false);
    }
}
