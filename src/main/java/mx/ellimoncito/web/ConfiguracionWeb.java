package mx.ellimoncito.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ConfiguracionWeb implements WebMvcConfigurer {

    private final LecturaNotificacionesInterceptor lecturaNotificaciones;
    private final CambioContrasenaInterceptor cambioContrasena;

    public ConfiguracionWeb(LecturaNotificacionesInterceptor lecturaNotificaciones, CambioContrasenaInterceptor cambioContrasena) {
        this.lecturaNotificaciones = lecturaNotificaciones;
        this.cambioContrasena = cambioContrasena;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        registro.addInterceptor(cambioContrasena)
                .excludePathPatterns("/css/**", "/js/**", "/login", "/error", "/favicon.ico");
        registro.addInterceptor(lecturaNotificaciones)
                .excludePathPatterns("/css/**", "/js/**", "/login", "/error", "/favicon.ico");
    }
}
