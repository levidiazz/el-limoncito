package mx.ellimoncito.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ConfiguracionWeb implements WebMvcConfigurer {

    private final LecturaNotificacionesInterceptor lecturaNotificaciones;

    public ConfiguracionWeb(LecturaNotificacionesInterceptor lecturaNotificaciones) {
        this.lecturaNotificaciones = lecturaNotificaciones;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        registro.addInterceptor(lecturaNotificaciones)
                .excludePathPatterns("/css/**", "/js/**", "/login", "/error", "/favicon.ico");
    }
}
